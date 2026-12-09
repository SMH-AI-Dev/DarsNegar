package ir.darsnegar.ai.data.repo

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.darsnegar.ai.core.ThemeMode
import ir.darsnegar.ai.data.model.AspectRatio
import ir.darsnegar.ai.data.model.AnimationStyle
import ir.darsnegar.ai.data.model.ExportSettings
import ir.darsnegar.ai.data.model.Resolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "darsnegar_settings")

data class TeacherProfile(
    val name: String = "",
    val school: String = "",
    val grade: Int = 5,
    val gender: String = "نامشخص",
    val onboardingDone: Boolean = false,
)

data class ProviderSettings(
    val backendUrl: String = "",
    val voiceProvider: String = "android",
    val cloudAiEnabled: Boolean = false,
    val voiceCloningEnabled: Boolean = false,
    val llmModel: String = "",
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val teacherName = stringPreferencesKey("teacher_name")
        val school = stringPreferencesKey("school")
        val teacherGrade = intPreferencesKey("teacher_grade")
        val teacherGender = stringPreferencesKey("teacher_gender")
        val onboarding = booleanPreferencesKey("onboarding_done")
        val theme = stringPreferencesKey("theme_mode")
        val favouriteVoices = stringPreferencesKey("favourite_voices")
        val defaultAspect = stringPreferencesKey("default_aspect")
        val defaultResolution = stringPreferencesKey("default_resolution")
        val defaultCaptions = booleanPreferencesKey("default_captions")
        val defaultMusic = booleanPreferencesKey("default_music")
        val defaultStyle = stringPreferencesKey("default_style")
        val downloadedBooks = stringPreferencesKey("downloaded_books")
        val lastVoiceId = stringPreferencesKey("last_voice_id")
        val backendUrl = stringPreferencesKey("backend_url")
        val voiceProvider = stringPreferencesKey("voice_provider")
        val cloudAi = booleanPreferencesKey("cloud_ai_enabled")
        val voiceCloning = booleanPreferencesKey("voice_cloning_enabled")
        val llmModel = stringPreferencesKey("llm_model")
        val projectsCreated = intPreferencesKey("projects_created")
        val variationCounter = intPreferencesKey("variation_counter")
        val lastVariationSignature = stringPreferencesKey("last_variation_signature")
        val agentMessages = stringPreferencesKey("agent_messages")
    }

    val teacherProfile: Flow<TeacherProfile> = context.settingsDataStore.data.map { p ->
        TeacherProfile(
            name = p[Keys.teacherName].orEmpty(),
            school = p[Keys.school].orEmpty(),
            grade = p[Keys.teacherGrade] ?: 5,
            gender = p[Keys.teacherGender] ?: "نامشخص",
            onboardingDone = p[Keys.onboarding] ?: false,
        )
    }

    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { p ->
        runCatching { ThemeMode.valueOf(p[Keys.theme] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val favourites: Flow<Set<String>> = context.settingsDataStore.data.map { p ->
        (p[Keys.favouriteVoices].orEmpty().split(",")).filter { it.isNotBlank() }.toSet()
    }

    val defaultSettings: Flow<ExportSettings> = context.settingsDataStore.data.map { p ->
        ExportSettings(
            aspect = runCatching { AspectRatio.valueOf(p[Keys.defaultAspect] ?: "") }
                .getOrDefault(AspectRatio.LANDSCAPE),
            resolution = runCatching { Resolution.valueOf(p[Keys.defaultResolution] ?: "") }
                .getOrDefault(Resolution.HD),
            captions = p[Keys.defaultCaptions] ?: true,
            music = p[Keys.defaultMusic] ?: true,
            style = runCatching { AnimationStyle.valueOf(p[Keys.defaultStyle] ?: "") }
                .getOrDefault(AnimationStyle.FLAT),
        )
    }

    val lastVoiceId: Flow<String> = context.settingsDataStore.data.map { it[Keys.lastVoiceId].orEmpty() }

    val downloadedBooks: Flow<Set<String>> = context.settingsDataStore.data.map { p ->
        (p[Keys.downloadedBooks] ?: "").split(",").filter { it.isNotBlank() }.toSet()
    }

    val providerSettings: Flow<ProviderSettings> = context.settingsDataStore.data.map { p ->
        ProviderSettings(
            backendUrl = p[Keys.backendUrl].orEmpty(),
            voiceProvider = p[Keys.voiceProvider] ?: "android",
            cloudAiEnabled = p[Keys.cloudAi] ?: false,
            voiceCloningEnabled = p[Keys.voiceCloning] ?: false,
            llmModel = p[Keys.llmModel].orEmpty(),
        )
    }

    val variationCounter: Flow<Int> = context.settingsDataStore.data.map { it[Keys.variationCounter] ?: 0 }

    val lastVariationSignature: Flow<String> =
        context.settingsDataStore.data.map { it[Keys.lastVariationSignature].orEmpty() }

    /** Increments and returns a fresh seed for the variation director. */
    suspend fun nextVariationSeed(): Long {
        var seed = 0L
        context.settingsDataStore.edit { p ->
            val next = (p[Keys.variationCounter] ?: 0) + 1
            p[Keys.variationCounter] = next
            seed = System.currentTimeMillis() * 31L + next
        }
        return seed
    }

    suspend fun setLastVariationSignature(signature: String) {
        context.settingsDataStore.edit { it[Keys.lastVariationSignature] = signature }
    }

    val projectsCreated: Flow<Int> = context.settingsDataStore.data.map { it[Keys.projectsCreated] ?: 0 }

    suspend fun completeOnboarding(name: String, school: String, grade: Int, gender: String = "نامشخص") {
        context.settingsDataStore.edit {
            it[Keys.teacherName] = name.trim()
            it[Keys.school] = school.trim()
            it[Keys.teacherGrade] = grade
            it[Keys.teacherGender] = gender.trim().ifBlank { "نامشخص" }
            it[Keys.onboarding] = true
        }
    }

    suspend fun updateProfile(name: String, school: String, grade: Int) {
        context.settingsDataStore.edit {
            it[Keys.teacherName] = name.trim()
            it[Keys.school] = school.trim()
            it[Keys.teacherGrade] = grade
        }
    }

    suspend fun setTeacherGender(gender: String) {
        context.settingsDataStore.edit { it[Keys.teacherGender] = gender.trim().ifBlank { "نامشخص" } }
    }

    /** Clears the teacher identity so the onboarding flow can run again. */
    suspend fun logout() {
        context.settingsDataStore.edit {
            it[Keys.teacherName] = ""
            it[Keys.school] = ""
            it[Keys.teacherGrade] = 5
            it[Keys.teacherGender] = "نامشخص"
            it[Keys.onboarding] = false
        }
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun toggleFavourite(voiceId: String) {
        context.settingsDataStore.edit { p ->
            val current = p[Keys.favouriteVoices].orEmpty().split(",").filter { it.isNotBlank() }.toMutableSet()
            if (!current.add(voiceId)) current.remove(voiceId)
            p[Keys.favouriteVoices] = current.joinToString(",")
        }
    }

    suspend fun saveDefaultSettings(settings: ExportSettings) {
        context.settingsDataStore.edit {
            it[Keys.defaultAspect] = settings.aspect.name
            it[Keys.defaultResolution] = settings.resolution.name
            it[Keys.defaultCaptions] = settings.captions
            it[Keys.defaultMusic] = settings.music
            it[Keys.defaultStyle] = settings.style.name
        }
    }

    suspend fun setLastVoice(voiceId: String) {
        context.settingsDataStore.edit { it[Keys.lastVoiceId] = voiceId }
    }

    suspend fun markBookDownloaded(bookId: String, downloaded: Boolean) {
        context.settingsDataStore.edit { p ->
            val current = (p[Keys.downloadedBooks] ?: "").split(",").filter { it.isNotBlank() }.toMutableSet()
            if (downloaded) current.add(bookId) else current.remove(bookId)
            p[Keys.downloadedBooks] = current.joinToString(",")
        }
    }

    suspend fun saveProviderSettings(settings: ProviderSettings) {
        context.settingsDataStore.edit {
            it[Keys.backendUrl] = settings.backendUrl.trim()
            it[Keys.voiceProvider] = settings.voiceProvider
            it[Keys.cloudAi] = settings.cloudAiEnabled
            it[Keys.voiceCloning] = settings.voiceCloningEnabled
            it[Keys.llmModel] = settings.llmModel.trim()
        }
    }

    suspend fun saveLlmConfig(baseUrl: String, model: String, enabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.backendUrl] = baseUrl.trim()
            it[Keys.llmModel] = model.trim()
            it[Keys.cloudAi] = enabled
        }
    }

    suspend fun incrementProjectsCreated() {
        context.settingsDataStore.edit {
            it[Keys.projectsCreated] = (it[Keys.projectsCreated] ?: 0) + 1
        }
    }

    suspend fun resetOnboarding() {
        context.settingsDataStore.edit { it[Keys.onboarding] = false }
    }
}
