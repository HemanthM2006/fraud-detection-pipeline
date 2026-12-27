package demo

import kotlin.math.abs

/** Keep a captured segment fixed except for the selected diagnostic variable. */
internal object Probe {
    fun samples(pcm: ShortArray, startMs: Int, endMs: Int, variant: String): FloatArray {
        require(startMs >= 0 && startMs < endMs && endMs <= pcm.size / 16)
        require(variant in listOf("base","lead","tail","english","slow","emphasis"))
        val from = maxOf(0,startMs - if (variant == "lead") 500 else 0) * 16
        val end = minOf(pcm.size / 16,endMs + if (variant == "tail") 500 else 0) * 16
        val peak = (from until end).maxOf { abs(pcm[it].toInt()) }.coerceAtLeast(1)
        val audio = FloatArray(end-from) { pcm[from+it].toFloat() / peak }
        if (variant == "emphasis") {
            for (i in audio.lastIndex downTo 1) audio[i] -= 0.95f * audio[i-1]
            val max = audio.maxOf { abs(it) }
            if (max > 0f) for (i in audio.indices) audio[i] /= max
        }
        if (variant != "slow") return audio
        return FloatArray(audio.size * 5 / 4) {
            val left = it * 4 / 5
            val frac = (it * 4 % 5) / 5f
            audio[left] * (1-frac) + audio[minOf(audio.lastIndex,left+1)] * frac
        }
    }

    fun mismatch(phrase: String, text: String): String {
        val tokens = Regex("[a-z]+").findAll(text.lowercase()).map { it.value }.toList()
        val targets = phrase.split(",")
        val misses = targets.filterNot { " $it " in " ${tokens.joinToString(" ")} " }
        if (misses.isEmpty()) return "-"
        return misses.joinToString("+") { it.replace(" ","_") }
    }
}
