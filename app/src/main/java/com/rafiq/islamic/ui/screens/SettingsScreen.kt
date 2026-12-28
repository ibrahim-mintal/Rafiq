package com.rafiq.islamic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.local.CityData
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.AppThemeId
import com.rafiq.islamic.data.models.PrayerCalcMethod
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.ui.components.ArchedHeader
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.RafiqPalettes
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import com.rafiq.islamic.ui.theme.quranTextStyle

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    repository: QuranRepository,
    onBack: () -> Unit,
    onSelectTheme: (AppThemeId) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectCalcMethod: (PrayerCalcMethod) -> Unit,
    onSelectReciter: (String) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onChangeDailyGoal: (Int) -> Unit,
    onChangeVoiceEndpoint: (String) -> Unit
) {
    val p = RafiqThemeTokens.palette
    var voiceUrlDraft by remember(prefs.voiceApiEndpoint) { mutableStateOf(prefs.voiceApiEndpoint) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        ArchedHeader {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = p.headerText)
                }
                Column {
                    Text(
                        text = "الإعدادات والمظهر",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                        color = p.headerText
                    )
                    Text(
                        text = "اختر سمتك المفضلة من بين ٤ تصاميم إسلامية",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.headerMuted
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 4-THEME SWITCHER SECTION
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Palette, null, tint = p.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "سمة التطبيق (٤ ثيمات إسلامية)",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.textPrimary
                        )
                    }

                    val rows = AppThemeId.entries.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { themeId ->
                                ThemePreviewCard(
                                    themeId = themeId,
                                    selected = prefs.themeId == themeId,
                                    onClick = { onSelectTheme(themeId) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Quran font preview & slider
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "حجم خط المصحف: ${prefs.quranFontSizeSp.toInt()} sp",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.textPrimary
                        )
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            style = quranTextStyle(prefs.quranFontSizeSp),
                            color = p.primary
                        )
                        Slider(
                            value = prefs.quranFontSizeSp,
                            onValueChange = onChangeFontSize,
                            valueRange = 18f..36f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = p.primary,
                                activeTrackColor = p.primary
                            )
                        )
                    }
                }
            }

            // Daily goal slider
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "الهدف اليومي للقراءة: ${prefs.dailyGoalAyahs} آية",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.textPrimary
                        )
                        Slider(
                            value = prefs.dailyGoalAyahs.toFloat(),
                            onValueChange = { onChangeDailyGoal(it.toInt()) },
                            valueRange = 5f..100f,
                            steps = 18,
                            colors = SliderDefaults.colors(
                                thumbColor = p.accent,
                                activeTrackColor = p.accent
                            )
                        )
                    }
                }
            }

            // City selector
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.LocationCity, null, tint = p.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "المدينة لمواقيت الصلاة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.textPrimary
                            )
                        }
                        CityData.cities.chunked(3).forEach { rowCities ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowCities.forEach { city ->
                                    val selected = prefs.cityId == city.id && prefs.customCityName.isNullOrBlank()
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) p.primary else p.surfaceAlt,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSelectCity(city.id) }
                                    ) {
                                        Text(
                                            text = city.nameAr,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) p.onPrimary else p.textPrimary,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                        )
                                    }
                                }
                                repeat(3 - rowCities.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Calculation Method
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "طريقة حساب مواقيت الصلاة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.textPrimary
                        )
                        PrayerCalcMethod.entries.forEach { method ->
                            val active = prefs.calcMethod == method
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) p.primarySoft else Color.Transparent)
                                    .clickable { onSelectCalcMethod(method) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = method.titleAr,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (active) p.primary else p.textPrimary
                                )
                                if (active) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = p.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Default Reciter
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "القارئ الافتراضي للتلاوة والتحفيظ",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.textPrimary
                        )
                        repository.reciters.forEach { rec ->
                            val active = prefs.reciterId == rec.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) p.primarySoft else Color.Transparent)
                                    .clickable { onSelectReciter(rec.id) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = rec.nameAr,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (active) p.primary else p.textPrimary
                                    )
                                    Text(rec.styleAr, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                                }
                                if (active) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = p.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Pluggable Voice Endpoint (optional future backend)
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, tint = p.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "خادم التسميع الصوتي (اختياري للمطورين)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.textPrimary
                            )
                        }
                        Text(
                            text = "يعمل التسميع حالياً عبر محرك أندرويد المدمج؛ يمكنك لاحقاً ربط واجهة Whisper مخصصة لتدقيق قرآني متقدم.",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted
                        )
                        OutlinedTextField(
                            value = voiceUrlDraft,
                            onValueChange = {
                                voiceUrlDraft = it
                                onChangeVoiceEndpoint(it)
                            },
                            label = { Text("https://your-whisper-endpoint.example") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    themeId: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = RafiqPalettes.forId(themeId)
    val activeUi = RafiqThemeTokens.palette

    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = preview.background,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) activeUi.primary else activeUi.border
        ),
        shadowElevation = if (selected) 5.dp else 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Mini arch header preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(preview.headerBrush)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = themeId.titleAr,
                        style = MaterialTheme.typography.labelLarge,
                        color = preview.headerText
                    )
                    if (selected) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "مختار",
                            tint = preview.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Mini swatches
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(preview.primary, preview.accent, preview.surface, preview.surfaceAlt).forEach { col ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(0.5.dp, preview.border, CircleShape)
                        )
                    }
                }
                Text(
                    text = themeId.badgeAr,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = preview.primary
                )
                Text(
                    text = themeId.descAr,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = preview.textMuted,
                    maxLines = 2
                )
            }
        }
    }
}
