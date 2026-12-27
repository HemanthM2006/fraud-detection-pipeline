package demo

import java.nio.ShortBuffer
import kotlin.math.sqrt

/** Propose boundaries without consulting recognition or detections. PCM16 mono, 16 kHz. */
internal object PilotTiming {
    fun draft(pcm: ShortBuffer, reference: List<String>): List<String> {
        require(reference.isNotEmpty())
        val input = pcm.duplicate()
        val energies = DoubleArray(input.remaining() / 320) {
            var sum = 0.0
            var squares = 0.0
            repeat(320) {
                val sample = input.get().toDouble()
                sum += sample
                squares += sample * sample
            }
            sqrt((squares / 320 - (sum / 320) * (sum / 320)).coerceAtLeast(0.0))
        }
        require(energies.isNotEmpty()) { "No complete PCM frames" }
        val sorted = energies.sortedArray()
        val threshold = maxOf(32.0, sorted[sorted.size / 4] * 3)
        val ranges = mutableListOf<IntRange>()
        var start = -1
        var last = -1
        var active = 0
        fun finish() {
            if (active >= 8) ranges += start..last
            active = 0
        }
        for (i in energies.indices) {
            if (energies[i] < threshold) continue
            if (i - last > 65) finish()
            if (active == 0) start = i
            last = i
            active++
        }
        finish()
        require(ranges.size == reference.size * 2) {
            "Found ${ranges.size} speech regions, expected ${reference.size * 2}. Review timing manually."
        }
        val gap = ranges[reference.size].first - ranges[reference.size - 1].last - 1
        require(gap >= 200) { "Missing reader pause. Review timing manually." }
        val noiseStart = ranges.last().last + 51
        require(energies.size - noiseStart >= 250) { "Insufficient room noise after speech" }
        return ranges.mapIndexed { i, span ->
            "${span.first * 20L}\t${(span.last + 1) * 20L}\t${reference[i % reference.size]}"
        } + "${noiseStart * 20L}\t${energies.size * 20L}\tnoise\t-\t-"
    }
}
