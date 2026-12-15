package ir.darsnegar.ai.render

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.Project
import ir.darsnegar.ai.data.model.Scene
import ir.darsnegar.ai.data.model.VoiceInfo
import ir.darsnegar.ai.voice.AudioDecoder
import ir.darsnegar.ai.voice.TtsEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ExportProgress(
    val fraction: Float,
    val stage: String,
    val detail: String = "",
)

data class ExportResult(
    val file: File,
    val uri: Uri,
    val durationMs: Long,
    val hasAudio: Boolean,
    val warnings: List<String>,
)

/**
 * Renders the storyboard to a real H.264/AAC MP4 on the device.
 * Scenes are drawn by SceneRenderer; narration is produced by the selected
 * on-device voice. If a voice is unavailable the export still completes with
 * captions and a warning - it never pretends that speech was generated.
 */
class VideoExporter(
    private val context: Context,
    private val tts: TtsEngine,
) {
    private val renderer = SceneRenderer(context)
    private val sampleRate = 44_100
    private val frameRate = 30

    suspend fun export(
        project: Project,
        voice: VoiceInfo?,
        onProgress: (ExportProgress) -> Unit,
        isCancelled: () -> Boolean,
        sceneAudioOverrides: Map<String, File> = emptyMap(),
    ): ExportResult = withContext(Dispatchers.Default) {
        require(project.plan.scenes.isNotEmpty()) { "سناریو هیچ صحنه‌ای ندارد." }
        require(project.approved) { "سناریو باید تأیید شود." }
        require(project.plan.scenes.all { it.durationSec.isFinite() && it.durationSec > 0f }) { "مدت صحنه نامعتبر است." }
        val workDir = File(context.cacheDir, "render-${UUID.randomUUID()}").apply { mkdirs() }
        val warnings = mutableListOf<String>()
        try {
            onProgress(ExportProgress(0.01f, "آماده‌سازی", "بررسی صحنه‌ها و صدا"))
            val width: Int
            val height: Int
            project.settings.aspect.pixels(project.settings.resolution).let {
                width = it.first - it.first % 2
                height = it.second - it.second % 2
            }

            // ---------------- Audio narration (per scene) ----------------
            val audioSegments = ArrayList<ShortArray>()
            val videoDurations = ArrayList<Float>()
            val totalScenes = project.plan.scenes.size
            var lastVoiceError: String? = null
            project.plan.scenes.forEachIndexed { index, scene ->
                checkCancelled(isCancelled)
                val estimated = scene.durationSec
                var pcm: ShortArray? = null
                // Teacher-recorded pronunciation for this scene wins over TTS:
                // only this scene's narration is replaced (localised rebuild).
                val recorded = sceneAudioOverrides[scene.id]
                if (recorded != null && recorded.exists()) {
                    pcm = AudioDecoder.decodeToMono44100(recorded)
                    if (pcm == null) {
                        warnings += "ضبط تلفظ صحنهٔ ${index + 1} قابل خواندن نبود؛ گفتار دستگاه استفاده شد."
                    }
                }
                if (pcm == null && voice != null && voice.available && scene.narration.isNotBlank()) {
                    onProgress(
                        ExportProgress(
                            0.02f + 0.20f * (index.toFloat() / totalScenes),
                            "ساخت گفتار",
                            "صحنهٔ ${index + 1} از $totalScenes",
                        )
                    )
                    val wav = File(workDir, "scene_$index.wav")
                    val ok = tts.synthesizeToFile(scene.narration, voice, wav)
                    if (ok) {
                        pcm = AudioDecoder.decodeToMono44100(wav)
                        if (pcm == null) {
                            warnings += "گفتار صحنهٔ ${index + 1} قابل رمزگشایی نبود؛ این صحنه بی‌صدا رندر شد."
                        }
                    } else {
                        lastVoiceError = tts.lastError ?: "ساخت گفتار ناموفق بود."
                    }
                } else if (voice == null && pcm == null) {
                    if (index == 0) warnings += "صدای گوینده انتخاب نشده است؛ ویدیو فقط با زیرنویس ساخته می‌شود."
                }
                val speechSec = pcm?.let { it.size.toFloat() / sampleRate } ?: 0f
                val duration = ceil(max(estimated, if (pcm == null) 0f else speechSec + 0.45f) * frameRate) / frameRate
                val targetSamples = (duration * sampleRate).roundToInt()
                val padded = ShortArray(targetSamples)
                if (pcm != null) {
                    pcm.copyInto(padded, 0, 0, min(pcm.size, targetSamples))
                }
                audioSegments += padded
                videoDurations += duration
            }
            if (lastVoiceError != null) {
                warnings += "برخی از صحنه‌ها بدون گفتار ساخته شدند: $lastVoiceError"
            }
            checkCancelled(isCancelled)

            // ---------------- Audio mix (narration + generated music) ----------------
            val totalSamples = audioSegments.sumOf { it.size }
            val hasNarration = audioSegments.any { segment -> segment.any { it.toInt() != 0 } }
            var mixed: ShortArray? = null
            if (hasNarration || project.settings.music) {
                onProgress(ExportProgress(0.24f, "ترکیب صدا", "روایت و موسیقی پس‌زمینه"))
                val mix = FloatArray(totalSamples)
                var cursor = 0
                audioSegments.forEach { seg ->
                    for (i in seg.indices) {
                        mix[cursor + i] += seg[i] / 32768f
                    }
                    cursor += seg.size
                }
                if (project.settings.music && totalSamples > 0) {
                    val music = MusicSynth.generate(totalSamples.toFloat() / sampleRate)
                    for (i in 0 until min(music.size, mix.size)) {
                        mix[i] += music[i] / 32768f * if (hasNarration) 0.28f else 0.6f
                    }
                }
                var peak = 0f
                for (v in mix) peak = max(peak, kotlin.math.abs(v))
                val gain = if (peak > 0.92f) 0.92f / peak else 1f
                mixed = ShortArray(mix.size) { (mix[it] * gain * 32767f).roundToInt().coerceIn(-32767, 32767).toShort() }
            }

            // ---------------- Video frames ----------------
            val totalDuration = videoDurations.sum()
            onProgress(ExportProgress(0.28f, "رندر تصویر", "ضبط فریم‌های متحرک"))
            val videoFile = File(workDir, "video.mp4")
            encodeVideo(project, videoDurations, width, height, videoFile) { frameProgress ->
                onProgress(
                    ExportProgress(
                        0.28f + frameProgress * 0.52f,
                        "رندر تصویر",
                        "در حال کشیدن صحنه‌ها",
                    )
                )
            }
            checkCancelled(isCancelled)

            // ---------------- Audio encode ----------------
            var audioFile: File? = null
            if (mixed != null && mixed.isNotEmpty()) {
                onProgress(ExportProgress(0.82f, "رمزگذاری صدا", "AAC 44.1 kHz"))
                audioFile = File(workDir, "audio.m4a")
                encodeAudio(mixed, audioFile)
            }

            // ---------------- Mux ----------------
            val finalTemp = File(workDir, "final.mp4")
            onProgress(ExportProgress(0.9f, "بسته‌بندی MP4", "ترکیب تصویر و صدا"))
            if (audioFile != null) {
                mux(videoFile, audioFile, finalTemp)
            } else {
                videoFile.copyTo(finalTemp, overwrite = true)
            }

            // ---------------- Publish / thumbnail ----------------
            onProgress(ExportProgress(0.96f, "ذخیره‌سازی", "نوشتن فایل در گالری"))
            checkCancelled(isCancelled)
            val published = publish(finalTemp, project)
            onProgress(ExportProgress(1f, "پایان", published.first.name))
            ExportResult(
                file = published.first,
                uri = published.second,
                durationMs = (totalDuration * 1000).toLong(),
                hasAudio = audioFile != null,
                warnings = warnings.distinct(),
            )
        } finally {
            workDir.deleteRecursively()
        }
    }

    fun generateThumbnail(project: Project, aspect: AspectRatio): String? = runCatching {
        val scene = project.plan.scenes.firstOrNull() ?: return null
        val (w, h) = aspect.pixels(ir.darsnegar.ai.data.model.Resolution.HD)
        val tw = max(240, w / 3)
        val th = max(135, h / 3)
        val bitmap = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        renderer.draw(
            canvas, tw.toFloat(), th.toFloat(), scene, scene.sceneStyle ?: project.settings.style, 0.86f,
            aspect, captions = false, watermark = true, contextTitle = project.lessonTitle,
        )
        val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
        // Deterministic name: regenerating a thumbnail overwrites the previous
        // one instead of leaking a new orphaned file per call.
        val file = File(dir, "${project.id}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bitmap.recycle()
        file.absolutePath
    }.getOrNull()

    private suspend fun encodeVideo(
        project: Project,
        durations: List<Float>,
        width: Int,
        height: Int,
        output: File,
        onFrameProgress: (Float) -> Unit,
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, width * height * 4)
            setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val info = MediaCodec.BufferInfo()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pixels = IntArray(width * height)
        var globalFrame = 0L
        val totalFrames = durations.sumOf { ceil(it * frameRate).toInt() }.coerceAtLeast(1)
        var completed = false
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            var sceneStartFrame = 0
            for ((sceneIndex, scene) in project.plan.scenes.withIndex()) {
                coroutineContext.ensureActive()
                val frames = ceil(durations[sceneIndex] * frameRate).toInt().coerceAtLeast(1)
                for (f in 0 until frames) {
                    bitmap.eraseColor(android.graphics.Color.BLACK)
                    val t = if (frames <= 1) 1f else f.toFloat() / (frames - 1).toFloat()
                    coroutineContext.ensureActive()
                    renderer.draw(
                        canvas, width.toFloat(), height.toFloat(), scene,
                        scene.sceneStyle ?: project.settings.style,
                        t, project.settings.aspect, project.settings.captions,
                        project.settings.watermark, project.lessonTitle,
                    )
                    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                    val pts = globalFrame * 1_000_000L / frameRate
                    queueFrame(codec, pixels, width, height, pts)
                    globalFrame++
                    drain(codec, muxer, info, getTrack = { trackIndex }) { idx, started ->
                        if (started) trackIndex = idx
                        muxerStarted = started
                    }
                    onFrameProgress((globalFrame.toFloat() / totalFrames).coerceIn(0f, 1f))
                }
                sceneStartFrame += frames
            }
            // Signal end of stream.
            var eosQueued = false
            val deadline = System.currentTimeMillis() + 20_000
            while (System.currentTimeMillis() < deadline) {
                if (!eosQueued) {
                    val inIndex = codec.dequeueInputBuffer(10_000)
                coroutineContext.ensureActive()
                    if (inIndex >= 0) {
                        codec.queueInputBuffer(
                            inIndex, 0, 0,
                            globalFrame * 1_000_000L / frameRate,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                        )
                        eosQueued = true
                    }
                }
                var sawEos = false
                while (true) {
                    val outIndex = codec.dequeueOutputBuffer(info, 0)
                    if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    } else if (outIndex >= 0) {
                        if (info.size > 0 && muxerStarted && !sawEos) {
                            val buffer = codec.getOutputBuffer(outIndex) ?: continue
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, buffer, info)
                        }
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            sawEos = true
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                    }
                }
                if (sawEos) {
                    completed = true
                    break
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
            bitmap.recycle()
        }
        check(completed && muxerStarted) { "رمزگذاری تصویر کامل نشد." }
    }

    private fun queueFrame(
        codec: MediaCodec,
        pixels: IntArray,
        width: Int,
        height: Int,
        pts: Long,
    ) {
        var attempts = 0
        while (attempts < 200) {
            val index = codec.dequeueInputBuffer(10_000)
            if (index < 0) {
                attempts++
                continue
            }
            val image = codec.getInputImage(index)
            if (image != null) {
                fillImage(image, pixels, width, height)
            } else {
                throw IllegalStateException("این دستگاه ورودی تصویر مستقیم MediaCodec را پشتیبانی نمی‌کند.")
            }
            codec.queueInputBuffer(index, 0, imageSize(width, height), pts, 0)
            return
        }
        throw IllegalStateException("رمزگذار تصویر پاسخ نداد.")
    }

    private fun imageSize(width: Int, height: Int): Int = width * height * 3 / 2

    private fun fillImage(image: android.media.Image, pixels: IntArray, width: Int, height: Int) {
        val yPlane = image.planes[0]
        val yBuffer = yPlane.buffer
        val yRow = yPlane.rowStride
        val yPixel = yPlane.pixelStride
        for (y in 0 until height) {
            for (x in 0 until width) {
                val c = pixels[y * width + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuffer.put(y * yRow + x * yPixel, yVal.coerceIn(0, 255).toByte())
            }
        }
        val chromaW = (width + 1) / 2
        val chromaH = (height + 1) / 2
        if (image.planes.size >= 3) {
            val uPlane = image.planes[1]
            val vPlane = image.planes[2]
            val uBuffer = uPlane.buffer
            val vBuffer = vPlane.buffer
            for (cy in 0 until chromaH) {
                for (cx in 0 until chromaW) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var count = 0
                    for (dy in 0..1) {
                        for (dx in 0..1) {
                            val px = (cx * 2 + dx).coerceAtMost(width - 1)
                            val py = (cy * 2 + dy).coerceAtMost(height - 1)
                            val c = pixels[py * width + px]
                            r += (c shr 16) and 0xFF
                            g += (c shr 8) and 0xFF
                            b += c and 0xFF
                            count++
                        }
                    }
                    r /= count; g /= count; b /= count
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    uBuffer.put(cy * uPlane.rowStride + cx * uPlane.pixelStride, u.coerceIn(0, 255).toByte())
                    vBuffer.put(cy * vPlane.rowStride + cx * vPlane.pixelStride, v.coerceIn(0, 255).toByte())
                }
            }
        } else if (image.planes.size == 2) {
            val uvPlane = image.planes[1]
            val uvBuffer = uvPlane.buffer
            for (cy in 0 until chromaH) {
                for (cx in 0 until chromaW) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var count = 0
                    for (dy in 0..1) {
                        for (dx in 0..1) {
                            val px = (cx * 2 + dx).coerceAtMost(width - 1)
                            val py = (cy * 2 + dy).coerceAtMost(height - 1)
                            val c = pixels[py * width + px]
                            r += (c shr 16) and 0xFF
                            g += (c shr 8) and 0xFF
                            b += c and 0xFF
                            count++
                        }
                    }
                    r /= count; g /= count; b /= count
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val base = cy * uvPlane.rowStride + cx * uvPlane.pixelStride
                    uvBuffer.put(base, u.coerceIn(0, 255).toByte())
                    uvBuffer.put(base + 1, v.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private inline fun drain(
        codec: MediaCodec,
        muxer: MediaMuxer,
        info: MediaCodec.BufferInfo,
        getTrack: () -> Int,
        onFormat: (Int, Boolean) -> Unit,
    ) {
        while (true) {
            val outIndex = codec.dequeueOutputBuffer(info, 0)
            if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
            if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val track = muxer.addTrack(codec.outputFormat)
                muxer.start()
                onFormat(track, true)
            } else if (outIndex >= 0) {
                val trackIndex = getTrack()
                if (info.size > 0 && trackIndex >= 0) {
                    val buffer = codec.getOutputBuffer(outIndex) ?: continue
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    muxer.writeSampleData(trackIndex, buffer, info)
                }
                codec.releaseOutputBuffer(outIndex, false)
            }
        }
    }

    private suspend fun encodeAudio(pcm: ShortArray, output: File) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32_768)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var track = -1
        var started = false
        val info = MediaCodec.BufferInfo()
        var sampleOffset = 0
        val chunkSamples = 2048
        var inputDeadline = System.currentTimeMillis() + 20_000
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            while (sampleOffset < pcm.size) {
                coroutineContext.ensureActive()
                val inIndex = codec.dequeueInputBuffer(10_000)
                if (inIndex < 0) {
                    drainAudio(codec, muxer, info, getTrack = { track }) { t, s -> track = t; started = s }
                    check(System.currentTimeMillis() < inputDeadline) { "رمزگذار صدا پاسخ نداد." }
                    continue
                }
                inputDeadline = System.currentTimeMillis() + 20_000
                val input = codec.getInputBuffer(inIndex) ?: continue
                val count = min(chunkSamples, pcm.size - sampleOffset)
                input.clear()
                val byteBuffer = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until count) byteBuffer.putShort(pcm[sampleOffset + i])
                byteBuffer.flip()
                input.put(byteBuffer)
                val pts = sampleOffset * 1_000_000L / sampleRate
                codec.queueInputBuffer(inIndex, 0, count * 2, pts, 0)
                sampleOffset += count
                drainAudio(codec, muxer, info, getTrack = { track }) { t, s ->
                    track = t
                    started = s
                }
            }
            var eosQueued = false
            var eos = false
            val deadline = System.currentTimeMillis() + 20_000
            while (!eos) {
                coroutineContext.ensureActive()
                check(System.currentTimeMillis() < deadline) { "رمزگذاری صدا کامل نشد." }
                if (!eosQueued) {
                    val eosIndex = codec.dequeueInputBuffer(10_000)
                    if (eosIndex >= 0) {
                        codec.queueInputBuffer(eosIndex, 0, 0, pcm.size * 1_000_000L / sampleRate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        eosQueued = true
                    }
                }
                val outIndex = codec.dequeueOutputBuffer(info, 10_000)
                if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!started) {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        started = true
                    }
                } else if (outIndex >= 0) {
                    if (info.size > 0) {
                        val out = codec.getOutputBuffer(outIndex) ?: continue
                        out.position(info.offset)
                        out.limit(info.offset + info.size)
                        muxer.writeSampleData(track, out, info)
                    }
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) eos = true
                    codec.releaseOutputBuffer(outIndex, false)
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (started) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private inline fun drainAudio(
        codec: MediaCodec,
        muxer: MediaMuxer,
        info: MediaCodec.BufferInfo,
        getTrack: () -> Int,
        onFormat: (Int, Boolean) -> Unit,
    ) {
        while (true) {
            val outIndex = codec.dequeueOutputBuffer(info, 0)
            if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
            if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val track = muxer.addTrack(codec.outputFormat)
                muxer.start()
                onFormat(track, true)
            } else if (outIndex >= 0) {
                val trackIndex = getTrack()
                if (info.size > 0 && trackIndex >= 0) {
                    val buffer = codec.getOutputBuffer(outIndex) ?: continue
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    muxer.writeSampleData(trackIndex, buffer, info)
                }
                codec.releaseOutputBuffer(outIndex, false)
            }
        }
    }

    private suspend fun mux(video: File, audio: File, output: File) {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var videoTrack = -1
        var audioTrack = -1
        try {
            videoExtractor.setDataSource(video.absolutePath)
            audioExtractor.setDataSource(audio.absolutePath)
            videoExtractor.selectTrack(0)
            audioExtractor.selectTrack(0)
            videoTrack = muxer.addTrack(videoExtractor.getTrackFormat(0))
            audioTrack = muxer.addTrack(audioExtractor.getTrackFormat(0))
            muxer.start()
            val vInfo = MediaCodec.BufferInfo()
            val aInfo = MediaCodec.BufferInfo()
            val vBuffer = ByteBuffer.allocateDirect(1 shl 21)
            val aBuffer = ByteBuffer.allocateDirect(1 shl 18)
            var videoDone = false
            var audioDone = false
            var guard = 0
            while ((!videoDone || !audioDone) && guard < 2_000_000) {
                coroutineContext.ensureActive()
                guard++
                if (!videoDone) {
                    val size = videoExtractor.readSampleData(vBuffer, 0)
                    if (size < 0) {
                        videoDone = true
                    } else {
                        vInfo.set(
                            0, size,
                            videoExtractor.sampleTime,
                            if (videoExtractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0)
                                MediaCodec.BUFFER_FLAG_KEY_FRAME else 0,
                        )
                        muxer.writeSampleData(videoTrack, vBuffer, vInfo)
                        videoExtractor.advance()
                    }
                }
                if (!audioDone) {
                    val size = audioExtractor.readSampleData(aBuffer, 0)
                    if (size < 0) {
                        audioDone = true
                    } else {
                        aInfo.set(0, size, audioExtractor.sampleTime, 0)
                        muxer.writeSampleData(audioTrack, aBuffer, aInfo)
                        audioExtractor.advance()
                    }
                }
            }
        } finally {
            runCatching { muxer.stop() }
            runCatching { muxer.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun publish(source: File, project: Project): Pair<File, Uri> {
        val safeTitle = project.title.replace(Regex("[\\\\/:*?\"<>|]"), "-").take(48).ifBlank { "DarsNegar" }
        val fileName = "$safeTitle-${System.currentTimeMillis()}.mp4"
        val dir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir,
            "DarsNegar",
        ).apply { mkdirs() }
        val file = File(dir, fileName)
        source.copyTo(file, overwrite = false)
        val localUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DarsNegar")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("ساخت فایل در گالری ممکن نشد.")
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("نوشتن فایل ویدیو ممکن نشد.")
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) > 0) { "انتشار ویدیو در گالری کامل نشد." }
            return file to uri
        }
        return file to localUri
    }

    private fun checkCancelled(isCancelled: () -> Boolean) {
        if (isCancelled()) throw CancellationException("ساخت ویدیو لغو شد.")
    }
}
