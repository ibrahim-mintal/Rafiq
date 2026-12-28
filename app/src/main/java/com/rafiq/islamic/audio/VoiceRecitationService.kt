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
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val wordKey: String,
    val rawWord: String
)

data class VoiceFollowState(
    val isSessionActive: Boolean = false,
    val isListening: Boolean = false,
    val transcript: String = "",
    val cursorIndex: Int = 0,
    val totalWords: Int = 0,
    val activeAyahNumber: Int = 0,
    val matchedKeys: Set<String> = emptySet(),
    val mistakeKeys: Set<String> = emptySet(),
    val stoppedOnMistake: Boolean = false,
    val wrongSlotKey: String? = null,
    val lastWrongSpoken: String = "",
    val mistakeFlashId: Int = 0,
    val sessionMistakes: List<HifzMistakeRecord> = emptyList(),
    val statusMessage: String = "اضغط الميكروفون وابدأ التسميع",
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
        words: List<RecitationWordRef>,
        initialCursor: Int = 0,
        initialMatched: Set<String> = emptySet(),
        detectMistakes: Boolean = true,
        stopOnMistake: Boolean = true,
        onMistake: (HifzMistakeRecord) -> Unit = {},
        onProgress: (cursor: Int, matched: Set<String>) -> Unit = { _, _ -> }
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
    private var detectMistakesFlag: Boolean = true
    private var stopOnMistakeFlag: Boolean = true
    private var onMistakeCallback: (HifzMistakeRecord) -> Unit = {}
    private var onProgressCallback: (Int, Set<String>) -> Unit = { _, _ -> }
    private var processedPartialTokens: Int = 0
    private var isRestartScheduled: Boolean = false
    private var shouldContinueSession: Boolean = false
    private var lastReportedWrongToken: String = ""

    private val _state = MutableStateFlow(VoiceFollowState())
    override val state: StateFlow<VoiceFollowState> = _state.asStateFlow()

    override fun startSession(
        words: List<RecitationWordRef>,
        initialCursor: Int,
        initialMatched: Set<String>,
        detectMistakes: Boolean,
        stopOnMistake: Boolean,
        onMistake: (HifzMistakeRecord) -> Unit,
        onProgress: (cursor: Int, matched: Set<String>) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = VoiceFollowState(
                isSessionActive = false,
                isListening = false,
                statusMessage = "خدمة التعرف الصوتي العربي غير متاحة على هذا الجهاز.",
                error = "UNAVAILABLE"
            )
            return
        }
        if (words.isEmpty()) return

        targetWords = words
        detectMistakesFlag = detectMistakes
        stopOnMistakeFlag = stopOnMistake
        onMistakeCallback = onMistake
        onProgressCallback = onProgress
        shouldContinueSession = true
        processedPartialTokens = 0
        lastReportedWrongToken = ""

        val safeCursor = initialCursor.coerceIn(0, words.size)
        _state.value = VoiceFollowState(
            isSessionActive = true,
            isListening = false,
            cursorIndex = safeCursor,
            totalWords = words.size,
            activeAyahNumber = words.getOrNull(safeCursor)?.ayahNumber ?: words.last().ayahNumber,
            matchedKeys = initialMatched,
            statusMessage = "أستمع الآن… سيُكتب الكلام الصحيح فقط على الصفحة"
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
                        statusMessage = if (_state.value.stoppedOnMistake) {
                            "توقّف عند الخطأ — أعد نطق الكلمة الصحيحة أو اضغط «تلميح»"
                        } else {
                            "أستمع الآن… اتلُ الصفحة بهدوء"
                        }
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
                        _state.value = _state.value.copy(isListening = false)
                        scheduleRestart(280L)
                    } else {
                        _state.value = _state.value.copy(
                            isListening = false,
                            isSessionActive = false,
                            statusMessage = "تعذّر الاستماع ($error) — اضغط الميكروفون لإعادة المحاولة",
                            error = "ERR_$error"
                        )
                        shouldContinueSession = false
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
                        scheduleRestart(220L)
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

        val s = _state.value
        var cursor = s.cursorIndex
        val matched = s.matchedKeys.toMutableSet()
        val mistakes = s.mistakeKeys.toMutableSet()
        val mistakeList = s.sessionMistakes.toMutableList()
        var stoppedOnMistake = s.stoppedOnMistake
        var wrongSlotKey = s.wrongSlotKey
        var lastWrongSpoken = s.lastWrongSpoken
        var flashId = s.mistakeFlashId
        var matchedAnyNew = false

        val startIdx = if (isFinal && processedPartialTokens < spokenTokens.size) {
            processedPartialTokens
        } else {
            processedPartialTokens.coerceAtMost(spokenTokens.size)
        }

        // Strict Dictation Rule:
        // ONLY correct words are written onto the Mushaf page.
        // The moment a wrong word is heard (when detectMistakes & stopOnMistake are ON),
        // we flag the empty cursor slot RED, bump mistakeFlashId (beep + vibrate),
        // log the mistake, and FREEZE the cursor until the user recites the correct word!
        for (ti in startIdx until spokenTokens.size) {
            if (cursor >= targetWords.size) break
            val spoken = spokenTokens[ti]
            val expected = targetWords[cursor]

            if (QuranRepository.isQuranWordMatch(expected.rawWord, spoken)) {
                matched.add(expected.wordKey)
                cursor++
                matchedAnyNew = true
                stoppedOnMistake = false
                wrongSlotKey = null
                lastWrongSpoken = ""
                lastReportedWrongToken = ""
            } else if (detectMistakesFlag) {
                if (stopOnMistakeFlag) {
                    // Trigger red alert + beep on finalized mismatch, or if user spoke a new distinct word
                    val shouldAlert = isFinal || (spokenTokens.size - ti >= 2)
                    if (shouldAlert && "$cursor:$spoken" != lastReportedWrongToken) {
                        lastReportedWrongToken = "$cursor:$spoken"
                        stoppedOnMistake = true
                        wrongSlotKey = expected.wordKey
                        lastWrongSpoken = spoken
                        flashId++
                        if (mistakes.add(expected.wordKey)) {
                            val rec = HifzMistakeRecord(
                                surah = expected.surahNumber,
                                ayah = expected.ayahNumber,
                                surahName = expected.surahName,
                                expectedWord = expected.rawWord,
                                spokenWord = spoken
                            )
                            mistakeList.add(0, rec)
                            onMistakeCallback(rec)
                        }
                    }
                    // STOP HERE — never write wrong words or skip ahead!
                    if (isFinal) break
                } else {
                    // Lenient mode (if user turned OFF "لا تكمل حتى يتم تصحيح الخطأ")
                    var matchedAhead = -1
                    val lookEnd = minOf(targetWords.size, cursor + 3)
                    for (ahead in (cursor + 1) until lookEnd) {
                        if (QuranRepository.isQuranWordMatch(targetWords[ahead].rawWord, spoken)) {
                            matchedAhead = ahead
                            break
                        }
                    }
                    if (matchedAhead != -1) {
                        for (skip in cursor until matchedAhead) {
                            val skipped = targetWords[skip]
                            if (mistakes.add(skipped.wordKey)) {
                                val rec = HifzMistakeRecord(
                                    surah = skipped.surahNumber,
                                    ayah = skipped.ayahNumber,
                                    surahName = skipped.surahName,
                                    expectedWord = skipped.rawWord,
                                    spokenWord = spoken
                                )
                                mistakeList.add(0, rec)
                                onMistakeCallback(rec)
                                flashId++
                            }
                        }
                        matched.add(targetWords[matchedAhead].wordKey)
                        cursor = matchedAhead + 1
                        matchedAnyNew = true
                    }
                }
            }
        }

        processedPartialTokens = spokenTokens.size

        if (matchedAnyNew) {
            onProgressCallback(cursor, matched)
        }

        val activeAyah = if (cursor < targetWords.size) targetWords[cursor].ayahNumber else targetWords.last().ayahNumber
        val acc = computeAccuracy(matched.size, mistakeList.size)
        _state.value = s.copy(
            transcript = raw,
            cursorIndex = cursor,
            activeAyahNumber = activeAyah,
            matchedKeys = matched,
            mistakeKeys = mistakes,
            stoppedOnMistake = stoppedOnMistake,
            wrongSlotKey = wrongSlotKey,
            lastWrongSpoken = lastWrongSpoken,
            mistakeFlashId = flashId,
            sessionMistakes = mistakeList,
            statusMessage = when {
                stoppedOnMistake -> "كلمة خاطئة — أعد النطق الصحيح للإكمال"
                cursor >= targetWords.size -> "ما شاء الله! أتممت الصفحة بدقة $acc%"
                else -> "صحيح ${matched.size} / ${targetWords.size} • الدقة $acc%"
            }
        )

        if (cursor >= targetWords.size) {
            finishSessionComplete()
        }
    }

    private fun computeAccuracy(matched: Int, mistakes: Int): Int {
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
            stoppedOnMistake = false,
            wrongSlotKey = null,
            sessionCompleted = true,
            statusMessage = "أحسنت! أتممت تسميع الصفحة بدقة ${s.accuracyPercent}%"
        )
    }

    override fun revealNextHint(): RecitationWordRef? {
        val s = _state.value
        val idx = s.cursorIndex
        if (idx >= targetWords.size) return null
        val ref = targetWords[idx]
        val matched = s.matchedKeys.toMutableSet().apply { add(ref.wordKey) }
        val nextCursor = idx + 1
        lastReportedWrongToken = ""
        onProgressCallback(nextCursor, matched)
        _state.value = s.copy(
            cursorIndex = nextCursor,
            activeAyahNumber = targetWords.getOrNull(nextCursor)?.ayahNumber ?: ref.ayahNumber,
            matchedKeys = matched,
            stoppedOnMistake = false,
            wrongSlotKey = null,
            lastWrongSpoken = "",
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
                "توقّف • صحيح ${s.matchedKeys.size}/${s.totalWords} • دقة ${s.accuracyPercent}%"
            }
        )
    }

    override fun resetSession() {
        shouldContinueSession = false
        isRestartScheduled = false
        lastReportedWrongToken = ""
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
