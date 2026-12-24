package ir.darsnegar.ai.voice

import android.content.Context
import android.media.MediaRecorder
import java.io.File
import java.util.UUID

/** Stores a teacher's original recording in app-private storage. */
class NarrationRecorder {
    private var recorder: MediaRecorder? = null
    private var output: File? = null

    @Suppress("DEPRECATION")
    fun start(context: Context) {
        check(recorder == null)
        val dir = File(context.filesDir, "narrations").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.m4a")
        val media = MediaRecorder()
        try {
            media.setAudioSource(MediaRecorder.AudioSource.MIC)
            media.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            media.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            media.setAudioSamplingRate(44100)
            media.setAudioEncodingBitRate(128000)
            media.setOutputFile(file.absolutePath)
            media.prepare()
            media.start()
            output = file
            recorder = media
        } catch (e: Exception) {
            media.release()
            file.delete()
            throw e
        }
    }

    fun stop(): String {
        val media = checkNotNull(recorder)
        val file = checkNotNull(output)
        try {
            media.stop()
            check(file.length() > 0) { "ضبط صدا خالی است." }
            return file.absolutePath
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            media.release()
            recorder = null
            output = null
        }
    }

    fun cancel() {
        runCatching { if (recorder != null) stop() }
        output?.delete()
        output = null
    }
}
