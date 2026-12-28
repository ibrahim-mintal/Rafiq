package com.rafiq.islamic.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.rafiq.islamic.data.local.QuranRepository
import com.rafiq.islamic.data.models.HifzMistakeRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RecitationWordRef(
    val globalIndex: Int,
    val ayahNumber: Int,
    val wordIndexInAyah: Int,
    val rawWord: String
) {
    val key: String get() = "$ayahNumber-$wordIndexInAyah"
}

data class VoiceFollowState(
    val isSessionActive: Boolean = false,
    val isListening: Boolean = false,
    val transcript: String = "",
    val cursorIndex: Int = 0,
    val totalWords: Int = 0,
    val activeAyahNumber: Int = 0,
    val matchedKeys: Set<String> = emptySet(),
    val mistakeKeys: Set<String> = emptySet(),
    val sessionMistakes: List<HifzMistakeRecord> = emptyList(),
    val statusMessage: String = "اضغط الميكروفون وابدأ التسميع متواصلاً",
    val error: String? = null,
    val sessionCompleted: Boolean = false
) {
    val accuracyPercent: Int
        get() {
            val attempts = matchedKeys.size + sessionMistakes.size
            if (attempts == 0) return 100
            return ((matchedKeys.size.toFloat() / attempts.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }
}

interface VoiceRecitationTracker {
    val state: StateFlow<VoiceFollowState>
    fun startSession(
        surahNumber: Int,
        surahName: String,
        words: List<RecitationWordRef>,
        onMistake: (HifzMistakeRecord) -> Unit = {}
    )
    fun revealNextHint(): RecitationWordRef?
    fun stopSession()
    fun resetSession()
    fun release()
}

class AndroidSpeechRecitationTracker(private val context: Context) : VoiceRecitationTracker {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var targetWords: List<RecitationWordRef> = emptyList()
    private var currentSurahNumber: Int = 1
    private var currentSurahName: String = ""
    private var onMistakeCallback: (HifzMistakeRecord) -> Unit = {}
    private var processedPartialTokens: Int = 0
    private var isRestartScheduled: Boolean = false
    private var shouldContinueSession: Boolean = false

    private val _state = MutableStateFlow(VoiceFollowState())
    override val state: StateFlow<VoiceFollowState> = _state.asStateFlow()

    override fun startSession(
        surahNumber: Int,
        surahName: String,
        words: List<RecitationWordRef>,
        onMistake: (HifzMistakeRecord) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = VoiceFollowState(
                isSessionActive = false,
                isListening = false,
                statusMessage = "خدمة التعرف الصوتي العربي غير متاحة على هذا الجهاز — يمكنك استخدام وضع الإخفاء والضغط للتسميع.",
                error = "UNAVAILABLE"
            )
            return
        }
        if (words.isEmpty()) return

        currentSurahNumber = surahNumber
        currentSurahName = surahName
        targetWords = words
        onMistakeCallback = onMistake
        shouldContinueSession = true
        processedPartialTokens = 0

        _state.value = VoiceFollowState(
            isSessionActive = true,
            isListening = false,
            cursorIndex = 0,
            totalWords = words.size,
            activeAyahNumber = words.first().ayahNumber,
            statusMessage = "استعد… جارٍ تشغيل الميكروفون للتسميع المتواصل"
        )
        mainHandler.post { startListeningChunk() }
    }

    private fun startListeningChunk() {
        if (!shouldContinueSession) return
        if (_state.value.cursorIndex >= targetWords.size) {
            finishSessionComplete()
            return
        }
        isRestartScheduled = false
        processedPartialTokens = 0

        runCatching { recognizer?.destroy() }
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        error = null,
                        statusMessage = "أستمع الآن… اتلُ الآيات بهدوء"
                    )
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    if (!shouldContinueSession) return
                    val transient = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                    if (transient) {
                        _state.value = _state.value.copy(
                            isListening = false,
                            statusMessage = "أستمع إليك… أكمل التلاوة"
                        )
                        scheduleRestart(350L)
                    } else {
                        _state.value = _state.value.copy(
                            isListening = false,
                            statusMessage = "تعذّر الاستماع ($error) — اضغط الميكروفون لإعادة المحاولة",
                            error = "ERR_$error"
                        )
                        shouldContinueSession = false
                        _state.value = _state.value.copy(isSessionActive = false)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val raw = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (raw.isNotBlank()) {
                        processSpokenText(raw, isFinal = false)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val raw = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (raw.isNotBlank()) {
                        processSpokenText(raw, isFinal = true)
                    }
                    if (shouldContinueSession && _state.value.cursorIndex < targetWords.size) {
                        scheduleRestart(250L)
                    } else if (_state.value.cursorIndex >= targetWords.size) {
                        finishSessionComplete()
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3500L)
        }
        runCatching { recognizer?.startListening(intent) }.onFailure {
            shouldContinueSession = false
            _state.value = _state.value.copy(
                isSessionActive = false,
                isListening = false,
                statusMessage = "تعذّر تشغيل الميكروفون — تأكد من إذن الصوت",
                error = "START_FAILED"
            )
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (isRestartScheduled || !shouldContinueSession) return
        isRestartScheduled = true
        mainHandler.postDelayed({ startListeningChunk() }, delayMs)
    }

    private fun processSpokenText(raw: String, isFinal: Boolean) {
        val spokenTokens = QuranRepository.extractWordTokens(raw)
        if (spokenTokens.isEmpty()) return

        var s = _state.value
        var cursor = s.cursorIndex
        val matched = s.matchedKeys.toMutableSet()
        val mistakes = s.mistakeKeys.toMutableSet()
        val mistakeList = s.sessionMistakes.toMutableList()

        // Only evaluate newly added tokens since last partial pass in this chunk
        val startIdx = if (isFinal) processedPartialTokens.coerceAtMost(spokenTokens.size) else processedPartialTokens
        for (ti in startIdx until spokenTokens.size) {
            if (cursor >= targetWords.size) break
            val spoken = spokenTokens[ti]
            val expected = targetWords[cursor]

            if (QuranRepository.isQuranWordMatch(expected.rawWord, spoken)) {
                matched.add(expected.key)
                cursor++
            } else {
                // Look ahead up to 3 words to handle a skipped word or ASR split
                var matchedAhead = -1
                val lookEnd = minOf(targetWords.size, cursor + 4)
                for (ahead in (cursor + 1) until lookEnd) {
                    if (QuranRepository.isQuranWordMatch(targetWords[ahead].rawWord, spoken)) {
                        matchedAhead = ahead
                        break
                    }
                }
                if (matchedAhead != -1) {
                    // Mark skipped words as mistakes and advance smoothly
                    for (skip in cursor until matchedAhead) {
                        val skipped = targetWords[skip]
                        if (mistakes.add(skipped.key)) {
                            val rec = HifzMistakeRecord(
                                surah = currentSurahNumber,
                                ayah = skipped.ayahNumber,
                                surahName = currentSurahName,
                                expectedWord = skipped.rawWord,
                                spokenWord = spoken
                            )
                            mistakeList.add(0, rec)
                            onMistakeCallback(rec)
                        }
                    }
                    matched.add(targetWords[matchedAhead].key)
                    cursor = matchedAhead + 1
                } else if (isFinal) {
                    // Only log direct mismatch on finalized chunk to prevent partial-ASR false alarms
                    if (mistakes.add(expected.key)) {
                        val rec = HifzMistakeRecord(
                            surah = currentSurahNumber,
                            ayah = expected.ayahNumber,
                            surahName = currentSurahName,
                            expectedWord = expected.rawWord,
                            spokenWord = spoken
                        )
                        mistakeList.add(0, rec)
                        onMistakeCallback(rec)
                    }
                }
            }
        }
        processedPartialTokens = spokenTokens.size

        val activeAyah = if (cursor < targetWords.size) targetWords[cursor].ayahNumber else targetWords.last().ayahNumber
        _state.value = s.copy(
            transcript = raw,
            cursorIndex = cursor,
            activeAyahNumber = activeAyah,
            matchedKeys = matched,
            mistakeKeys = mistakes,
            sessionMistakes = mistakeList,
            statusMessage = "تمت مطابقة ${matched.size} / ${targetWords.size} كلمة • دقة ${_computeAccuracy(matched.size, mistakeList.size)}%"
        )

        if (cursor >= targetWords.size) {
            finishSessionComplete()
        }
    }

    private fun _computeAccuracy(matched: Int, mistakes: Int): Int {
        val total = matched + mistakes
        if (total == 0) return 100
        return ((matched.toFloat() / total) * 100f).toInt().coerceIn(0, 100)
    }

    private fun finishSessionComplete() {
        shouldContinueSession = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.stopListening() }
        val s = _state.value
        _state.value = s.copy(
            isSessionActive = false,
            isListening = false,
            sessionCompleted = true,
            statusMessage = "أحسنت! أتممت التسميع بدقة ${s.accuracyPercent}%"
        )
    }

    override fun revealNextHint(): RecitationWordRef? {
        val s = _state.value
        val idx = s.cursorIndex
        if (idx >= targetWords.size) return null
        val ref = targetWords[idx]
        val matched = s.matchedKeys.toMutableSet().apply { add(ref.key) }
        val nextCursor = idx + 1
        _state.value = s.copy(
            cursorIndex = nextCursor,
            activeAyahNumber = if (nextCursor < targetWords.size) targetWords[nextCursor].ayahNumber else ref.ayahNumber,
            matchedKeys = matched,
            statusMessage = "تلميح: ${ref.rawWord}"
        )
        return ref
    }

    override fun stopSession() {
        shouldContinueSession = false
        isRestartScheduled = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.stopListening() }
        val s = _state.value
        _state.value = s.copy(
            isSessionActive = false,
            isListening = false,
            sessionCompleted = s.matchedKeys.isNotEmpty() || s.sessionMistakes.isNotEmpty(),
            statusMessage = if (s.matchedKeys.isEmpty() && s.sessionMistakes.isEmpty()) {
                "تم إيقاف الجلسة"
            } else {
                "انتهت الجلسة • الدقة ${s.accuracyPercent}% • أخطاء ${s.sessionMistakes.size}"
            }
        )
    }

    override fun resetSession() {
        shouldContinueSession = false
        isRestartScheduled = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.stopListening() }
        _state.value = VoiceFollowState()
    }

    override fun release() {
        shouldContinueSession = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}
