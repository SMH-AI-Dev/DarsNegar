package ir.darsnegar.ai.render

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates an original, royalty-free ambient music bed in code so the app
 * never ships unlicensed audio. It is intentionally quiet and pads chords.
 */
object MusicSynth {
    private const val SAMPLE_RATE = 44_100
    private val chords = listOf(
        doubleArrayOf(220.00, 261.63, 329.63), // Am
        doubleArrayOf(174.61, 220.00, 261.63), // F
        doubleArrayOf(196.00, 246.94, 293.66), // G
        doubleArrayOf(261.63, 329.63, 392.00), // C
    )

    fun generate(durationSec: Float): ShortArray {
        val total = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val out = ShortArray(total)
        val chordLen = SAMPLE_RATE * 4
        for (i in 0 until total) {
            val chordIndex = (i / chordLen) % chords.size
            val chord = chords[chordIndex]
            val t = i.toDouble() / SAMPLE_RATE
            var v = 0.0
            for ((n, freq) in chord.withIndex()) {
                val detune = 1.0 + (n - 1) * 0.0015
                v += sin(2 * PI * freq * detune * t) * (0.33 - n * 0.04)
            }
            // Slow tremolo + fade in/out.
            val tremolo = 0.82 + 0.18 * sin(2 * PI * 0.11 * t)
            val fadeIn = min(1.0, i / (SAMPLE_RATE * 1.2))
            val fadeOut = min(1.0, (total - i) / (SAMPLE_RATE * 2.0))
            out[i] = (v * tremolo * fadeIn * fadeOut * 0.16 * 32767.0).toInt()
                .coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
