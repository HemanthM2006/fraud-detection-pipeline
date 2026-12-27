package detect

import kit.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import speech.TranscriptLine

class DigitGuard {
    private val mention = Regex("""\b(?:o\s*t\s*p|code|pin|cvv)\b""", RegexOption.IGNORE_CASE)
    private val digits = Regex("""\d(?:[\s-]*\d){3}""")
    private var mentionedAt: Long? = null
    private var latestDigitsAt: Long? = null

    fun check(line: TranscriptLine): Boolean {
        if (!line.isFinal) return false
        if (line.speaker == Track.CALLER && mention.containsMatchIn(line.text))
            mentionedAt = minOf(mentionedAt ?: Long.MAX_VALUE, line.endMs)
        // Independent decoders can finish in either order. Compare audio times only.
        if (line.speaker == Track.RECEIVER && digits.containsMatchIn(line.text))
            latestDigitsAt = maxOf(latestDigitsAt ?: Long.MIN_VALUE, line.startMs)
        return line.speaker != Track.MIXED && (latestDigitsAt ?: return false) >= (mentionedAt ?: return false)
    }
}

// MIXED matches are diagnostic only. They cannot establish which person spoke.
data class Result(val decision: Decision, val mixedRules: List<String>)

class Detector(config: PolicyConfig? = null) {
    private val policy = PolicyEngine(config)
    private var digits = DigitGuard()

    // New recorders restart frame timestamps. Keep policy history and the ALERT latch.
    fun restartCapture() { digits = DigitGuard() }

    fun accept(line: TranscriptLine, score: Double? = null, judgment: Judgment? = null): Result? {
        if (!line.isFinal || line.text.isBlank()) return null
        val matches = if (line.speaker == Track.RECEIVER) emptyList() else RulesEngine.matchLine(line.text)
        val hits = when {
            digits.check(line) -> listOf(Hit("DigitGuard", Level.ALERT, "Digits spoken after a code mention", ""))
            line.speaker == Track.CALLER -> matches
            else -> emptyList()
        }
        val mixed = line.speaker == Track.MIXED
        val state = policy.update(line.endMs, hits, score.takeUnless { mixed },
            judgment.takeIf { line.speaker == Track.CALLER })
        return Result(state, if (mixed) matches.map { it.rule } else emptyList())
    }
}

fun interface CallerModel { suspend fun score(lines: List<String>): Double }
fun interface ReceiverModel { suspend fun score(lines: List<String>): Double }
fun interface Judge { suspend fun check(lines: List<String>): Judgment? }

// Each collection starts fresh. Optional providers are absent in rules-only mode.
class DetectionPipeline(
    private val config: PolicyConfig? = null,
    private val caller: CallerModel? = null,
    private val receiver: ReceiverModel? = null,
    private val judge: Judge? = null,
    private val window: Int = 14
) {
    init {
        require(window > 0)
        require(config != null || (caller == null && receiver == null))
    }

    fun detect(lines: Flow<TranscriptLine>, onFailure: (String) -> Unit): Flow<Result> = flow {
        val detector = Detector(config)
        val history = ArrayDeque<String>()
        val tracks = mutableMapOf<Track, ArrayDeque<String>>()
        var judgedAt: Long? = null
        suspend fun <T> optional(name: String, block: suspend () -> T): T? = try {
            block()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            onFailure(name)
            null
        }
        lines.collect { line ->
            if (!line.isFinal || line.text.isBlank()) return@collect
            var score: Double? = null
            var judgment: Judgment? = null
            if (line.speaker != Track.MIXED) {
                val agent = line.speaker == Track.CALLER
                if (caller != null || receiver != null) {
                    val previous = tracks.getOrPut(line.speaker) { ArrayDeque() }
                    previous.addLast(line.text)
                    if (previous.size > window) previous.removeFirst()
                    score = optional("Model unavailable") {
                        val value = if (agent) caller?.score(previous.toList()) else receiver?.score(previous.toList())
                        require(value == null || value in 0.0..1.0)
                        value
                    }
                }
                if (judge != null) {
                    history.addLast((if (agent) "Caller: " else "Receiver: ") + line.text)
                    if (history.size > 14) history.removeFirst()
                    if (agent && (judgedAt == null || line.endMs - checkNotNull(judgedAt) >= 9000)) {
                        judgedAt = line.endMs
                        judgment = optional("Judge unavailable") { judge.check(history.toList()) }
                    }
                }
            }
            detector.accept(line, score, judgment)?.let { emit(it) }
        }
    }
}
