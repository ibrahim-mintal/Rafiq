package com.rafiq.islamic.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.local.AdhkarData
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.ui.components.ArchedHeader
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import com.rafiq.islamic.ui.theme.dhikrTextStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(
    prefs: UserPreferences,
    onIncrementTotal: () -> Unit,
    onAddCustomDhikr: (String) -> Unit
) {
    val p = RafiqThemeTokens.palette
    val haptic = LocalHapticFeedback.current

    val allDhikr = remember(prefs.customDhikrList) {
        AdhkarData.tasbihPresets.map { it.text to it.meaning } +
            prefs.customDhikrList.map { it to "ذكر مخصص" }
    }

    var selectedIndex by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(0) }
    var rounds by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(33) } // 0 = unlimited
    var showAddDialog by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }

    val (dhikrText, dhikrMeaning) = allDhikr.getOrElse(selectedIndex) { allDhikr.first() }
    val rawProgress = if (target == 0) (count % 33) / 33f else (count.toFloat() / target).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(rawProgress, tween(220), label = "tasbihRing")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        ArchedHeader {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "المسبحة الإلكترونية",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                        color = p.headerText
                    )
                    Text(
                        text = "اليوم: ${prefs.tasbihTodayCount} • الإجمالي: ${prefs.tasbihTotalAllTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.headerMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { showAddDialog = true }
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "إضافة ذكر",
                            tint = p.headerText,
                            modifier = Modifier.padding(8.dp).size(19.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable {
                            count = 0
                            rounds = 0
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "تصفير",
                            tint = p.headerText,
                            modifier = Modifier.padding(8.dp).size(19.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Dhikr preset chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allDhikr.forEachIndexed { idx, (label, _) ->
                    val selected = idx == selectedIndex
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (selected) p.primary else p.surface,
                        border = BorderStroke(1.dp, if (selected) p.primary else p.border),
                        modifier = Modifier.clickable {
                            selectedIndex = idx
                            count = 0
                            rounds = 0
                        }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) p.onPrimary else p.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Active Dhikr display
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = dhikrText,
                    style = dhikrTextStyle(26.sp).copy(fontWeight = FontWeight.Bold),
                    color = p.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = dhikrMeaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textMuted
                )
            }

            // Main Interactive Counter Ring
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape, ambientColor = p.primary.copy(alpha = 0.2f))
                    .clip(CircleShape)
                    .background(p.surface)
                    .clickable {
                        onIncrementTotal()
                        if (target > 0 && count + 1 >= target) {
                            count = 0
                            rounds += 1
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else {
                            count += 1
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = p.surfaceAlt,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = p.primary,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 54.sp, fontWeight = FontWeight.Bold),
                        color = p.textPrimary
                    )
                    Text(
                        text = if (target == 0) "عدّ مفتوح" else "من $target",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = p.accent
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "اضغط للتسبيح",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted
                    )
                }
            }

            // Target selector
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(33 to "33", 99 to "99", 100 to "100", 0 to "∞ مفتوح").forEach { (valTarget, label) ->
                    val active = target == valTarget
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) p.accentSoft else p.surface,
                        border = BorderStroke(1.dp, if (active) p.accent else p.border),
                        modifier = Modifier.clickable {
                            target = valTarget
                            count = 0
                        }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) p.accent else p.textMuted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            // Session Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TasbihStatCard("الجولات المكتملة", rounds.toString(), Modifier.weight(1f))
                TasbihStatCard("تسبيح اليوم", prefs.tasbihTodayCount.toString(), Modifier.weight(1f))
                TasbihStatCard("الإجمالي", prefs.tasbihTotalAllTime.toString(), Modifier.weight(1f))
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = p.surface,
            title = { Text("إضافة ذكر مخصص", color = p.textPrimary) },
            text = {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it },
                    label = { Text("اكتب الذكر أو الدعاء") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (customInput.isNotBlank()) {
                        onAddCustomDhikr(customInput)
                        customInput = ""
                    }
                    showAddDialog = false
                }) {
                    Text("إضافة", color = p.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء", color = p.textMuted)
                }
            }
        )
    }
}

@Composable
private fun TasbihStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val p = RafiqThemeTokens.palette
    RafiqCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = p.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
