package com.rafiq.islamic.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.rafiq.islamic.data.local.QuranRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VoiceFollowState(
    val isListening: Boolean = false,
    val transcript: String = "",
    val matchedWordCount: Int = 0,
    val statusMessage: String = "جاهز للتسميع — اضغط على الميكروفون وابدأ القراءة",
    val error: String? = null
)

/**
 * Clean pluggable interface for Quranic recitation tracking.
 * Default implementation uses Android's on-device/system Arabic SpeechRecognizer.
 * You can plug in a custom Whisper / fine-tuned Quranic ASR backend via Settings later.
 */
interface VoiceRecitationTracker {
    val state: StateFlow<VoiceFollowState>
    fun startListening(expectedText: String)
    fun stopListening()
    fun release()
}

class AndroidSpeechRecitationTracker(private val context: Context) : VoiceRecitationTracker {

    private var recognizer: SpeechRecognizer? = null
    private var expectedTokens: List<String> = emptyList()

    private val _state = MutableStateFlow(VoiceFollowState())
    override val state: StateFlow<VoiceFollowState> = _state.asStateFlow()

    override fun startListening(expectedText: String) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = VoiceFollowState(
                isListening = false,
                statusMessage = "خدمة التعرف الصوتي غير متاحة على هذا الجهاز.",
                error = "UNAVAILABLE"
            )
            return
        }

        expectedTokens = QuranRepository.normalizeArabic(expectedText)
            .split(" ")
            .filter { it.isNotBlank() }

        stopListening()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        error = null,
                        statusMessage = "استمع الآن… اقرأ الآية بوضوح"
                    )
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    _state.value = _state.value.copy(
                        isListening = false,
                        statusMessage = "لم أتمكن من التقاط الصوت — أعد المحاولة",
                        error = "ERR_$error"
                    )
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    handleTranscript(matches?.firstOrNull().orEmpty(), finalResult = true)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    handleTranscript(matches?.firstOrNull().orEmpty(), finalResult = false)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer?.startListening(intent)
    }

    private fun handleTranscript(raw: String, finalResult: Boolean) {
        if (raw.isBlank()) return
        val spokenTokens = QuranRepository.normalizeArabic(raw).split(" ").filter { it.isNotBlank() }
        var matched = 0
        val maxCheck = minOf(spokenTokens.size, expectedTokens.size)
        for (i in 0 until maxCheck) {
            if (spokenTokens[i] == expectedTokens[i] ||
                expectedTokens[i].contains(spokenTokens[i]) ||
                spokenTokens[i].contains(expectedTokens[i])
            ) {
                matched++
            }
        }
        _state.value = _state.value.copy(
            isListening = !finalResult,
            transcript = raw,
            matchedWordCount = matched,
            statusMessage = if (finalResult) {
                "تمت مطابقة $matched من ${expectedTokens.size} كلمة (تجريبي)"
            } else {
                "جارٍ المتابعة… ($matched كلمة)"
            }
        )
    }

    override fun stopListening() {
        runCatching { recognizer?.stopListening() }
        _state.value = _state.value.copy(isListening = false)
    }

    override fun release() {
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}
