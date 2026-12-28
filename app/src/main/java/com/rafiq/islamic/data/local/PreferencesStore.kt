package com.rafiq.islamic.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rafiq.islamic.data.models.AppThemeId
import com.rafiq.islamic.data.models.BookmarkEntry
import com.rafiq.islamic.data.models.HifzMistakeRecord
import com.rafiq.islamic.data.models.HifzReviewRecord
import com.rafiq.islamic.data.models.MushafViewMode
import com.rafiq.islamic.data.models.PrayerCalcMethod
import com.rafiq.islamic.data.models.PrayerKey
import com.rafiq.islamic.data.models.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rafiq_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_id")
        val CITY_ID = stringPreferencesKey("city_id")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LON = doublePreferencesKey("custom_lon")
        val CUSTOM_CITY_NAME = stringPreferencesKey("custom_city_name")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val PRE_REMINDER_MIN = intPreferencesKey("pre_reminder_min")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
        val CONTINUOUS_MUSHAF = booleanPreferencesKey("continuous_mushaf")
        val MUSHAF_VIEW_MODE = stringPreferencesKey("mushaf_view_mode")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val LAST_READ_PAGE = intPreferencesKey("last_read_page")
        val DAILY_GOAL_AYAHS = intPreferencesKey("daily_goal_ayahs")
        val TODAY_READ_AYAHS = intPreferencesKey("today_read_ayahs")
        val LAST_READ_DATE = stringPreferencesKey("last_read_date")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val TASBIH_TOTAL = intPreferencesKey("tasbih_total")
        val TASBIH_TODAY = intPreferencesKey("tasbih_today")
        val TASBIH_DATE = stringPreferencesKey("tasbih_date")
        val HIFZ_COMPLETED_SURAHS = stringPreferencesKey("hifz_completed_surahs")
        val HIFZ_MISTAKES = intPreferencesKey("hifz_mistakes")
        val HIFZ_MISTAKES_LOG_JSON = stringPreferencesKey("hifz_mistakes_log_json")
        val HIFZ_REVIEWS_JSON = stringPreferencesKey("hifz_reviews_json")
        val ADHKAR_DATE = stringPreferencesKey("adhkar_date")
        val ADHKAR_DONE_JSON = stringPreferencesKey("adhkar_done_json")
        val DETECT_MISTAKES = booleanPreferencesKey("detect_mistakes")
        val BEEP_ON_MISTAKE = booleanPreferencesKey("beep_on_mistake")
        val STOP_ON_MISTAKE = booleanPreferencesKey("stop_on_mistake")
        val DETECT_TASHKEEL = booleanPreferencesKey("detect_tashkeel")
        val RESUMABLE_SESSION = booleanPreferencesKey("resumable_session")
        val SAVED_DICT_PAGE = intPreferencesKey("saved_dict_page")
        val SAVED_DICT_CURSOR = intPreferencesKey("saved_dict_cursor")
        val SAVED_DICT_KEYS_JSON = stringPreferencesKey("saved_dict_keys_json")
        val VOICE_API_ENDPOINT = stringPreferencesKey("voice_api_endpoint")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val CUSTOM_DHIKR_JSON = stringPreferencesKey("custom_dhikr_json")
        fun athanKey(key: PrayerKey) = booleanPreferencesKey("athan_${key.storageKey}")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        val todayStr = LocalDate.now().toString()
        val storedReadDate = p[Keys.LAST_READ_DATE] ?: ""
        val storedTasbihDate = p[Keys.TASBIH_DATE] ?: ""
        val storedAdhkarDate = p[Keys.ADHKAR_DATE] ?: ""

        val athanMap = PrayerKey.entries
            .filter { it.isFard }
            .associateWith { key -> p[Keys.athanKey(key)] ?: true }

        val hifzSet = (p[Keys.HIFZ_COMPLETED_SURAHS] ?: "")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

        UserPreferences(
            themeId = AppThemeId.fromKey(p[Keys.THEME]),
            cityId = p[Keys.CITY_ID] ?: "cairo",
            customLat = p[Keys.CUSTOM_LAT],
            customLon = p[Keys.CUSTOM_LON],
            customCityName = p[Keys.CUSTOM_CITY_NAME],
            calcMethod = PrayerCalcMethod.fromKey(p[Keys.CALC_METHOD]),
            athanEnabled = athanMap,
            prePrayerReminderMin = p[Keys.PRE_REMINDER_MIN] ?: 10,
            reciterId = p[Keys.RECITER_ID] ?: "husary",
            quranFontSizeSp = p[Keys.QURAN_FONT_SIZE] ?: 24f,
            continuousMushafMode = p[Keys.CONTINUOUS_MUSHAF] ?: false,
            mushafViewMode = MushafViewMode.fromKey(p[Keys.MUSHAF_VIEW_MODE]),
            lastReadSurah = p[Keys.LAST_READ_SURAH] ?: 1,
            lastReadAyah = p[Keys.LAST_READ_AYAH] ?: 1,
            lastReadPage = p[Keys.LAST_READ_PAGE] ?: 1,
            dailyGoalAyahs = p[Keys.DAILY_GOAL_AYAHS] ?: 20,
            todayReadAyahs = if (storedReadDate == todayStr) p[Keys.TODAY_READ_AYAHS] ?: 0 else 0,
            lastReadDateKey = storedReadDate,
            streakDays = p[Keys.STREAK_DAYS] ?: 0,
            tasbihTotalAllTime = p[Keys.TASBIH_TOTAL] ?: 0,
            tasbihTodayCount = if (storedTasbihDate == todayStr) p[Keys.TASBIH_TODAY] ?: 0 else 0,
            hifzCompletedSurahs = hifzSet,
            hifzMistakesCount = p[Keys.HIFZ_MISTAKES] ?: 0,
            hifzMistakesLog = decodeMistakes(p[Keys.HIFZ_MISTAKES_LOG_JSON]),
            hifzReviews = decodeReviews(p[Keys.HIFZ_REVIEWS_JSON]),
            adhkarDoneToday = if (storedAdhkarDate == todayStr) decodeIntMap(p[Keys.ADHKAR_DONE_JSON]) else emptyMap(),
            detectMistakes = p[Keys.DETECT_MISTAKES] ?: true,
            beepOnMistake = p[Keys.BEEP_ON_MISTAKE] ?: true,
            stopOnMistake = p[Keys.STOP_ON_MISTAKE] ?: true,
            detectTashkeel = p[Keys.DETECT_TASHKEEL] ?: false,
            resumableSession = p[Keys.RESUMABLE_SESSION] ?: true,
            savedDictationPage = p[Keys.SAVED_DICT_PAGE] ?: 0,
            savedDictationCursor = p[Keys.SAVED_DICT_CURSOR] ?: 0,
            savedDictationMatchedKeys = decodeStrings(p[Keys.SAVED_DICT_KEYS_JSON]).toSet(),
            voiceApiEndpoint = p[Keys.VOICE_API_ENDPOINT] ?: "",
            bookmarks = decodeBookmarks(p[Keys.BOOKMARKS_JSON]),
            customDhikrList = decodeStrings(p[Keys.CUSTOM_DHIKR_JSON])
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setTheme(themeId: AppThemeId) {
        context.dataStore.edit { it[Keys.THEME] = themeId.storageKey }
    }

    suspend fun setCity(cityId: String) {
        context.dataStore.edit {
            it[Keys.CITY_ID] = cityId
            it.remove(Keys.CUSTOM_LAT)
            it.remove(Keys.CUSTOM_LON)
            it.remove(Keys.CUSTOM_CITY_NAME)
        }
    }

    suspend fun setCalcMethod(method: PrayerCalcMethod) {
        context.dataStore.edit { it[Keys.CALC_METHOD] = method.storageKey }
    }

    suspend fun toggleAthan(key: PrayerKey, enabled: Boolean) {
        context.dataStore.edit { it[Keys.athanKey(key)] = enabled }
    }

    suspend fun setPreReminderMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.PRE_REMINDER_MIN] = minutes }
    }

    suspend fun setReciter(reciterId: String) {
        context.dataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun setQuranFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.QURAN_FONT_SIZE] = sizeSp.coerceIn(18f, 38f) }
    }

    suspend fun setContinuousMushafMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONTINUOUS_MUSHAF] = enabled }
    }

    suspend fun setMushafViewMode(mode: MushafViewMode) {
        context.dataStore.edit { it[Keys.MUSHAF_VIEW_MODE] = mode.storageKey }
    }

    suspend fun setLastReadPage(page: Int, surah: Int, ayah: Int = 1) {
        val today = LocalDate.now()
        val todayStr = today.toString()
        val yesterdayStr = today.minusDays(1).toString()
        context.dataStore.edit { p ->
            p[Keys.LAST_READ_PAGE] = page.coerceIn(1, 604)
            p[Keys.LAST_READ_SURAH] = surah
            p[Keys.LAST_READ_AYAH] = ayah
            val prevDate = p[Keys.LAST_READ_DATE] ?: ""
            if (prevDate != todayStr) {
                val prevStreak = p[Keys.STREAK_DAYS] ?: 0
                p[Keys.STREAK_DAYS] = if (prevDate == yesterdayStr) prevStreak + 1 else 1
                p[Keys.LAST_READ_DATE] = todayStr
            }
        }
    }

    suspend fun setRecitationSetting(
        detectMistakes: Boolean? = null,
        beepOnMistake: Boolean? = null,
        stopOnMistake: Boolean? = null,
        detectTashkeel: Boolean? = null,
        resumableSession: Boolean? = null
    ) {
        context.dataStore.edit { p ->
            detectMistakes?.let { p[Keys.DETECT_MISTAKES] = it }
            beepOnMistake?.let { p[Keys.BEEP_ON_MISTAKE] = it }
            stopOnMistake?.let { p[Keys.STOP_ON_MISTAKE] = it }
            detectTashkeel?.let { p[Keys.DETECT_TASHKEEL] = it }
            resumableSession?.let { p[Keys.RESUMABLE_SESSION] = it }
        }
    }

    suspend fun saveDictationSession(page: Int, cursor: Int, matchedKeys: Set<String>) {
        context.dataStore.edit { p ->
            p[Keys.SAVED_DICT_PAGE] = page
            p[Keys.SAVED_DICT_CURSOR] = cursor
            p[Keys.SAVED_DICT_KEYS_JSON] = encodeStrings(matchedKeys.toList())
        }
    }

    suspend fun clearDictationSession() {
        context.dataStore.edit { p ->
            p[Keys.SAVED_DICT_PAGE] = 0
            p[Keys.SAVED_DICT_CURSOR] = 0
            p[Keys.SAVED_DICT_KEYS_JSON] = "[]"
        }
    }

    suspend fun setDailyGoal(ayahs: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL_AYAHS] = ayahs.coerceIn(5, 200) }
    }

    suspend fun setVoiceEndpoint(url: String) {
        context.dataStore.edit { it[Keys.VOICE_API_ENDPOINT] = url.trim() }
    }

    suspend fun recordReadingProgress(surah: Int, ayah: Int, incrementAyahs: Int = 1) {
        val today = LocalDate.now()
        val todayStr = today.toString()
        val yesterdayStr = today.minusDays(1).toString()
        context.dataStore.edit { p ->
            p[Keys.LAST_READ_SURAH] = surah
            p[Keys.LAST_READ_AYAH] = ayah
            val prevDate = p[Keys.LAST_READ_DATE] ?: ""
            val prevToday = if (prevDate == todayStr) p[Keys.TODAY_READ_AYAHS] ?: 0 else 0
            p[Keys.TODAY_READ_AYAHS] = prevToday + incrementAyahs
            if (prevDate != todayStr) {
                val prevStreak = p[Keys.STREAK_DAYS] ?: 0
                p[Keys.STREAK_DAYS] = if (prevDate == yesterdayStr) prevStreak + 1 else 1
                p[Keys.LAST_READ_DATE] = todayStr
            }
        }
    }

    suspend fun incrementTasbih(delta: Int = 1) {
        val todayStr = LocalDate.now().toString()
        context.dataStore.edit { p ->
            val prevDate = p[Keys.TASBIH_DATE] ?: ""
            val prevToday = if (prevDate == todayStr) p[Keys.TASBIH_TODAY] ?: 0 else 0
            p[Keys.TASBIH_TODAY] = prevToday + delta
            p[Keys.TASBIH_DATE] = todayStr
            p[Keys.TASBIH_TOTAL] = (p[Keys.TASBIH_TOTAL] ?: 0) + delta
        }
    }

    suspend fun setAdhkarDoneCount(id: String, doneCount: Int) {
        val todayStr = LocalDate.now().toString()
        context.dataStore.edit { p ->
            val prevDate = p[Keys.ADHKAR_DATE] ?: ""
            val map = if (prevDate == todayStr) decodeIntMap(p[Keys.ADHKAR_DONE_JSON]).toMutableMap() else mutableMapOf()
            map[id] = doneCount
            p[Keys.ADHKAR_DATE] = todayStr
            p[Keys.ADHKAR_DONE_JSON] = encodeIntMap(map)
        }
    }

    suspend fun resetAdhkarCategory(ids: List<String>) {
        val todayStr = LocalDate.now().toString()
        context.dataStore.edit { p ->
            val prevDate = p[Keys.ADHKAR_DATE] ?: ""
            val map = if (prevDate == todayStr) decodeIntMap(p[Keys.ADHKAR_DONE_JSON]).toMutableMap() else mutableMapOf()
            ids.forEach { map.remove(it) }
            p[Keys.ADHKAR_DATE] = todayStr
            p[Keys.ADHKAR_DONE_JSON] = encodeIntMap(map)
        }
    }

    suspend fun addCustomDhikr(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { p ->
            val list = decodeStrings(p[Keys.CUSTOM_DHIKR_JSON]).toMutableList()
            if (!list.contains(clean)) {
                list.add(0, clean)
                p[Keys.CUSTOM_DHIKR_JSON] = encodeStrings(list.take(15))
            }
        }
    }

    suspend fun toggleHifzSurahCompleted(surahNum: Int) {
        context.dataStore.edit { p ->
            val set = (p[Keys.HIFZ_COMPLETED_SURAHS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableSet()
            if (!set.add(surahNum)) set.remove(surahNum)
            p[Keys.HIFZ_COMPLETED_SURAHS] = set.sorted().joinToString(",")
        }
    }

    suspend fun recordHifzMistake(record: HifzMistakeRecord) {
        context.dataStore.edit { p ->
            p[Keys.HIFZ_MISTAKES] = (p[Keys.HIFZ_MISTAKES] ?: 0) + 1
            val list = decodeMistakes(p[Keys.HIFZ_MISTAKES_LOG_JSON]).toMutableList()
            list.add(0, record)
            p[Keys.HIFZ_MISTAKES_LOG_JSON] = encodeMistakes(list.take(60))
        }
    }

    suspend fun clearMistakesForSurah(surahNum: Int) {
        context.dataStore.edit { p ->
            val list = decodeMistakes(p[Keys.HIFZ_MISTAKES_LOG_JSON]).filterNot { it.surah == surahNum }
            p[Keys.HIFZ_MISTAKES_LOG_JSON] = encodeMistakes(list)
        }
    }

    suspend fun recordHifzReviewSession(
        surah: Int,
        surahName: String,
        accuracy: Int,
        mistakes: Int,
        markCompletedIfHigh: Boolean = true
    ) {
        context.dataStore.edit { p ->
            val list = decodeReviews(p[Keys.HIFZ_REVIEWS_JSON]).toMutableList()
            val idx = list.indexOfFirst { it.surah == surah }
            val updated = if (idx >= 0) {
                val prev = list[idx]
                prev.copy(
                    lastReviewedAt = System.currentTimeMillis(),
                    reviewCount = prev.reviewCount + 1,
                    bestAccuracy = maxOf(prev.bestAccuracy, accuracy),
                    lastAccuracy = accuracy,
                    mistakeCount = mistakes
                )
            } else {
                HifzReviewRecord(
                    surah = surah,
                    surahName = surahName,
                    lastReviewedAt = System.currentTimeMillis(),
                    reviewCount = 1,
                    bestAccuracy = accuracy,
                    lastAccuracy = accuracy,
                    mistakeCount = mistakes
                )
            }
            if (idx >= 0) list.removeAt(idx)
            list.add(0, updated)
            p[Keys.HIFZ_REVIEWS_JSON] = encodeReviews(list.take(114))

            if (markCompletedIfHigh && accuracy >= 90) {
                val set = (p[Keys.HIFZ_COMPLETED_SURAHS] ?: "")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .toMutableSet()
                set.add(surah)
                p[Keys.HIFZ_COMPLETED_SURAHS] = set.sorted().joinToString(",")
            }
        }
    }

    suspend fun toggleOrUpdateBookmark(entry: BookmarkEntry, forceSave: Boolean = false) {
        context.dataStore.edit { p ->
            val list = decodeBookmarks(p[Keys.BOOKMARKS_JSON]).toMutableList()
            val idx = list.indexOfFirst { it.key == entry.key }
            if (idx >= 0) {
                if (forceSave) list[idx] = entry else list.removeAt(idx)
            } else {
                list.add(0, entry)
            }
            p[Keys.BOOKMARKS_JSON] = encodeBookmarks(list)
        }
    }

    suspend fun removeBookmark(key: String) {
        context.dataStore.edit { p ->
            val list = decodeBookmarks(p[Keys.BOOKMARKS_JSON]).filterNot { it.key == key }
            p[Keys.BOOKMARKS_JSON] = encodeBookmarks(list)
        }
    }

    private fun encodeBookmarks(list: List<BookmarkEntry>): String {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().apply {
                put("s", b.surah); put("a", b.ayah); put("sn", b.surahName)
                put("t", b.snippet); put("n", b.note); put("c", b.createdAt)
            })
        }
        return arr.toString()
    }

    private fun decodeBookmarks(raw: String?): List<BookmarkEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(BookmarkEntry(o.getInt("s"), o.getInt("a"), o.getString("sn"), o.getString("t"), o.optString("n", ""), o.optLong("c", 0L)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeMistakes(list: List<HifzMistakeRecord>): String {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("s", m.surah); put("a", m.ayah); put("sn", m.surahName)
                put("w", m.expectedWord); put("sp", m.spokenWord); put("t", m.timestamp)
            })
        }
        return arr.toString()
    }

    private fun decodeMistakes(raw: String?): List<HifzMistakeRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(HifzMistakeRecord(o.getInt("s"), o.getInt("a"), o.getString("sn"), o.getString("w"), o.optString("sp", ""), o.optLong("t", 0L)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeReviews(list: List<HifzReviewRecord>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("s", r.surah); put("sn", r.surahName); put("t", r.lastReviewedAt)
                put("rc", r.reviewCount); put("ba", r.bestAccuracy); put("la", r.lastAccuracy); put("mc", r.mistakeCount)
            })
        }
        return arr.toString()
    }

    private fun decodeReviews(raw: String?): List<HifzReviewRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(HifzReviewRecord(o.getInt("s"), o.getString("sn"), o.optLong("t", 0L), o.optInt("rc", 1), o.optInt("ba", 100), o.optInt("la", 100), o.optInt("mc", 0)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val it = obj.keys()
                while (it.hasNext()) { val k = it.next(); put(k, obj.optInt(k, 0)) }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeStrings(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStrings(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList { for (i in 0 until arr.length()) add(arr.getString(i)) }
        }.getOrDefault(emptyList())
    }
}
