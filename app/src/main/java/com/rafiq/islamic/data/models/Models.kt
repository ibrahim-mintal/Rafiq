package com.rafiq.islamic.data.models

enum class AppThemeId(
    val storageKey: String,
    val titleAr: String,
    val subtitleEn: String,
    val badgeAr: String,
    val descAr: String,
    val isDark: Boolean
) {
    EMERALD_GOLD(
        storageKey = "emerald_gold",
        titleAr = "زمرد وذهب",
        subtitleEn = "Emerald & Warm Gold",
        badgeAr = "الافتراضي",
        descAr = "زمردي عميق وذهب دافئ على خلفية عاجية مريحة للعين.",
        isDark = false
    ),
    PARCHMENT_SAGE(
        storageKey = "parchment_sage",
        titleAr = "رقّ ورمال",
        subtitleEn = "Warm Parchment & Sage",
        badgeAr = "مريح للقراءة",
        descAr = "ألوان ورق المصحف الدافئة مع الأخضر المريمي والبرونز.",
        isDark = false
    ),
    MIDNIGHT_NOOR(
        storageKey = "midnight_noor",
        titleAr = "ليل سكينة",
        subtitleEn = "Midnight Noor",
        badgeAr = "داكن • AMOLED",
        descAr = "كحلي ليلي عميق مع فيروزي مضيء وذهب هادئ لقيام الليل.",
        isDark = true
    ),
    ANDALUSIAN_LIGHT(
        storageKey = "andalusian_light",
        titleAr = "صفاء أندلسي",
        subtitleEn = "Contemporary Andalusian",
        badgeAr = "هندسي عصري",
        descAr = "لازوردي أندلسي وتركواز ولمسة مرجانية فوق خلفية نقية.",
        isDark = false
    );

    companion object {
        fun fromKey(key: String?): AppThemeId =
            entries.firstOrNull { it.storageKey == key } ?: EMERALD_GOLD
    }
}

enum class MushafViewMode(val storageKey: String, val titleAr: String, val subtitleAr: String) {
    MUSHAF_15_LINES(
        storageKey = "mushaf_15",
        titleAr = "مصحف",
        subtitleAr = "المصحف المدني (١٤٠٥) — ٦٠٤ صفحة"
    ),
    AYAH_TEXT(
        storageKey = "ayah_text",
        titleAr = "نص قرآني",
        subtitleAr = "نص قرآني قابل لتغيير الحجم مع التفسير"
    );

    companion object {
        fun fromKey(key: String?): MushafViewMode =
            entries.firstOrNull { it.storageKey == key } ?: MUSHAF_15_LINES
    }
}

data class MushafWordToken(
    val text: String,
    val surah: Int,
    val ayah: Int,
    val isAyahEnd: Boolean,
    val wordIndexInPage: Int // -1 for ayah end marker
) {
    val key: String get() = "$surah:$ayah:$wordIndexInPage"
}

enum class MushafLineType { HEADER, BASMALA, WORDS }

data class MushafLine(
    val lineNumber: Int,
    val type: MushafLineType,
    val surahNumber: Int = 0,
    val tokens: List<MushafWordToken> = emptyList()
)

data class MushafPage(
    val pageNumber: Int,
    val juz: Int,
    val hizb: Int,
    val rub: Int,
    val lines: List<MushafLine>
)

data class Ayah(
    val numberInSurah: Int,
    val globalNumber: Int,
    val text: String,
    val juz: Int,
    val page: Int,
    val hizbQuarter: Int
)

data class Surah(
    val number: Int,
    val name: String,
    val englishName: String,
    val revelationType: String,
    val ayahs: List<Ayah>
) {
    val isMeccan: Boolean get() = revelationType.equals("Meccan", ignoreCase = true)
    val revelationTypeAr: String get() = if (isMeccan) "مكية" else "مدنية"
}

data class AyahSearchResult(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val text: String
)

data class AdhkarItem(
    val id: String,
    val title: String,
    val text: String,
    val count: Int,
    val note: String,
    val category: AdhkarCategory
)

enum class AdhkarCategory(val titleAr: String) {
    MORNING("أذكار الصباح"),
    EVENING("أذكار المساء"),
    AFTER_PRAYER("أذكار بعد الصلاة")
}

data class TasbihPreset(
    val id: String,
    val text: String,
    val meaning: String,
    val defaultTarget: Int
)

data class RadioStation(
    val id: String,
    val name: String,
    val subtitle: String,
    val url: String,
    val category: String
)

