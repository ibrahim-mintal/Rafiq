package com.rafiq.islamic.data.local

import com.rafiq.islamic.data.models.CityPreset

object CityData {
    val cities: List<CityPreset> = listOf(
        CityPreset("cairo", "القاهرة", "مصر", 30.0444, 31.2357),
        CityPreset("alexandria", "الإسكندرية", "مصر", 31.2001, 29.9187),
        CityPreset("giza", "الجيزة", "مصر", 30.0131, 31.2089),
        CityPreset("mansoura", "المنصورة", "مصر", 31.0409, 31.3785),
        CityPreset("tanta", "طنطا", "مصر", 30.7865, 31.0004),
        CityPreset("portsaid", "بورسعيد", "مصر", 31.2653, 32.3019),
        CityPreset("luxor", "الأقصر", "مصر", 25.6872, 32.6396),
        CityPreset("aswan", "أسوان", "مصر", 24.0889, 32.8998),
        CityPreset("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262),
        CityPreset("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6112),
        CityPreset("riyadh", "الرياض", "السعودية", 24.7136, 46.6753),
        CityPreset("dubai", "دبي", "الإمارات", 25.2048, 55.2708),
        CityPreset("amman", "عمّان", "الأردن", 31.9539, 35.9106),
        CityPreset("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784),
        CityPreset("london", "لندن", "بريطانيا", 51.5072, -0.1276)
    )

    fun byId(id: String): CityPreset = cities.firstOrNull { it.id == id } ?: cities.first()
}
