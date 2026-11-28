package com.example

import android.app.Application
import com.example.data.ai.AiStudioRepository
import com.example.data.ai.PlaceholderAiStudioRepository
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.ProjectRepository

class ClipWaveApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val projectRepository: ProjectRepository by lazy { ProjectRepository(database.projectDao()) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
    val aiStudioRepository: AiStudioRepository by lazy { PlaceholderAiStudioRepository() }
}
