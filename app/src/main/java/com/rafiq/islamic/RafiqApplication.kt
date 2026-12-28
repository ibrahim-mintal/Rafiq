package com.rafiq.islamic

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.rafiq.islamic.audio.RafiqAudioController
import com.rafiq.islamic.data.local.PreferencesStore
import com.rafiq.islamic.data.local.QuranRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RafiqApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var preferencesStore: PreferencesStore
        private set

    lateinit var quranRepository: QuranRepository
        private set

    lateinit var audioController: RafiqAudioController
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesStore = PreferencesStore(this)
        quranRepository = QuranRepository(this)
        audioController = RafiqAudioController(this)
        createNotificationChannels()

        // Preload the 114 surahs and 604 Madani Mushaf pages on background IO
        appScope.launch {
            runCatching { quranRepository.getSurahs() }
            runCatching { quranRepository.loadMushafPages() }
        }
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val athanChannel = NotificationChannel(
            ATHAN_CHANNEL_ID,
            "تنبيهات الأذان ومواقيت الصلاة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "إشعارات دخول وقت الصلاة والتذكير قبل الأذان"
            setSound(soundUri, attrs)
            enableVibration(true)
        }
        nm.createNotificationChannel(athanChannel)
    }

    companion object {
        const val ATHAN_CHANNEL_ID = "rafiq_athan_channel"
    }
}
