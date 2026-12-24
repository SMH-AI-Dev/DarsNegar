package ir.darsnegar.ai.voice

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class PcmAudio(
    val sampleRate: Int,
    val channels: Int,
    val samples: ShortArray,
) {
    val durationSeconds: Float
        get() = samples.size.toFloat() / channels.toFloat() / sampleRate.toFloat()
}

object WavUtil {

    fun read(file: File): PcmAudio? {
        if (!file.exists() || file.length() < 44) return null
        return runCatching {
            val bytes = file.readBytes()
            if (bytes.size < 44 || String(bytes, 0, 4) != "RIFF" || String(bytes, 8, 4) != "WAVE") {
                return null
            }
            var offset = 12
            var fmt: ByteArray? = null
            var dataOffset = -1
            var dataSize = 0
            while (offset + 8 <= bytes.size) {
                val id = String(bytes, offset, 4)
                val size = ByteBuffer.wrap(bytes, offset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (size < 0) break
                if (id == "fmt ") {
                    fmt = bytes.copyOfRange(offset + 8, minOf(bytes.size, offset + 8 + size))
                } else if (id == "data") {
                    dataOffset = offset + 8
                    dataSize = minOf(size, bytes.size - dataOffset)
                    break
                }
                offset += 8 + size + (size % 2)
            }
            if (fmt == null || dataOffset < 0 || fmt.size < 16) return null
            val buf = ByteBuffer.wrap(fmt).order(ByteOrder.LITTLE_ENDIAN)
            val audioFormat = buf.short.toInt()
            val channels = buf.short.toInt()
            val sampleRate = buf.int
            buf.int // byte rate
            buf.short // block align
            val bits = buf.short.toInt()
            if (channels <= 0 || sampleRate <= 0) return null
            if (audioFormat != 1 && audioFormat != 3) {
                // Non-PCM WAV (rare from some engines) is decoded by MediaCodec instead.
                return null
            }
            val sampleCount = when {
                bits == 16 -> dataSize / 2
                bits == 8 -> dataSize
                audioFormat == 3 && bits == 32 -> dataSize / 4
                else -> return null
            }
            val samples = ShortArray(sampleCount)
            var p = dataOffset
            for (i in 0 until sampleCount) {
                samples[i] = when {
                    audioFormat == 3 && bits == 32 -> {
                        val f = ByteBuffer.wrap(bytes, p, 4).order(ByteOrder.LITTLE_ENDIAN).float
                        p += 4
                        (f.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    bits == 16 -> {
                        val v = ByteBuffer.wrap(bytes, p, 2).order(ByteOrder.LITTLE_ENDIAN).short
                        p += 2
                        v
                    }
                    else -> {
                        val v = ((bytes[p].toInt() and 0xFF) - 128).shl(8).toShort()
                        p += 1
                        v
                    }
                }
            }
            PcmAudio(sampleRate, channels, samples)
        }.getOrNull()
    }

    fun write(file: File, audio: PcmAudio) {
        file.parentFile?.mkdirs()
        val dataSize = audio.samples.size * 2
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)
            raf.writeBytes("RIFF")
            raf.writeIntLe(36 + dataSize)
            raf.writeBytes("WAVE")
            raf.writeBytes("fmt ")
            raf.writeIntLe(16)
            raf.writeShortLe(1)
            raf.writeShortLe(audio.channels)
            raf.writeIntLe(audio.sampleRate)
            raf.writeIntLe(audio.sampleRate * audio.channels * 2)
            raf.writeShortLe(audio.channels * 2)
            raf.writeShortLe(16)
            raf.writeBytes("data")
            raf.writeIntLe(dataSize)
            val buffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            buffer.asShortBuffer().put(audio.samples)
            raf.write(buffer.array())
        }
    }

    private fun RandomAccessFile.writeIntLe(value: Int) {
        write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array())
    }

    private fun RandomAccessFile.writeShortLe(value: Int) {
        write(ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(value.toShort()).array())
    }

    fun analyse(samples: ShortArray, sampleRate: Int, channels: Int): QualityMetrics {
        if (samples.isEmpty()) return QualityMetrics()
        var peak = 0f
        var sumSquares = 0.0
        var clipped = 0
        for (s in samples) {
            val v = abs(s.toInt())
            if (v > peak) peak = v.toFloat()
            if (v >= 32000) clipped++
            sumSquares += (s.toDouble() / 32768.0) * (s.toDouble() / 32768.0)
        }
        val rms = sqrt(sumSquares / samples.size)
        // Estimate the noise floor using the quietest 100 ms window.
        val frame = max(1, sampleRate / 10)
        var minWindowRms = Double.MAX_VALUE
        var i = 0
        while (i + frame <= samples.size) {
            var sum = 0.0
            for (j in i until i + frame) {
                val v = samples[j] / 32768.0
                sum += v * v
            }
            minWindowRms = minOf(minWindowRms, sqrt(sum / frame))
            i += frame
        }
        val noiseFloor = if (minWindowRms == Double.MAX_VALUE) -60.0 else 20 * kotlin.math.log10(minWindowRms.coerceAtLeast(1e-6))
        return QualityMetrics(
            peak = (peak / 32768f).coerceIn(0f, 1f),
            rms = rms.toFloat(),
            clippingPercent = clipped * 100f / samples.size,
            noiseFloorDb = noiseFloor.toFloat(),
            durationMs = samples.size.toLong() * 1000 / channels / sampleRate,
        )
    }
}

data class QualityMetrics(
    val peak: Float = 0f,
    val rms: Float = 0f,
    val clippingPercent: Float = 0f,
    val noiseFloorDb: Float = -60f,
    val durationMs: Long = 0,
)

fun resampleToMono(audio: PcmAudio, targetRate: Int = 44_100): ShortArray {
    if (audio.channels <= 0 || audio.samples.isEmpty()) return ShortArray(0)
    val frames = audio.samples.size / audio.channels
    val mono = FloatArray(frames)
    for (i in 0 until frames) {
        var sum = 0f
        for (c in 0 until audio.channels) {
            sum += audio.samples[i * audio.channels + c] / 32768f
        }
        mono[i] = sum / audio.channels
    }
    if (audio.sampleRate == targetRate) {
        return ShortArray(frames) { (mono[it].coerceIn(-1f, 1f) * 32767f).toInt().toShort() }
    }
    val ratio = audio.sampleRate.toDouble() / targetRate
    val outFrames = max(1, (frames / ratio).toInt())
    val out = ShortArray(outFrames)
    for (i in 0 until outFrames) {
        val srcPos = i * ratio
        val i0 = srcPos.toInt().coerceIn(0, frames - 1)
        val i1 = (i0 + 1).coerceAtMost(frames - 1)
        val frac = (srcPos - i0).toFloat()
        val v = mono[i0] * (1 - frac) + mono[i1] * frac
        out[i] = (v.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
    }
    return out
}
