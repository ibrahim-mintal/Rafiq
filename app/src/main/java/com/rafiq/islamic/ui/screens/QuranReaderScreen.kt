package com.rafiq.islamic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rafiq.islamic.audio.AndroidSpeechRecitationTracker
import com.rafiq.islamic.audio.AudioPlaybackState
import com.rafiq.islamic.audio.PlaybackKind
import com.rafiq.islamic.audio.RafiqAudioController
import com.rafiq.islamic.audio.RecitationWordRef
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.Ayah
import com.rafiq.islamic.data.models.BookmarkEntry
import com.rafiq.islamic.data.models.HifzHideMode
import com.rafiq.islamic.data.models.HifzMistakeRecord
import com.rafiq.islamic.data.models.Surah
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.AmiriFamily
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import com.rafiq.islamic.ui.theme.quranTextStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranReaderScreen(
    surahNumber: Int,
    initialAyah: Int,
    startInHifz: Boolean,
    repository: QuranRepository,
    audioController: RafiqAudioController,
    prefs: UserPreferences,
    audioState: AudioPlaybackState,
    onBack: () -> Unit,
    onRecordRead: (Int, Int) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    onSaveBookmark: (BookmarkEntry) -> Unit,
    onToggleSurahMemorized: (Int) -> Unit,
    onRecordMistake: (HifzMistakeRecord) -> Unit,
    onSaveReviewSession: (surah: Int, surahName: String, accuracy: Int, mistakes: Int) -> Unit
) {
    val p = RafiqThemeTokens.palette
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var surah by remember { mutableStateOf<Surah?>(null) }
    var hideMode by remember { mutableStateOf(if (startInHifz) HifzHideMode.HIDE_ALL else HifzHideMode.SHOW_ALL) }
    val manualRevealed = remember { mutableStateMapOf<String, Boolean>() }

    var rangeStart by remember(surahNumber) { mutableIntStateOf(initialAyah.coerceAtLeast(1)) }
    var rangeEnd by remember(surahNumber) { mutableIntStateOf(1) }
    var showRangeDialog by remember { mutableStateOf(false) }

    var tafsirAyah by remember { mutableStateOf<Ayah?>(null) }
    var tafsirText by remember { mutableStateOf("") }
    var bookmarkTarget by remember { mutableStateOf<Ayah?>(null) }
    var noteInput by remember { mutableStateOf("") }
    var showSummaryDialog by remember { mutableStateOf(false) }

    val voiceTracker = remember { AndroidSpeechRecitationTracker(context) }
    val voiceState by voiceTracker.state.collectAsState()

    val loadedSurah = surah
    val isHifzActive = hideMode != HifzHideMode.SHOW_ALL

    // Precompute clean waqf-free word references for the active recitation range
    val rangeWordRefs = remember(loadedSurah, rangeStart, rangeEnd) {
        val s = loadedSurah ?: return@remember emptyList<RecitationWordRef>()
        val safeStart = rangeStart.coerceIn(1, s.ayahs.size)
        val safeEnd = rangeEnd.coerceIn(safeStart, s.ayahs.size)
        val list = mutableListOf<RecitationWordRef>()
        var gIdx = 0
        for (a in s.ayahs) {
            if (a.numberInSurah in safeStart..safeEnd) {
                val clean = QuranRepository.stripLeadingBasmala(s.number, a.numberInSurah, a.text)
                QuranRepository.extractWordTokens(clean).forEachIndexed { wi, tok ->
                    list.add(
                        RecitationWordRef(
                            globalIndex = gIdx++,
                            surahNumber = s.number,
                            surahName = s.name,
                            ayahNumber = a.numberInSurah,
                            wordKey = "${a.numberInSurah}-$wi",
                            rawWord = tok
                        )
                    )
                }
            }
        }
        list
    }

    fun startVoiceRecitation() {
        val s = loadedSurah ?: return
        if (hideMode == HifzHideMode.SHOW_ALL) hideMode = HifzHideMode.HIDE_ALL
        manualRevealed.clear()
        showSummaryDialog = false
        voiceTracker.startSession(
            words = rangeWordRefs,
            detectMistakes = prefs.detectMistakes,
            stopOnMistake = prefs.stopOnMistake,
            onMistake = { rec -> onRecordMistake(rec) }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecitation()
    }

    DisposableEffect(Unit) {
        onDispose { voiceTracker.release() }
    }

    // Auto-show summary when session finishes
    LaunchedEffect(voiceState.sessionCompleted) {
        if (voiceState.sessionCompleted && (voiceState.matchedKeys.isNotEmpty() || voiceState.sessionMistakes.isNotEmpty())) {
            showSummaryDialog = true
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(surahNumber) {
        val loaded = repository.getSurah(surahNumber)
        surah = loaded
        if (loaded != null) {
            rangeStart = if (startInHifz) initialAyah.coerceIn(1, loaded.ayahs.size) else 1
            rangeEnd = loaded.ayahs.size
            onRecordRead(surahNumber, initialAyah)
            if (initialAyah > 1) {
                listState.scrollToItem((initialAyah - 1).coerceAtLeast(0))
            }
        }
    }

    // Auto-scroll gently to the active ayah while reciting
    LaunchedEffect(voiceState.activeAyahNumber, voiceState.isSessionActive) {
        val s = loadedSurah ?: return@LaunchedEffect
        if (voiceState.isSessionActive && voiceState.activeAyahNumber in 1..s.ayahs.size) {
            val targetIdx = (voiceState.activeAyahNumber - rangeStart).coerceAtLeast(0)
            listState.animateScrollToItem(targetIdx)
        }
    }

    val reciter = repository.getReciterById(prefs.reciterId)
    val isMemorized = prefs.hifzCompletedSurahs.contains(surahNumber)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        // Top Bar
        Surface(
            color = p.surface,
            border = BorderStroke(0.5.dp, p.border),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = p.textPrimary)
                        }
                        Column {
                            Text(
                                text = loadedSurah?.name ?: "…",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = AmiriFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = p.textPrimary
                            )
                            if (loadedSurah != null) {
                                Text(
                                    text = "${loadedSurah.revelationTypeAr} • آية $rangeStart–$rangeEnd من ${loadedSurah.ayahs.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onFontSizeChange(prefs.quranFontSizeSp - 2f) }) {
                            Icon(Icons.Rounded.Remove, "تصغير الخط", tint = p.textMuted, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onFontSizeChange(prefs.quranFontSizeSp + 2f) }) {
                            Icon(Icons.Rounded.Add, "تكبير الخط", tint = p.textMuted, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onToggleSurahMemorized(surahNumber) }) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "تم الحفظ",
                                tint = if (isMemorized) p.success else p.textMuted
                            )
                        }
                    }
                }

                // 4 Hifz Hide Modes Selector (Smooth horizontal strip)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(HifzHideMode.entries) { mode ->
                        val selected = hideMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) p.primary else p.surfaceAlt,
                            modifier = Modifier.clickable {
                                hideMode = mode
                                manualRevealed.clear()
                                if (mode == HifzHideMode.SHOW_ALL && voiceState.isSessionActive) {
                                    voiceTracker.stopSession()
                                }
                            }
                        ) {
                            Text(
                                text = mode.labelAr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) p.onPrimary else p.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.accentSoft,
                            modifier = Modifier.clickable { showRangeDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, null, tint = p.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "نطاق: $rangeStart-$rangeEnd",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = p.accent
                                )
                            }
                        }
                    }

                    if (!isHifzActive) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = p.primarySoft,
                                modifier = Modifier.clickable { onToggleContinuousMode(!prefs.continuousMushafMode) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = p.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (prefs.continuousMushafMode) "بطاقات" else "مصحف متصل",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = p.primary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val nextRepeat = when (audioState.repeatPerAyah) {
                            1 -> 3
                            3 -> 5
                            5 -> -1
                            else -> 1
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.surfaceAlt,
                            modifier = Modifier.clickable { audioController.setRepeatPerAyah(nextRepeat) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Repeat, null, tint = p.textPrimary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (audioState.repeatPerAyah == -1) "∞" else "${audioState.repeatPerAyah}×",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = p.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (loadedSurah == null) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = p.primary)
            }
            return@Column
        }

        val activeAyahs = remember(loadedSurah, rangeStart, rangeEnd) {
            val s = loadedSurah.ayahs.size
            val st = rangeStart.coerceIn(1, s)
            val en = rangeEnd.coerceIn(st, s)
            loadedSurah.ayahs.filter { it.numberInSurah in st..en }
        }

        // Body Content
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Basmala header (except Surah At-Tawbah 9 and Al-Fatiha 1)
            if (loadedSurah.number != 9 && loadedSurah.number != 1 && rangeStart == 1) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = p.primarySoft,
                        border = BorderStroke(1.dp, p.primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            style = quranTextStyle(prefs.quranFontSizeSp + 1f).copy(fontWeight = FontWeight.Bold),
                            color = p.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
                        )
                    }
                }
            }

            if (prefs.continuousMushafMode && !isHifzActive) {
                item {
                    RafiqCard(modifier = Modifier.fillMaxWidth()) {
                        val combined = buildString {
                            activeAyahs.forEach { a ->
                                val cleaned = QuranRepository.stripLeadingBasmala(loadedSurah.number, a.numberInSurah, a.text)
                                append(cleaned)
                                append(" ﴿${a.numberInSurah}﴾ ")
                            }
                        }
                        Text(
                            text = combined,
                            style = quranTextStyle(prefs.quranFontSizeSp),
                            color = p.textPrimary,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(activeAyahs, key = { it.numberInSurah }) { ayah ->
                    val cleanedText = QuranRepository.stripLeadingBasmala(loadedSurah.number, ayah.numberInSurah, ayah.text)
                    val isPlayingThis = audioState.kind == PlaybackKind.QURAN_AYAH &&
                        audioState.activeSurah == loadedSurah.number &&
                        audioState.activeAyah == ayah.numberInSurah
                    val isRecitingThis = voiceState.isSessionActive && voiceState.activeAyahNumber == ayah.numberInSurah
                    val isBookmarked = prefs.bookmarks.any { it.key == "${loadedSurah.number}:${ayah.numberInSurah}" }

                    val borderCol by animateColorAsState(
                        targetValue = when {
                            isRecitingThis -> p.accent
                            isPlayingThis -> p.primary
                            else -> p.border
                        },
                        animationSpec = tween(220),
                        label = "ayahBorder"
                    )

                    RafiqCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = borderCol,
                        backgroundColor = if (isPlayingThis || isRecitingThis) p.primarySoft.copy(alpha = 0.45f) else p.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isHifzActive) {
                                val words = remember(cleanedText) { QuranRepository.extractWordTokens(cleanedText) }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    words.forEachIndexed { wi, word ->
                                        val wKey = "${ayah.numberInSurah}-$wi"
                                        val isMatched = voiceState.matchedKeys.contains(wKey)
                                        val isMistake = voiceState.mistakeKeys.contains(wKey)
                                        val isManual = manualRevealed[wKey] == true
                                        val defaultVisible = when (hideMode) {
                                            HifzHideMode.SHOW_ALL -> true
                                            HifzHideMode.HIDE_ALL -> false
                                            HifzHideMode.FIRST_WORD_HINT -> wi == 0
                                            HifzHideMode.ALTERNATE_WORDS -> wi % 2 == 0
                                        }
                                        val revealed = defaultVisible || isManual || isMatched || isMistake

                                        val chipBg = when {
                                            isMistake -> p.danger.copy(alpha = 0.14f)
                                            isMatched -> p.success.copy(alpha = 0.14f)
                                            revealed -> Color.Transparent
                                            else -> p.surfaceAlt
                                        }
                                        val chipBorder = when {
                                            isMistake -> p.danger
                                            isMatched -> p.success.copy(alpha = 0.6f)
                                            revealed -> Color.Transparent
                                            else -> p.accent.copy(alpha = 0.55f)
                                        }
                                        val textCol = when {
                                            isMistake -> p.danger
                                            isMatched -> p.success
                                            revealed -> p.textPrimary
                                            else -> Color.Transparent
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(chipBg)
                                                .border(
                                                    width = if (chipBorder == Color.Transparent) 0.dp else 1.dp,
                                                    color = chipBorder,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    manualRevealed[wKey] = !isManual
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = word,
                                                style = quranTextStyle(prefs.quranFontSizeSp),
                                                color = textCol
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .clip(CircleShape)
                                            .background(p.primarySoft)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = ayah.numberInSurah.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = p.primary
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "$cleanedText  ﴿${ayah.numberInSurah}﴾",
                                    style = quranTextStyle(prefs.quranFontSizeSp),
                                    color = p.textPrimary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Per-ayah action bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = p.primarySoft
                                ) {
                                    Text(
                                        text = "آية ${ayah.numberInSurah} • ص ${ayah.page}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = p.primary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = {
                                            if (isPlayingThis && audioState.isPlaying) {
                                                audioController.togglePlayPause()
                                            } else {
                                                audioController.playAyah(
                                                    reciter = reciter,
                                                    surahNumber = loadedSurah.number,
                                                    surahName = loadedSurah.name,
                                                    ayahNumber = ayah.numberInSurah,
                                                    totalAyahs = loadedSurah.ayahs.size,
                                                    rangeStart = rangeStart,
                                                    rangeEnd = rangeEnd
                                                )
                                                onRecordRead(loadedSurah.number, ayah.numberInSurah)
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingThis && audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "استماع",
                                            tint = p.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    if (isHifzActive) {
                                        IconButton(
                                            onClick = {
                                                val firstWord = QuranRepository.extractWordTokens(cleanedText).firstOrNull().orEmpty()
                                                onRecordMistake(
                                                    HifzMistakeRecord(
                                                        surah = loadedSurah.number,
                                                        ayah = ayah.numberInSurah,
                                                        surahName = loadedSurah.name,
                                                        expectedWord = firstWord
                                                    )
                                                )
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.ErrorOutline, "تسجيل خطأ", tint = p.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            tafsirAyah = ayah
                                            tafsirText = "جارٍ تحميل التفسير الميسّر…"
                                            scope.launch {
                                                tafsirText = repository.getTafsirForAyah(loadedSurah.number, ayah.numberInSurah)
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.MenuBook, "التفسير", tint = p.textMuted, modifier = Modifier.size(18.dp))
                                    }

                                    IconButton(
                                        onClick = {
                                            bookmarkTarget = ayah
                                            noteInput = prefs.bookmarks.firstOrNull {
                                                it.key == "${loadedSurah.number}:${ayah.numberInSurah}"
                                            }?.note.orEmpty()
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "حفظ وملاحظة",
                                            tint = if (isBookmarked) p.accent else p.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dedicated Live Recitation & Hifz Control Dock (Tarteel-style hands-free bottom bar)
        Surface(
            color = p.surface,
            border = BorderStroke(0.5.dp, p.border),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (voiceState.isSessionActive || voiceState.matchedKeys.isNotEmpty() || voiceState.error != null) {
                    val progress = if (voiceState.totalWords > 0) {
                        voiceState.cursorIndex.toFloat() / voiceState.totalWords.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = p.primary,
                        trackColor = p.surfaceAlt
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = voiceState.statusMessage,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (voiceState.error != null) p.danger else p.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (voiceState.matchedKeys.isNotEmpty()) {
                            Text(
                                text = "دقة ${voiceState.accuracyPercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.success
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hint (Reveal next word)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (hideMode == HifzHideMode.SHOW_ALL) {
                                    hideMode = HifzHideMode.HIDE_ALL
                                } else {
                                    val hinted = voiceTracker.revealNextHint()
                                    if (hinted != null) {
                                        manualRevealed[hinted.wordKey] = true
                                    } else {
                                        // Reveal next unrevealed word manually
                                        val nextHidden = rangeWordRefs.firstOrNull { manualRevealed[it.wordKey] != true }
                                        if (nextHidden != null) manualRevealed[nextHidden.wordKey] = true
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Lightbulb, "تلميح", tint = p.accent, modifier = Modifier.size(22.dp))
                        Text("تلميح", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    }

                    // Big Pulsing Microphone Button
                    val pulse = rememberInfiniteTransition(label = "micPulse")
                    val scale by pulse.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.09f,
                        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                        label = "scale"
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (voiceState.isSessionActive) p.danger else p.primary,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(58.dp)
                            .scale(if (voiceState.isListening) scale else 1f)
                            .clickable {
                                if (voiceState.isSessionActive) {
                                    voiceTracker.stopSession()
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) startVoiceRecitation()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceState.isSessionActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "بدء أو إيقاف التسميع",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Play Active Range / Current Ayah
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val targetAyah = if (voiceState.activeAyahNumber in rangeStart..rangeEnd) {
                                    voiceState.activeAyahNumber
                                } else rangeStart
                                audioController.playAyah(
                                    reciter = reciter,
                                    surahNumber = loadedSurah.number,
                                    surahName = loadedSurah.name,
                                    ayahNumber = targetAyah,
                                    totalAyahs = loadedSurah.ayahs.size,
                                    rangeStart = rangeStart,
                                    rangeEnd = rangeEnd
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "سماع النطاق", tint = p.primary, modifier = Modifier.size(22.dp))
                        Text("استماع", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    }

                    // Reset Hifz Masks
                    if (isHifzActive) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    manualRevealed.clear()
                                    voiceTracker.resetSession()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, "إعادة", tint = p.textMuted, modifier = Modifier.size(20.dp))
                            Text("إعادة", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                        }
                    }
                }
            }
        }
    }

    // Range Picker Dialog
    if (showRangeDialog && loadedSurah != null) {
        val total = loadedSurah.ayahs.size
        AlertDialog(
            onDismissRequest = { showRangeDialog = false },
            containerColor = p.surface,
            title = { Text("تحديد نطاق المراجعة والتكرار", color = p.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("من آية:", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { if (rangeStart > 1) rangeStart-- }) {
                                Icon(Icons.Rounded.Remove, null, tint = p.primary)
                            }
                            Text("$rangeStart", style = MaterialTheme.typography.titleMedium, color = p.primary)
                            IconButton(onClick = { if (rangeStart < rangeEnd) rangeStart++ }) {
                                Icon(Icons.Rounded.Add, null, tint = p.primary)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إلى آية:", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { if (rangeEnd > rangeStart) rangeEnd-- }) {
                                Icon(Icons.Rounded.Remove, null, tint = p.primary)
                            }
                            Text("$rangeEnd", style = MaterialTheme.typography.titleMedium, color = p.primary)
                            IconButton(onClick = { if (rangeEnd < total) rangeEnd++ }) {
                                Icon(Icons.Rounded.Add, null, tint = p.primary)
                            }
                        }
                    }
                    TextButton(onClick = {
                        rangeStart = 1
                        rangeEnd = total
                    }) {
                        Text("تحديد السورة كاملة (١ – $total)", color = p.accent)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    manualRevealed.clear()
                    voiceTracker.resetSession()
                    showRangeDialog = false
                }) {
                    Text("تطبيق", color = p.primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Session Summary Dialog
    if (showSummaryDialog && loadedSurah != null) {
        AlertDialog(
            onDismissRequest = { showSummaryDialog = false },
            containerColor = p.surface,
            title = { Text("ملخص جلسة المراجعة والتسميع", color = p.primary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("نسبة الدقة:", color = p.textMuted)
                        Text("${voiceState.accuracyPercent}%", color = p.success, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("كلمات صحيحة:", color = p.textMuted)
                        Text("${voiceState.matchedKeys.size} / ${voiceState.totalWords}", color = p.textPrimary, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الأخطاء:", color = p.textMuted)
                        Text("${voiceState.sessionMistakes.size}", color = p.danger, fontWeight = FontWeight.Bold)
                    }
                    if (voiceState.sessionMistakes.isNotEmpty()) {
                        Surface(color = p.danger.copy(alpha = 0.08f), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("كلمات تحتاج تثبيت:", style = MaterialTheme.typography.labelMedium, color = p.danger)
                                voiceState.sessionMistakes.take(6).forEach { m ->
                                    Text(
                                        "• آية ${m.ayah}: ${m.expectedWord}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveReviewSession(
                        loadedSurah.number,
                        loadedSurah.name,
                        voiceState.accuracyPercent,
                        voiceState.sessionMistakes.size
                    )
                    showSummaryDialog = false
                }) {
                    Text("حفظ وإتمام المراجعة", color = p.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSummaryDialog = false
                    manualRevealed.clear()
                    voiceTracker.resetSession()
                }) {
                    Text("إعادة التسميع", color = p.accent)
                }
            }
        )
    }

    // Tafsir Bottom Sheet
    tafsirAyah?.let { ayah ->
        val sInfo = loadedSurah
        if (sInfo != null) {
            ModalBottomSheet(
                onDismissRequest = { tafsirAyah = null },
                containerColor = p.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "التفسير الميسّر • ${sInfo.name} (آية ${ayah.numberInSurah})",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.primary
                    )
                    Text(
                        text = QuranRepository.stripLeadingBasmala(sInfo.number, ayah.numberInSurah, ayah.text),
                        style = quranTextStyle(20f),
                        color = p.textPrimary
                    )
                    Surface(color = p.surfaceAlt, shape = RoundedCornerShape(16.dp)) {
                        Text(
                            text = tafsirText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = p.textPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }

    // Bookmark & Note Dialog
    bookmarkTarget?.let { ayah ->
        val sInfo = loadedSurah
        if (sInfo != null) {
            AlertDialog(
                onDismissRequest = { bookmarkTarget = null },
                containerColor = p.surface,
                title = { Text("حفظ الآية وإضافة ملاحظة", color = p.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${sInfo.name} — آية ${ayah.numberInSurah}",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.primary
                        )
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("ملاحظة تدبر أو حفظ (اختياري)") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onSaveBookmark(
                            BookmarkEntry(
                                surah = sInfo.number,
                                ayah = ayah.numberInSurah,
                                surahName = sInfo.name,
                                snippet = ayah.text,
                                note = noteInput.trim()
                            )
                        )
                        bookmarkTarget = null
                    }) {
                        Text("حفظ", color = p.primary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { bookmarkTarget = null }) {
                        Text("إلغاء", color = p.textMuted)
                    }
                }
            )
        }
    }
}
