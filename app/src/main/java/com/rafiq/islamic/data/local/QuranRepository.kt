package com.rafiq.islamic.data.local

import android.content.Context
import com.rafiq.islamic.data.models.Ayah
import com.rafiq.islamic.data.models.AyahSearchResult
import com.rafiq.islamic.data.models.RadioStation
import com.rafiq.islamic.data.models.Reciter
import com.rafiq.islamic.data.models.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.Normalizer

class QuranRepository(private val context: Context) {

    @Volatile
    private var cachedSurahs: List<Surah>? = null

    @Volatile
    private var cachedTafsir: Map<Int, List<String>>? = null

    @Volatile
    private var cachedNormalizedAyahs: List<IndexedAyah>? = null

    private data class IndexedAyah(
        val surahNumber: Int,
        val surahName: String,
        val ayahNumber: Int,
        val rawText: String,
        val normalized: String
    )

    val reciters: List<Reciter> = listOf(
        Reciter("husary", "الشيخ محمود خليل الحصري", "مرتّل • مثالي للحفظ", "Husary_128kbps"),
        Reciter("minshawi", "الشيخ محمد صديق المنشاوي", "مرتّل • تلاوة خاشعة", "Minshawy_Murattal_128kbps"),
        Reciter("abdulbasit", "الشيخ عبد الباسط عبد الصمد", "مرتّل", "Abdul_Basit_Murattal_192kbps"),
        Reciter("alafasy", "الشيخ مشاري راشد العفاسي", "مرتّل", "Alafasy_128kbps"),
        Reciter("maher", "الشيخ ماهر المعيقلي", "مرتّل", "MaherAlMuaiqly128kbps")
    )

    val curatedRadios: List<RadioStation> = listOf(
        RadioStation("mix", "الإذاعة العامة للقرآن الكريم", "تلاوات متنوعة لكبار القراء", "https://backup.qurango.net/radio/mix", "عامة"),
        RadioStation("tarateel", "تراتيل قصيرة متميزة", "بث مباشر على مدار الساعة", "https://backup.qurango.net/radio/tarateel", "عامة"),
        RadioStation("husary", "إذاعة الشيخ محمود خليل الحصري", "المصحف المرتل — للتجويد والحفظ", "https://backup.qurango.net/radio/mahmoud_khalil_alhussary", "قراء"),
        RadioStation("minshawi", "إذاعة الشيخ محمد صديق المنشاوي", "المصحف المرتل — تلاوة خاشعة", "https://backup.qurango.net/radio/mohammed_siddiq_alminshawi", "قراء"),
        RadioStation("abdulbasit", "إذاعة الشيخ عبد الباسط عبد الصمد", "المصحف المجود", "https://backup.qurango.net/radio/abdulbasit_abdulsamad_mojawwad", "قراء"),
        RadioStation("banna", "إذاعة الشيخ محمود علي البنا", "المصحف المرتل", "https://backup.qurango.net/radio/mahmoud_ali__albanna", "قراء"),
        RadioStation("tablawi", "إذاعة الشيخ محمد الطبلاوي", "تلاوات مختارة", "https://backup.qurango.net/radio/mohammad_altablaway", "قراء"),
        RadioStation("alafasy", "إذاعة الشيخ مشاري العفاسي", "المصحف المرتل", "https://backup.qurango.net/radio/mishary_alafasi", "قراء"),
        RadioStation("maher", "إذاعة الشيخ ماهر المعيقلي", "المصحف المرتل", "https://backup.qurango.net/radio/maher", "قراء"),
        RadioStation("sabah", "إذاعة أذكار الصباح", "أذكار الصباح بأصوات هادئة", "https://backup.qurango.net/radio/athkar_sabah", "أذكار"),
        RadioStation("masa", "إذاعة أذكار المساء", "أذكار المساء والسكينة", "https://backup.qurango.net/radio/athkar_masa", "أذكار"),
        RadioStation("roqiah", "إذاعة الرقية الشرعية", "آيات السكينة والرقية", "https://backup.qurango.net/radio/roqiah", "أذكار"),
        RadioStation("tafseer", "إذاعة تفسير القرآن الكريم", "شروح وتفسير ميسّر", "https://backup.qurango.net/radio/tafseer", "تفسير"),
        RadioStation("mukhtasar", "المختصر في تفسير القرآن", "خواطر وفوائد قرآنية", "https://backup.qurango.net/radio/mukhtasartafsir", "تفسير"),
        RadioStation("fatwa", "إذاعة الفتاوى العامة", "أجوبة علمية ميسّرة", "https://backup.qurango.net/radio/fatwa", "تفسير")
    )

