package ir.darsnegar.ai.voice

import android.content.Context
import android.media.MediaPlayer
import ir.darsnegar.ai.data.model.VoiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Pronunciation correction editor with segment-level audio editing.
 * Allows teachers to correct specific words/sentences without regenerating entire video.
 */
class PronunciationEditor(
    private val context: Context,
    private val ttsEngine: TtsEngine,
    private val voiceProviderManager: ir.darsnegar.ai.voice.provider.VoiceProviderManager,
) {
    
    data class AudioSegment(
        val id: String,
        val text: String,
        val startMs: Long,
        val endMs: Long,
        val audioPath: String,
        val originalText: String,
        val isCorrected: Boolean = false,
    )
    
    data class PronunciationCorrection(
        val segmentId: String,
        val originalText: String,
        val correctedText: String,
        val phoneticOverride: String? = null,
        val teacherRecordingPath: String? = null,
        val useTeacherRecording: Boolean = false,
        val approved: Boolean = false,
    )
    
    data class WaveformData(
        val samples: FloatArray,
        val sampleRate: Int,
        val durationMs: Long,
    )
    
    /**
     * Analyze audio file and generate waveform data for visualization.
     */
    suspend fun generateWaveform(audioFile: File): WaveformData? = withContext(Dispatchers.IO) {
        try {
            val pcm = AudioDecoder.decodeToMono44100(audioFile) ?: return@withContext null
            
            // Downsample to ~1000 points for visualization
            val targetPoints = 1000
            val samplesPerPoint = pcm.size / targetPoints
            val waveform = FloatArray(targetPoints)
            
            for (i in 0 until targetPoints) {
                val start = i * samplesPerPoint
                val end = minOf(start + samplesPerPoint, pcm.size)
                var sum = 0f
                for (j in start until end) {
                    sum += kotlin.math.abs(pcm[j].toFloat())
                }
                waveform[i] = sum / samplesPerPoint / 32768f
            }
            
            WaveformData(
                samples = waveform,
                sampleRate = 44100,
                durationMs = (pcm.size * 1000L) / 44100,
            )
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Apply pronunciation override to text before synthesis.
     * Uses phonetic hints or replacement text.
     */
    fun applyPronunciationOverride(
        text: String,
        corrections: List<PronunciationCorrection>,
    ): String {
        var result = text
        corrections.filter { it.approved }.forEach { correction ->
            result = result.replace(
                correction.originalText,
                correction.phoneticOverride ?: correction.correctedText,
            )
        }
        return result
    }
    
    /**
     * Regenerate a single audio segment with corrected pronunciation.
     * This is the key feature: localized regeneration without full video re-render.
     */
    suspend fun regenerateSegment(
        segment: AudioSegment,
        correction: PronunciationCorrection,
        voice: VoiceInfo,
        outputFile: File,
    ): Boolean = withContext(Dispatchers.IO) {
        return@withContext if (correction.useTeacherRecording && correction.teacherRecordingPath != null) {
            // Use teacher's own recording for this segment
            copyTeacherRecording(correction.teacherRecordingPath, outputFile)
        } else {
            // Re-synthesize with phonetic override
            val textToSpeak = correction.phoneticOverride ?: correction.correctedText
            
            // Try cloud provider first
            val result = voiceProviderManager.synthesize(textToSpeak, voice.id, outputFile)
            
            when (result) {
                is ir.darsnegar.ai.voice.provider.SynthesisResult.Success -> true
                is ir.darsnegar.ai.voice.provider.SynthesisResult.Failure -> {
                    // Fallback to system TTS
                    ttsEngine.synthesizeToFile(textToSpeak, voice, outputFile)
                }
            }
        }
    }
    
    /**
     * Copy teacher's recording as the corrected audio segment.
     */
    private suspend fun copyTeacherRecording(sourcePath: String, destFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            File(sourcePath).copyTo(destFile, overwrite = true)
            destFile.exists() && destFile.length() > 0
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Adjust segment timing to fit corrected audio duration.
     * Returns new duration in milliseconds.
     */
    fun adjustSegmentTiming(
        originalDurationMs: Long,
        correctedAudioFile: File,
    ): Long {
        val player = MediaPlayer()
        return try {
            player.setDataSource(correctedAudioFile.absolutePath)
            player.prepare()
            player.duration.toLong()
        } catch (e: Exception) {
            originalDurationMs
        } finally {
            player.release()
        }
    }
    
    /**
     * Compare original and corrected audio (A/B testing).
     */
    data class ComparisonResult(
        val originalDurationMs: Long,
        val correctedDurationMs: Long,
        val durationDeltaMs: Long,
        val qualityScore: Float,
    )
    
    suspend fun compareSegments(
        original: File,
        corrected: File,
    ): ComparisonResult = withContext(Dispatchers.IO) {
        val originalDuration = getAudioDuration(original)
        val correctedDuration = getAudioDuration(corrected)
        
        ComparisonResult(
            originalDurationMs = originalDuration,
            correctedDurationMs = correctedDuration,
            durationDeltaMs = correctedDuration - originalDuration,
            qualityScore = 1.0f, // Placeholder - would analyze audio quality
        )
    }
    
    private fun getAudioDuration(file: File): Long {
        val player = MediaPlayer()
        return try {
            player.setDataSource(file.absolutePath)
            player.prepare()
            player.duration.toLong()
        } catch (e: Exception) {
            0L
        } finally {
            player.release()
        }
    }
    
    /**
     * Detect mispronounced words using speech recognition.
     * Requires Whisper or similar ASR integration.
     */
    suspend fun detectMispronunciations(
        audioFile: File,
        expectedText: String,
    ): List<Mispronunciation> = withContext(Dispatchers.IO) {
        // Placeholder - would integrate Whisper API
        emptyList()
    }
    
    data class Mispronunciation(
        val word: String,
        val startMs: Long,
        val endMs: Long,
        val confidence: Float,
        val suggestion: String,
    )
}
