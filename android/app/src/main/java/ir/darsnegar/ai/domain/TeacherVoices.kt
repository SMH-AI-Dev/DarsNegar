package ir.darsnegar.ai.domain

import ir.darsnegar.ai.data.model.VoiceGender
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.data.repo.SavedVoiceProfile
import ir.darsnegar.ai.voice.PcmAudio
import ir.darsnegar.ai.voice.WavUtil
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Turns a teacher's recorded sample into a usable on-device "voice profile".
 *
 * This is NOT generative voice cloning: no model is downloaded and no audio is
 * fabricated. What we do is real signal analysis of the teacher's own sample
 * (median pitch, speaking tempo, loudness) and then adapt the installed
 * Persian TTS voice to that pitch/tempo. The result keeps the teacher's
 * delivery characteristics while remaining honest about its limits.
 */
object TeacherVoices {

    private val cache = ConcurrentHashMap<String, VoiceTuning>()

    data class VoiceTuning(val pitch: Float, val rate: Float, val medianHz: Float, val syllableRate: Float)

    fun voiceId(profileId: String): String = "profile:$profileId"

    fun isProfileVoice(id: String): Boolean = id.startsWith("profile:")

    fun profileIdOf(id: String): String = id.removePrefix("profile:")

    fun voiceFor(profile: SavedVoiceProfile): VoiceInfo {
        val tuning = tuning(profile.samplePath)
        return VoiceInfo(
            id = voiceId(profile.id),
            name = "صدای معلم: ${profile.name}",
            gender = when (profile.gender) {
                "زن" -> VoiceGender.FEMALE
                "مرد" -> VoiceGender.MALE
                else -> VoiceGender.UNSPECIFIED
            },
            style = profile.style,
            provider = "پروفایل معلم (تطبیق روی دستگاه)",
            model = "sample-tuned",
            available = true,
            description = "زیروبمی حدود ${tuning.medianHz.toInt()} هرتز و سرعت گفتار حدود " +
                "${"%.1f".format(tuning.syllableRate)} هجا در ثانیه؛ موتور گفتار دستگاه با همین مشخصات تنظیم می‌شود. " +
                "این تطبیق لحن است، نه کلون کامل صدا.",
            pitch = tuning.pitch,
            rate = tuning.rate,
            systemVoiceName = null,
        )
    }

    fun tuning(samplePath: String): VoiceTuning {
        cache[samplePath]?.let { return it }
        val default = VoiceTuning(1f, 1f, 0f, 0f)
        if (samplePath.isBlank()) return default
        val file = File(samplePath)
        if (!file.exists()) return default
        val audio = WavUtil.read(file) ?: return default
        val tuning = analyse(audio)
        cache[samplePath] = tuning
        return tuning
    }

    private fun analyse(audio: PcmAudio): VoiceTuning {
        val mono = if (audio.channels > 1) {
            val frames = audio.samples.size / audio.channels
            ShortArray(frames) { i ->
                var sum = 0
                for (c in 0 until audio.channels) sum += audio.samples[i * audio.channels + c]
                (sum / audio.channels).toShort()
            }
        } else audio.samples
        if (mono.isEmpty()) return VoiceTuning(1f, 1f, 0f, 0f)

        val rate = audio.sampleRate
        // --- Pitch: autocorrelation on high-energy 30 ms windows ---
        val window = (rate * 0.03f).toInt().coerceAtLeast(64)
        val hop = window
        val minLag = (rate / 350f).toInt().coerceAtLeast(4) // up to ~350 Hz
        val maxLag = (rate / 70f).toInt().coerceAtMost(window - 1) // down to ~70 Hz
        val pitches = mutableListOf<Float>()
        var pos = 0
        while (pos + window <= mono.size && pitches.size < 600) {
            var energy = 0.0
            for (i in 0 until window) {
                val v = mono[pos + i] / 32768.0
                energy += v * v
            }
            if (sqrt(energy / window) > 0.02) {
                var bestLag = -1
                var best = 0.0
                var lag = minLag
                while (lag <= maxLag) {
                    var sum = 0.0
                    var i = 0
                    while (i + lag < window) {
                        sum += (mono[pos + i] / 32768.0) * (mono[pos + i + lag] / 32768.0)
                        i += 2
                    }
                    if (sum > best) {
                        best = sum
                        bestLag = lag
                    }
                    lag++
                }
                if (bestLag > 0 && best > 0.35) {
                    pitches += rate.toFloat() / bestLag
                }
            }
            pos += hop
        }
        val medianHz = if (pitches.isEmpty()) 0f else pitches.sorted()[pitches.size / 2]

        // --- Tempo: count energy peaks per second (syllable nuclei) ---
        val frame = (rate * 0.02f).toInt().coerceAtLeast(64)
        val envelope = mutableListOf<Float>()
        var i = 0
        while (i + frame <= mono.size) {
            var sum = 0.0
            for (j in 0 until frame) {
                val v = mono[i + j] / 32768.0
                sum += v * v
            }
            envelope += sqrt(sum / frame).toFloat()
            i += frame
        }
        val mean = if (envelope.isEmpty()) 0f else envelope.average().toFloat()
        var peaks = 0
        var lastPeak = -10
        for (idx in 1 until envelope.size - 1) {
            if (envelope[idx] > envelope[idx - 1] && envelope[idx] >= envelope[idx + 1] &&
                envelope[idx] > mean * 1.35f && idx - lastPeak > 3
            ) {
                peaks++
                lastPeak = idx
            }
        }
        val seconds = mono.size.toFloat() / rate
        val syllableRate = if (seconds > 0.5f) peaks / seconds else 0f

        // Map analysis into TTS controls, clamped to safe ranges.
        val pitch = if (medianHz > 0f) (medianHz / 185f).coerceIn(0.82f, 1.22f) else 1f
        val tempo = if (syllableRate > 0f) (syllableRate / 4.2f).coerceIn(0.85f, 1.15f) else 1f
        return VoiceTuning(pitch, tempo, medianHz, syllableRate)
    }

    /** Short comparison signature used to avoid duplicate profile names in UI. */
    fun describe(tuning: VoiceTuning): String {
        if (tuning.medianHz <= 0f) return "نمونهٔ تحلیل‌شده"
        val range = when {
            tuning.medianHz < 130 -> "بم"
            tuning.medianHz < 190 -> "میانه"
            else -> "روشن"
        }
        return "صدای $range • ${tuning.medianHz.toInt()} هرتز"
    }

    fun clampForTts(pitch: Float, rate: Float): Pair<Float, Float> =
        pitch.coerceIn(0.5f, 2f) to rate.coerceIn(0.5f, 2f)

    fun clarityScore(audio: PcmAudio): Int {
        val metrics = WavUtil.analyse(audio.samples, audio.sampleRate, audio.channels)
        var score = 60
        if (metrics.rms > 0.02f) score += 10
        if (metrics.noiseFloorDb < -38f) score += 10
        if (metrics.clippingPercent < 1f) score += 10
        if (metrics.durationMs > 8000) score += 10
        return min(100, max(0, score))
    }
}
