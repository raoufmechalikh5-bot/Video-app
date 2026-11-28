package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ClipWaveApp
import com.example.data.local.PreferencesManager
import com.example.data.local.ProjectRepository
import com.example.data.model.Project
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: ProjectRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val projects: StateFlow<List<Project>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val isDarkTheme: StateFlow<Boolean> = preferencesManager.isDarkTheme
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val language: StateFlow<AppLanguage> = preferencesManager.language
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppLanguage.EN
        )

    fun toggleTheme(currentDark: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkTheme(!currentDark)
        }
    }

    fun toggleLanguage(current: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setLanguage(
                if (current == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
            )
        }
    }

    fun renameProject(projectId: String, newName: String) {
        viewModelScope.launch {
            repository.renameProject(projectId, newName)
        }
    }

    fun duplicateProject(projectId: String, copySuffix: String) {
        viewModelScope.launch {
            repository.duplicateProject(projectId, copySuffix)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ClipWaveApp
                HomeViewModel(app.projectRepository, app.preferencesManager)
            }
        }
    }
}
