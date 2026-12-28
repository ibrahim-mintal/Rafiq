package com.rafiq.islamic.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rafiq.islamic.RafiqApplication
import com.rafiq.islamic.audio.PlaybackKind
import com.rafiq.islamic.data.models.AppThemeId
import com.rafiq.islamic.data.models.MushafViewMode
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.data.prayer.AthanScheduler
import com.rafiq.islamic.ui.components.MiniAudioPlayerBar
import com.rafiq.islamic.ui.components.RafiqBottomBar
import com.rafiq.islamic.ui.screens.AdhkarScreen
import com.rafiq.islamic.ui.screens.HomeScreen
import com.rafiq.islamic.ui.screens.MushafPagerScreen
import com.rafiq.islamic.ui.screens.PrayersQiblaScreen
import com.rafiq.islamic.ui.screens.QuranListScreen
import com.rafiq.islamic.ui.screens.QuranReaderScreen
import com.rafiq.islamic.ui.screens.RadioScreen
import com.rafiq.islamic.ui.screens.SettingsScreen
import com.rafiq.islamic.ui.screens.TasbihScreen
import com.rafiq.islamic.ui.theme.RafiqPalettes
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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
    val surahs by app.quranRepository.surahsFlow.collectAsState()
    val p = RafiqThemeTokens.palette

    var showQuickThemeSheet by remember { mutableStateOf(false) }

    val lastSurahName = remember(surahs, prefs.lastReadSurah) {
        surahs.firstOrNull { it.number == prefs.lastReadSurah }?.name ?: "سُورَةُ ٱلْفَاتِحَةِ"
    }

    // Re-schedule Athan alarms when location, method, reminder, or toggles change
    LaunchedEffect(
        prefs.cityId,
        prefs.customLat,
        prefs.customLon,
        prefs.calcMethod,
        prefs.prePrayerReminderMin,
        prefs.athanEnabled
    ) {
        runCatching { AthanScheduler.scheduleAll(context, prefs) }
    }

    fun navigateToTab(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openQuranDestination(surah: Int, ayah: Int, startInHifz: Boolean) {
        if (prefs.mushafViewMode == MushafViewMode.MUSHAF_15_LINES || startInHifz) {
            scope.launch {
                val page = app.quranRepository.pageForAyah(surah, ayah)
                navController.navigate("mushaf/$page/$startInHifz") { launchSingleTop = true }
            }
        } else {
            navController.navigate("reader/$surah/$ayah/$startInHifz") { launchSingleTop = true }
        }
    }

    val showBottomNav = currentRoute in setOf("home", "quran", "adhkar", "tasbih", "radio")
    val isInMushafOrReader = currentRoute?.startsWith("reader") == true || currentRoute?.startsWith("mushaf") == true

    Scaffold(
        containerColor = p.background,
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
                if (currentRoute != "radio" && !isInMushafOrReader) {
                    MiniAudioPlayerBar(
                        audioState = audioState,
                        onTogglePlay = { app.audioController.togglePlayPause() },
                        onStop = { app.audioController.stop() },
                        onOpen = {
                            if (audioState.kind == PlaybackKind.RADIO) {
                                navigateToTab("radio")
                            } else if (audioState.activeSurah > 0) {
                                openQuranDestination(audioState.activeSurah, audioState.activeAyah, false)
                            }
                        }
                    )
                }
                if (showBottomNav) {
                    RafiqBottomBar(
                        currentRoute = currentRoute,
                        onSelect = ::navigateToTab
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
                .padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            composable("home") {
                HomeScreen(
                    prefs = prefs,
                    lastSurahName = lastSurahName,
                    isRadioPlaying = audioState.kind == PlaybackKind.RADIO && audioState.isPlaying,
                    onToggleAthan = { key, enabled ->
                        scope.launch { app.preferencesStore.toggleAthan(key, enabled) }
                    },
                    onOpenQuran = { navigateToTab("quran") },
                    onContinueReading = { s, a, hifz ->
                        openQuranDestination(s, a, hifz)
                    },
                    onOpenAdhkar = { navigateToTab("adhkar") },
                    onOpenTasbih = { navigateToTab("tasbih") },
                    onOpenRadio = { navigateToTab("radio") },
                    onOpenPrayers = { navController.navigate("prayers") { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate("settings") { launchSingleTop = true } },
                    onOpenThemePicker = { showQuickThemeSheet = true }
                )
            }

            composable("quran") {
                QuranListScreen(
                    repository = app.quranRepository,
                    prefs = prefs,
                    onOpenSurah = { s, a, hifz ->
                        openQuranDestination(s, a, hifz)
                    },
                    onRemoveBookmark = { key ->
                        scope.launch { app.preferencesStore.removeBookmark(key) }
                    },
                    onClearMistakesForSurah = { sNum ->
                        scope.launch { app.preferencesStore.clearMistakesForSurah(sNum) }
                    }
                )
            }

            // Real 604-page 15-line Madani Mushaf + Blank-Page Strict Voice Dictation!
            composable(
                route = "mushaf/{page}/{blank}",
                arguments = listOf(
                    navArgument("page") { type = NavType.IntType },
                    navArgument("blank") { type = NavType.BoolType }
                ),
                enterTransition = { slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(180)) },
                exitTransition = { slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(140)) },
                popEnterTransition = { fadeIn(tween(160)) },
                popExitTransition = { slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(140)) }
            ) { entry ->
                val pageNum = entry.arguments?.getInt("page") ?: prefs.lastReadPage
                val blankMode = entry.arguments?.getBoolean("blank") ?: false
                MushafPagerScreen(
                    initialPage = pageNum,
                    startInBlankDictation = blankMode,
                    repository = app.quranRepository,
                    audioController = app.audioController,
                    prefs = prefs,
                    audioState = audioState,
                    onBack = { navController.popBackStack() },
                    onSwitchToTextView = { s, a ->
                        navController.navigate("reader/$s/$a/$blankMode") {
                            popUpTo("mushaf/{page}/{blank}") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onPageChanged = { pg, s, a ->
                        scope.launch { app.preferencesStore.setLastReadPage(pg, s, a) }
                    },
                    onSaveBookmark = { bm ->
                        scope.launch { app.preferencesStore.toggleOrUpdateBookmark(bm, forceSave = true) }
                    },
                    onRecordMistake = { rec ->
                        scope.launch { app.preferencesStore.recordHifzMistake(rec) }
                    },
                    onSaveReviewSession = { s, sName, acc, mistakes ->
                        scope.launch { app.preferencesStore.recordHifzReviewSession(s, sName, acc, mistakes) }
                    },
                    onSaveDictationProgress = { pg, cur, mat ->
                        scope.launch { app.preferencesStore.saveDictationSession(pg, cur, mat) }
                    },
                    onClearDictationProgress = {
                        scope.launch { app.preferencesStore.clearDictationSession() }
                    },
                    onSelectViewMode = { mode ->
                        scope.launch { app.preferencesStore.setMushafViewMode(mode) }
                    },
                    onSelectReciter = { id ->
                        scope.launch { app.preferencesStore.setReciter(id) }
                    },
                    onUpdateRecitationSettings = { dm, beep, stop, tashkeel, resumable ->
                        scope.launch {
                            app.preferencesStore.setRecitationSetting(
                                detectMistakes = dm,
                                beepOnMistake = beep,
                                stopOnMistake = stop,
                                detectTashkeel = tashkeel,
                                resumableSession = resumable
                            )
                        }
                    }
                )
            }

            composable(
                route = "reader/{surah}/{ayah}/{hifz}",
                arguments = listOf(
                    navArgument("surah") { type = NavType.IntType },
                    navArgument("ayah") { type = NavType.IntType },
                    navArgument("hifz") { type = NavType.BoolType }
                ),
                enterTransition = { slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(180)) },
                exitTransition = { slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(140)) },
                popEnterTransition = { fadeIn(tween(160)) },
                popExitTransition = { slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(140)) }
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
                    onRecordMistake = { rec ->
                        scope.launch { app.preferencesStore.recordHifzMistake(rec) }
                    },
                    onSaveReviewSession = { s, sName, acc, mistakes ->
                        scope.launch {
                            app.preferencesStore.recordHifzReviewSession(s, sName, acc, mistakes)
                        }
                    }
                )
            }

            composable("adhkar") {
                AdhkarScreen(
                    prefs = prefs,
                    onUpdateDoneCount = { id, doneCount ->
                        scope.launch { app.preferencesStore.setAdhkarDoneCount(id, doneCount) }
                    },
                    onResetCategory = { ids ->
                        scope.launch { app.preferencesStore.resetAdhkarCategory(ids) }
                    }
                )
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

            composable(
                route = "prayers",
                enterTransition = { slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(180)) },
                popExitTransition = { slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(140)) }
            ) {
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

            composable(
                route = "settings",
                enterTransition = { slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(180)) },
                popExitTransition = { slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(140)) }
            ) {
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

    if (showQuickThemeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickThemeSheet = false },
            containerColor = p.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "اختر سمة رفيق",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textPrimary
                )
                AppThemeId.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tid ->
                            val prev = RafiqPalettes.forId(tid)
                            val selected = prefs.themeId == tid
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        scope.launch { app.preferencesStore.setTheme(tid) }
                                        showQuickThemeSheet = false
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = prev.background,
                                border = BorderStroke(
                                    if (selected) 2.5.dp else 1.dp,
                                    if (selected) p.primary else p.border
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = tid.titleAr,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = prev.textPrimary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(prev.primary, prev.accent, prev.surface).forEach { col ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(col)
                                                        .border(0.5.dp, prev.border, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = prev.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
