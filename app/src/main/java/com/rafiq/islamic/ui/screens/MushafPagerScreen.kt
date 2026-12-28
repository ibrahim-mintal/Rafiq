package com.rafiq.islamic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rafiq.islamic.audio.AndroidSpeechRecitationTracker
import com.rafiq.islamic.audio.AudioPlaybackState
import com.rafiq.islamic.audio.MistakeAlertSound
import com.rafiq.islamic.audio.PlaybackKind
import com.rafiq.islamic.audio.RafiqAudioController
import com.rafiq.islamic.audio.RecitationWordRef
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.BookmarkEntry
import com.rafiq.islamic.data.models.HifzMistakeRecord
import com.rafiq.islamic.data.models.MushafLine
import com.rafiq.islamic.data.models.MushafLineType
import com.rafiq.islamic.data.models.MushafPage
import com.rafiq.islamic.data.models.MushafViewMode
import com.rafiq.islamic.data.models.MushafWordToken
import com.rafiq.islamic.data.models.Surah
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.ui.theme.AmiriFamily
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafPagerScreen(
    initialPage: Int,
    startInBlankDictation: Boolean,
    repository: QuranRepository,
    audioController: RafiqAudioController,
    prefs: UserPreferences,
    audioState: AudioPlaybackState,
    onBack: () -> Unit,
    onSwitchToTextView: (surah: Int, ayah: Int) -> Unit,
    onPageChanged: (page: Int, surah: Int, ayah: Int) -> Unit,
    onSaveBookmark: (BookmarkEntry) -> Unit,
    onRecordMistake: (HifzMistakeRecord) -> Unit,
    onSaveReviewSession: (surah: Int, surahName: String, accuracy: Int, mistakes: Int) -> Unit,
    onSaveDictationProgress: (page: Int, cursor: Int, matched: Set<String>) -> Unit,
    onClearDictationProgress: () -> Unit,
    onSelectViewMode: (MushafViewMode) -> Unit,
    onSelectReciter: (String) -> Unit,
    onUpdateRecitationSettings: (
        detectMistakes: Boolean?,
        beepOnMistake: Boolean?,
        stopOnMistake: Boolean?,
        detectTashkeel: Boolean?,
        resumableSession: Boolean?
    ) -> Unit
) {
    val p = RafiqThemeTokens.palette
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val pages by repository.mushafPagesFlow.collectAsState()
    val surahs by repository.surahsFlow.collectAsState()

    LaunchedEffect(Unit) {
        if (surahs.isEmpty()) repository.getSurahs()
        if (pages.isEmpty()) repository.loadMushafPages()
    }

    if (pages.isEmpty() || surahs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = p.primary)
                Text("جارٍ تجهيز صفحات المصحف المدني (٦٠٤ صفحة)…", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
            }
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = (initialPage - 1).coerceIn(0, pages.lastIndex),
        pageCount = { pages.size }
    )
    val currentPageObj = pages[pagerState.currentPage]
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }
    val firstWordToken = remember(currentPageObj) {
        currentPageObj.lines.firstOrNull { it.type == MushafLineType.WORDS }?.tokens?.firstOrNull()
    }
    val currentSurah = surahMap[firstWordToken?.surah ?: 1] ?: surahs.first()

    var isBlankMode by remember { mutableStateOf(startInBlankDictation) }
    val manualPeekKeys = remember(currentPageObj.pageNumber) { mutableStateMapOf<String, Boolean>() }

    var selectedAyahPair by remember { mutableStateOf<Pair<Int, Int>?>(null) } // surah to ayah
    var tafsirText by remember { mutableStateOf("") }
    var showTafsirSheet by remember { mutableStateOf(false) }
    var bookmarkNoteInput by remember { mutableStateOf("") }
    var showBookmarkDialog by remember { mutableStateOf(false) }
    var showJumpSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var settingsInitialTab by remember { mutableIntStateOf(0) }
    var showSummaryDialog by remember { mutableStateOf(false) }
    var pageInput by remember { mutableStateOf("") }

    val voiceTracker = remember { AndroidSpeechRecitationTracker(context) }
    val voiceState by voiceTracker.state.collectAsState()
    val alertSound = remember { MistakeAlertSound() }

    DisposableEffect(Unit) {
        onDispose {
            voiceTracker.release()
            alertSound.release()
        }
    }

    // Play alert beep + strong haptic buzz whenever a NEW mistake is flagged
    var lastHandledFlashId by remember { mutableIntStateOf(0) }
    LaunchedEffect(voiceState.mistakeFlashId) {
        if (voiceState.mistakeFlashId > lastHandledFlashId) {
            lastHandledFlashId = voiceState.mistakeFlashId
            if (prefs.beepOnMistake) {
                alertSound.playMistakeBeep()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    // Save reading position on page flip & reset active recitation when leaving page
    LaunchedEffect(pagerState.currentPage) {
        val pg = pages[pagerState.currentPage]
        val tok = pg.lines.firstOrNull { it.type == MushafLineType.WORDS }?.tokens?.firstOrNull()
        onPageChanged(pg.pageNumber, tok?.surah ?: 1, tok?.ayah ?: 1)
        selectedAyahPair = null
        if (voiceState.isSessionActive) {
            voiceTracker.stopSession()
        } else {
            voiceTracker.resetSession()
        }
        lastHandledFlashId = 0
    }

    // Build exact word references for the CURRENT Mushaf page
    val pageWordRefs = remember(currentPageObj, surahMap) {
        val list = mutableListOf<RecitationWordRef>()
        var gIdx = 0
        currentPageObj.lines.forEach { ln ->
            if (ln.type == MushafLineType.WORDS) {
                ln.tokens.forEach { tok ->
                    if (!tok.isAyahEnd) {
                        list.add(
                            RecitationWordRef(
                                globalIndex = gIdx++,
                                surahNumber = tok.surah,
                                surahName = surahMap[tok.surah]?.name.orEmpty(),
                                ayahNumber = tok.ayah,
                                wordKey = tok.key,
                                rawWord = tok.text
                            )
                        )
                    }
                }
            }
        }
        list
    }

    // Restore saved resumable session for this exact page if enabled
    val resumableMatchedForPage = if (prefs.resumableSession && prefs.savedDictationPage == currentPageObj.pageNumber) {
        prefs.savedDictationMatchedKeys
    } else emptySet()
    val resumableCursorForPage = if (prefs.resumableSession && prefs.savedDictationPage == currentPageObj.pageNumber) {
        prefs.savedDictationCursor.coerceIn(0, pageWordRefs.size)
    } else 0

    fun startDictation() {
        isBlankMode = true
        showSummaryDialog = false
        val initMatched = if (voiceState.matchedKeys.isNotEmpty()) voiceState.matchedKeys else resumableMatchedForPage
        val initCursor = if (voiceState.matchedKeys.isNotEmpty()) voiceState.cursorIndex else resumableCursorForPage
        voiceTracker.startSession(
            words = pageWordRefs,
            initialCursor = initCursor,
            initialMatched = initMatched,
            detectMistakes = prefs.detectMistakes,
            stopOnMistake = prefs.stopOnMistake,
            onMistake = { rec -> onRecordMistake(rec) },
            onProgress = { cur, mat ->
                if (prefs.resumableSession) {
                    onSaveDictationProgress(currentPageObj.pageNumber, cur, mat)
                }
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startDictation()
    }

    LaunchedEffect(voiceState.sessionCompleted) {
        if (voiceState.sessionCompleted && (voiceState.matchedKeys.isNotEmpty() || voiceState.sessionMistakes.isNotEmpty())) {
            showSummaryDialog = true
        }
    }

    val reciter = repository.getReciterById(prefs.reciterId)
    val pageIsBookmarked = prefs.bookmarks.any { it.surah == currentSurah.number && it.ayah == (firstWordToken?.ayah ?: 1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        // Compact Top Mushaf Header (matches Screenshot 1 cleanly)
        Surface(
            color = p.surface,
            border = BorderStroke(0.5.dp, p.border),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = p.textPrimary)
                    }
                    IconButton(onClick = { showJumpSheet = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Menu, "الفهرس والصفحات", tint = p.textPrimary)
                    }
                }

                // Page metadata pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = p.surfaceAlt,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .clickable { showJumpSheet = true }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = currentSurah.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = AmiriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            ),
                            color = p.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "صفحة ${toArabicDigits(currentPageObj.pageNumber)} | جزء ${toArabicDigits(currentPageObj.juz)} | حزب ${toArabicDigits(currentPageObj.hizb)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = p.textMuted,
                            maxLines = 1
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val ayah = firstWordToken?.ayah ?: 1
                            onSaveBookmark(
                                BookmarkEntry(
                                    surah = currentSurah.number,
                                    ayah = ayah,
                                    surahName = currentSurah.name,
                                    snippet = "صفحة ${currentPageObj.pageNumber} من المصحف المدني",
                                    note = ""
                                )
                            )
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            if (pageIsBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            "فاصلة",
                            tint = if (pageIsBookmarked) p.accent else p.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            settingsInitialTab = if (isBlankMode) 1 else 0
                            showSettingsSheet = true
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, "إعدادات المصحف والتلاوة", tint = p.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Mistake Alert Banner (ONLY shown when user says a wrong word!)
        AnimatedVisibility(
            visible = voiceState.stoppedOnMistake,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(180))
        ) {
            Surface(
                color = p.danger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, p.danger),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = p.danger, modifier = Modifier.size(18.dp))
                    Text(
                        text = "كلمة خاطئة — تم إيقاف الكتابة. أعد نطق الكلمة الصحيحة للإكمال أو اضغط «تلميح»",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = p.danger,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Main Real 15-Line Madani Mushaf Horizontal Pager (604 Pages!)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = 1
        ) { pageIdx ->
            val pageObj = pages[pageIdx]
            val isCurrentPage = pageIdx == pagerState.currentPage
            val matchedSet = when {
                isCurrentPage && voiceState.matchedKeys.isNotEmpty() -> voiceState.matchedKeys
                isCurrentPage && resumableMatchedForPage.isNotEmpty() -> resumableMatchedForPage
                else -> emptySet()
            }
            val wrongKey = if (isCurrentPage) voiceState.wrongSlotKey else null
            val cursorKey = if (isCurrentPage && isBlankMode && voiceState.isSessionActive) {
                pageWordRefs.getOrNull(voiceState.cursorIndex)?.wordKey
            } else null

            MushafRealPageCard(
                page = pageObj,
                surahMap = surahMap,
                isBlankMode = isBlankMode,
                matchedKeys = matchedSet,
                manualPeekKeys = if (isCurrentPage) manualPeekKeys else emptyMap(),
                wrongSlotKey = wrongKey,
                cursorSlotKey = cursorKey,
                selectedAyahPair = if (isCurrentPage) selectedAyahPair else null,
                playingAyahPair = if (audioState.kind == PlaybackKind.QURAN_AYAH) {
                    audioState.activeSurah to audioState.activeAyah
                } else null,
                onWordTap = { tok ->
                    if (isBlankMode) {
                        val cur = manualPeekKeys[tok.key] == true
                        manualPeekKeys[tok.key] = !cur
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else {
                        selectedAyahPair = tok.surah to tok.ayah
                    }
                }
            )
        }

        // Selected Ayah Quick Strip (in Reading Mode when user taps an ayah on the Mushaf page)
        AnimatedVisibility(visible = !isBlankMode && selectedAyahPair != null) {
            val pair = selectedAyahPair
            if (pair != null) {
                val (sNum, aNum) = pair
                val sObj = surahMap[sNum]
                Surface(
                    color = p.surface,
                    border = BorderStroke(0.8.dp, p.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${sObj?.name.orEmpty()} • آية ${toArabicDigits(aNum)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = {
                                if (sObj != null) {
                                    audioController.playAyah(reciter, sNum, sObj.name, aNum, sObj.ayahs.size)
                                }
                            }) {
                                Text("استماع", style = MaterialTheme.typography.labelMedium, color = p.primary)
                            }
                            TextButton(onClick = {
                                tafsirText = "جارٍ تحميل التفسير الميسّر…"
                                showTafsirSheet = true
                                scope.launch { tafsirText = repository.getTafsirForAyah(sNum, aNum) }
                            }) {
                                Text("التفسير", style = MaterialTheme.typography.labelMedium, color = p.accent)
                            }
                            TextButton(onClick = {
                                bookmarkNoteInput = prefs.bookmarks.firstOrNull { it.key == "$sNum:$aNum" }?.note.orEmpty()
                                showBookmarkDialog = true
                            }) {
                                Text("فاصلة", style = MaterialTheme.typography.labelMedium, color = p.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Recitation & Navigation Dock (inspired directly by Screenshot 1!)
        Surface(
            color = p.surface,
            border = BorderStroke(0.6.dp, p.border),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Status pills row (Accuracy % + Page Word Progress + Live status)
                if (isBlankMode || voiceState.isSessionActive || voiceState.matchedKeys.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (voiceState.stoppedOnMistake) p.danger.copy(alpha = 0.14f) else p.accentSoft,
                                border = BorderStroke(1.dp, if (voiceState.stoppedOnMistake) p.danger else p.accent)
                            ) {
                                Text(
                                    text = "${toArabicDigits(voiceState.accuracyPercent)}% • ${toArabicDigits(voiceState.matchedKeys.size)}/${toArabicDigits(pageWordRefs.size)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (voiceState.stoppedOnMistake) p.danger else p.accent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            if (voiceState.sessionMistakes.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = p.danger.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${toArabicDigits(voiceState.sessionMistakes.size)} خطأ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = p.danger,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isBlankMode && !voiceState.isSessionActive && voiceState.matchedKeys.isEmpty()) {
                                "صفحة فارغة جاهزة للتسميع"
                            } else voiceState.statusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (voiceState.stoppedOnMistake) p.danger else p.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                // Dock buttons row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compact toolbar pill
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = p.surfaceAlt,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Switch Mushaf <-> Text View
                            IconButton(
                                onClick = {
                                    settingsInitialTab = 0
                                    showSettingsSheet = true
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, "هيئة المصحف", tint = p.textPrimary, modifier = Modifier.size(20.dp))
                            }

                            // Hide/Show Blank Mushaf Toggle
                            IconButton(
                                onClick = {
                                    isBlankMode = !isBlankMode
                                    if (!isBlankMode && voiceState.isSessionActive) {
                                        voiceTracker.stopSession()
                                    }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isBlankMode) p.accentSoft else Color.Transparent)
                            ) {
                                Icon(
                                    imageVector = if (isBlankMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "إخفاء أو إظهار الصفحة",
                                    tint = if (isBlankMode) p.accent else p.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Hint (reveal next word)
                            IconButton(
                                onClick = {
                                    if (!isBlankMode) {
                                        isBlankMode = true
                                    } else {
                                        val h = voiceTracker.revealNextHint()
                                        if (h != null) {
                                            manualPeekKeys[h.wordKey] = true
                                        } else {
                                            val next = pageWordRefs.firstOrNull { manualPeekKeys[it.wordKey] != true }
                                            if (next != null) manualPeekKeys[next.wordKey] = true
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, "تلميح", tint = p.accent, modifier = Modifier.size(20.dp))
                            }

                            // Listen to current ayah
                            IconButton(
                                onClick = {
                                    val targetAyah = voiceState.activeAyahNumber.takeIf { it > 0 } ?: (firstWordToken?.ayah ?: 1)
                                    audioController.playAyah(
                                        reciter = reciter,
                                        surahNumber = currentSurah.number,
                                        surahName = currentSurah.name,
                                        ayahNumber = targetAyah,
                                        totalAyahs = currentSurah.ayahs.size
                                    )
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, "استماع", tint = p.primary, modifier = Modifier.size(22.dp))
                            }

                            // Reset blank page
                            if (isBlankMode) {
                                IconButton(
                                    onClick = {
                                        manualPeekKeys.clear()
                                        voiceTracker.resetSession()
                                        onClearDictationProgress()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, "مسح وإعادة", tint = p.textMuted, modifier = Modifier.size(19.dp))
                                }
                            }

                            // Prev / Next Page
                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage > 0) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, "الصفحة السابقة", tint = p.textPrimary, modifier = Modifier.size(22.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage < pages.lastIndex) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, "الصفحة التالية", tint = p.textPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    // Big Glowing Microphone Button (matching Screenshot 1!)
                    val pulse = rememberInfiniteTransition(label = "mushafMicPulse")
                    val scale by pulse.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.09f,
                        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
                        label = "mushafScale"
                    )
                    val micColor = when {
                        voiceState.stoppedOnMistake -> p.danger
                        voiceState.isSessionActive -> Color(0xFF22C55E)
                        else -> p.primary
                    }
                    Surface(
                        shape = CircleShape,
                        color = micColor,
                        shadowElevation = 8.dp,
                        border = BorderStroke(
                            width = 3.dp,
                            color = if (voiceState.isSessionActive) micColor.copy(alpha = 0.35f) else p.accent.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .size(58.dp)
                            .scale(if (voiceState.isListening || voiceState.stoppedOnMistake) scale else 1f)
                            .clickable {
                                if (voiceState.isSessionActive) {
                                    voiceTracker.stopSession()
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) startDictation()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceState.isSessionActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "ابدأ أو أوقف التسميع",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Settings Sheet (هيئة المصحف + إعدادات التلاوة)
    if (showSettingsSheet) {
        MushafSettingsSheet(
            prefs = prefs,
            repository = repository,
            initialTab = settingsInitialTab,
            onDismiss = { showSettingsSheet = false },
            onSelectViewMode = { mode ->
                onSelectViewMode(mode)
                showSettingsSheet = false
                if (mode == MushafViewMode.AYAH_TEXT) {
                    onSwitchToTextView(currentSurah.number, firstWordToken?.ayah ?: 1)
                }
            },
            onSelectReciter = onSelectReciter,
            onUpdateRecitationSettings = onUpdateRecitationSettings
        )
    }

    // Quick Jump Sheet (السور / الأجزاء / رقم الصفحة)
    if (showJumpSheet) {
        ModalBottomSheet(onDismissRequest = { showJumpSheet = false }, containerColor = p.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("الانتقال السريع في المصحف", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                        label = { Text("رقم الصفحة (١–٦٠٤)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.primary,
                        modifier = Modifier.clickable {
                            val num = pageInput.toIntOrNull()?.coerceIn(1, 604)
                            if (num != null) {
                                scope.launch { pagerState.scrollToPage(num - 1) }
                                showJumpSheet = false
                            }
                        }
                    ) {
                        Text("انتقال", color = p.onPrimary, modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp), fontWeight = FontWeight.Bold)
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(surahs, key = { it.number }) { s ->
                        val pgNum = s.ayahs.first().page
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.background,
                            border = BorderStroke(0.6.dp, p.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { pagerState.scrollToPage((pgNum - 1).coerceIn(0, pages.lastIndex)) }
                                    showJumpSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${s.number}. ${s.name}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = AmiriFamily, fontSize = 18.sp), color = p.textPrimary)
                                Text("صفحة ${toArabicDigits(pgNum)}", style = MaterialTheme.typography.labelMedium, color = p.accent)
                            }
                        }
                    }
                }
            }
        }
    }

    // Tafsir Bottom Sheet
    if (showTafsirSheet && selectedAyahPair != null) {
        val (sNum, aNum) = selectedAyahPair!!
        ModalBottomSheet(onDismissRequest = { showTafsirSheet = false }, containerColor = p.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("التفسير الميسّر • ${surahMap[sNum]?.name.orEmpty()} (آية ${toArabicDigits(aNum)})", style = MaterialTheme.typography.titleMedium, color = p.primary)
                Surface(color = p.surfaceAlt, shape = RoundedCornerShape(14.dp)) {
                    Text(tafsirText, style = MaterialTheme.typography.bodyLarge, color = p.textPrimary, modifier = Modifier.padding(14.dp))
                }
            }
        }
    }

    // Bookmark Dialog
    if (showBookmarkDialog && selectedAyahPair != null) {
        val (sNum, aNum) = selectedAyahPair!!
        val sObj = surahMap[sNum]
        val snippet = sObj?.ayahs?.firstOrNull { it.numberInSurah == aNum }?.text.orEmpty()
        AlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            containerColor = p.surface,
            title = { Text("حفظ فاصلة وملاحظة", color = p.textPrimary) },
            text = {
                OutlinedTextField(
                    value = bookmarkNoteInput,
                    onValueChange = { bookmarkNoteInput = it },
                    label = { Text("ملاحظة تدبر أو حفظ (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveBookmark(BookmarkEntry(sNum, aNum, sObj?.name.orEmpty(), snippet, bookmarkNoteInput.trim()))
                    showBookmarkDialog = false
                }) { Text("حفظ", color = p.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarkDialog = false }) { Text("إلغاء", color = p.textMuted) }
            }
        )
    }

    // Session Summary Dialog
    if (showSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showSummaryDialog = false },
            containerColor = p.surface,
            title = { Text("ملخص تسميع صفحة ${toArabicDigits(currentPageObj.pageNumber)}", color = p.primary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("نسبة الدقة:", color = p.textMuted)
                        Text("${toArabicDigits(voiceState.accuracyPercent)}%", color = p.success, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("كلمات صحيحة مكتوبة:", color = p.textMuted)
                        Text("${toArabicDigits(voiceState.matchedKeys.size)} / ${toArabicDigits(voiceState.totalWords)}", color = p.textPrimary, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("عدد الأخطاء:", color = p.textMuted)
                        Text("${toArabicDigits(voiceState.sessionMistakes.size)}", color = p.danger, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveReviewSession(currentSurah.number, currentSurah.name, voiceState.accuracyPercent, voiceState.sessionMistakes.size)
                    showSummaryDialog = false
                }) { Text("حفظ وإتمام", color = p.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    manualPeekKeys.clear()
                    voiceTracker.resetSession()
                    onClearDictationProgress()
                    showSummaryDialog = false
                }) { Text("إعادة الصفحة", color = p.accent) }
            }
        )
    }
}

@Composable
private fun MushafRealPageCard(
    page: MushafPage,
    surahMap: Map<Int, Surah>,
    isBlankMode: Boolean,
    matchedKeys: Set<String>,
    manualPeekKeys: Map<String, Boolean>,
    wrongSlotKey: String?,
    cursorSlotKey: String?,
    selectedAyahPair: Pair<Int, Int>?,
    playingAyahPair: Pair<Int, Int>?,
    onWordTap: (MushafWordToken) -> Unit
) {
    val p = RafiqThemeTokens.palette
    val isShortOpeningPage = page.pageNumber == 1 || page.pageNumber == 2

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = p.surface,
        border = BorderStroke(
            width = if (isShortOpeningPage) 2.dp else 1.dp,
            color = if (isShortOpeningPage) p.accent.copy(alpha = 0.7f) else p.border
        ),
        shadowElevation = 2.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isShortOpeningPage) 14.dp else 10.dp, vertical = if (isShortOpeningPage) 18.dp else 8.dp)
        ) {
            val widthDp = maxWidth.value
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = if (isShortOpeningPage) Arrangement.spacedBy(6.dp, Alignment.CenterVertically) else Arrangement.SpaceBetween
            ) {
                page.lines.forEach { line ->
                    val lineModifier = if (isShortOpeningPage) {
                        Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    } else {
                        Modifier.fillMaxWidth().weight(1f)
                    }

                    when (line.type) {
                        MushafLineType.HEADER -> {
                            MushafSurahBanner(
                                surahName = surahMap[line.surahNumber]?.name.orEmpty(),
                                modifier = lineModifier
                            )
                        }

                        MushafLineType.BASMALA -> {
                            Box(modifier = lineModifier, contentAlignment = Alignment.Center) {
                                Text(
                                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = AmiriFamily,
                                        fontSize = (widthDp / 19f).coerceIn(17f, 22f).sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = if (isBlankMode) p.textMuted.copy(alpha = 0.45f) else p.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        MushafLineType.WORDS -> {
                            MushafWordLineRow(
                                line = line,
                                availableWidthDp = widthDp,
                                isBlankMode = isBlankMode,
                                matchedKeys = matchedKeys,
                                manualPeekKeys = manualPeekKeys,
                                wrongSlotKey = wrongSlotKey,
                                cursorSlotKey = cursorSlotKey,
                                selectedAyahPair = selectedAyahPair,
                                playingAyahPair = playingAyahPair,
                                onWordTap = onWordTap,
                                centerShortLine = isShortOpeningPage || line.tokens.size <= 5,
                                modifier = lineModifier
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafWordLineRow(
    line: MushafLine,
    availableWidthDp: Float,
    isBlankMode: Boolean,
    matchedKeys: Set<String>,
    manualPeekKeys: Map<String, Boolean>,
    wrongSlotKey: String?,
    cursorSlotKey: String?,
    selectedAyahPair: Pair<Int, Int>?,
    playingAyahPair: Pair<Int, Int>?,
    onWordTap: (MushafWordToken) -> Unit,
    centerShortLine: Boolean,
    modifier: Modifier = Modifier
) {
    val p = RafiqThemeTokens.palette

    // Compute adaptive font size cleanly from non-diacritic character count so all 15 lines stay 1-row crisp!
    val baseCharCount = remember(line) {
        line.tokens.sumOf { tok ->
            if (tok.isAyahEnd) 3 else QuranRepository.normalizeArabic(tok.text).length.coerceAtLeast(1) + 1
        }
    }
    val adaptiveSp = remember(baseCharCount, availableWidthDp) {
        when {
            baseCharCount >= 52 -> (availableWidthDp / 24.5f).coerceIn(13.5f, 16.5f)
            baseCharCount >= 42 -> (availableWidthDp / 21.8f).coerceIn(15f, 18.5f)
            baseCharCount >= 32 -> (availableWidthDp / 19.5f).coerceIn(16.5f, 20.5f)
            else -> (availableWidthDp / 17.5f).coerceIn(18f, 22.5f)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Subtle ruled baseline in Blank Dictation Mode (exact Screenshot 1 feel!)
        if (isBlankMode) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .background(p.border.copy(alpha = 0.8f))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centerShortLine) {
                Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.SpaceBetween
            }
        ) {
            line.tokens.forEach { tok ->
                if (tok.isAyahEnd) {
                    AyahRosette(
                        numeral = tok.text,
                        sizeSp = (adaptiveSp * 0.62f).coerceIn(9.5f, 12.5f),
                        accentColor = if (isBlankMode) p.textPrimary.copy(alpha = 0.85f) else p.accent
                    )
                } else {
                    val isMatched = matchedKeys.contains(tok.key)
                    val isPeeked = manualPeekKeys[tok.key] == true
                    val isWrongSlot = wrongSlotKey == tok.key
                    val isCursorSlot = cursorSlotKey == tok.key
                    val isVisible = !isBlankMode || isMatched || isPeeked
                    val isSelected = selectedAyahPair == (tok.surah to tok.ayah)
                    val isPlaying = playingAyahPair == (tok.surah to tok.ayah)

                    val slotBg = when {
                        isWrongSlot -> p.danger.copy(alpha = 0.24f)
                        isCursorSlot -> p.accentSoft.copy(alpha = 0.7f)
                        isPlaying -> p.primarySoft
                        isSelected -> p.accentSoft.copy(alpha = 0.65f)
                        else -> Color.Transparent
                    }

                    val textCol = when {
                        isWrongSlot -> Color.Transparent // NEVER write wrong word on the page!
                        !isVisible -> Color.Transparent
                        isMatched && isBlankMode -> p.success
                        isPeeked && isBlankMode -> p.accent
                        isPlaying -> p.primary
                        else -> p.textPrimary
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(slotBg)
                            .then(
                                if (isWrongSlot) {
                                    Modifier.border(1.4.dp, p.danger, RoundedCornerShape(6.dp))
                                } else if (isCursorSlot) {
                                    Modifier.border(1.dp, p.accent, RoundedCornerShape(6.dp))
                                } else Modifier
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onWordTap(tok) }
                            .padding(horizontal = 1.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = tok.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = AmiriFamily,
                                fontSize = adaptiveSp.sp,
                                lineHeight = (adaptiveSp * 1.45f).sp
                            ),
                            color = textCol,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafSurahBanner(
    surahName: String,
    modifier: Modifier = Modifier
) {
    val p = RafiqThemeTokens.palette
    Box(
        modifier = modifier.padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 2.dp.toPx()
            drawRoundRect(
                color = p.primarySoft.copy(alpha = 0.7f),
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2, size.height - pad * 2),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = p.accent,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2, size.height - pad * 2),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 1.3.dp.toPx())
            )
            // Symmetrical side rosettes
            val cy = size.height / 2f
            val r = (size.height * 0.24f).coerceAtMost(8.dp.toPx())
            drawCircle(color = p.accent, radius = r, center = Offset(18.dp.toPx(), cy), style = Stroke(1.3.dp.toPx()))
            drawCircle(color = p.accent, radius = r, center = Offset(size.width - 18.dp.toPx(), cy), style = Stroke(1.3.dp.toPx()))
        }
        Text(
            text = surahName,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = AmiriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = p.primary,
            maxLines = 1
        )
    }
}

@Composable
private fun AyahRosette(
    numeral: String,
    sizeSp: Float,
    accentColor: Color
) {
    val circleDp = (sizeSp * 2.1f).coerceIn(20f, 27f).dp
    Box(
        modifier = Modifier.size(circleDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 1.dp.toPx()
            drawCircle(color = accentColor, radius = r, center = c, style = Stroke(1.1.dp.toPx()))
            drawCircle(color = accentColor.copy(alpha = 0.45f), radius = r - 2.dp.toPx(), center = c, style = Stroke(0.7.dp.toPx()))
        }
        Text(
            text = numeral,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = AmiriFamily,
                fontSize = sizeSp.sp,
                fontWeight = FontWeight.Bold
            ),
            color = accentColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

private fun toArabicDigits(n: Int): String {
    val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { ch -> if (ch in '0'..'9') map[ch - '0'] else ch }.joinToString("")
}
