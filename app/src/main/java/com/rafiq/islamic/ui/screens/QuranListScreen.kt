package com.rafiq.islamic.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.AyahSearchResult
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
    onRemoveBookmark: (String) -> Unit,
    onClearMistakesForSurah: (Int) -> Unit
) {
    val p = RafiqThemeTokens.palette
    val surahs by repository.surahsFlow.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) } // 0=Surahs, 1=Review/Hifz, 2=Search, 3=Bookmarks
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<AyahSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (surahs.isEmpty()) repository.getSurahs()
    }

    LaunchedEffect(searchQuery, activeTab) {
        if (activeTab == 2 && searchQuery.trim().length >= 2) {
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "القرآن الكريم",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                            color = p.headerText
                        )
                        Text(
                            text = "١١٤ سورة • قراءة، تفسير، ومراجعة بالتسميع",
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
                            Text(
                                "ابدأ التسميع",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = p.onAccent
                            )
                        }
                    }
                }

                // Segmented 4-tab bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.headerStart.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("السور", "المراجعة", "بحث", "المفضلة").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) p.headerText else Color.Transparent)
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = p.primary)
                    Text("جارٍ تحميل المصحف الشريف…", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                }
            }
            return@Column
        }

        when (activeTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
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
                                    border = BorderStroke(1.dp, p.border),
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
                            borderColor = if (isLastRead) p.primary.copy(alpha = 0.55f) else p.border,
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
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = p.accentSoft,
                                    modifier = Modifier.clickable {
                                        onOpenSurah(surah.number, 1, true)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Mic, null, tint = p.accent, modifier = Modifier.size(14.dp))
                                        Text(
                                            "تسميع",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = p.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val avgAcc = if (prefs.hifzReviews.isEmpty()) 0
                else prefs.hifzReviews.map { it.lastAccuracy }.average().toInt()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Summary Metrics
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReviewStatPill("سور محفوظة", "${prefs.hifzCompletedSurahs.size}", p.success, Modifier.weight(1f))
                            ReviewStatPill("مراجعات", "${prefs.hifzReviews.sumOf { it.reviewCount }}", p.primary, Modifier.weight(1f))
                            ReviewStatPill("الدقة", if (prefs.hifzReviews.isEmpty()) "—" else "$avgAcc%", p.accent, Modifier.weight(1f))
                            ReviewStatPill("أخطاء", "${prefs.hifzMistakesLog.size}", p.danger, Modifier.weight(1f))
                        }
                    }

                    // Quick Launch Hero Card
                    item {
                        val lastSurah = surahs.firstOrNull { it.number == prefs.lastReadSurah } ?: surahs.first()
                        RafiqCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = p.primarySoft,
                            borderColor = p.primary.copy(alpha = 0.4f),
                            onClick = { onOpenSurah(lastSurah.number, 1, true) }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(p.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Mic, null, tint = p.onPrimary, modifier = Modifier.size(24.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "جلسة تسميع ومراجعة مباشرة",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = p.primary
                                    )
                                    Text(
                                        text = "أكمل ${lastSurah.name} • إخفاء الكلمات والتسميع الصوتي المتواصل مع تتبّع الأخطاء",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textPrimary
                                    )
                                }
                                Icon(Icons.Rounded.PlayArrow, null, tint = p.primary, modifier = Modifier.size(24.dp))
                            }
                        }
                    }

                    // Popular Quick Practice Surahs (Juz Amma + Fatiha + Mulk)
                    item {
                        Text(
                            text = "اختبارات مراجعة سريعة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        val quickNums = listOf(1, 67, 78, 93, 97, 108, 112, 113, 114)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickNums) { sNum ->
                                val s = surahs.firstOrNull { it.number == sNum } ?: return@items
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = p.surface,
                                    border = BorderStroke(1.dp, p.border),
                                    modifier = Modifier.clickable { onOpenSurah(s.number, 1, true) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = s.name.replace("سُورَةُ ", ""),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = AmiriFamily, fontSize = 17.sp),
                                            color = p.textPrimary
                                        )
                                        Text(
                                            text = "${s.ayahs.size} آية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.accent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Review History
                    if (prefs.hifzReviews.isNotEmpty()) {
                        item {
                            Text(
                                text = "سجل المراجعات السابقة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.textPrimary
                            )
                        }
                        items(prefs.hifzReviews, key = { it.surah }) { rev ->
                            val badgeColor = when {
                                rev.lastAccuracy >= 90 -> p.success
                                rev.lastAccuracy >= 70 -> p.accent
                                else -> p.danger
                            }
                            val badgeText = when {
                                rev.lastAccuracy >= 90 -> "متقن"
                                rev.lastAccuracy >= 70 -> "جيد"
                                else -> "يحتاج مراجعة"
                            }
                            RafiqCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenSurah(rev.surah, 1, true) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = rev.surahName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = AmiriFamily, fontSize = 18.sp),
                                            color = p.textPrimary
                                        )
                                        Text(
                                            text = "عدد المراجعات: ${rev.reviewCount} • آخر دقة: ${rev.lastAccuracy}% • الأعلى: ${rev.bestAccuracy}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.textMuted
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mistakes Log
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سجل الأخطاء للتكرار والمراجعة (${prefs.hifzMistakesLog.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.textPrimary
                            )
                        }
                    }

                    if (prefs.hifzMistakesLog.isEmpty()) {
                        item {
                            RafiqCard(modifier = Modifier.fillMaxWidth(), backgroundColor = p.surfaceAlt) {
                                Text(
                                    text = "لا توجد أخطاء مسجّلة بعد — عند بدء جلسة التسميع الصوتي ستظهر الكلمات التي تحتاج مراجعة هنا لتعود إليها بضغطة واحدة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.textMuted,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(prefs.hifzMistakesLog.take(25)) { m ->
                            RafiqCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = p.danger.copy(alpha = 0.35f),
                                onClick = { onOpenSurah(m.surah, m.ayah, true) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, null, tint = p.danger, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${m.surahName} — آية ${m.ayah}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.textPrimary
                                        )
                                        Text(
                                            text = "الكلمة: ${m.expectedWord}" + if (m.spokenWord.isNotBlank()) "  •  المسموع: ${m.spokenWord}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.textMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { onClearMistakesForSurah(m.surah) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, "مسح أخطاء السورة", tint = p.textMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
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
                            modifier = Modifier.weight(1f),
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

            3 -> {
                if (prefs.bookmarks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Bookmark, null, tint = p.textMuted, modifier = Modifier.size(40.dp))
                            Text(
                                text = "لا توجد فواصل أو ملاحظات محفوظة بعد",
                                style = MaterialTheme.typography.titleMedium,
                                color = p.textPrimary
                            )
                            Text(
                                text = "اضغط على أيقونة الحفظ بجانب أي آية داخل المصحف لإضافتها هنا.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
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

@Composable
private fun ReviewStatPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val p = RafiqThemeTokens.palette
    RafiqCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = p.textMuted,
                maxLines = 1
            )
        }
    }
}
