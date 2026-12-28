package com.rafiq.islamic.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.local.AdhkarData
import com.rafiq.islamic.data.models.AdhkarCategory
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.ui.components.ArchedHeader
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import com.rafiq.islamic.ui.theme.dhikrTextStyle

@Composable
fun AdhkarScreen(
    prefs: UserPreferences,
    onUpdateDoneCount: (id: String, doneCount: Int) -> Unit,
    onResetCategory: (ids: List<String>) -> Unit
) {
    val p = RafiqThemeTokens.palette
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf(AdhkarCategory.MORNING) }
    val list = AdhkarData.byCategory(selectedCategory)
    val doneMap = prefs.adhkarDoneToday
    val doneCount = list.count { (doneMap[it.id] ?: 0) >= it.count }
    val progress = doneCount.toFloat() / list.size.coerceAtLeast(1)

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
                            text = "الأذكار اليومية",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                            color = p.headerText
                        )
                        Text(
                            text = "أنجزت $doneCount من ${list.size} • اضغط على الذكر للعدّ",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.headerMuted
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable {
                            onResetCategory(list.map { it.id })
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = p.headerText, modifier = Modifier.size(15.dp))
                            Text("إعادة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = p.headerText)
                        }
                    }
                }

                // Category tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.headerStart.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AdhkarCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) p.headerText else Color.Transparent)
                                .clickable { selectedCategory = cat }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.titleAr.replace("أذكار ", ""),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) p.headerStart else p.headerText,
                                maxLines = 1
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = p.accent,
                    trackColor = Color.White.copy(alpha = 0.18f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(list, key = { it.id }) { item ->
                val doneSoFar = (doneMap[item.id] ?: 0).coerceIn(0, item.count)
                val rem = (item.count - doneSoFar).coerceAtLeast(0)
                val done = rem == 0
                RafiqCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = if (done) p.primarySoft else p.surface,
                    borderColor = if (done) p.primary.copy(alpha = 0.6f) else p.border,
                    onClick = {
                        if (rem > 0) {
                            onUpdateDoneCount(item.id, doneSoFar + 1)
                            haptic.performHapticFeedback(
                                if (rem == 1) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (done) p.primary else p.accent
                            )
                            IconButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${item.title}\n\n${item.text}\n\n— تطبيق رفيق")
                                    }
                                    context.startActivity(Intent.createChooser(share, "مشاركة الذكر"))
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Share, "مشاركة", tint = p.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = item.text,
                            style = dhikrTextStyle(19.sp),
                            color = p.textPrimary
                        )

                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (done) p.primary else p.accentSoft,
                                border = BorderStroke(1.dp, if (done) p.primary else p.accent.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (done) {
                                        Icon(Icons.Rounded.Check, null, tint = p.onPrimary, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "تمّ",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = p.onPrimary
                                        )
                                    } else {
                                        Text(
                                            text = "$rem / ${item.count}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = p.accent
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
