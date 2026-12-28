package com.rafiq.islamic.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafiq.islamic.data.models.PrayerKey
import com.rafiq.islamic.data.models.UserPreferences
import com.rafiq.islamic.data.prayer.PrayerCalculator
import com.rafiq.islamic.ui.components.ArchedHeader
import com.rafiq.islamic.ui.components.RafiqCard
import com.rafiq.islamic.ui.theme.RafiqThemeTokens

@Composable
fun PrayersQiblaScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onToggleAthan: (PrayerKey, Boolean) -> Unit,
    onSetPreReminder: (Int) -> Unit
) {
    val p = RafiqThemeTokens.palette
    val context = LocalContext.current
    val schedule = remember(prefs.cityId, prefs.customLat, prefs.customLon, prefs.calcMethod) {
        PrayerCalculator.calculateToday(prefs)
    }

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }

    DisposableEffect(Unit) {
        val accelReading = FloatArray(3)
        val magReading = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> System.arraycopy(event.values, 0, accelReading, 0, 3)
                    Sensor.TYPE_MAGNETIC_FIELD -> System.arraycopy(event.values, 0, magReading, 0, 3)
                }
                if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                    SensorManager.getOrientation(rotationMatrix, orientationAngles)
                    val deg = (Math.toDegrees(orientationAngles[0].toDouble()).toFloat() + 360f) % 360f
                    azimuthDeg = deg
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (accel != null) sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        if (mag != null) sensorManager.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)

        onDispose { sensorManager.unregisterListener(listener) }
    }

    val qiblaRelative = ((schedule.qiblaDegrees.toFloat() - azimuthDeg) + 360f) % 360f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
    ) {
        ArchedHeader {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = p.headerText)
                }
                Column {
                    Text(
                        text = "مواقيت الصلاة والأذان والقبلة",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                        color = p.headerText
                    )
                    Text(
                        text = "${schedule.locationLabel} • ${prefs.calcMethod.titleAr}",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Qibla Compass Card
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "اتجاه القبلة",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.textPrimary
                        )
                        Box(
                            modifier = Modifier.size(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension / 2f - 8.dp.toPx()
                                val c = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(color = p.surfaceAlt, radius = r, center = c)
                                drawCircle(color = p.border, radius = r, center = c, style = Stroke(2.dp.toPx()))
                                rotate(degrees = qiblaRelative, pivot = c) {
                                    val pointer = Path().apply {
                                        moveTo(c.x, c.y - r + 10.dp.toPx())
                                        lineTo(c.x - 10.dp.toPx(), c.y + 8.dp.toPx())
                                        lineTo(c.x, c.y - 2.dp.toPx())
                                        lineTo(c.x + 10.dp.toPx(), c.y + 8.dp.toPx())
                                        close()
                                    }
                                    drawPath(pointer, color = p.primary)
                                }
                                drawCircle(color = p.accent, radius = 6.dp.toPx(), center = c)
                            }
                        }
                        Text(
                            text = "زاوية القبلة: ${schedule.qiblaDegrees.toInt()}° من الشمال",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.primary
                        )
                        Text(
                            text = "وجّه الهاتف أفقياً بعيداً عن الأجسام المعدنية لأدق قراءة",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Pre-prayer reminder selector
            item {
                RafiqCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "التذكير قبل الأذان",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = p.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "بدون", 5 to "5 د", 10 to "10 د", 15 to "15 د").forEach { (min, label) ->
                                val selected = prefs.prePrayerReminderMin == min
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) p.primary else p.surfaceAlt,
                                    modifier = Modifier.clickable { onSetPreReminder(min) }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) p.onPrimary else p.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(schedule.entries, key = { it.key.storageKey }) { entry ->
                val enabled = prefs.athanEnabled[entry.key] ?: true
                RafiqCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (entry.isNext) p.primary else p.border,
                    backgroundColor = if (entry.isNext) p.primarySoft else p.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (!entry.key.isFard || enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = if (entry.isNext) p.primary else if (enabled) p.accent else p.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = entry.key.nameAr + if (entry.isNext) "  • القادمة" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.textPrimary
                                )
                                Text(
                                    text = if (entry.key.isFard) "تنبيه الأذان" else "وقت الشروق",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = entry.formattedTime,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (entry.isNext) p.primary else p.textPrimary
                            )
                            if (entry.key.isFard) {
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onToggleAthan(entry.key, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = p.onPrimary,
                                        checkedTrackColor = p.primary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