    suspend fun getSurahs(): List<Surah> = withContext(Dispatchers.IO) {
        cachedSurahs?.let { return@withContext it }
        val json = context.assets.open("quran_uthmani.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(json)
        val arr = root.getJSONArray("surahs")
        val list = ArrayList<Surah>(arr.length())
        val idxList = ArrayList<IndexedAyah>(6300)

        for (i in 0 until arr.length()) {
            val sObj = arr.getJSONObject(i)
            val sNum = sObj.getInt("num")
            val sName = sObj.getString("name")
            val ayahsArr = sObj.getJSONArray("ayahs")
            val ayahs = ArrayList<Ayah>(ayahsArr.length())
            for (j in 0 until ayahsArr.length()) {
                val aObj = ayahsArr.getJSONObject(j)
                val n = aObj.getInt("n")
                val text = aObj.getString("t")
                ayahs.add(
                    Ayah(
                        numberInSurah = n,
                        globalNumber = aObj.getInt("g"),
                        text = text,
                        juz = aObj.getInt("j"),
                        page = aObj.getInt("p"),
                        hizbQuarter = aObj.getInt("h")
                    )
                )
                idxList.add(IndexedAyah(sNum, sName, n, text, normalizeArabic(text)))
            }
            list.add(
                Surah(
                    number = sNum,
                    name = sName,
                    englishName = sObj.getString("en"),
                    revelationType = sObj.getString("rev"),
                    ayahs = ayahs
                )
            )
        }
        cachedSurahs = list
        cachedNormalizedAyahs = idxList
        list
    }

    suspend fun getSurah(number: Int): Surah? = getSurahs().firstOrNull { it.number == number }

    suspend fun getTafsirForAyah(surahNumber: Int, ayahNumber: Int): String = withContext(Dispatchers.IO) {
        val map = cachedTafsir ?: run {
            val json = context.assets.open("tafsir_muyassar.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(json)
            val built = mutableMapOf<Int, List<String>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = root.getJSONArray(key)
                val items = ArrayList<String>(arr.length())
                for (i in 0 until arr.length()) items.add(arr.getString(i))
                built[key.toInt()] = items
            }
            cachedTafsir = built
            built
        }
        val list = map[surahNumber] ?: return@withContext "التفسير غير متاح حالياً لهذه الآية."
        list.getOrNull(ayahNumber - 1) ?: "التفسير غير متاح حالياً لهذه الآية."
    }

    suspend fun searchAyahs(query: String, limit: Int = 50): List<AyahSearchResult> = withContext(Dispatchers.IO) {
        val clean = normalizeArabic(query)
        if (clean.length < 2) return@withContext emptyList()
        if (cachedNormalizedAyahs == null) getSurahs()
        val source = cachedNormalizedAyahs ?: return@withContext emptyList()
        val results = ArrayList<AyahSearchResult>()
        for (item in source) {
            if (item.normalized.contains(clean)) {
                results.add(AyahSearchResult(item.surahNumber, item.surahName, item.ayahNumber, item.rawText))
                if (results.size >= limit) break
            }
        }
        results
    }

    fun getReciterById(id: String): Reciter = reciters.firstOrNull { it.id == id } ?: reciters.first()

    companion object {
        private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

        fun normalizeArabic(input: String): String {
            var s = Normalizer.normalize(input, Normalizer.Form.NFC)
            s = s.replace(DIACRITICS_REGEX, "")
            s = s.replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ٱ', 'ا')
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .replace('ؤ', 'و')
                .replace('ئ', 'ي')
            return s.replace(Regex("\\s+"), " ").trim()
        }

        fun stripLeadingBasmala(surahNumber: Int, ayahNumber: Int, text: String): String {
            if (surahNumber == 1 || surahNumber == 9 || ayahNumber != 1) return text
            val markers = listOf(
                "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ",
                "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ",
                "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ "
            )
            for (m in markers) {
                if (text.startsWith(m)) return text.removePrefix(m).trim()
            }
            return text
        }
    }
}
