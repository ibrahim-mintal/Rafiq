package com.rafiq.islamic.audio

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.rafiq.islamic.data.models.RadioStation
import com.rafiq.islamic.data.models.Reciter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PlaybackKind { NONE, RADIO, QURAN_AYAH }

data class AudioPlaybackState(
    val kind: PlaybackKind = PlaybackKind.NONE,
    val title: String = "",
    val subtitle: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val errorMessage: String? = null,
    val activeStationId: String? = null,
    val activeSurah: Int = 0,
    val activeAyah: Int = 0,
    val totalAyahsInSurah: Int = 0,
    val repeatPerAyah: Int = 1,
    val currentRepeatCount: Int = 0,
    val sleepMinutesRemaining: Int = 0
)

class RafiqAudioController(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var sleepJob: Job? = null
    private var currentReciter: Reciter? = null
    private var currentSurahName: String = ""

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    init {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                _state.value = _state.value.copy(isBuffering = buffering)

                if (playbackState == Player.STATE_ENDED && _state.value.kind == PlaybackKind.QURAN_AYAH) {
                    handleAyahEnded()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "تعذّر تشغيل البث حالياً — تحقق من اتصال الإنترنت."
                )
            }
        })
    }

    fun playRadio(station: RadioStation) {
        _state.value = AudioPlaybackState(
            kind = PlaybackKind.RADIO,
            title = station.name,
            subtitle = station.subtitle,
            isBuffering = true,
            activeStationId = station.id,
            sleepMinutesRemaining = _state.value.sleepMinutesRemaining
        )
        player.setMediaItem(MediaItem.fromUri(station.url))
        player.prepare()
        player.play()
    }

    private var rangeStartAyah: Int = 1
    private var rangeEndAyah: Int = 0

    fun playAyah(
        reciter: Reciter,
        surahNumber: Int,
        surahName: String,
        ayahNumber: Int,
        totalAyahs: Int,
        repeatCount: Int = _state.value.repeatPerAyah,
        rangeStart: Int = 1,
        rangeEnd: Int = totalAyahs
    ) {
        currentReciter = reciter
        currentSurahName = surahName
        rangeStartAyah = rangeStart.coerceIn(1, totalAyahs)
        rangeEndAyah = rangeEnd.coerceIn(rangeStartAyah, totalAyahs)
        _state.value = AudioPlaybackState(
            kind = PlaybackKind.QURAN_AYAH,
            title = "$surahName — آية $ayahNumber",
            subtitle = reciter.nameAr,
            isBuffering = true,
            activeSurah = surahNumber,
            activeAyah = ayahNumber,
            totalAyahsInSurah = totalAyahs,
            repeatPerAyah = repeatCount,
            currentRepeatCount = 1,
            sleepMinutesRemaining = _state.value.sleepMinutesRemaining
        )
        player.setMediaItem(MediaItem.fromUri(reciter.ayahAudioUrl(surahNumber, ayahNumber)))
        player.prepare()
        player.play()
    }

    fun setRepeatPerAyah(repeat: Int) {
        _state.value = _state.value.copy(repeatPerAyah = repeat)
    }

    private fun handleAyahEnded() {
        val s = _state.value
        val reciter = currentReciter ?: return
        val maxAyah = if (rangeEndAyah > 0) rangeEndAyah else s.totalAyahsInSurah
        val shouldRepeat = s.repeatPerAyah == -1 || s.currentRepeatCount < s.repeatPerAyah
        if (shouldRepeat) {
            _state.value = s.copy(currentRepeatCount = s.currentRepeatCount + 1)
            player.seekTo(0)
            player.play()
        } else if (s.activeAyah < maxAyah) {
            playAyah(
                reciter = reciter,
                surahNumber = s.activeSurah,
                surahName = currentSurahName,
                ayahNumber = s.activeAyah + 1,
                totalAyahs = s.totalAyahsInSurah,
                repeatCount = s.repeatPerAyah,
                rangeStart = rangeStartAyah,
                rangeEnd = maxAyah
            )
        } else {
            _state.value = s.copy(isPlaying = false, isBuffering = false)
        }
    }

    fun togglePlayPause() {
        if (_state.value.kind == PlaybackKind.NONE) return
        if (player.isPlaying) {
            player.pause()
        } else {
            _state.value = _state.value.copy(errorMessage = null)
            player.play()
        }
    }

    fun stop() {
        sleepJob?.cancel()
        player.stop()
        player.clearMediaItems()
        _state.value = AudioPlaybackState()
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.value = _state.value.copy(sleepMinutesRemaining = 0)
            return
        }
        _state.value = _state.value.copy(sleepMinutesRemaining = minutes)
        sleepJob = scope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining -= 1
                _state.value = _state.value.copy(sleepMinutesRemaining = remaining)
            }
            if (player.isPlaying) player.pause()
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun release() {
        sleepJob?.cancel()
        player.release()
    }
}
