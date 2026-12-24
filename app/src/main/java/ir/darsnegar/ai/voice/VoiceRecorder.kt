package ir.darsnegar.ai.voice

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.max

class VoiceRecorder {
    private val stopFlag = AtomicBoolean(false)
    private var record: AudioRecord? = null

    val sampleRate = 44_100

    /** Records microphone audio to a mono 16-bit WAV file. */
    suspend fun record(
        output: File,
        maxSeconds: Int = 60,
        onLevel: (Float) -> Unit = {},
        onTick: (Long) -> Unit = {},
    ): PcmAudio? = withContext(Dispatchers.IO) {
        stopFlag.set(false)
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)
        val bufferSize = max(minBuffer, sampleRate / 4)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize * 2,
            )
        }.getOrNull() ?: return@withContext null
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext null
        }
        record = recorder
        val bytes = ByteArrayOutputStream(sampleRate * 2 * 15)
        val buffer = ShortArray(bufferSize)
        var totalSamples = 0
        val maxSamples = sampleRate * maxSeconds
        try {
            recorder.startRecording()
            val started = System.currentTimeMillis()
            while (coroutineContext.isActive && !stopFlag.get() && totalSamples < maxSamples) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var localPeak = 0
                    for (i in 0 until read) {
                        val v = buffer[i]
                        if (abs(v.toInt()) > localPeak) localPeak = abs(v.toInt())
                        bytes.write(v.toInt() and 0xFF)
                        bytes.write((v.toInt() shr 8) and 0xFF)
                    }
                    totalSamples += read
                    onLevel((localPeak / 32768f).coerceIn(0f, 1f))
                    onTick((System.currentTimeMillis() - started))
                } else if (read < 0) {
                    break
                }
            }
        } catch (_: Exception) {
            return@withContext null
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
            record = null
        }
        if (totalSamples == 0) return@withContext null

        val raw = bytes.toByteArray()
        val samples = ShortArray(raw.size / 2)
        for (i in samples.indices) {
            val lo = raw[i * 2].toInt() and 0xFF
            val hi = raw[i * 2 + 1].toInt()
            samples[i] = ((hi shl 8) or lo).toShort()
        }
        val pcm = PcmAudio(sampleRate, 1, samples)
        WavUtil.write(output, pcm)
        pcm
    }

    fun stop() {
        stopFlag.set(true)
        runCatching { record?.stop() }
    }

    fun release() {
        stop()
        runCatching { record?.release() }
        record = null
    }
}

fun QualityMetrics.toReport(): ir.darsnegar.ai.data.model.VoiceQualityReport {
    val durationSec = durationMs / 1000f
    var score = 100
    val notes = mutableListOf<String>()
    if (durationSec < 8) {
        score -= 30
        notes += "مدت نمونه کوتاه است؛ حداقل ۱۰ تا ۱۵ ثانیه ضبط کنید."
    }
    if (durationSec > 55) {
        score -= 8
        notes += "نمونه بسیار طولانی است؛ برای هر جمله جداگانه ضبط کنید."
    }
    if (peak < 0.08f) {
        score -= 28
        notes += "صدای ضبط‌شده بسیار کم است؛ به میکروفون نزدیک‌تر شوید."
    }
    if (peak > 0.99f || clippingPercent > 1.5f) {
        score -= 30
        notes += "صدا اشباع (Clipping) شده است؛ کمی دورتر از میکروفون صحبت کنید."
    }
    if (noiseFloorDb > -32f) {
        score -= 15
        notes += "نویز پس‌زمینه بالاست؛ در محیط ساکت‌تری ضبط کنید."
    }
    if (rms < 0.015f) {
        score -= 12
        notes += "بلندی صدا کم است؛ با صدای طبیعی و واضح صحبت کنید."
    }
    if (notes.isEmpty()) notes += "کیفیت نمونه برای ثبت پروفایل اولیه مناسب است."
    return ir.darsnegar.ai.data.model.VoiceQualityReport(
        durationMs = durationMs,
        peak = peak,
        rms = rms,
        clippingPercent = clippingPercent,
        noiseFloorDb = noiseFloorDb,
        score = score.coerceIn(0, 100),
        notes = notes,
    )
}
