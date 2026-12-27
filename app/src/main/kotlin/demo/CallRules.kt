package demo

import detect.Detector
import kit.Track
import speech.TranscriptLine

// Kept across capture restarts for one Telecom call. No audio or transcript history.
internal class CallRules {
    private val detector = Detector()
    private var callerSeen = false

    fun restartCapture() {
        detector.restartCapture()
        callerSeen = false
    }

    fun evaluate(line: TranscriptLine): String? {
        val result = detector.accept(line) ?: return null
        if (line.speaker == Track.CALLER) callerSeen = true
        val state = result.decision
        val strongest = state.reasons.firstOrNull { it.level == state.level }
        if (strongest != null) return "Rules only · ${state.level} · ${strongest.reason}"
        return when {
            line.speaker == Track.MIXED -> {
                val matches = result.mixedRules.joinToString { it.substringAfter('_').replace('_', ' ') }
                if (matches.isEmpty()) "Rules only · Mixed voices · Speaker unknown"
                else if ("R1_secret_request" in result.mixedRules)
                    "Speaker unknown · Possible $matches · May have missed “not” or “mat” · No caller verdict"
                else "Speaker unknown · Possible $matches · No caller verdict"
            }
            !callerSeen -> "Your voice only · Caller rules unavailable"
            else -> "Rules only · No caller rule matched"
        }
    }
}
