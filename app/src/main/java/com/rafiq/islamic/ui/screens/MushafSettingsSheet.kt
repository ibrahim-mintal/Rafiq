package com.rafiq.islamic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.MushafViewMode
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.ui.theme.AmiriFamily
import com.rafiq.islamic.ui.theme.RafiqThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafSettingsSheet(
    prefs: UserPreferences,
    repository: QuranRepository,
    initialTab: Int = 0, // 0 = هيئة المصحف, 1 = التلاوة والتسميع
    onDismiss: () -> Unit,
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
    var tab by remember { mutableIntStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = p.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Segmented Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.surfaceAlt)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("هيئة المصحف", "التلاوة والتسميع").forEachIndexed { idx, label ->
                    val selected = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) p.primary else Color.Transparent)
                            .clickable { tab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) p.onPrimary else p.textMuted
                        )
                    }
                }
            }

            if (tab == 0) {
                Text(
                    text = "اختر وضع القراءة",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textPrimary
                )

                MushafViewMode.entries.forEach { mode ->
                    val selected = prefs.mushafViewMode == mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectViewMode(mode) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) p.primarySoft else p.background,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) p.primary else p.border
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) p.primary else p.surfaceAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (mode == MushafViewMode.MUSHAF_15_LINES) {
                                        Icons.AutoMirrored.Rounded.MenuBook
                                    } else {
                                        Icons.Rounded.FormatAlignRight
                                    },
                                    contentDescription = null,
                                    tint = if (selected) p.onPrimary else p.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.titleAr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = p.textPrimary
                                )
                                Text(
                                    text = mode.subtitleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = p.primary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                // Live Preview Box matching the user's screenshot aesthetic
                Text(
                    text = "معاينة",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.textMuted
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = p.background,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (prefs.mushafViewMode == MushafViewMode.MUSHAF_15_LINES) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.2.dp, p.accent, RoundedCornerShape(10.dp))
                                    .background(p.primarySoft.copy(alpha = 0.6f))
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "سُورَةُ التِّينِ",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = AmiriFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                                    color = p.primary
                                )
                            }
                            Text(
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFamily, fontSize = 16.sp),
                                color = p.textPrimary
                            )
                            Text(
                                text = "وَٱلتِّينِ وَٱلزَّيْتُونِ ﴿١﴾ وَطُورِ سِينِينَ ﴿٢﴾ وَهَٰذَا ٱلْبَلَدِ ٱلْأَمِينِ ﴿٣﴾",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFamily, fontSize = 15.sp),
                                color = p.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "وَٱلتِّينِ وَٱلزَّيْتُونِ ﴿١﴾",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFamily, fontSize = 21.sp),
                                color = p.textPrimary
                            )
                            Text(
                                text = "بطاقات قراءة مريحة مع زر التفسير الميسّر والاستماع والملاحظات لكل آية.",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Recitation Settings (matching Screenshot 3)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.accentSoft,
                    border = BorderStroke(1.dp, p.accent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(p.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, tint = p.onPrimary, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = "في وضع المراجعة تظهر صفحة المصحف فارغة، ويُكتب فقط الكلام الصحيح أثناء التلاوة. عند الخطأ يضيء الموضع بالأحمر مع صوت تنبيهي ويتوقف التقدم.",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.textPrimary
                        )
                    }
                }

                Text("اكتشاف الأخطاء", style = MaterialTheme.typography.labelLarge, color = p.textMuted)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.background,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column {
                        RecitationToggleRow(
                            icon = Icons.Rounded.ErrorOutline,
                            title = "كشف الأخطاء",
                            subtitle = "مقارنة الكلام المنطوق بكلمات الصفحة الصحيحة",
                            checked = prefs.detectMistakes,
                            onChange = { onUpdateRecitationSettings(it, null, null, null, null) }
                        )
                        HorizontalDivider(color = p.border, thickness = 0.6.dp)
                        RecitationToggleRow(
                            icon = Icons.Rounded.VolumeUp,
                            title = "صوت تنبيهي واهتزاز عند الخطأ",
                            subtitle = "إصدار نغمة تنبيه واضحة واهتزاز فور نطق كلمة خاطئة",
                            checked = prefs.beepOnMistake,
                            onChange = { onUpdateRecitationSettings(null, it, null, null, null) }
                        )
                        HorizontalDivider(color = p.border, thickness = 0.6.dp)
                        RecitationToggleRow(
                            icon = Icons.Rounded.PauseCircle,
                            title = "لا تكمل حتى يتم تصحيح الخطأ",
                            subtitle = "يتوقف رفيق عن الكتابة ولا ينتقل للكلمة التالية حتى تُقرأ صحيحة",
                            checked = prefs.stopOnMistake,
                            onChange = { onUpdateRecitationSettings(null, null, it, null, null) }
                        )
                        HorizontalDivider(color = p.border, thickness = 0.6.dp)
                        RecitationToggleRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = "كشف أخطاء التشكيل",
                            subtitle = "ميزة متقدمة تتطلب ربط خادم Whisper/ASR قرآني مخصص (محرك أندرويد المدمج لا يُخرج التشكيل)",
                            checked = prefs.detectTashkeel,
                            onChange = { onUpdateRecitationSettings(null, null, null, it, null) }
                        )
                    }
                }

                Text("جلسات التسميع", style = MaterialTheme.typography.labelLarge, color = p.textMuted)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.background,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    RecitationToggleRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = "جلسات قابلة للتكملة",
                        subtitle = "حفظ الكلمات الصحيحة التي سمّعتها في الصفحة لإكمالها لاحقاً",
                        checked = prefs.resumableSession,
                        onChange = { onUpdateRecitationSettings(null, null, null, null, it) }
                    )
                }

                Text("القارئ للاستماع والتصحيح", style = MaterialTheme.typography.labelLarge, color = p.textMuted)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.background,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Column {
                        repository.reciters.forEachIndexed { idx, rec ->
                            val active = prefs.reciterId == rec.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectReciter(rec.id) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        rec.nameAr,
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
                            if (idx < repository.reciters.lastIndex) {
                                HorizontalDivider(color = p.border, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecitationToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val p = RafiqThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = p.primary, modifier = Modifier.size(21.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = p.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onPrimary,
                checkedTrackColor = p.primary
            )
        )
    }
}
