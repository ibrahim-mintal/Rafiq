package com.rafiq.islamic.data.local

import android.content.Context
import com.rafiq.islamic.data.models.Ayah
import com.rafiq.islamic.data.models.AyahSearchResult
import com.rafiq.islamic.data.models.MushafLine
import com.rafiq.islamic.data.models.MushafLineType
import com.rafiq.islamic.data.models.MushafPage
import com.rafiq.islamic.data.models.MushafWordToken
import com.rafiq.islamic.data.models.RadioStation
import com.rafiq.islamic.data.models.Reciter
import com.rafiq.islamic.data.models.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.Normalizer

class QuranRepository(private val context: Context) {

    @Volatile
    private var cachedSurahs: List<Surah>? = null

    private val _surahsFlow = MutableStateFlow<List<Surah>>(emptyList())
    val surahsFlow: StateFlow<List<Surah>> = _surahsFlow.asStateFlow()

    @Volatile
    private var cachedMushafPages: List<MushafPage>? = null

    private val _mushafPagesFlow = MutableStateFlow<List<MushafPage>>(emptyList())
    val mushafPagesFlow: StateFlow<List<MushafPage>> = _mushafPagesFlow.asStateFlow()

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
            val sName = sObj.getString("name").replace("\uFEFF", "").trim()
            val ayahsArr = sObj.getJSONArray("ayahs")
            val ayahs = ArrayList<Ayah>(ayahsArr.length())
            for (j in 0 until ayahsArr.length()) {
                val aObj = ayahsArr.getJSONObject(j)
                val n = aObj.getInt("n")
                val text = aObj.getString("t").replace("\uFEFF", "").trim()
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
        _surahsFlow.value = list
        list
    }

    suspend fun getSurah(number: Int): Surah? = getSurahs().firstOrNull { it.number == number }

