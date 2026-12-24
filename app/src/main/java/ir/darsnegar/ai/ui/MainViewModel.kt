package ir.darsnegar.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.darsnegar.ai.AppContainer
import ir.darsnegar.ai.core.ThemeMode
import ir.darsnegar.ai.data.repo.TeacherProfile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val container: AppContainer) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = container.settings.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DARK)

    val profile: StateFlow<TeacherProfile> = container.settings.teacherProfile
        .stateIn(viewModelScope, SharingStarted.Eagerly, TeacherProfile())

    val projectCount = container.projects.observeCount()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val renderCount = container.renders.count
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val voiceCount = container.voices.count
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { container.settings.setTheme(mode) }

    fun completeOnboarding(name: String, school: String, grade: Int, gender: String = "نامشخص") = viewModelScope.launch {
        container.settings.completeOnboarding(name, school, grade, gender)
        // Download the sample books of the selected class (1..12) and keep them locally.
        container.catalog.booksForGrade(grade).forEach { book ->
            runCatching {
                val path = container.catalog.downloadBook(book.id)
                if (path != null) container.settings.markBookDownloaded(book.id, true)
            }
        }
    }

    fun updateProfile(name: String, school: String, grade: Int, gender: String = "نامشخص") = viewModelScope.launch {
        container.settings.updateProfile(name, school, grade)
        container.settings.setTeacherGender(gender)
    }

    fun logout() = viewModelScope.launch { container.settings.logout() }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                MainViewModel(container) as T
        }
    }
}
