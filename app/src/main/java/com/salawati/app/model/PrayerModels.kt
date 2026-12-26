package com.salawati.app.model

enum class Prayer(val id: String, val arabicName: String) {
    FAJR("fajr", "الفجر"),
    DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"),
    MAGHRIB("maghrib", "المغرب"),
    ISHA("isha", "العشاء");

    companion object {
        fun fromId(id: String): Prayer? = entries.firstOrNull { it.id == id }
    }
}

enum class SunnahPrayer(val id: String, val prayer: Prayer, val label: String) {
    FAJR_SUNNAH("fajr_sunnah", Prayer.FAJR, "سنة"),
    DUHA("duha", Prayer.FAJR, "الضحى"),
    DHUHR_BEFORE("dhuhr_before", Prayer.DHUHR, "قبلية"),
    DHUHR_AFTER("dhuhr_after", Prayer.DHUHR, "بعدية"),
    ASR_BEFORE("asr_before", Prayer.ASR, "قبلية"),
    MAGHRIB_AFTER("maghrib_after", Prayer.MAGHRIB, "بعدية"),
    ISHA_AFTER("isha_after", Prayer.ISHA, "بعدية"),
    WITR("witr", Prayer.ISHA, "وتر");

    companion object {
        fun forPrayer(prayer: Prayer): List<SunnahPrayer> =
            entries.filter { it.prayer == prayer }
    }
}

enum class PrayerStatus(val id: String, val label: String, val cardLabel: String) {
    JAMAA("jamaa", "صليت في جماعة", "في جماعة"),
    ALONE("alone", "صليت بمفردك", "بمفردك"),
    MISSED("missed", "فائتة", "فائتة"),
    NONE("none", "لم تُسجَّل بعد", "غير مسجّلة");

    companion object {
        fun fromId(id: String?): PrayerStatus = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class StatsPeriod(val id: String, val label: String) {
    WEEK("week", "أسبوع"),
    MONTH("month", "شهر"),
    YEAR("year", "سنة"),
    ALL("all", "الكل")
}

enum class BackgroundTheme(
    val id: String,
    val label: String,
    val description: String,
    val topColorHex: Long,
    val bottomColorHex: Long,
    val hasIslamicPattern: Boolean = false,
    val hasStars: Boolean = false
) {
    ISLAMIC_NIGHT(
        id = "islamic_night",
        label = "إسلامي مضيء",
        description = "نقش هندسي هادئ",
        topColorHex = 0xFF0A1B20,
        bottomColorHex = 0xFF132D33,
        hasIslamicPattern = true
    ),
    OCEAN_TEAL(
        id = "ocean_teal",
        label = "ليل هادئ",
        description = "التدرج الكلاسيكي",
        topColorHex = 0xFF0E1D24,
        bottomColorHex = 0xFF14272F
    ),
    MIDNIGHT_STARS(
        id = "midnight_stars",
        label = "سماء ليلية",
        description = "نجوم خفيفة في السماء",
        topColorHex = 0xFF0B1026,
        bottomColorHex = 0xFF1A2142,
        hasStars = true
    ),
    EMERALD_FOREST(
        id = "emerald_forest",
        label = "زمردي",
        description = "أخضر داكن مريح",
        topColorHex = 0xFF081F1A,
        bottomColorHex = 0xFF11352C,
        hasIslamicPattern = true
    ),
    AMOLED_DARK(
        id = "amoled_dark",
        label = "كربوني داكن",
        description = "أسود موفّر للطاقة",
        topColorHex = 0xFF080A0C,
        bottomColorHex = 0xFF12161A
    );

    companion object {
        fun fromId(id: String?): BackgroundTheme =
            entries.firstOrNull { it.id == id } ?: ISLAMIC_NIGHT
    }
}

data class UserProfile(
    val signedIn: Boolean = false,
    val displayName: String = "",
    val email: String = "",
    val isGoogleConnected: Boolean = false,
    val lastSyncTime: String = ""
)

data class BackupEntry(
    val t: String,
    val tag: String = "",
    val days: Int = 0,
    val data: Map<String, Map<String, String>> = emptyMap(),
    val sunnah: Map<String, Set<String>> = emptyMap(),
    val qadaDone: Map<String, Int> = emptyMap(),
    val qadaLog: List<String> = emptyList()
)

data class AppSettings(
    val accent: String = "#3aa596",
    val backgroundTheme: String = BackgroundTheme.ISLAMIC_NIGHT.id,
    val onboardingDone: Boolean = false,
    val userProfile: UserProfile = UserProfile(),
    val qadaDone: Map<String, Int> = emptyMap(),
    val qadaLog: List<String> = emptyList(),
    val lastSave: String = "",
    val corruptRaw: String = ""
)

data class AppPayload(
    val v: Int = 2,
    val data: Map<String, Map<String, String>> = emptyMap(),
    val sunnah: Map<String, Set<String>> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val backups: List<BackupEntry> = emptyList()
)

data class PrayerCounts(
    val jamaa: Int = 0,
    val alone: Int = 0,
    val missed: Int = 0,
    val none: Int = 0
) {
    fun get(status: PrayerStatus): Int = when (status) {
        PrayerStatus.JAMAA -> jamaa
        PrayerStatus.ALONE -> alone
        PrayerStatus.MISSED -> missed
        PrayerStatus.NONE -> none
    }
}

data class ComputedStats(
    val daysCount: Int,
    val perPrayer: Map<String, PrayerCounts>,
    val totals: PrayerCounts
) {
    val totalPrayers: Int get() = daysCount * 5
}

data class StreakInfo(
    val current: Int,
    val best: Int
)

data class QadaInfo(
    val remainingByPrayer: Map<String, Int>,
    val total: Int
)

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

data class RewardsInfo(
    val xp: Int,
    val level: Int,
    val rankTitle: String,
    val currentLevelMinXp: Int,
    val nextLevelXp: Int,
    val totalSunnah: Int,
    val badges: List<BadgeInfo>,
    val unlockedCount: Int,
    val dailyQuote: String
) {
    val progressToNext: Float
        get() {
            val span = (nextLevelXp - currentLevelMinXp).coerceAtLeast(1)
            return ((xp - currentLevelMinXp).toFloat() / span).coerceIn(0f, 1f)
        }
}

object AppAccents {
    val hexList = listOf(
        "#3aa596",
        "#4a8fe0",
        "#8b6fd6",
        "#d9822b",
        "#c8577a",
        "#4cb58f"
    )
}
