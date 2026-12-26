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

data class BackupEntry(
    val t: String,
    val tag: String = "",
    val days: Int = 0,
    val data: Map<String, Map<String, String>> = emptyMap(),
    val qadaDone: Map<String, Int> = emptyMap(),
    val qadaLog: List<String> = emptyList()
)

data class AppSettings(
    val accent: String = "#3aa596",
    val qadaDone: Map<String, Int> = emptyMap(),
    val qadaLog: List<String> = emptyList(),
    val lastSave: String = "",
    val corruptRaw: String = ""
)

data class AppPayload(
    val v: Int = 2,
    val data: Map<String, Map<String, String>> = emptyMap(),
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

object AppAccents {
    val hexList = listOf(
        "#3aa596",
        "#4a8fe0",
        "#8b6fd6",
        "#d9822b",
        "#c8577a"
    )
}
