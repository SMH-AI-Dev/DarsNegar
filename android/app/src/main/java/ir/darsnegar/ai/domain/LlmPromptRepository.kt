package ir.darsnegar.ai.domain

import android.content.Context
import ir.darsnegar.ai.data.model.LlmPromptFile
import kotlinx.serialization.json.Json

// Loads small sample LLM prompt templates bundled inside the APK (assets/llm/*.json).
// The templates are intentionally tiny and structured so they can be used with
// lightweight on-device inference later without significant memory or storage cost.
class LlmPromptRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun prompts(): List<LlmPromptFile> = listOf(
        "llm/assessment_prompt.json" to "assessment",
        "llm/pronunciation_prompt.json" to "pronunciation",
        "llm/script_expand_prompt.json" to "script_expand",
    ).mapNotNull { (path, _) ->
        runCatching {
            json.decodeFromString(
                LlmPromptFile.serializer(),
                context.assets.open(path).bufferedReader().use { it.readText() },
            )
        }.getOrNull()
    }
}
