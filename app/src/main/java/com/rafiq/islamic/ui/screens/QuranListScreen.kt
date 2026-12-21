package com.rafiq.islamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.AyahSearchResult
import com.rafiq.islamic.data.models.Surah
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.ui.components.ArchedHeader
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.AmiriFamily
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import com.rafiq.islamic.ui.theme.quranTextStyle

@Composable
fun QuranListScreen(
    repository: QuranRepository,
    prefs: UserPreferences,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int, startInHifz: Boolean) -> Unit,
    onRemoveBookmark: (String) -> Unit
) {
    val p = RafiqThemeTokens.palette
    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Surahs, 1=Search, 2=Bookmarks
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<AyahSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        surahs = repository.getSurahs()
    }

    LaunchedEffect(searchQuery, activeTab) {
        if (activeTab == 1 && searchQuery.trim().length >= 2) {
            isSearching = true
            searchResults = repository.searchAyahs(searchQuery.trim(), limit = 40)
            isSearching = false
        } else if (searchQuery.isBlank()) {
            searchResults = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        ArchedHeader {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "القرآن الكريم",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                            color = p.headerText
                        )
                        Text(
                            text = "١١٤ سورة • متاح كاملاً بدون إنترنت مع التفسير الميسّر",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.headerMuted
                        )
                    }
                    Surface(
                        color = p.accent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable {
                            onOpenSurah(prefs.lastReadSurah, prefs.lastReadAyah, true)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, null, tint = p.onAccent, modifier = Modifier.size(16.dp))
                            Text("تحفيظ", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = p.onAccent)
                        }
                    }
                }

                // Segmented Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.headerStart.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("السور (١١٤)", "بحث في الآيات", "المفضلة (${prefs.bookmarks.size})").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) p.headerText else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { activeTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) p.headerStart else p.headerText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (surahs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = p.primary)
                    Text("جارٍ تحميل المصحف الشريف…", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                }
            }
            return@Column
        }

        when (activeTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Quick Juz Jump
                    item {
                        Text(
                            text = "انتقال سريع إلى الجزء",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.textMuted,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items((1..30).toList()) { juz ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = p.surface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
                                    modifier = Modifier.clickable {
                                        val match = surahs.firstOrNull { s -> s.ayahs.any { it.juz == juz } }
                                        val ayahNum = match?.ayahs?.firstOrNull { it.juz == juz }?.numberInSurah ?: 1
                                        if (match != null) onOpenSurah(match.number, ayahNum, false)
                                    }
                                ) {
                                    Text(
                                        text = "جزء $juz",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = p.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(surahs, key = { it.number }) { surah ->
                        val isMemorized = prefs.hifzCompletedSurahs.contains(surah.number)
                        val isLastRead = prefs.lastReadSurah == surah.number
                        RafiqCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (isLastRead) p.primary.copy(alpha = 0.5f) else p.border,
                            onClick = { onOpenSurah(surah.number, if (isLastRead) prefs.lastReadAyah else 1, false) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isMemorized) p.primary else p.primarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = surah.number.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isMemorized) p.onPrimary else p.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = surah.name,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = AmiriFamily,
                                                fontSize = 19.sp
                                            ),
                                            color = p.textPrimary
                                        )
                                        if (isMemorized) {
                                            Icon(Icons.Rounded.CheckCircle, "محفوظة", tint = p.success, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = "${surah.revelationTypeAr} • ${surah.ayahs.size} آية • ص ${surah.ayahs.first().page}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textMuted
                                    )
                                }
                                Text(
                                    text = if (isLastRead) "أكمل" else "اقرأ",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = p.accent
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("ابحث في آيات القرآن بدون تشكيل (مثال: الصبر، الحمد)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = p.primary) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.primary,
                            unfocusedBorderColor = p.border,
                            focusedContainerColor = p.surface,
                            unfocusedContainerColor = p.surface
                        )
                    )

                    if (isSearching) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = p.primary)
                        }
                    } else if (searchQuery.trim().length < 2) {
                        Text(
                            text = "اكتب كلمتين أو حرفين على الأقل للبحث الفوري في جميع آيات المصحف (٦٢٣٦ آية).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted
                        )
                    } else if (searchResults.isEmpty()) {
                        Text(
                            text = "لا توجد نتائج مطابقة لـ «$searchQuery»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(searchResults) { r ->
                                RafiqCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenSurah(r.surahNumber, r.ayahNumber, false) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${r.surahName} • آية ${r.ayahNumber}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.primary
                                        )
                                        Text(
                                            text = r.text,
                                            style = quranTextStyle(19f),
                                            color = p.textPrimary,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (prefs.bookmarks.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Bookmark, null, tint = p.textMuted, modifier = Modifier.size(40.dp))
                            Text(
                                text = "لا توجد فواصل أو ملاحظات محفوظة بعد",
                                style = MaterialTheme.typography.titleMedium,
                                color = p.textPrimary
                            )
                            Text(
                                text = "اضغط على أيقونة الحفظ بجانب أي آية داخل المصحف لإضافتها هنا.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.textMuted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(prefs.bookmarks, key = { it.key }) { b ->
                            RafiqCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenSurah(b.surah, b.ayah, false) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${b.surahName} • آية ${b.ayah}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.primary
                                        )
                                        IconButton(
                                            onClick = { onRemoveBookmark(b.key) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, "حذف", tint = p.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(
                                        text = b.snippet,
                                        style = quranTextStyle(18f),
                                        color = p.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (b.note.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Surface(
                                            color = p.accentSoft,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "ملاحظة: ${b.note}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = p.textPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
    }
}
