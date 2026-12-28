package com.rafiq.islamic.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

/**
 * Lightweight, zero-asset alert tone player for Hifz recitation mistakes.
 * Plays a short clear tone immediately when the user recites a wrong word.
 */
class MistakeAlertSound {

    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
    }.onFailure {
        Log.w("MistakeAlertSound", "ToneGenerator unavailable", it)
    }.getOrNull()

    fun playMistakeBeep() {
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            }
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 240)
        }
    }

    fun playAyahCompleteChime() {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 120)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
