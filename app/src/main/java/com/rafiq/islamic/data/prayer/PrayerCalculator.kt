package com.rafiq.islamic.data.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.Prayer
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.Qibla
import com.batoulapps.adhan.data.DateComponents
import com.rafiq.islamic.data.local.CityData
import com.rafiq.islamic.data.models.PrayerCalcMethod
import com.rafiq.islamic.data.models.PrayerEntry
import com.rafiq.islamic.data.models.PrayerKey
import com.rafiq.islamic.data.models.UserPreferences
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Date
import java.util.Locale

data class DailyPrayerSchedule(
    val entries: List<PrayerEntry>,
    val nextPrayerName: String,
    val nextPrayerKey: PrayerKey,
    val nextPrayerTimeMillis: Long,
    val nextPrayerFormatted: String,
    val qiblaDegrees: Double,
    val locationLabel: String
)

object PrayerCalculator {

    private val HIJRI_MONTHS_AR = arrayOf(
        "محرّم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوّال", "ذو القعدة", "ذو الحجة"
    )

    private val GREGORIAN_MONTHS_AR = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val DAYS_AR = arrayOf(
        "", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"
    )

    fun resolveCoordinates(prefs: UserPreferences): Triple<Double, Double, String> {
        val lat = prefs.customLat
        val lon = prefs.customLon
        val customName = prefs.customCityName
        if (lat != null && lon != null && !customName.isNullOrBlank()) {
            return Triple(lat, lon, customName)
        }
        val city = CityData.byId(prefs.cityId)
        return Triple(city.latitude, city.longitude, city.nameAr)
    }

    private fun toAdhanMethod(method: PrayerCalcMethod) = when (method) {
        PrayerCalcMethod.EGYPTIAN -> CalculationMethod.EGYPTIAN
        PrayerCalcMethod.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA
        PrayerCalcMethod.MWL -> CalculationMethod.MUSLIM_WORLD_LEAGUE
        PrayerCalcMethod.ISNA -> CalculationMethod.NORTH_AMERICA
        PrayerCalcMethod.KARACHI -> CalculationMethod.KARACHI
    }

    fun calculateToday(prefs: UserPreferences, nowMillis: Long = System.currentTimeMillis()): DailyPrayerSchedule {
        val (lat, lon, label) = resolveCoordinates(prefs)
        val coords = Coordinates(lat, lon)
        val params = toAdhanMethod(prefs.calcMethod).parameters.apply {
            madhab = Madhab.SHAFI
        }
        val nowDate = Date(nowMillis)
        val todayDc = DateComponents.from(nowDate)
        val pt = PrayerTimes(coords, todayDc, params)

        val next = pt.nextPrayer(nowDate)
        val (nextKey, nextTimeMillis) = if (next == Prayer.NONE || next == null) {
            val tomorrow = Date(nowMillis + 86_400_000L)
            val tPt = PrayerTimes(coords, DateComponents.from(tomorrow), params)
            PrayerKey.FAJR to tPt.fajr.time
        } else {
            mapAdhanPrayer(next) to pt.timeForPrayer(next).time
        }

        val timeFmt = SimpleDateFormat("hh:mm a", Locale("ar"))
        val rawPairs = listOf(
            PrayerKey.FAJR to pt.fajr.time,
            PrayerKey.SUNRISE to pt.sunrise.time,
            PrayerKey.DHUHR to pt.dhuhr.time,
            PrayerKey.ASR to pt.asr.time,
            PrayerKey.MAGHRIB to pt.maghrib.time,
            PrayerKey.ISHA to pt.isha.time
        )

        val entries = rawPairs.map { (key, time) ->
            PrayerEntry(
                key = key,
                timeMillis = time,
                formattedTime = formatTime12h(time, timeFmt),
                isNext = (key == nextKey && time >= nowMillis - 60_000L)
            )
        }

        val qibla = Qibla(coords).direction
        return DailyPrayerSchedule(
            entries = entries,
            nextPrayerName = nextKey.nameAr,
            nextPrayerKey = nextKey,
            nextPrayerTimeMillis = nextTimeMillis,
            nextPrayerFormatted = formatTime12h(nextTimeMillis, timeFmt),
            qiblaDegrees = qibla,
            locationLabel = label
        )
    }

    private fun mapAdhanPrayer(p: Prayer): PrayerKey = when (p) {
        Prayer.FAJR -> PrayerKey.FAJR
        Prayer.SUNRISE -> PrayerKey.SUNRISE
        Prayer.DHUHR -> PrayerKey.DHUHR
        Prayer.ASR -> PrayerKey.ASR
        Prayer.MAGHRIB -> PrayerKey.MAGHRIB
        Prayer.ISHA -> PrayerKey.ISHA
        Prayer.NONE -> PrayerKey.FAJR
    }

    private fun formatTime12h(millis: Long, fmt: SimpleDateFormat): String {
        return fmt.format(Date(millis))
            .replace("AM", "ص")
            .replace("PM", "م")
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long): String {
        val diffSec = ((targetMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        val h = diffSec / 3600
        val m = (diffSec % 3600) / 60
        val s = diffSec % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun todayHijriAr(): String {
        return runCatching {
            val h = HijrahDate.now()
            val d = h.get(ChronoField.DAY_OF_MONTH)
            val m = HIJRI_MONTHS_AR[(h.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)]
            val y = h.get(ChronoField.YEAR)
            "$d $m $y هـ"
        }.getOrDefault("")
    }

    fun todayGregorianAr(): String {
        val now = LocalDate.now()
        val dow = DAYS_AR[now.dayOfWeek.value]
        val m = GREGORIAN_MONTHS_AR[now.monthValue - 1]
        return "$dow ${now.dayOfMonth} $m ${now.year}"
    }
}