data class Reciter(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val folder: String
) {
    fun ayahAudioUrl(surah: Int, ayah: Int): String {
        val s = surah.toString().padStart(3, '0')
        val a = ayah.toString().padStart(3, '0')
        return "https://everyayah.com/data/$folder/$s$a.mp3"
    }
}

data class CityPreset(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double
)

enum class PrayerKey(val storageKey: String, val nameAr: String, val isFard: Boolean) {
    FAJR("fajr", "الفجر", true),
    SUNRISE("sunrise", "الشروق", false),
    DHUHR("dhuhr", "الظهر", true),
    ASR("asr", "العصر", true),
    MAGHRIB("maghrib", "المغرب", true),
    ISHA("isha", "العشاء", true)
}

enum class PrayerCalcMethod(val storageKey: String, val titleAr: String) {
    EGYPTIAN("egyptian", "الهيئة المصرية العامة للمساحة"),
    UMM_AL_QURA("umm_al_qura", "أم القرى (مكة المكرمة)"),
    MWL("mwl", "رابطة العالم الإسلامي"),
    ISNA("isna", "أمريكا الشمالية (ISNA)"),
    KARACHI("karachi", "جامعة العلوم الإسلامية (كراتشي)");

    companion object {
        fun fromKey(key: String?): PrayerCalcMethod =
            entries.firstOrNull { it.storageKey == key } ?: EGYPTIAN
    }
}

data class PrayerEntry(
    val key: PrayerKey,
    val timeMillis: Long,
    val formattedTime: String,
    val isNext: Boolean
)

data class BookmarkEntry(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val snippet: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val key: String get() = "$surah:$ayah"
}

enum class HifzHideMode(val storageKey: String, val labelAr: String, val descAr: String) {
    SHOW_ALL("show_all", "قراءة", "عرض الآيات كاملة"),
    HIDE_ALL("hide_all", "إخفاء كامل", "اختبار الحفظ مع التلميح والتسميع"),
    FIRST_WORD_HINT("first_word", "أول كلمة", "إظهار بداية كل آية وإخفاء الباقي"),
    ALTERNATE_WORDS("alternate", "نصف مخفي", "إخفاء كلمة وإظهار كلمة")
}

data class HifzMistakeRecord(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val expectedWord: String,
    val spokenWord: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class HifzReviewRecord(
    val surah: Int,
    val surahName: String,
    val lastReviewedAt: Long = System.currentTimeMillis(),
    val reviewCount: Int = 1,
    val bestAccuracy: Int = 100,
    val lastAccuracy: Int = 100,
    val mistakeCount: Int = 0
)

data class UserPreferences(
    val themeId: AppThemeId = AppThemeId.EMERALD_GOLD,
    val cityId: String = "cairo",
    val customLat: Double? = null,
    val customLon: Double? = null,
    val customCityName: String? = null,
    val calcMethod: PrayerCalcMethod = PrayerCalcMethod.EGYPTIAN,
    val athanEnabled: Map<PrayerKey, Boolean> = PrayerKey.entries
        .filter { it.isFard }
        .associateWith { true },
    val prePrayerReminderMin: Int = 10,
    val reciterId: String = "husary",
    val quranFontSizeSp: Float = 24f,
    val continuousMushafMode: Boolean = false,
    val mushafViewMode: MushafViewMode = MushafViewMode.MUSHAF_15_LINES,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val lastReadPage: Int = 1,
    val dailyGoalAyahs: Int = 20,
    val todayReadAyahs: Int = 0,
    val lastReadDateKey: String = "",
    val streakDays: Int = 0,
    val tasbihTotalAllTime: Int = 0,
    val tasbihTodayCount: Int = 0,
    val hifzCompletedSurahs: Set<Int> = emptySet(),
    val hifzMistakesCount: Int = 0,
    val hifzMistakesLog: List<HifzMistakeRecord> = emptyList(),
    val hifzReviews: List<HifzReviewRecord> = emptyList(),
    val adhkarDoneToday: Map<String, Int> = emptyMap(),
    // Recitation Settings (matching user screenshots)
    val detectMistakes: Boolean = true,
    val beepOnMistake: Boolean = true,
    val stopOnMistake: Boolean = true,
    val detectTashkeel: Boolean = false,
    val resumableSession: Boolean = true,
    val savedDictationPage: Int = 0,
    val savedDictationCursor: Int = 0,
    val savedDictationMatchedKeys: Set<String> = emptySet(),
    val voiceApiEndpoint: String = "",
    val bookmarks: List<BookmarkEntry> = emptyList(),
    val customDhikrList: List<String> = emptyList()
)
