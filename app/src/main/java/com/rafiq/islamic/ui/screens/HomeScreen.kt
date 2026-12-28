package com.rafiq.islamic.ui.screens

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
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.models.PrayerKey
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.data.prayer.PrayerCalculator
import com.rafiq.islamic.ui.components.AnimatedEqualizerBars
import com.rafiq.islamic.ui.components.ArchedHeader
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import com.rafiq.islamic.ui.theme.dhikrTextStyle
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    prefs: UserPreferences,
    lastSurahName: String,
    isRadioPlaying: Boolean,
    onToggleAthan: (PrayerKey, Boolean) -> Unit,
    onOpenQuran: () -> Unit,
    onContinueReading: (Int, Int, Boolean) -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenPrayers: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemePicker: () -> Unit = onOpenSettings
) {
    val p = RafiqThemeTokens.palette
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val schedule = remember(prefs.cityId, prefs.customLat, prefs.customLon, prefs.calcMethod, nowMillis / 60_000L) {
        PrayerCalculator.calculateToday(prefs, nowMillis)
    }
    val countdown = PrayerCalculator.formatCountdown(schedule.nextPrayerTimeMillis, nowMillis)
    val hijriDate = remember { PrayerCalculator.todayHijriAr() }
    val gregorianDate = remember { PrayerCalculator.todayGregorianAr() }
    val fardEntries = schedule.entries.filter { it.key.isFard }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ArchedHeader {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Top bar with Brand + City + Theme/Settings buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "رَفِيق",
                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                                    color = p.headerText
                                )
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Text(
                                        text = schedule.locationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.headerText,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$hijriDate • $gregorianDate",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.headerMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = onOpenThemePicker,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "تغيير السمة",
                                    tint = p.headerText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "الإعدادات",
                                    tint = p.headerText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Next Prayer Countdown Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPrayers() },
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "الصلاة القادمة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.headerMuted
                                )
                                Text(
                                    text = "${schedule.nextPrayerName} • ${schedule.nextPrayerFormatted}",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                                    color = p.headerText
                                )
                                Text(
                                    text = "متبقي $countdown • الأذان ${if (prefs.athanEnabled[schedule.nextPrayerKey] != false) "مفعّل" else "مكتوم"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.accent
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(p.accent)
                                    .clickable { onOpenPrayers() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = "القبلة",
                                    tint = p.onAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "القبلة",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = p.onAccent
                                )
                            }
                        }
                    }

                    // 5 Prayer Strip with Quick Athan Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fardEntries.forEach { entry ->
                            val enabled = prefs.athanEnabled[entry.key] ?: true
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (entry.isNext) Color.White.copy(alpha = 0.22f)
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                    .border(
                                        width = if (entry.isNext) 1.dp else 0.dp,
                                        color = if (entry.isNext) p.accent else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onToggleAthan(entry.key, !enabled) }
                                    .padding(vertical = 8.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = entry.key.nameAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = p.headerText,
                                    maxLines = 1
                                )
                                Text(
                                    text = entry.formattedTime.replace(" ص", "").replace(" م", ""),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = p.headerMuted,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = if (enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = "تبديل الأذان",
                                    tint = if (enabled) p.accent else p.headerMuted.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Services Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "الوصول السريع",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickServiceTile(Icons.Rounded.Book, "المصحف", Modifier.weight(1f), onOpenQuran)
                    QuickServiceTile(
                        Icons.Rounded.Mic, "التحفيظ", Modifier.weight(1f)
                    ) { onContinueReading(prefs.lastReadSurah, prefs.lastReadAyah, true) }
                    QuickServiceTile(Icons.Rounded.WbSunny, "الأذكار", Modifier.weight(1f), onOpenAdhkar)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickServiceTile(Icons.Rounded.Grain, "المسبحة", Modifier.weight(1f), onOpenTasbih)
                    QuickServiceTile(Icons.Rounded.Schedule, "المواقيت والقبلة", Modifier.weight(1f), onOpenPrayers)
                    QuickServiceTile(Icons.Rounded.Radio, "الإذاعات", Modifier.weight(1f), onOpenRadio)
                }
            }
        }

        // Daily Goal, Last Read & Streak Card
        item {
            val goalRatio = (prefs.todayReadAyahs.toFloat() / prefs.dailyGoalAyahs.coerceAtLeast(1)).coerceIn(0f, 1f)
            RafiqCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                onClick = { onContinueReading(prefs.lastReadSurah, prefs.lastReadAyah, false) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ورد اليوم • سلسلة ${prefs.streakDays} يوم • حفظ ${prefs.hifzCompletedSurahs.size} سورة",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.accent
                            )
                        }
                        Text(
                            text = "$lastSurahName — آية ${prefs.lastReadAyah}",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { goalRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = p.primary,
                            trackColor = p.surfaceAlt
                        )
                        Text(
                            text = "قرأت ${prefs.todayReadAyahs} من ${prefs.dailyGoalAyahs} آية اليوم (${(goalRatio * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.primary
                    ) {
                        Text(
                            text = "أكمل",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.onPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Daily Verse / Reflection Card
        item {
            RafiqCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                backgroundColor = p.accentSoft,
                borderColor = p.accent.copy(alpha = 0.35f),
                onClick = onOpenAdhkar
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "آية وطمأنينة",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = p.accent
                    )
                    Text(
                        text = "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
                        style = dhikrTextStyle(21.sp),
                        color = p.textPrimary
                    )
                    Text(
                        text = "سورة الرعد • آية ٢٨ — افتح أذكار الصباح والمساء",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted
                    )
                }
            }
        }

        // Live Islamic Radio Banner
        item {
            RafiqCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                backgroundColor = p.surfaceAlt,
                onClick = onOpenRadio
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.primarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الإذاعات الإسلامية المباشرة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.textPrimary
                        )
                        Text(
                            text = "القرآن الكريم • الحصري • المنشاوي • أذكار وتفسير",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedEqualizerBars(isPlaying = isRadioPlaying, height = 18.dp)
                }
            }
        }
    }
}

@Composable
private fun QuickServiceTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = RafiqThemeTokens.palette
    RafiqCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(p.primarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = p.primary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = p.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
