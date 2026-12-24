package ir.darsnegar.ai.voice

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteOrder
import kotlin.math.max

object AudioDecoder {

    /** Decodes any supported audio file to mono 44.1 kHz PCM. */
    fun decodeToMono44100(file: File): ShortArray? {
        WavUtil.read(file)?.let { wav ->
            return resampleToMono(wav, 44_100)
        }
        val pcm = decodeWithMediaCodec(file) ?: return null
        return resampleToMono(pcm, 44_100)
    }

    fun durationSeconds(file: File): Float? {
        WavUtil.read(file)?.let { return it.durationSeconds }
        val pcm = decodeWithMediaCodec(file) ?: return null
        return pcm.durationSeconds
    }

    private fun decodeWithMediaCodec(file: File): PcmAudio? {
        if (!file.exists() || file.length() == 0L) return null
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(file.absolutePath)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) return null
            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val out = ByteArrayOutputStream()
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var pcmEncoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING))
                format.getInteger(MediaFormat.KEY_PCM_ENCODING) else 2
            val info = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var timeoutUs = 10_000L
            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIndex = codec.dequeueInputBuffer(timeoutUs)
                    if (inIndex >= 0) {
                        val input = codec.getInputBuffer(inIndex) ?: continue
                        val size = extractor.readSampleData(input, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            val pts = extractor.sampleTime
                            codec.queueInputBuffer(inIndex, 0, size, pts, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIndex = codec.dequeueOutputBuffer(info, timeoutUs)
                when {
                    outIndex >= 0 -> {
                        if (info.size > 0) {
                            val buffer = codec.getOutputBuffer(outIndex)
                            if (buffer != null) {
                                buffer.position(info.offset)
                                buffer.limit(info.offset + info.size)
                                val chunk = ByteArray(info.size)
                                buffer.get(chunk)
                                out.write(chunk)
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) sawOutputEos = true
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val f = codec.outputFormat
                        sampleRate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        pcmEncoding = if (f.containsKey(MediaFormat.KEY_PCM_ENCODING))
                            f.getInteger(MediaFormat.KEY_PCM_ENCODING) else pcmEncoding
                    }
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (sawInputEos) timeoutUs = 10_000L
                    }
                }
            }
            val raw = out.toByteArray()
            if (raw.isEmpty()) return null
            val samples = when (pcmEncoding) {
                android.media.AudioFormat.ENCODING_PCM_FLOAT -> {
                    val floats = java.nio.ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                    val arr = ShortArray(floats.remaining())
                    var i = 0
                    while (floats.hasRemaining()) {
                        arr[i++] = (floats.get().coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    arr
                }
                android.media.AudioFormat.ENCODING_PCM_8BIT -> ShortArray(raw.size) {
                    (((raw[it].toInt() and 0xFF) - 128) shl 8).toShort()
                }
                else -> {
                    val shorts = java.nio.ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    ShortArray(shorts.remaining()).also { shorts.get(it) }
                }
            }
            PcmAudio(sampleRate = max(8000, sampleRate), channels = max(1, channels), samples = samples)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
