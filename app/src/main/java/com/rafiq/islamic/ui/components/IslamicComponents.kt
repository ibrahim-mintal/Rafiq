package com.rafiq.islamic.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.audio.AudioPlaybackState
import com.rafiq.islamic.audio.PlaybackKind
import com.rafiq.islamic.ui.theme.RafiqThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun IslamicGeometricBackground(
    modifier: Modifier = Modifier,
    color: Color = RafiqThemeTokens.palette.patternTint,
    alpha: Float = 0.12f,
    cellSizeDp: Dp = 56.dp
) {
    Canvas(modifier = modifier.clip(androidx.compose.ui.graphics.RectangleShape)) {
        val step = cellSizeDp.toPx()
        val stroke = Stroke(width = 1.2.dp.toPx())
        val outerR = step * 0.42f
        val innerR = step * 0.2f

        var y = step / 2f
        while (y < size.height + step) {
            var x = step / 2f
            while (x < size.width + step) {
                val path = Path()
                for (i in 0 until 16) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val angle = (i * PI / 8.0).toFloat()
                    val px = x + r * cos(angle)
                    val py = y + r * sin(angle)
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, color = color.copy(alpha = alpha), style = stroke)
                drawCircle(
                    color = color.copy(alpha = alpha * 0.7f),
                    radius = innerR * 0.45f,
                    center = Offset(x, y),
                    style = stroke
                )
                x += step
            }
            y += step
        }
    }
}

@Composable
fun ArchedHeader(
    modifier: Modifier = Modifier,
    applyStatusBarPadding: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = RafiqThemeTokens.palette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(palette.headerBrush)
    ) {
        IslamicGeometricBackground(
            modifier = Modifier.matchParentSize(),
            color = palette.patternTint,
            alpha = 0.11f,
            cellSizeDp = 52.dp
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            content = content
        )
    }
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    primaryColor: Color = RafiqThemeTokens.palette.primary,
    accentColor: Color = RafiqThemeTokens.palette.accent,
    height: Dp = 18.dp
) {
    val infinite = rememberInfiniteTransition(label = "eq")
    val b1 by infinite.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by infinite.animateFloat(
        initialValue = 0.85f, targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by infinite.animateFloat(
        initialValue = 0.4f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        modifier = Modifier.height(height),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        listOf(b1 to primaryColor, b2 to accentColor, b3 to primaryColor).forEach { (frac, col) ->
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(height * if (isPlaying) frac else 0.28f)
                    .clip(RoundedCornerShape(99.dp))
                    .background(col)
            )
        }
    }
}

@Composable
fun MiniAudioPlayerBar(
    audioState: AudioPlaybackState,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (audioState.kind == PlaybackKind.NONE) return
    val p = RafiqThemeTokens.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clickable { onOpen() },
        shape = RoundedCornerShape(18.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.primary.copy(alpha = 0.32f)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.primarySoft),
                contentAlignment = Alignment.Center
            ) {
                if (audioState.isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = p.primary
                    )
                } else {
                    AnimatedEqualizerBars(
                        isPlaying = audioState.isPlaying,
                        primaryColor = p.primary,
                        accentColor = p.accent,
                        height = 16.dp
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = audioState.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = p.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = audioState.errorMessage ?: audioState.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (audioState.errorMessage != null) p.danger else p.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(p.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "تشغيل أو إيقاف",
                        tint = p.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(onClick = onStop, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "إغلاق المشغل",
                    tint = p.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

data class NavTabItem(
    val route: String,
    val labelAr: String,
    val icon: ImageVector
)

val RafiqBottomTabs = listOf(
    NavTabItem("home", "الرئيسية", Icons.Rounded.Home),
    NavTabItem("quran", "المصحف", Icons.Rounded.Book),
    NavTabItem("adhkar", "الأذكار", Icons.Rounded.WbSunny),
    NavTabItem("tasbih", "المسبحة", Icons.Rounded.Grain),
    NavTabItem("radio", "الإذاعة", Icons.Rounded.Radio)
)

@Composable
fun RafiqBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    val p = RafiqThemeTokens.palette
    Surface(
        color = p.navBg,
        border = BorderStroke(0.5.dp, p.border),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RafiqBottomTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val bgColor by androidx.compose.animation.animateColorAsState(
                    targetValue = if (selected) p.primarySoft else Color.Transparent,
                    animationSpec = tween(220),
                    label = "tabBg"
                )
                val contentColor by androidx.compose.animation.animateColorAsState(
                    targetValue = if (selected) p.primary else p.textMuted,
                    animationSpec = tween(200),
                    label = "tabContent"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .clickable { if (!selected) onSelect(tab.route) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.labelAr,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.labelAr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun RafiqCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = RafiqThemeTokens.palette.surface,
    borderColor: Color = RafiqThemeTokens.palette.border,
    content: @Composable () -> Unit
) {
    val clickMod = if (onClick != null) modifier.clickable { onClick() } else modifier
    Surface(
        modifier = clickMod,
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}
