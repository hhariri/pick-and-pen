package com.hadihariri.pickandpen.ui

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
import androidx.compose.runtime.rememberCoroutineScope
import com.hadihariri.pickandpen.learn.Learn
import com.hadihariri.pickandpen.learn.LearnLesson
import com.hadihariri.pickandpen.ui.learn.HomeScreen
import com.hadihariri.pickandpen.ui.learn.LessonScreen
import kotlinx.coroutines.launch
import com.hadihariri.pickandpen.audio.ChordSound
import com.hadihariri.pickandpen.audio.ComposeSampleFiles
import com.hadihariri.pickandpen.settings.Settings
import com.hadihariri.pickandpen.storage.AppStorage
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.ui.circle.CircleOfFifthsScreen
import com.hadihariri.pickandpen.ui.circle.WhyScreen
import com.hadihariri.pickandpen.ui.flow.FlowScreen
import com.hadihariri.pickandpen.flow.FlowViewModel
import com.hadihariri.pickandpen.ui.settings.SettingsScreen
import com.hadihariri.pickandpen.ui.settings.AboutScreen
import com.hadihariri.pickandpen.settings.SettingsViewModel
import com.hadihariri.pickandpen.ui.learn.KEYS_NUMBERS_PAGE
import kotlinx.serialization.Serializable
import com.hadihariri.pickandpen.flow.displayName
import com.hadihariri.pickandpen.ui.songs.SongsScreen
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
private fun nowMillis() = Clock.System.now().toEpochMilliseconds()

// The app's screens. Each route is a type, so navigating is checked by the compiler:
// you can't navigate to a screen that doesn't exist or forget an argument.
@Serializable object HomeRoute
/** A lesson. With no [page] it opens where you left it and remembers where you get to; with one, it opens there and doesn't. */
@Serializable data class LessonRoute(val lessonId: String, val page: Int? = null)
@Serializable object FlowRoute
@Serializable object SongsRoute
@Serializable object SettingsRoute
@Serializable object AboutRoute
@Serializable object WhyRoute
@Serializable object CircleRoute

/**
 * The whole Compose app. Android, desktop and the web all call this, each passing in what only
 * they can create, such as where to keep the saved file.
 */
@Composable
fun App(storage: AppStorage) {
    PickAndPenTheme {
        val navController = rememberNavController()

        val sound = remember { ChordSound(ComposeSampleFiles) }
        DisposableEffect(sound) { onDispose { sound.release() } }

        // Created here, above the NavHost, so the song survives a trip to Settings and back.
        val flowViewModel = viewModel { FlowViewModel(storage.songs) }

        // Settings arrive as a Flow from DataStore. Collecting it here means every screen sees changes at once.
        val settings by storage.settings.settings.collectAsStateWithLifecycle(Settings())

        // Load whichever guitar is picked in Settings, now and whenever it changes.
        LaunchedEffect(settings.guitarSound) { sound.useGuitar(settings.guitarSound) }
        LaunchedEffect(settings.playbackSpeed) { sound.pace = settings.playbackSpeed }

        // Which lessons you've finished and where you are in each, so Home knows what's next.
        val progress by storage.learning.progress.collectAsStateWithLifecycle(null)
        val openLesson = { lesson: LearnLesson -> navController.navigate(LessonRoute(lesson.id)) }
        val appScope = rememberCoroutineScope()
        val openCompose = { navController.navigate(SongsRoute) { popUpTo(HomeRoute) } }
        val library by flowViewModel.library.collectAsStateWithLifecycle()
        val lastDeleted by flowViewModel.lastDeleted.collectAsStateWithLifecycle()
        // Newest first, so the song you were just playing is at the top.
        val songs = library.songs.sortedByDescending { it.updatedAt }
        val carryOn = library.current ?: songs.firstOrNull()

        NavHost(navController, startDestination = HomeRoute) {
            composable<HomeRoute> {
                HomeScreen(
                    progress = progress ?: return@composable,
                    onOpenLesson = openLesson,
                    onOpenCompose = openCompose,
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    songCount = songs.size,
                    carryOn = carryOn?.displayName,
                    onCarryOn = {
                        carryOn?.let { flowViewModel.openSong(it.id) }
                        navController.navigate(FlowRoute)
                    },
                )
            }
            composable<LessonRoute> { entry ->
                val route = entry.toRoute<LessonRoute>()
                val lesson = Learn.lesson(route.lessonId)
                val scope = rememberCoroutineScope()
                // Read once on the way in, so the page doesn't jump as it's saved.
                val resume = remember(route) { route.page ?: progress?.resumePage(lesson) ?: 0 }
                LessonScreen(
                    lesson = lesson,
                    sound = sound,
                    handedness = settings.handedness,
                    onClose = { navController.popBackStack() },
                    onFinished = {
                        scope.launch { storage.learning.markDone(lesson.id) }
                        navController.popBackStack()
                    },
                    onOpenCompose = openCompose,
                    startPage = resume,
                    onPage = if (route.page == null) { p -> scope.launch { storage.learning.reachPage(lesson.id, p) } } else null,
                )
            }
            composable<SongsRoute> {
                SongsScreen(
                    songs = songs,
                    now = remember(library) { nowMillis() },
                    lastDeleted = lastDeleted,
                    onBack = { navController.popBackStack() },
                    onNewSong = {
                        flowViewModel.createSong()
                        navController.navigate(FlowRoute)
                    },
                    onOpen = { id ->
                        flowViewModel.openSong(id)
                        navController.navigate(FlowRoute)
                    },
                    onRename = flowViewModel::renameSong,
                    onCopy = { flowViewModel.copySong(it) },
                    onDelete = flowViewModel::deleteSong,
                    onUndoDelete = { flowViewModel.restoreDeleted() },
                    onUndoGone = flowViewModel::forgetDeleted,
                )
            }
            composable<FlowRoute> {
                FlowScreen(
                    viewModel = flowViewModel,
                    sound = sound,
                    handedness = settings.handedness,
                    showNextChord = settings.showNextChord,
                    aimWindow = settings.aimWindow,
                    onAimWindow = { window -> appScope.launch { storage.settings.setAimWindow(window) } },
                    fillMode = settings.fillMode,
                    onFillMode = { mode -> appScope.launch { storage.settings.setFillMode(mode) } },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenCircle = { navController.navigate(WhyRoute) },
                    onOpenNumbers = { navController.navigate(LessonRoute(Learn.keys.id, KEYS_NUMBERS_PAGE)) },
                    onOpenBars = { navController.navigate(LessonRoute(Learn.bars.id)) },
                    onHome = { navController.popBackStack() },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    viewModel = viewModel { SettingsViewModel(storage.settings) },
                    sound = sound,
                    onBack = { navController.popBackStack() },
                    onAbout = { navController.navigate(AboutRoute) },
                )
            }
            composable<AboutRoute> {
                AboutScreen(onBack = { navController.popBackStack() })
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
