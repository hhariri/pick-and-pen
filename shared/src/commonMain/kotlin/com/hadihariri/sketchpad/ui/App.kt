package com.hadihariri.sketchpad.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.hadihariri.sketchpad.learn.ChordsSkill
import com.hadihariri.sketchpad.learn.Lesson
import com.hadihariri.sketchpad.learn.LessonViewModel
import com.hadihariri.sketchpad.ui.learn.HomeScreen
import com.hadihariri.sketchpad.ui.learn.LessonScreen
import com.hadihariri.sketchpad.ui.learn.SkillScreen
import com.hadihariri.sketchpad.audio.ChordSound
import com.hadihariri.sketchpad.audio.ComposeSampleFiles
import com.hadihariri.sketchpad.settings.Settings
import com.hadihariri.sketchpad.storage.AppStorage
import com.hadihariri.sketchpad.theory.Key
import com.hadihariri.sketchpad.ui.circle.CircleOfFifthsScreen
import com.hadihariri.sketchpad.ui.circle.WhyScreen
import com.hadihariri.sketchpad.ui.flow.FlowScreen
import com.hadihariri.sketchpad.flow.FlowViewModel
import com.hadihariri.sketchpad.ui.settings.SettingsScreen
import com.hadihariri.sketchpad.settings.SettingsViewModel
import kotlinx.serialization.Serializable

// The app's screens. Each route is a type, so navigating is checked by the compiler:
// you can't navigate to a screen that doesn't exist or forget an argument.
@Serializable object HomeRoute
@Serializable object ChordsRoute
@Serializable data class LessonRoute(val lessonId: String)
@Serializable object FlowRoute
@Serializable object SettingsRoute
@Serializable object WhyRoute
@Serializable object CircleRoute

/**
 * The whole Compose app. Android, desktop and the web all call this, each passing in what only
 * they can create, such as where to keep the saved file.
 */
@Composable
fun App(storage: AppStorage) {
    SketchpadTheme {
        val navController = rememberNavController()

        val sound = remember { ChordSound(ComposeSampleFiles) }
        DisposableEffect(sound) { onDispose { sound.release() } }

        // Created here, above the NavHost, so the song survives a trip to Settings and back.
        val flowViewModel = viewModel { FlowViewModel(storage.songs) }

        // Settings arrive as a Flow from DataStore. Collecting it here means every screen sees changes at once.
        val settings by storage.settings.settings.collectAsStateWithLifecycle(Settings())

        // Load whichever guitar is picked in Settings, now and whenever it changes.
        LaunchedEffect(settings.guitarSound) { sound.useGuitar(settings.guitarSound) }

        // Which lessons you've finished, so Home knows what's next.
        val done by storage.learning.done.collectAsStateWithLifecycle(emptySet())
        val openLesson = { lesson: Lesson -> navController.navigate(LessonRoute(lesson.id)) }
        val openCompose = { navController.navigate(FlowRoute) { popUpTo(HomeRoute) } }

        NavHost(navController, startDestination = HomeRoute) {
            composable<HomeRoute> {
                HomeScreen(
                    done = done,
                    onOpenLesson = openLesson,
                    onOpenChords = { navController.navigate(ChordsRoute) },
                    onOpenCompose = openCompose,
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                )
            }
            composable<ChordsRoute> {
                SkillScreen(
                    skill = ChordsSkill.skill,
                    done = done,
                    handedness = settings.handedness,
                    onOpenLesson = openLesson,
                    onBack = { navController.popBackStack() },
                )
            }
            composable<LessonRoute> { entry ->
                val id = entry.toRoute<LessonRoute>().lessonId
                val lesson = ChordsSkill.skill.lessons.first { it.id == id }
                LessonScreen(
                    // Keyed by lesson, so each lesson gets its own fresh view model.
                    viewModel = viewModel(key = id) { LessonViewModel(lesson, storage.learning) },
                    sound = sound,
                    handedness = settings.handedness,
                    onClose = { navController.popBackStack() },
                    onOpenCompose = openCompose,
                )
            }
            composable<FlowRoute> {
                FlowScreen(
                    viewModel = flowViewModel,
                    sound = sound,
                    handedness = settings.handedness,
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenCircle = { navController.navigate(WhyRoute) },
                    onHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    viewModel = viewModel { SettingsViewModel(storage.settings) },
                    sound = sound,
                    onBack = { navController.popBackStack() },
                )
            }
            composable<WhyRoute> {
                val state by flowViewModel.state.collectAsStateWithLifecycle()
                if (state.song.key == null) {
                    // Nothing to explain yet: show the plain circle instead.
                    CircleOfFifthsScreen(Key.major("C"), sound, onBack = { navController.popBackStack() })
                } else {
                    WhyScreen(
                        song = state.song,
                        sound = sound,
                        onBack = { navController.popBackStack() },
                        onExploreKeys = { navController.navigate(CircleRoute) },
                    )
                }
            }
            composable<CircleRoute> {
                val state by flowViewModel.state.collectAsStateWithLifecycle()
                CircleOfFifthsScreen(
                    startKey = state.song.key ?: Key.major("C"),
                    sound = sound,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
