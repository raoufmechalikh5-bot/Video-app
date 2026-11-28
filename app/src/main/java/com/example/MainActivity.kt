package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.components.AiStudioScreen
import com.example.ui.components.EditorScreen
import com.example.ui.components.HomeScreen
import com.example.ui.components.SplashScreen
import com.example.ui.i18n.stringsFor
import com.example.ui.state.EditorViewModel
import com.example.ui.state.HomeViewModel
import com.example.ui.theme.ClipWaveTheme
import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object HomeRoute

@Serializable
data object AiStudioRoute

@Serializable
data class EditorRoute(val projectId: String? = null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
            val projects by homeViewModel.projects.collectAsStateWithLifecycle()
            val isDarkTheme by homeViewModel.isDarkTheme.collectAsStateWithLifecycle()
            val language by homeViewModel.language.collectAsStateWithLifecycle()
            val strings = stringsFor(language)
            val layoutDirection = if (language.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                ClipWaveTheme(
                    darkTheme = isDarkTheme,
                    isArabic = language.isArabic
                ) {
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = SplashRoute
                    ) {
                        composable<SplashRoute> {
                            SplashScreen(
                                strings = strings,
                                onFinished = {
                                    navController.navigate(HomeRoute) {
                                        popUpTo(SplashRoute) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<HomeRoute> {
                            HomeScreen(
                                projects = projects,
                                isDarkTheme = isDarkTheme,
                                language = language,
                                strings = strings,
                                onToggleTheme = { homeViewModel.toggleTheme(isDarkTheme) },
                                onToggleLanguage = { homeViewModel.toggleLanguage(language) },
                                onNewProject = {
                                    navController.navigate(EditorRoute(projectId = null))
                                },
                                onOpenAiStudio = {
                                    navController.navigate(AiStudioRoute)
                                },
                                onOpenProject = { project ->
                                    navController.navigate(EditorRoute(projectId = project.id))
                                },
                                onRenameProject = { project, newName ->
                                    homeViewModel.renameProject(project.id, newName)
                                },
                                onDuplicateProject = { project ->
                                    homeViewModel.duplicateProject(project.id, strings.copySuffix)
                                },
                                onDeleteProject = { project ->
                                    homeViewModel.deleteProject(project.id)
                                }
                            )
                        }

                        composable<AiStudioRoute> {
                            AiStudioScreen(
                                strings = strings,
                                canAddToTimeline = false,
                                onInsertImageToTimeline = { _, _ -> },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<EditorRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<EditorRoute>()
                            val editorViewModel: EditorViewModel = viewModel(factory = EditorViewModel.Factory)
                            EditorScreen(
                                projectId = route.projectId,
                                viewModel = editorViewModel,
                                strings = strings,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
