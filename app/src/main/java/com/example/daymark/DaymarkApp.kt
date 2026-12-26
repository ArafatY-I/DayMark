package com.example.daymark

import android.Manifest
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.daymark.ui.theme.DayMarkTheme
import com.example.daymark.ui.theme.ThemeMode
import kotlinx.coroutines.delay

enum class AppTab(val title: String, val symbol: String) {
    TODAY("Today", "🏠"),
    CALENDAR("Calendar", "📅"),
    TRACKERS("Trackers", "🎯"),
    INSIGHTS("Insights", "📊"),
    PROFILE("Profile", "👤")
}

/** Full screens that open on top of the tabs. */
sealed interface Overlay {
    data object Stopwatch : Overlay
    data object Timer : Overlay
    data object Reminders : Overlay
    data object NoteEditor : Overlay
    data class TrackerDetail(val id: Long) : Overlay
}

@Composable
fun DaymarkApp() {
    val context = LocalContext.current.applicationContext
    val state = remember { DaymarkState(Storage(context)) }
    val theme = remember { ThemeSettings(context) }
    val timer = remember { FocusTimer(context) }
    val reminders = remember { ReminderStore(context) }
    val authRepo = remember { AuthRepository() }
    val syncManager = remember { FirestoreSyncManager() }
    val currentUser by authRepo.currentUser.collectAsState()

    // Sync with Cloud Firestore when user is authenticated
    LaunchedEffect(currentUser) {
        val user = currentUser
        if (user != null) {
            syncManager.startSyncing(
                uid = user.uid,
                onAppDataRemote = { remoteData -> state.applyRemoteData(remoteData) },
                onTimerHistoryRemote = { remoteHistory -> timer.applyRemoteHistory(remoteHistory) }
            )
            state.onAppDataChanged = { data -> syncManager.uploadAppData(user.uid, data) }
            timer.onHistoryChanged = { history -> syncManager.uploadTimerHistory(user.uid, history) }
        } else {
            syncManager.stopSyncing()
            state.onAppDataChanged = null
            timer.onHistoryChanged = null
        }
    }

    // Lets the timer finish no matter which screen is open.
    LaunchedEffect(timer.running) {
        while (timer.running) {
            delay(500)
            timer.tick(System.currentTimeMillis())
        }
    }

    val dark = when (theme.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    DayMarkTheme(themeMode = theme.mode) {
        if (!state.hasProfile) {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                ProfileSetupScreen(state, Modifier.padding(innerPadding))
            }
        } else {
            DaymarkMain(state, theme, timer, reminders, authRepo)
        }
    }
}

@Composable
private fun DaymarkMain(
    state: DaymarkState,
    theme: ThemeSettings,
    timer: FocusTimer,
    reminders: ReminderStore,
    authRepo: AuthRepository
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }

    // Ask once for permission to send notifications (Android 13 and newer).
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        Notifier.ensureChannels(context)
        if (Notifier.needsPermission(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = overlay != null) { overlay = null }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (overlay == null) {
                FloatingNavBar(currentTab) { currentTab = it }
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when (val screen = overlay) {
            Overlay.Stopwatch -> StopwatchScreen(
                state = state,
                onBack = { overlay = null },
                modifier = modifier
            )
            Overlay.Timer -> TimerScreen(
                timer = timer,
                onBack = { overlay = null },
                modifier = modifier
            )
            Overlay.Reminders -> RemindersScreen(
                store = reminders,
                onBack = { overlay = null },
                modifier = modifier
            )
            Overlay.NoteEditor -> NoteEditorScreen(
                state = state,
                onBack = { overlay = null },
                modifier = modifier
            )
            is Overlay.TrackerDetail -> TrackerDetailScreen(
                state = state,
                trackerId = screen.id,
                onBack = { overlay = null },
                onOpenStopwatch = { overlay = Overlay.Stopwatch },
                modifier = modifier
            )
            null -> when (currentTab) {
                AppTab.TODAY -> TodayScreen(
                    state = state,
                    onOpenCalendar = { currentTab = AppTab.CALENDAR },
                    onOpenTrackers = { currentTab = AppTab.TRACKERS },
                    onOpenTracker = { overlay = Overlay.TrackerDetail(it) },
                    onOpenNote = { overlay = Overlay.NoteEditor },
                    onOpenReminders = { overlay = Overlay.Reminders },
                    modifier = modifier
                )
                AppTab.CALENDAR -> CalendarScreen(
                    state = state,
                    onOpenNote = { overlay = Overlay.NoteEditor },
                    modifier = modifier
                )
                AppTab.TRACKERS -> TrackersScreen(
                    state = state,
                    timer = timer,
                    onOpenTracker = { overlay = Overlay.TrackerDetail(it) },
                    onOpenStopwatch = { overlay = Overlay.Stopwatch },
                    onOpenTimer = { overlay = Overlay.Timer },
                    modifier = modifier
                )
                AppTab.INSIGHTS -> InsightsScreen(state, modifier)
                AppTab.PROFILE -> ProfileScreen(state, theme, authRepo, modifier)
            }
        }
    }
}
