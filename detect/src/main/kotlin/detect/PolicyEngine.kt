package detect

data class PolicyConfig(val alpha: Double, val k: Int, val tauAlert: Double, val tauReview: Double) {
    init {
        require(alpha in 0.0..1.0 && k > 0 && tauReview in 0.0..tauAlert && tauAlert <= 1.0)
    }
}

enum class Verdict { NORMAL, SUSPICIOUS, SCAM }
enum class RedFlag { SECRET_CODE, REMOTE_ACCESS, MONEY, ADMISSION, DETAILS, NONE }
data class Judgment(val verdict: Verdict, val flag: RedFlag, val confidence: Double) {
    init { require(confidence in 0.0..1.0) }
}

data class Reason(val rule: String, val level: Level, val reason: String, val timeMs: Long)
data class Decision(
    val level: Level, val reasons: List<Reason>, val timeMs: Long,
    val firstAlertMs: Long?, val smoothedScore: Double?, val judgeNote: Boolean
)

// One instance per call. Never retain evidence text in policy state.
class PolicyEngine(private val config: PolicyConfig? = null) {
    private val reasons = linkedMapOf<String, Reason>()
    private var firstAlert: Long? = null
    private var ema: Double? = null
    private var high = 0
    private var scam: RedFlag? = null
    private var note = false

    fun update(timeMs: Long, hits: List<Hit> = emptyList(), score: Double? = null,
               judgment: Judgment? = null): Decision {
        fun remember(id: String, level: Level, message: String) {
            if ((reasons[id]?.level ?: Level.NORMAL) < level)
                reasons[id] = Reason(id, level, message, timeMs)
            if (level == Level.ALERT && firstAlert == null) firstAlert = timeMs
        }
        if (score != null) {
            val p = requireNotNull(config)
            require(score in 0.0..1.0)
            val value = ema?.let { p.alpha * score + (1 - p.alpha) * it } ?: score
            ema = value
            high = if (value >= p.tauAlert) high + 1 else 0
            if (high >= p.k) remember("model", Level.ALERT, "Model alert threshold reached")
        }
        hits.forEach { remember(it.rule, it.level, it.reason) }
        if (judgment != null && scam == null) {
            note = judgment.verdict != Verdict.NORMAL
            if (judgment.verdict == Verdict.SCAM && judgment.confidence >= 0.6) {
                scam = judgment.flag
                note = false
            }
        } else if (judgment?.verdict == Verdict.SCAM && judgment.confidence >= 0.6) {
            scam = judgment.flag
        }
        scam?.let { flag ->
            val decisive = flag != RedFlag.DETAILS && flag != RedFlag.NONE
            val support = firstAlert != null || reasons.keys.any { it.startsWith("T") }
            if (decisive || support) remember("J1_llm_judge", Level.ALERT,
                if (decisive) "AI judge [decisive: " + flag.name + "]" else "AI judge [confirmed by another layer]")
            else remember("J1_llm_judge", Level.REVIEW, "AI judge [ALERT needs a second signal]")
        }
        val current = reasons.values.toMutableList()
        if (firstAlert == null && config != null && (ema ?: -1.0) >= config.tauReview)
            current += Reason("model", Level.REVIEW, "Model review threshold reached", timeMs)
        return Decision(current.maxOfOrNull { it.level } ?: Level.NORMAL, current, timeMs, firstAlert, ema, note)
    }
}
