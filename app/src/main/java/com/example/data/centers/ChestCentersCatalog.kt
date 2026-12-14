package com.example.data.centers

import android.net.Uri

data class EmergencyContact(
    val id: String,
    val number: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val isUrgent: Boolean
)

enum class CenterRegion(val key: String, val labelAr: String, val labelEn: String) {
    ALL("ALL", "الكل", "All"),
    CAIRO("CAIRO", "القاهرة", "Cairo"),
    GIZA("GIZA", "الجيزة", "Giza"),
    ALEXANDRIA("ALEXANDRIA", "الإسكندرية", "Alexandria"),
    DELTA("DELTA", "الدلتا", "Delta"),
    UPPER_EGYPT("UPPER_EGYPT", "الصعيد", "Upper Egypt")
}

data class ChestCenter(
    val id: String,
    val region: CenterRegion,
    val cityAr: String,
    val cityEn: String,
    val nameAr: String,
    val nameEn: String,
    val addressAr: String,
    val addressEn: String,
    val servicesAr: List<String>,
    val servicesEn: List<String>,
    val mapQuery: String
)

object ChestCentersCatalog {

    val emergencyContacts: List<EmergencyContact> = listOf(
        EmergencyContact(
            id = "ambulance",
            number = "123",
            titleAr = "الإسعاف الطبي",
            titleEn = "Medical Ambulance",
            subtitleAr = "لحالات ضيق التنفس الحاد أو الطوارئ",
            subtitleEn = "For acute breathing distress or emergencies",
            isUrgent = true
        ),
        EmergencyContact(
            id = "moh_hotline",
            number = "105",
            titleAr = "خط وزارة الصحة",
            titleEn = "Health Ministry Hotline",
            subtitleAr = "استفسارات الصدرية والدرن ومراكز الفحص",
            subtitleEn = "Chest, TB & screening center inquiries",
            isUrgent = false
        ),
        EmergencyContact(
            id = "unified_emergency",
            number = "112",
            titleAr = "الطوارئ الموحد",
            titleEn = "Unified Emergency",
            subtitleAr = "رقم الطوارئ العام على مدار 24 ساعة",
            subtitleEn = "24/7 general emergency assistance",
            isUrgent = false
        )
    )

