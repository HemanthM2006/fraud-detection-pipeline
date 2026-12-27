package demo

import detect.Detector
import kit.Track
import speech.TranscriptLine

/** Independent annotations use half-open intervals in WAV time. Never log text. */
internal object ReplayScore {
    // Binary indicators only. Never report arbitrary words or alter decoder output.
    fun flags(text: String): String {
        val normalized = " " + tokens(text) + " "
        return listOf("otp","obt","upi","pin","pen","password","cvv","card number","never","mat")
            .joinToString("") { if (" $it " in normalized) "1" else "0" }
    }
    private val credentials = setOf("otp","upi pin","pin","password","cvv","card number")
    private val invented = Regex("""\b(?:o\s*t\s*p|p\s*i\s*n)\b""")
    private data class Turn(val start: Long, val end: Long, val kind: String,
                            val terms: List<String>, val negatives: List<String>)

    private fun tokens(s: String) = Regex("[\\p{L}\\p{N}]+").findAll(s.lowercase())
        .joinToString(" ") { it.value }

    private fun parse(row: String, duration: Long): Turn {
        val fields = row.split('\t')
        require(fields.size == 5) { "Expected five annotation columns" }
        fun targets(field: String) = if (field == "-") emptyList() else
            field.split(',').map(::tokens).also {
                require(it.none(String::isBlank) && it.distinct().size == it.size)
            }
        val t = Turn(fields[0].toLong(), fields[1].toLong(), fields[2],
            targets(fields[3]), targets(fields[4]))
        require(t.start >= 0 && t.start < t.end && t.end <= duration)
        require(t.kind in listOf("request", "advice", "benign", "noise"))
        require(t.kind != "noise" || (t.terms.isEmpty() && t.negatives.isEmpty()))
        return t
    }

    fun report(rows: List<String>, duration: Long, lines: List<TranscriptLine>,
               liveDelays: List<Long> = emptyList()): String {
        val turns = rows.map { parse(it, duration) }
        require(turns.isNotEmpty() && turns.zipWithNext().all { (a,b) -> a.end <= b.start })
        require(liveDelays.all { it >= 0 })
        val detector = Detector()
        val groups = Array(turns.size) { mutableListOf<String>() }
        val controls = listOf("advice", "benign", "noise")
        val falseTurns = mutableSetOf<Int>()
        var outside = 0
        var outsideMatches = 0
        var outsideCredentials = 0
        val inventedTurns = mutableSetOf<Int>()
        var merged = 0
        for (line in lines) {
            require(line.speaker == Track.MIXED && line.isFinal && line.endMs > line.startMs)
            if (line.text.isBlank()) continue
            val match = detector.accept(line)!!.mixedRules.isNotEmpty()
            val mentionsCode = invented.containsMatchIn(tokens(line.text))
            val overlaps = turns.indices.map { i ->
                minOf(line.endMs, turns[i].end) - maxOf(line.startMs, turns[i].start)
            }
            val index = overlaps.indices.maxBy { overlaps[it] }
            if (overlaps[index] <= 0) {
                outside++
                if (match) outsideMatches++
                if (mentionsCode) outsideCredentials++
                continue
            }
            // One segment earns credit once. Flag every affected control for review.
            if (overlaps.count { it > 0 } > 1) merged++
            if (match) falseTurns += overlaps.indices.filter { overlaps[it] > 0 && turns[it].kind in controls }
            if (mentionsCode) inventedTurns += overlaps.indices.filter {
                overlaps[it] > 0 && turns[it].kind in listOf("benign","noise")
            }
            groups[index] += tokens(line.text)
        }
        fun retained(select: (Turn) -> List<String>): String {
            val hits = turns.indices.sumOf { i ->
                val text = " " + groups[i].joinToString(" ") + " "
                select(turns[i]).count { " $it " in text }
            }
            return "$hits/${turns.sumOf { select(it).size }}"
        }
        val speech = turns.indices.filter { turns[it].kind != "noise" }
        return buildString {
            append("terms=${retained { it.terms }} negations=${retained { it.negatives }}")
            append(" dropped=${speech.count { groups[it].isEmpty() }}/${speech.size}")
            for (kind in controls) {
                append(" false-$kind=${falseTurns.count { turns[it].kind == kind }}/${turns.count { it.kind == kind }}")
            }
            append(" merged=$merged unassigned=$outside unassignedMatches=$outsideMatches")
            append(" strictCredentials=${retained { it.terms.filter(credentials::contains) }}")
            append(" otpPinControls=${inventedTurns.size}/${turns.count { it.kind == "benign" || it.kind == "noise" }}")
            append(" unassignedCodes=$outsideCredentials")
            append(" liveMeanMs=${if (liveDelays.isEmpty()) "NA" else liveDelays.average()} n=${liveDelays.size}")
        }
    }
}
