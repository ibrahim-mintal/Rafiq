package com.rafiq.islamic.data.prayer

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.rafiq.islamic.MainActivity
import com.rafiq.islamic.R
import com.rafiq.islamic.RafiqApplication
import com.rafiq.islamic.data.local.PreferencesStore
import com.rafiq.islamic.data.models.PrayerKey
import com.rafiq.islamic.data.models.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AthanScheduler {

    private const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    private const val EXTRA_IS_REMINDER = "extra_is_reminder"

    fun scheduleAll(context: Context, prefs: UserPreferences) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val schedule = PrayerCalculator.calculateToday(prefs)
        val now = System.currentTimeMillis()

        schedule.entries.filter { it.key.isFard }.forEach { entry ->
            val enabled = prefs.athanEnabled[entry.key] ?: true
            val mainReqCode = 1000 + entry.key.ordinal
            val remReqCode = 2000 + entry.key.ordinal

            cancelAlarm(context, alarmManager, mainReqCode)
            cancelAlarm(context, alarmManager, remReqCode)

            if (enabled && entry.timeMillis > now + 2_000L) {
                setExactSafe(
                    alarmManager,
                    entry.timeMillis,
                    buildPendingIntent(context, mainReqCode, entry.key.nameAr, false)
                )

                val remMillis = entry.timeMillis - prefs.prePrayerReminderMin * 60_000L
                if (prefs.prePrayerReminderMin > 0 && remMillis > now + 2_000L) {
                    setExactSafe(
                        alarmManager,
                        remMillis,
                        buildPendingIntent(context, remReqCode, entry.key.nameAr, true)
                    )
                }
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        prayerName: String,
        isReminder: Boolean
    ): PendingIntent {
        val intent = Intent(context, AthanReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_IS_REMINDER, isReminder)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelAlarm(context: Context, am: AlarmManager, reqCode: Int) {
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            Intent(context, AthanReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) am.cancel(pi)
    }

    private fun setExactSafe(am: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else true
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    fun showPrayerNotification(context: Context, prayerName: String, isReminder: Boolean) {
        val openIntent = Intent(context, MainActivity::class.java)
        val contentPi = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isReminder) "اقتربت صلاة $prayerName" else "حان الآن وقت صلاة $prayerName"
        val body = if (isReminder) {
            "استعد للوضوء والصلاة — ذكّر نفسك بالسكينة."
        } else {
            "حيّ على الصلاة، حيّ على الفلاح • تقبل الله طاعتكم."
        }

        val notif = NotificationCompat.Builder(context, RafiqApplication.ATHAN_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(if (isReminder) 700 + prayerName.hashCode() else 500 + prayerName.hashCode(), notif)
    }
}

class AthanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("extra_prayer_name") ?: PrayerKey.FAJR.nameAr
        val isReminder = intent.getBooleanExtra("extra_is_reminder", false)
        AthanScheduler.showPrayerNotification(context, name, isReminder)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val prefs = PreferencesStore(context).getSnapshot()
                AthanScheduler.scheduleAll(context, prefs)
            }
            pending.finish()
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val prefs = PreferencesStore(context).getSnapshot()
                AthanScheduler.scheduleAll(context, prefs)
            }
            pending.finish()
        }
    }
}
