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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.audio.AudioPlaybackState
import com.rafiq.islamic.audio.PlaybackKind
import com.rafiq.islamic.audio.RafiqAudioController
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.ui.components.AnimatedEqualizerBars
import com.rafiq.islamic.ui.components.ArchedHeader
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.RafiqThemeTokens

@Composable
fun RadioScreen(
    repository: QuranRepository,
    audioController: RafiqAudioController,
    audioState: AudioPlaybackState
) {
    val p = RafiqThemeTokens.palette
    val categories = listOf("الكل", "عامة", "قراء", "أذكار", "تفسير")
    var selectedCategory by remember { mutableStateOf("الكل") }

    val stations = remember(selectedCategory) {
        if (selectedCategory == "الكل") repository.curatedRadios
        else repository.curatedRadios.filter { it.category == selectedCategory }
    }

    val activeStation = repository.curatedRadios.firstOrNull { it.id == audioState.activeStationId }
        ?: repository.curatedRadios.first()
    val isRadioActive = audioState.kind == PlaybackKind.RADIO

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        ArchedHeader {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isRadioActive && audioState.isPlaying) "● بث مباشر الآن" else "إذاعات إسلامية مباشرة",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isRadioActive && audioState.isPlaying) Color(0xFF86EFAC) else p.headerText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = activeStation.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                    color = p.headerText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = audioState.errorMessage ?: activeStation.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (audioState.errorMessage != null) Color(0xFFFCA5A5) else p.headerMuted,
                    textAlign = TextAlign.Center
                )

                AnimatedEqualizerBars(
                    isPlaying = isRadioActive && audioState.isPlaying,
                    primaryColor = p.accent,
                    accentColor = p.headerText,
                    height = 24.dp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Play/Pause
                    Surface(
                        shape = CircleShape,
                        color = p.accent,
                        modifier = Modifier
                            .size(58.dp)
                            .clickable {
                                if (isRadioActive) audioController.togglePlayPause()
                                else audioController.playRadio(activeStation)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRadioActive && audioState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = p.onAccent,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isRadioActive && audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "تشغيل",
                                    tint = p.onAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    // Sleep timer button
                    val nextSleep = when (audioState.sleepMinutesRemaining) {
                        0 -> 15
                        in 1..15 -> 30
                        in 16..30 -> 60
                        else -> 0
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.clickable { audioController.setSleepTimer(nextSleep) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Bedtime, null, tint = p.headerText, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (audioState.sleepMinutesRemaining > 0) "مؤقت: ${audioState.sleepMinutesRemaining} د" else "مؤقت نوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.headerText
                            )
                        }
                    }
                }
            }
        }

        // Category Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val selected = cat == selectedCategory
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (selected) p.primary else p.surface,
                    border = BorderStroke(1.dp, if (selected) p.primary else p.border),
                    modifier = Modifier.clickable { selectedCategory = cat }
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) p.onPrimary else p.textMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(stations, key = { it.id }) { st ->
                val playingThis = isRadioActive && audioState.activeStationId == st.id
                RafiqCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = if (playingThis) p.primarySoft else p.surface,
                    borderColor = if (playingThis) p.primary else p.border,
                    onClick = {
                        audioController.clearError()
                        if (playingThis) audioController.togglePlayPause()
                        else audioController.playRadio(st)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (playingThis) p.primary else p.surfaceAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                tint = if (playingThis) p.onPrimary else p.textMuted,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = st.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = st.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = p.accentSoft
                        ) {
                            Text(
                                text = st.category,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = p.accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