    val centers: List<ChestCenter> = listOf(
        ChestCenter(
            id = "abbassia_chest",
            region = CenterRegion.CAIRO,
            cityAr = "القاهرة",
            cityEn = "Cairo",
            nameAr = "مستشفى صدر العباسية",
            nameEn = "Abbassia Chest Hospital",
            addressAr = "حي العباسية • شارع السكة البيضاء، القاهرة",
            addressEn = "El-Sekka El-Beida St, Abbassia, Cairo",
            servicesAr = listOf("فحص البلغم", "أشعة الصدر", "عيادة الدرن", "طوارئ الصدر"),
            servicesEn = listOf("Sputum Test", "Chest X-Ray", "TB Clinic", "Chest ER"),
            mapQuery = "Abbassia Chest Hospital Cairo"
        ),
        ChestCenter(
            id = "mamoura_chest",
            region = CenterRegion.ALEXANDRIA,
            cityAr = "الإسكندرية",
            cityEn = "Alexandria",
            nameAr = "مستشفى صدر المعمورة",
            nameEn = "El-Mamoura Chest Hospital",
            addressAr = "المعمورة البلد • شرق الإسكندرية",
            addressEn = "El-Mamoura El-Balad, East Alexandria",
            servicesAr = listOf("فحص البلغم", "أشعة الصدر", "عيادة الدرن"),
            servicesEn = listOf("Sputum Test", "Chest X-Ray", "TB Clinic"),
            mapQuery = "El Mamoura Chest Hospital Alexandria"
        ),
        ChestCenter(
            id = "omrania_chest",
            region = CenterRegion.GIZA,
            cityAr = "الجيزة",
            cityEn = "Giza",
            nameAr = "مستشفى صدر العمرانية",
            nameEn = "El-Omrania Chest Hospital",
            addressAr = "العمرانية الشرقية • الجيزة",
            addressEn = "El-Omrania El-Sharqiya, Giza",
            servicesAr = listOf("عيادات الصدر", "أشعة الصدر", "تحاليل الدرن"),
            servicesEn = listOf("Chest Clinics", "Chest X-Ray", "TB Screening"),
            mapQuery = "مستشفى صدر العمرانية الجيزة"
        ),
        ChestCenter(
            id = "imbaba_chest",
            region = CenterRegion.GIZA,
            cityAr = "الجيزة",
            cityEn = "Giza",
            nameAr = "مستشفى صدر إمبابة",
            nameEn = "Imbaba Chest Hospital",
            addressAr = "كورنيش النيل / منطقة إمبابة • الجيزة",
            addressEn = "Imbaba District, Giza",
            servicesAr = listOf("فحص البلغم", "أشعة الصدر", "متابعة الحالات"),
            servicesEn = listOf("Sputum Test", "Chest X-Ray", "Follow-up Care"),
            mapQuery = "مستشفى صدر إمبابة الجيزة"
        ),
        ChestCenter(
            id = "mansoura_chest",
            region = CenterRegion.DELTA,
            cityAr = "الدقهلية",
            cityEn = "Dakahlia",
            nameAr = "مستشفى صدر المنصورة",
            nameEn = "Mansoura Chest Hospital",
            addressAr = "مدينة المنصورة • محافظة الدقهلية",
            addressEn = "Mansoura City, Dakahlia",
            servicesAr = listOf("فحص البلغم", "أشعة الصدر", "عيادة الدرن"),
            servicesEn = listOf("Sputum Test", "Chest X-Ray", "TB Clinic"),
            mapQuery = "Mansoura Chest Hospital Dakahlia"
        ),
        ChestCenter(
            id = "tanta_chest",
            region = CenterRegion.DELTA,
            cityAr = "الغربية",
            cityEn = "Gharbia",
            nameAr = "مستشفى صدر طنطا",
            nameEn = "Tanta Chest Hospital",
            addressAr = "شارع مستشفى الصدر • طنطا، الغربية",
            addressEn = "Tanta, Gharbia Governorate",
            servicesAr = listOf("عيادات الصدر", "أشعة الصدر", "فحص الدرن"),
            servicesEn = listOf("Chest Clinics", "Chest X-Ray", "TB Screening"),
            mapQuery = "Tanta Chest Hospital Gharbia"
        ),
        ChestCenter(
            id = "assiut_chest",
            region = CenterRegion.UPPER_EGYPT,
            cityAr = "أسيوط",
            cityEn = "Assiut",
            nameAr = "مستشفى صدر أسيوط",
            nameEn = "Assiut Chest Hospital",
            addressAr = "حي شرق • مدينة أسيوط",
            addressEn = "Assiut City, Assiut",
            servicesAr = listOf("فحص البلغم", "أشعة الصدر", "طوارئ الصدر"),
            servicesEn = listOf("Sputum Test", "Chest X-Ray", "Chest ER"),
            mapQuery = "Assiut Chest Hospital"
        ),
        ChestCenter(
            id = "luxor_chest",
            region = CenterRegion.UPPER_EGYPT,
            cityAr = "الأقصر",
            cityEn = "Luxor",
            nameAr = "مستشفى صدر الأقصر (مستوصف الصدر)",
            nameEn = "Luxor Chest Dispensary & Clinic",
            addressAr = "مدينة الأقصر • محافظة الأقصر",
            addressEn = "Luxor City, Luxor",
            servicesAr = listOf("عيادة الصدر", "أشعة الصدر", "فحص الدرن"),
            servicesEn = listOf("Chest Clinic", "Chest X-Ray", "TB Screening"),
            mapQuery = "مستشفى صدر الأقصر"
        )
    )

    fun filterCenters(region: CenterRegion, query: String): List<ChestCenter> {
        val trimmed = query.trim()
        return centers.filter { center ->
            val matchesRegion = region == CenterRegion.ALL || center.region == region
            val matchesQuery = trimmed.isEmpty() ||
                center.nameAr.contains(trimmed, ignoreCase = true) ||
                center.nameEn.contains(trimmed, ignoreCase = true) ||
                center.cityAr.contains(trimmed, ignoreCase = true) ||
                center.cityEn.contains(trimmed, ignoreCase = true) ||
                center.addressAr.contains(trimmed, ignoreCase = true) ||
                center.addressEn.contains(trimmed, ignoreCase = true)
            matchesRegion && matchesQuery
        }
    }

    fun buildMapsSearchQuery(cityOrArea: String, isArabic: Boolean): String {
        val area = cityOrArea.trim()
        return if (area.isNotEmpty()) {
            if (isArabic) "مستشفى صدرية $area" else "chest hospital TB clinic $area"
        } else {
            if (isArabic) "مستشفى الأمراض الصدرية" else "chest hospital TB screening clinic"
        }
    }

    fun buildGoogleMapsWebUrl(query: String): String {
        val encoded = Uri.encode(query)
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun buildGeoUri(query: String): String {
        val encoded = Uri.encode(query)
        return "geo:0,0?q=$encoded"
    }
}
