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
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val DAILY_GOAL_AYAHS = intPreferencesKey("daily_goal_ayahs")
        val TODAY_READ_AYAHS = intPreferencesKey("today_read_ayahs")
        val LAST_READ_DATE = stringPreferencesKey("last_read_date")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val TASBIH_TOTAL = intPreferencesKey("tasbih_total")
        val TASBIH_TODAY = intPreferencesKey("tasbih_today")
        val TASBIH_DATE = stringPreferencesKey("tasbih_date")
        val HIFZ_COMPLETED_SURAHS = stringPreferencesKey("hifz_completed_surahs")
        val HIFZ_MISTAKES = intPreferencesKey("hifz_mistakes")
        val VOICE_API_ENDPOINT = stringPreferencesKey("voice_api_endpoint")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val CUSTOM_DHIKR_JSON = stringPreferencesKey("custom_dhikr_json")
        fun athanKey(key: PrayerKey) = booleanPreferencesKey("athan_${key.storageKey}")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        val todayStr = LocalDate.now().toString()
        val storedReadDate = p[Keys.LAST_READ_DATE] ?: ""
        val storedTasbihDate = p[Keys.TASBIH_DATE] ?: ""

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
            lastReadSurah = p[Keys.LAST_READ_SURAH] ?: 1,
            lastReadAyah = p[Keys.LAST_READ_AYAH] ?: 1,
            dailyGoalAyahs = p[Keys.DAILY_GOAL_AYAHS] ?: 20,
            todayReadAyahs = if (storedReadDate == todayStr) p[Keys.TODAY_READ_AYAHS] ?: 0 else 0,
            lastReadDateKey = storedReadDate,
            streakDays = p[Keys.STREAK_DAYS] ?: 0,
            tasbihTotalAllTime = p[Keys.TASBIH_TOTAL] ?: 0,
            tasbihTodayCount = if (storedTasbihDate == todayStr) p[Keys.TASBIH_TODAY] ?: 0 else 0,
            hifzCompletedSurahs = hifzSet,
            hifzMistakesCount = p[Keys.HIFZ_MISTAKES] ?: 0,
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

    suspend fun setCustomLocation(lat: Double, lon: Double, label: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_LAT] = lat
            it[Keys.CUSTOM_LON] = lon
            it[Keys.CUSTOM_CITY_NAME] = label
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

    suspend fun incrementHifzMistakes() {
        context.dataStore.edit { p ->
            p[Keys.HIFZ_MISTAKES] = (p[Keys.HIFZ_MISTAKES] ?: 0) + 1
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
                put("s", b.surah)
                put("a", b.ayah)
                put("sn", b.surahName)
                put("t", b.snippet)
                put("n", b.note)
                put("c", b.createdAt)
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
                    add(
                        BookmarkEntry(
                            surah = o.getInt("s"),
                            ayah = o.getInt("a"),
                            surahName = o.getString("sn"),
                            snippet = o.getString("t"),
                            note = o.optString("n", ""),
                            createdAt = o.optLong("c", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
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
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptyList())
    }
}
