package com.rafiq.islamic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.rafiq.islamic.audio.AndroidSpeechRecitationTracker
import com.rafiq.islamic.audio.AudioPlaybackState
import com.rafiq.islamic.audio.PlaybackKind
import com.rafiq.islamic.audio.RafiqAudioController
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.Ayah
import com.rafiq.islamic.data.models.BookmarkEntry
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
    onMarkMistake: () -> Unit
) {
    val p = RafiqThemeTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var surah by remember { mutableStateOf<Surah?>(null) }
    var hifzMode by remember { mutableStateOf(startInHifz) }
    val revealedMap = remember { mutableStateMapOf<String, Boolean>() }

    var tafsirAyah by remember { mutableStateOf<Ayah?>(null) }
    var tafsirText by remember { mutableStateOf("") }
    var bookmarkTarget by remember { mutableStateOf<Ayah?>(null) }
    var noteInput by remember { mutableStateOf("") }
    var voiceTargetAyah by remember { mutableStateOf<Ayah?>(null) }

    val voiceTracker = remember { AndroidSpeechRecitationTracker(context) }
    val voiceState by voiceTracker.state.collectAsState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = voiceTargetAyah
        if (granted && target != null) {
            voiceTracker.startListening(target.text)
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceTracker.release() }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(surahNumber) {
        val loaded = repository.getSurah(surahNumber)
        surah = loaded
        if (loaded != null) {
            onRecordRead(surahNumber, initialAyah)
            if (initialAyah > 1 && !prefs.continuousMushafMode) {
                listState.scrollToItem((initialAyah - 1).coerceAtLeast(0))
            }
        }
    }

    val loadedSurah = surah
    val reciter = repository.getReciterById(prefs.reciterId)
    val isMemorized = prefs.hifzCompletedSurahs.contains(surahNumber)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        // Top App Bar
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    text = "${loadedSurah.revelationTypeAr} • ${loadedSurah.ayahs.size} آية • جزء ${loadedSurah.ayahs.first().juz}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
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

                // Controls row: Hifz toggle, View mode, Repeat count
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hifzMode) p.primary else p.primarySoft,
                        modifier = Modifier.clickable {
                            hifzMode = !hifzMode
                            revealedMap.clear()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (hifzMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = if (hifzMode) p.onPrimary else p.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (hifzMode) "وضع الحفظ مفعّل" else "وضع الحفظ",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (hifzMode) p.onPrimary else p.primary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.surfaceAlt,
                        modifier = Modifier.clickable { onToggleContinuousMode(!prefs.continuousMushafMode) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = p.textPrimary, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (prefs.continuousMushafMode) "بطاقات" else "مصحف متصل",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.textPrimary
                            )
                        }
                    }

                    val nextRepeat = when (audioState.repeatPerAyah) {
                        1 -> 3
                        3 -> 5
                        5 -> -1
                        else -> 1
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.accentSoft,
                        modifier = Modifier.clickable { audioController.setRepeatPerAyah(nextRepeat) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Repeat, null, tint = p.accent, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (audioState.repeatPerAyah == -1) "∞" else "${audioState.repeatPerAyah}×",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.accent
                            )
                        }
                    }
                }

                if (hifzMode) {
                    Text(
                        text = "اضغط على أي كلمة مخفية لإظهارها • عدد الأخطاء المسجّلة: ${prefs.hifzMistakesCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.accent,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }

        if (loadedSurah == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = p.primary)
            }
            return@Column
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Basmala header (except Surah At-Tawbah 9)
            if (loadedSurah.number != 9 && loadedSurah.number != 1) {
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

            if (prefs.continuousMushafMode && !hifzMode) {
                item {
                    RafiqCard(modifier = Modifier.fillMaxWidth()) {
                        val combined = buildString {
                            loadedSurah.ayahs.forEach { a ->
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
                items(loadedSurah.ayahs, key = { it.numberInSurah }) { ayah ->
                    val cleanedText = QuranRepository.stripLeadingBasmala(loadedSurah.number, ayah.numberInSurah, ayah.text)
                    val isPlayingThis = audioState.kind == PlaybackKind.QURAN_AYAH &&
                        audioState.activeSurah == loadedSurah.number &&
                        audioState.activeAyah == ayah.numberInSurah
                    val isBookmarked = prefs.bookmarks.any { it.key == "${loadedSurah.number}:${ayah.numberInSurah}" }

                    RafiqCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isPlayingThis) p.primary else p.border,
                        backgroundColor = if (isPlayingThis) p.primarySoft.copy(alpha = 0.55f) else p.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (hifzMode) {
                                val words = cleanedText.split(" ").filter { it.isNotBlank() }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    words.forEachIndexed { wi, word ->
                                        val wKey = "${ayah.numberInSurah}-$wi"
                                        val revealed = revealedMap[wKey] == true
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (revealed) Color.Transparent else p.surfaceAlt)
                                                .border(
                                                    width = if (revealed) 0.dp else 1.dp,
                                                    color = if (revealed) Color.Transparent else p.accent.copy(alpha = 0.55f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable { revealedMap[wKey] = !revealed }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = word,
                                                style = quranTextStyle(prefs.quranFontSizeSp),
                                                color = if (revealed) p.textPrimary else Color.Transparent
                                            )
                                        }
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

                            // Action bar per ayah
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
                                                    totalAyahs = loadedSurah.ayahs.size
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

                                    IconButton(
                                        onClick = {
                                            voiceTargetAyah = ayah
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Mic, "تسميع صوتي", tint = p.accent, modifier = Modifier.size(18.dp))
                                    }

                                    if (hifzMode) {
                                        IconButton(onClick = onMarkMistake, modifier = Modifier.size(34.dp)) {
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
                                        Icon(Icons.Rounded.MenuBook, "التفسير", tint = p.textMuted, modifier = Modifier.size(18.dp))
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
    }

    // Tafsir Bottom Sheet
    tafsirAyah?.let { ayah ->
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
                    text = "التفسير الميسّر • ${loadedSurah?.name} (آية ${ayah.numberInSurah})",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.primary
                )
                Text(
                    text = QuranRepository.stripLeadingBasmala(loadedSurah?.number ?: 1, ayah.numberInSurah, ayah.text),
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

    // Bookmark & Note Dialog
    bookmarkTarget?.let { ayah ->
        AlertDialog(
            onDismissRequest = { bookmarkTarget = null },
            containerColor = p.surface,
            title = { Text("حفظ الآية وإضافة ملاحظة", color = p.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${loadedSurah?.name} — آية ${ayah.numberInSurah}",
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
                            surah = loadedSurah?.number ?: 1,
                            ayah = ayah.numberInSurah,
                            surahName = loadedSurah?.name.orEmpty(),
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

    // Voice Follow-Along Sheet
    voiceTargetAyah?.let { ayah ->
        ModalBottomSheet(
            onDismissRequest = {
                voiceTracker.stopListening()
                voiceTargetAyah = null
            },
            containerColor = p.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "التسميع الصوتي (نموذج تجريبي قابل للربط)",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.primary
                )
                Text(
                    text = ayah.text,
                    style = quranTextStyle(21f),
                    color = p.textPrimary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = p.surfaceAlt,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(voiceState.statusMessage, style = MaterialTheme.typography.labelLarge, color = p.textPrimary)
                        if (voiceState.transcript.isNotBlank()) {
                            Text("ما تم سماعه: ${voiceState.transcript}", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (voiceState.isListening) p.danger else p.primary,
                    modifier = Modifier
                        .size(68.dp)
                        .clickable {
                            if (voiceState.isListening) {
                                voiceTracker.stopListening()
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    voiceTracker.startListening(ayah.text)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (voiceState.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "بدء التسميع",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = "ملاحظة: يعتمد حالياً على محرك التعرف الصوتي العربي في أندرويد؛ ويمكنك ربط خادم Whisper مخصص من الإعدادات لاحقاً.",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
