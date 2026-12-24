package ir.darsnegar.ai.render

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Places scene boundaries near quiet portions of the teacher's recording. */
object NarrationAlignment {
    fun split(pcm: ShortArray, texts: List<String>, sampleRate: Int): List<ShortArray> {
        if (texts.isEmpty()) return emptyList()
        if (pcm.isEmpty()) return texts.map { ShortArray(0) }
        val weights = texts.map { it.count { c -> !c.isWhitespace() }.coerceAtLeast(1) }
        val total = weights.sum().toDouble()
        val radius = (sampleRate * 0.35).toInt().coerceAtLeast(1)
        val window = (sampleRate / 50).coerceAtLeast(1)
        val step = (sampleRate / 100).coerceAtLeast(1)
        val result = ArrayList<ShortArray>(texts.size)
        var start = 0
        var cumulative = 0
        for (i in 0 until texts.lastIndex) {
            cumulative += weights[i]
            val target = (pcm.size * cumulative / total).toInt()
            val remaining = texts.lastIndex - i
            val lo = max(start, target - radius)
            val hi = min(pcm.size - remaining.coerceAtMost(pcm.size), target + radius)
            var best = target.coerceIn(start, pcm.size)
            var bestScore = Double.POSITIVE_INFINITY
            if (lo <= hi) {
                for (candidate in lo..hi step step) {
                    var energy = 0.0
                    val a = (candidate - window / 2).coerceAtLeast(0)
                    val b = (candidate + window / 2).coerceAtMost(pcm.size)
                    for (j in a until b) energy += abs(pcm[j].toInt()).toDouble()
                    energy /= (b - a).coerceAtLeast(1)
                    val score = energy + 80.0 * abs(candidate - target) / radius
                    if (score < bestScore) {
                        bestScore = score
                        best = candidate
                    }
                }
            }
            best = best.coerceIn(start, pcm.size)
            result.add(pcm.copyOfRange(start, best))
            start = best
        }
        result.add(pcm.copyOfRange(start, pcm.size))
        return result
    }
}