    suspend fun loadMushafPages(): List<MushafPage> = withContext(Dispatchers.IO) {
        cachedMushafPages?.let { return@withContext it }
        val json = context.assets.open("mushaf_15lines.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(json)
        val arr = root.getJSONArray("pages")
        val list = ArrayList<MushafPage>(arr.length())

        for (i in 0 until arr.length()) {
            val pObj = arr.getJSONObject(i)
            val pageNum = pObj.getInt("p")
            val juz = pObj.optInt("j", 1)
            val hizb = pObj.optInt("h", 1)
            val rub = pObj.optInt("r", 1)
            val linesArr = pObj.getJSONArray("lines")
            val lines = ArrayList<MushafLine>(linesArr.length())
            var pageWordCursor = 0

            for (j in 0 until linesArr.length()) {
                val lObj = linesArr.getJSONObject(j)
                val lineNum = lObj.getInt("l")
                when (lObj.getString("t")) {
                    "h" -> lines.add(
                        MushafLine(lineNumber = lineNum, type = MushafLineType.HEADER, surahNumber = lObj.optInt("s", 1))
                    )
                    "b" -> lines.add(
                        MushafLine(lineNumber = lineNum, type = MushafLineType.BASMALA, surahNumber = lObj.optInt("s", 1))
                    )
                    else -> {
                        val itemsArr = lObj.getJSONArray("items")
                        val tokens = ArrayList<MushafWordToken>(itemsArr.length())
                        for (k in 0 until itemsArr.length()) {
                            val tok = itemsArr.getJSONArray(k)
                            val txt = tok.getString(0).replace("\uFEFF", "").trim()
                            val sn = tok.getInt(1)
                            val an = tok.getInt(2)
                            val isEnd = tok.getInt(3) == 1
                            if (isEnd) {
                                tokens.add(MushafWordToken(txt, sn, an, isAyahEnd = true, wordIndexInPage = -1))
                            } else if (normalizeArabic(txt).isNotBlank()) {
                                tokens.add(MushafWordToken(txt, sn, an, isAyahEnd = false, wordIndexInPage = pageWordCursor++))
                            }
                        }
                        lines.add(MushafLine(lineNumber = lineNum, type = MushafLineType.WORDS, tokens = tokens))
                    }
                }
            }
            list.add(MushafPage(pageNum, juz, hizb, rub, lines))
        }
        cachedMushafPages = list
        _mushafPagesFlow.value = list
        list
    }

    suspend fun pageForSurah(surahNumber: Int): Int =
        getSurah(surahNumber)?.ayahs?.firstOrNull()?.page ?: 1

    suspend fun pageForAyah(surahNumber: Int, ayahNumber: Int): Int =
        getSurah(surahNumber)?.ayahs?.firstOrNull { it.numberInSurah == ayahNumber }?.page ?: 1

    suspend fun pageForJuz(juz: Int): Int {
        val pages = loadMushafPages()
        return pages.firstOrNull { it.juz == juz }?.pageNumber ?: 1
    }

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
        private val DIACRITICS_REGEX = Regex("[\\uFEFF\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u06DD\\u06DE\\u06E9]")
        private val BASMALA_NORM = listOf("بسم", "الله", "الرحمن", "الرحيم")

        fun normalizeArabic(input: String, expandDaggerAlif: Boolean = false): String {
            var s = Normalizer.normalize(input, Normalizer.Form.NFC)
            if (expandDaggerAlif) {
                s = s.replace('\u0670', 'ا')
            }
            s = s.replace(DIACRITICS_REGEX, "")
            s = s.replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ٱ', 'ا')
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .replace('ؤ', 'و')
                .replace('ئ', 'ي')
                .replace('ۥ', 'و')
                .replace('ۦ', 'ي')
            return s.replace(Regex("\\s+"), " ").trim()
        }

        /**
         * Strips leading Basmala reliably across all 112 surahs regardless of combining-mark ordering,
         * shadda on ba' (بِّسْمِ), or leading UTF-8 BOM.
         */
        fun stripLeadingBasmala(surahNumber: Int, ayahNumber: Int, text: String): String {
            val cleaned = text.replace("\uFEFF", "").trim()
            if (surahNumber == 1 || surahNumber == 9 || ayahNumber != 1) return cleaned
            val rawParts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (rawParts.size > 4) {
                val first4Norm = rawParts.take(4).map { normalizeArabic(it) }
                if (first4Norm == BASMALA_NORM) {
                    return rawParts.drop(4).joinToString(" ").trim()
                }
            }
            return cleaned
        }

        /**
         * Splits an ayah into real spoken/recited Quranic word tokens, discarding standalone
         * waqf/pause marks (ۛ ۖ ۗ ۚ ۙ ۜ ۞ ۩) so Hifz masking and speech recognition align 1-to-1.
         */
        fun extractWordTokens(text: String): List<String> {
            return text.replace("\uFEFF", "")
                .split(Regex("\\s+"))
                .filter { tok -> normalizeArabic(tok).isNotBlank() }
        }

        /**
         * Quran-aware fuzzy word matcher that bridges Uthmani script (e.g. الكتاب / الصلوة / الرحمن)
         * and standard Arabic ASR output (الكتاب / الصلاة / الرحمن).
         */
        fun isQuranWordMatch(expectedRaw: String, spokenRaw: String): Boolean {
            val e1 = normalizeArabic(expectedRaw, expandDaggerAlif = false)
            val e2 = normalizeArabic(expectedRaw, expandDaggerAlif = true)
            val sp = normalizeArabic(spokenRaw, expandDaggerAlif = false)
            if (e1.isEmpty() || sp.isEmpty()) return false
            if (sp == e1 || sp == e2) return true
            // Handle common waqf / tatweel / u-to-a mismatches (e.g. الصلوة vs الصلاه, الزكوة vs الزكاه)
            val eWaw = e1.replace("و", "ا")
            if (sp == eWaw) return true
            // Strip optional leading "و" / "ف" tolerance only if exact match fails on longer words
            val minLen = minOf(e1.length, sp.length)
            if (minLen >= 3) {
                if (levenshtein(e1, sp) <= 1 || levenshtein(e2, sp) <= 1) return true
            }
            if (minLen >= 5) {
                if (levenshtein(e1, sp) <= 2 || levenshtein(e2, sp) <= 2) return true
            }
            return false
        }

        private fun levenshtein(a: String, b: String): Int {
            if (a == b) return 0
            if (a.isEmpty()) return b.length
            if (b.isEmpty()) return a.length
            var prev = IntArray(b.length + 1) { it }
            var curr = IntArray(b.length + 1)
            for (i in 1..a.length) {
                curr[0] = i
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    curr[j] = minOf(
                        curr[j - 1] + 1,
                        prev[j] + 1,
                        prev[j - 1] + cost
                    )
                }
                val tmp = prev
                prev = curr
                curr = tmp
            }
            return prev[b.length]
        }
    }
}
