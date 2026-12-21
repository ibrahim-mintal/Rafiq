package com.rafiq.islamic.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rafiq.islamic.RafiqApplication
import com.rafiq.islamic.audio.PlaybackKind
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.data.prayer.AthanScheduler
import com.rafiq.islamic.ui.components.MiniAudioPlayerBar
import com.rafiq.islamic.ui.components.RafiqBottomBar
import com.rafiq.islamic.ui.screens.AdhkarScreen
import com.rafiq.islamic.ui.screens.HomeScreen
import com.rafiq.islamic.ui.screens.PrayersQiblaScreen
import com.rafiq.islamic.ui.screens.QuranListScreen
import com.rafiq.islamic.ui.screens.QuranReaderScreen
import com.rafiq.islamic.ui.screens.RadioScreen
import com.rafiq.islamic.ui.screens.SettingsScreen
import com.rafiq.islamic.ui.screens.TasbihScreen
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import kotlinx.coroutines.launch

@Composable
fun RafiqAppRoot(
    app: RafiqApplication,
    prefs: UserPreferences
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val audioState by app.audioController.state.collectAsState()
    val p = RafiqThemeTokens.palette

    var lastSurahName by remember { mutableStateOf("سُورَةُ ٱلْفَاتِحَةِ") }
    LaunchedEffect(prefs.lastReadSurah) {
        lastSurahName = app.quranRepository.getSurah(prefs.lastReadSurah)?.name ?: "سُورَةُ ٱلْفَاتِحَةِ"
    }

    // Re-schedule Athan alarms when location, method, reminder, or toggles change
    LaunchedEffect(prefs.cityId, prefs.customLat, prefs.customLon, prefs.calcMethod, prefs.prePrayerReminderMin, prefs.athanEnabled) {
        runCatching { AthanScheduler.scheduleAll(context, prefs) }
    }

    val showBottomNav = currentRoute in setOf("home", "quran", "adhkar", "tasbih", "radio")

    Scaffold(
        containerColor = p.background,
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
                if (currentRoute != "radio") {
                    MiniAudioPlayerBar(
                        audioState = audioState,
                        onTogglePlay = { app.audioController.togglePlayPause() },
                        onStop = { app.audioController.stop() },
                        onOpen = {
                            if (audioState.kind == PlaybackKind.RADIO) {
                                navController.navigate("radio") { launchSingleTop = true }
                            } else if (audioState.activeSurah > 0) {
                                navController.navigate("reader/${audioState.activeSurah}/${audioState.activeAyah}/false") {
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }
                if (showBottomNav) {
                    RafiqBottomBar(
                        currentRoute = currentRoute,
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable("home") {
                HomeScreen(
                    prefs = prefs,
                    lastSurahName = lastSurahName,
                    isRadioPlaying = audioState.kind == PlaybackKind.RADIO && audioState.isPlaying,
                    onToggleAthan = { key, enabled ->
                        scope.launch { app.preferencesStore.toggleAthan(key, enabled) }
                    },
                    onOpenQuran = {
                        navController.navigate("quran") { launchSingleTop = true }
                    },
                    onContinueReading = { s, a, hifz ->
                        navController.navigate("reader/$s/$a/$hifz")
                    },
                    onOpenAdhkar = {
                        navController.navigate("adhkar") { launchSingleTop = true }
                    },
                    onOpenTasbih = {
                        navController.navigate("tasbih") { launchSingleTop = true }
                    },
                    onOpenRadio = {
                        navController.navigate("radio") { launchSingleTop = true }
                    },
                    onOpenPrayers = {
                        navController.navigate("prayers")
                    },
                    onOpenSettings = {
                        navController.navigate("settings")
                    }
                )
            }

            composable("quran") {
                QuranListScreen(
                    repository = app.quranRepository,
                    prefs = prefs,
                    onOpenSurah = { s, a, hifz ->
                        navController.navigate("reader/$s/$a/$hifz")
                    },
                    onRemoveBookmark = { key ->
                        scope.launch { app.preferencesStore.removeBookmark(key) }
                    }
                )
            }

            composable(
                route = "reader/{surah}/{ayah}/{hifz}",
                arguments = listOf(
                    navArgument("surah") { type = NavType.IntType },
                    navArgument("ayah") { type = NavType.IntType },
                    navArgument("hifz") { type = NavType.BoolType }
                )
            ) { entry ->
                val surahNum = entry.arguments?.getInt("surah") ?: 1
                val ayahNum = entry.arguments?.getInt("ayah") ?: 1
                val hifz = entry.arguments?.getBoolean("hifz") ?: false
                QuranReaderScreen(
                    surahNumber = surahNum,
                    initialAyah = ayahNum,
                    startInHifz = hifz,
                    repository = app.quranRepository,
                    audioController = app.audioController,
                    prefs = prefs,
                    audioState = audioState,
                    onBack = { navController.popBackStack() },
                    onRecordRead = { s, a ->
                        scope.launch { app.preferencesStore.recordReadingProgress(s, a, incrementAyahs = 1) }
                    },
                    onFontSizeChange = { sz ->
                        scope.launch { app.preferencesStore.setQuranFontSize(sz) }
                    },
                    onToggleContinuousMode = { en ->
                        scope.launch { app.preferencesStore.setContinuousMushafMode(en) }
                    },
                    onSaveBookmark = { bm ->
                        scope.launch { app.preferencesStore.toggleOrUpdateBookmark(bm, forceSave = true) }
                    },
                    onToggleSurahMemorized = { sNum ->
                        scope.launch { app.preferencesStore.toggleHifzSurahCompleted(sNum) }
                    },
                    onMarkMistake = {
                        scope.launch { app.preferencesStore.incrementHifzMistakes() }
                    }
                )
            }

            composable("adhkar") {
                AdhkarScreen()
            }

            composable("tasbih") {
                TasbihScreen(
                    prefs = prefs,
                    onIncrementTotal = {
                        scope.launch { app.preferencesStore.incrementTasbih(1) }
                    },
                    onAddCustomDhikr = { txt ->
                        scope.launch { app.preferencesStore.addCustomDhikr(txt) }
                    }
                )
            }

            composable("radio") {
                RadioScreen(
                    repository = app.quranRepository,
                    audioController = app.audioController,
                    audioState = audioState
                )
            }

            composable("prayers") {
                PrayersQiblaScreen(
                    prefs = prefs,
                    onBack = { navController.popBackStack() },
                    onToggleAthan = { k, en ->
                        scope.launch { app.preferencesStore.toggleAthan(k, en) }
                    },
                    onSetPreReminder = { min ->
                        scope.launch { app.preferencesStore.setPreReminderMinutes(min) }
                    }
                )
            }

            composable("settings") {
                SettingsScreen(
                    prefs = prefs,
                    repository = app.quranRepository,
                    onBack = { navController.popBackStack() },
                    onSelectTheme = { themeId ->
                        scope.launch { app.preferencesStore.setTheme(themeId) }
                    },
                    onSelectCity = { cityId ->
                        scope.launch { app.preferencesStore.setCity(cityId) }
                    },
                    onSelectCalcMethod = { method ->
                        scope.launch { app.preferencesStore.setCalcMethod(method) }
                    },
                    onSelectReciter = { id ->
                        scope.launch { app.preferencesStore.setReciter(id) }
                    },
                    onChangeFontSize = { sz ->
                        scope.launch { app.preferencesStore.setQuranFontSize(sz) }
                    },
                    onChangeDailyGoal = { g ->
                        scope.launch { app.preferencesStore.setDailyGoal(g) }
                    },
                    onChangeVoiceEndpoint = { url ->
                        scope.launch { app.preferencesStore.setVoiceEndpoint(url) }
                    }
                )
            }
        }
    }
}
