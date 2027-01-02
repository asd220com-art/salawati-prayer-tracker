package com.salawati.app.model

enum class Prayer(val id: String, val arabicName: String) {
    FAJR("fajr", "الفجر"),
    DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"),
    MAGHRIB("maghrib", "المغرب"),
    ISHA("isha", "العشاء");

    companion object {
        fun fromId(id: String?): Prayer? = entries.firstOrNull { it.id == id }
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
    val hasStars: Boolean = false,
    /** Ornament stroke color; blended with the chosen accent in the UI. */
    val patternColorHex: Long = 0xFFF5D67B,
    /** Recently added: settings shows a «جديد» badge on it. */
    val isNew: Boolean = false,
    /** Distinct ornament shape per background (not just a color change). */
    val patternKind: String = "eight_star"
) {
    ISLAMIC_NIGHT(
        id = "islamic_night",
        label = "زاد الملكي",
        description = "نجوم ثمانية إسلامية",
        topColorHex = 0xFF0A1B3D,
        bottomColorHex = 0xFF040B1E,
        hasIslamicPattern = true,
        patternKind = "eight_star"
    ),
    OCEAN_TEAL(
        id = "ocean_teal",
        label = "ليل هادئ",
        description = "موجات هادئة",
        topColorHex = 0xFF0C2148,
        bottomColorHex = 0xFF06122C,
        patternKind = "waves"
    ),
    MIDNIGHT_STARS(
        id = "midnight_stars",
        label = "سماء ليلية",
        description = "أهلّة ونجوم",
        topColorHex = 0xFF0B1026,
        bottomColorHex = 0xFF1A2142,
        hasStars = true,
        patternKind = "crescent_stars"
    ),
    EMERALD_FOREST(
        id = "emerald_forest",
        label = "كحلي مزخرف",
        description = "شبكة معيّنات",
        topColorHex = 0xFF081A3E,
        bottomColorHex = 0xFF0E2A5E,
        hasIslamicPattern = true,
        patternKind = "diamond_lattice"
    ),
    EMERALD_ORNAMENT(
        id = "emerald_ornament",
        label = "زمردي مزخرف",
        description = "أرابيسك دوائر متداخلة",
        topColorHex = 0xFF06231F,
        bottomColorHex = 0xFF04141F,
        hasIslamicPattern = true,
        patternColorHex = 0xFF3ED6A5,
        isNew = true,
        patternKind = "arabesque"
    ),
    PLUM_ORNAMENT(
        id = "plum_ornament",
        label = "عودي مزخرف",
        description = "بتلات ورد",
        topColorHex = 0xFF24102E,
        bottomColorHex = 0xFF0D0718,
        hasIslamicPattern = true,
        patternColorHex = 0xFFE58AC2,
        isNew = true,
        patternKind = "petals"
    ),
    TEAL_STARS(
        id = "teal_stars",
        label = "فيروزي منقوش",
        description = "شبكة وصلبان هندسية",
        topColorHex = 0xFF04222E,
        bottomColorHex = 0xFF03101E,
        hasIslamicPattern = true,
        hasStars = true,
        patternColorHex = 0xFF4FD8E8,
        isNew = true,
        patternKind = "grid_cross"
    ),
    ROYAL_PURPLE(
        id = "royal_purple",
        label = "بنفسجي ملكي",
        description = "أقمار بنفسجية",
        topColorHex = 0xFF1D0F3D,
        bottomColorHex = 0xFF0A061E,
        hasIslamicPattern = true,
        hasStars = true,
        patternColorHex = 0xFFB79CFF,
        isNew = true,
        patternKind = "moons"
    ),
    BURGUNDY_ORNAMENT(
        id = "burgundy_ornament",
        label = "عنابي مزخرف",
        description = "دوائر وردية متحدة المركز",
        topColorHex = 0xFF2E0E1C,
        bottomColorHex = 0xFF12060E,
        hasIslamicPattern = true,
        patternColorHex = 0xFFF08AA8,
        isNew = true,
        patternKind = "rose_circles"
    ),
    SAPPHIRE_STARS(
        id = "sapphire_stars",
        label = "ياقوتي منقوش",
        description = "سداسيات ياقوتية",
        topColorHex = 0xFF061A4A,
        bottomColorHex = 0xFF030B26,
        hasIslamicPattern = true,
        hasStars = true,
        patternColorHex = 0xFF7DB3FF,
        isNew = true,
        patternKind = "hexagons"
    ),
    DAWN_AMBER(
        id = "dawn_amber",
        label = "فجر كهرماني",
        description = "أشعة شمس الفجر",
        topColorHex = 0xFF2A1A08,
        bottomColorHex = 0xFF0E0A04,
        hasIslamicPattern = true,
        patternColorHex = 0xFFFFC46B,
        isNew = true,
        patternKind = "sun_rays"
    ),
    AMOLED_DARK(
        id = "amoled_dark",
        label = "كربوني داكن",
        description = "نقط دقيقة على أسود",
        topColorHex = 0xFF080A0C,
        bottomColorHex = 0xFF12161A,
        patternKind = "dot_grid"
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
    val qadaLog: List<String> = emptyList(),
    val dhikrCounts: Map<String, Map<String, Int>> = emptyMap(),
    val adhkarDone: Map<String, Set<String>> = emptyMap(),
    /** "date|categoryId" -> itemId -> repetitions done (v4.12, additive). */
    val adhkarProgress: Map<String, Map<String, Int>> = emptyMap()
)

/**
 * A dhikr the user added himself on the tasbih screen (v4.26). Its daily
 * counts live in dhikrCounts under [id] like the built-in formulas, so
 * statistics keep counting it. Deleting archives it instead of dropping
 * the record, so past statistics keep their label; archived entries no
 * longer show on the tasbih grid.
 */
data class CustomDhikr(
    val id: String,
    val name: String,
    val archived: Boolean = false
)

/** A user-defined daily reminder (Prayer Settings → «تذكيراتك الخاصة»). */
data class CustomReminder(
    val id: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true
)

data class AppSettings(
    val accent: String = "#d9a93f",
    val backgroundTheme: String = BackgroundTheme.ISLAMIC_NIGHT.id,
    val onboardingDone: Boolean = false,
    val userProfile: UserProfile = UserProfile(),
    val qadaDone: Map<String, Int> = emptyMap(),
    val qadaLog: List<String> = emptyList(),
    val lastSave: String = "",
    val corruptRaw: String = "",
    // v3: reminders, location, favorites
    val adhanEnabled: Map<String, Boolean> = emptyMap(),
    val salawatEnabled: Boolean = false,
    val salawatIntervalMin: Int = 30,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 6,
    val adhkarReminderEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean = true,
    val locationLat: Double = 29.6000,
    val locationLon: Double = 32.3167,
    val locationName: String = "مصر — العين السخنة",
    val favoriteAdhkar: Set<String> = emptySet(),
    // v4.1: profile name + chosen avatar (additive; old backups still parse)
    val profileName: String = "",
    val avatarId: String = "letter",
    // Prayer settings screen (additive JSON keys; payload v stays 2 and old
    // backups without these keys parse with the defaults below).
    val prayerNotificationsEnabled: Boolean = true,
    val useGpsLocation: Boolean = true,
    val manualTimesEnabled: Boolean = false,
    /** prayerId -> "HH:mm" (24h), applied when [manualTimesEnabled]. */
    val manualTimes: Map<String, String> = emptyMap(),
    /** Persisted content:// URI of the user's adhan audio; "" = default. */
    val adhanSoundUri: String = "",
    val adhanSoundName: String = "",
    /** Optional Fajr-only adhan audio; "" = use [adhanSoundUri]/default. */
    val fajrAdhanSoundUri: String = "",
    val fajrAdhanSoundName: String = "",
    val adhkarMorningEnabled: Boolean = true,
    val adhkarMorningTime: String = "06:00",
    val adhkarEveningEnabled: Boolean = true,
    val adhkarEveningTime: String = "17:30",
    val wirdMorningEnabled: Boolean = false,
    val wirdMorningTime: String = "07:00",
    val wirdEveningEnabled: Boolean = false,
    val wirdEveningTime: String = "18:30",
    val kahfEnabled: Boolean = true,
    val kahfTime: String = "09:00",
    val customReminders: List<CustomReminder> = emptyList(),
    /** App font scale, percent (80–130, step 10). Applied by the theme. */
    val fontScalePercent: Int = 100,
    val statsNotes: String = "",
    // v4.9 (additive): ornament visibility slider 0..100 (50 = previous look),
    // bonus XP earned from adhkar, and the grant keys that stop re-farming.
    val backgroundPatternPercent: Int = 50,
    // v4.11 (additive): adhan volume slider 0..100 and pinned adhkar
    // categories (heart on the category card, outside the reader).
    val adhanVolumePercent: Int = 100,
    val favoriteCategories: Set<String> = emptySet(),
    // v4.12 (additive): «جديد» badges the user already used once,
    // e.g. "bg:emerald_ornament" / "accent:#2fbf8f"; badge hides after.
    val seenNewItems: Set<String> = emptySet(),
    // v4.12 (additive): «اقترب وقت الصلاة» reminder, minutes before.
    val prePrayerReminderEnabled: Boolean = true,
    val prePrayerReminderMinutes: Int = 10,
    // v4.13 (additive): vibrate when a dhikr is finished + strength
    // ("light" / "medium" / "normal").
    val adhkarVibrationEnabled: Boolean = true,
    val adhkarVibrationStrength: String = "normal",
    // v4.19 (additive): custom salawat-reminder sound file, and iqama
    // (إقامة الصلاة) after the adhan: on/off, delay minutes, and an
    // optional iqama sound file. Since v4.20 "" for either sound means
    // the voice embedded in the app itself (offline, no file needed).
    val salawatSoundUri: String = "",
    val salawatSoundName: String = "",
    val iqamaEnabled: Boolean = false,
    val iqamaDelayMinutes: Int = 10,
    val iqamaSoundUri: String = "",
    val iqamaSoundName: String = "",
    val bonusXp: Int = 0,
    val xpGrantKeys: Set<String> = emptySet(),
    // v4.26 (additive): tasbih daily goal per dhikr id (built-in formula
    // ids and custom dhikr ids alike) and the user's own added adhkar.
    // Missing goal = the old default of 33.
    val tasbihTargets: Map<String, Int> = emptyMap(),
    val customTasbihDhikr: List<CustomDhikr> = emptyList(),
    // v4.27 (additive): chosen tasbih circle style id + tap vibration.
    val tasbihStyle: String = "hilal",
    val tasbihVibrationEnabled: Boolean = true,
    // v4.28 (additive): first tasbih challenge cycle. Start millis of the
    // current 3-day cycle (0 = not started yet), per-formula counts inside
    // the cycle, and whether the cycle was finished (points granted once).
    val tasbihChallengeStartMillis: Long = 0L,
    val tasbihChallengeCounts: Map<String, Int> = emptyMap(),
    val tasbihChallengeCompleted: Boolean = false,
    // v4.29 (additive): which challenge in the rotating series the
    // current cycle is. Missing in old data = 0, the first challenge,
    // so a cycle already running from v4.28 keeps its progress.
    val tasbihChallengeIndex: Int = 0,
    // v4.30 (additive): daily tasbih challenge. Level chosen in tasbih
    // settings ("easy" 300 / "medium" 1000), the date key its counts
    // belong to ("" = not started; a new day resets them at midnight),
    // per-formula counts for that day, and points already granted that
    // day so switching level mid-day never pays twice.
    val tasbihDailyChallengeLevel: String = "easy",
    val tasbihDailyChallengeDate: String = "",
    val tasbihDailyChallengeCounts: Map<String, Int> = emptyMap(),
    val tasbihDailyChallengeGrantedPoints: Int = 0,
    // v4.33 (additive): user-chosen pause window for the salawat
    // reminder. Off by default (ALaa removed the fixed quiet hours in
    // v4.24 and wants sound around the clock); when he turns it on he
    // picks the start/end himself, and the window may cross midnight
    // (e.g. 23:00 -> 06:00). Times are "HH:mm" 24h.
    val salawatPauseEnabled: Boolean = false,
    val salawatPauseStart: String = "23:00",
    val salawatPauseEnd: String = "06:00",
    // v4.34 (additive): manual seconds trim applied to every prayer
    // time (computed or manual) so the adhan can match the user's
    // own mosque to the second. Range -300..300, default 0.
    val prayerTimeOffsetSeconds: Int = 0,
    // v4.37 (additive): mushaf reading + khatma. Last read position and
    // the manual bookmark are (surah, ayah), 0 = none yet. Khatma
    // progress is a 0-based ayah ordinal (next ayah to read), so the
    // wird/khatma maths is exact across surah boundaries.
    val quranLastSurah: Int = 0,
    val quranLastAyah: Int = 0,
    val quranBookmarkSurah: Int = 0,
    val quranBookmarkAyah: Int = 0,
    val quranNightMode: Boolean = false,
    /** Mushaf reading font size in sp (20..44), independent of app font. */
    val quranFontSize: Int = 28,
    /** Khatma identity (start millis); 0 = no khatma. Points grant once per id. */
    val quranKhatmaId: Long = 0L,
    val quranKhatmaStartDate: String = "",
    val quranKhatmaDays: Int = 0,
    val quranKhatmaStartOrdinal: Int = 0,
    val quranKhatmaProgressOrdinal: Int = 0,
    val quranKhatmaCompleted: Boolean = false,
    /** Date keys whose daily wird was completed (+50 once per date). */
    val quranWirdDoneDates: Set<String> = emptySet(),
    val quranReminderEnabled: Boolean = false,
    val quranReminderTime: String = "07:00"
) {
    fun adhanOn(prayerId: String): Boolean = adhanEnabled[prayerId] ?: true

    /** Daily tasbih goal for a dhikr id; 33 unless the user set his own. */
    fun tasbihTargetFor(dhikrId: String): Int =
        (tasbihTargets[dhikrId] ?: 33).coerceAtLeast(1)

    /** Sound URI for a prayer: Fajr may have its own file, else the general one. */
    fun adhanSoundUriFor(prayer: Prayer): String =
        if (prayer == Prayer.FAJR && fajrAdhanSoundUri.isNotBlank()) {
            fajrAdhanSoundUri
        } else {
            adhanSoundUri
        }
}

data class AppPayload(
    val v: Int = 2,
    val data: Map<String, Map<String, String>> = emptyMap(),
    val sunnah: Map<String, Set<String>> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val backups: List<BackupEntry> = emptyList(),
    // v3 additions; kept under extra JSON keys so old backups still parse.
    val dhikrCounts: Map<String, Map<String, Int>> = emptyMap(),
    val adhkarDone: Map<String, Set<String>> = emptyMap(),
    /** "date|categoryId" -> itemId -> repetitions done, so leaving the
     * reader or the app never resets an adhkar counter (v4.12). */
    val adhkarProgress: Map<String, Map<String, Int>> = emptyMap()
)

enum class DhikrFormula(val id: String, val label: String) {
    SUBHAN("subhan", "سبحان الله"),
    HAMD("hamd", "الحمد لله"),
    TAKBIR("takbir", "الله أكبر"),
    ISTIGHFAR("istighfar", "أستغفر الله"),
    SALAWAT("salawat", "الصلاة على النبي ﷺ"),
    LAILAHA("lailaha", "لا إله إلا الله"),
    SUBHAN_WABIHAMDIHI("subhan_wabihamdihi", "سبحان الله وبحمده"),
    HAWQALA("hawqala", "لا حول ولا قوة إلا بالله");

    companion object {
        fun fromId(id: String?): DhikrFormula? = entries.firstOrNull { it.id == id }
    }
}

/**
 * One tasbih challenge definition (v4.29): a named set of adhkar with
 * target counts for one 3-day cycle. Points equal the total count —
 * one point per tasbiha, as in the first challenge (4000 = 4000).
 */
data class TasbihChallengeDef(
    val id: String,
    val title: String,
    /** formula -> target count inside one cycle. */
    val items: List<Pair<DhikrFormula, Int>>
) {
    val totalTarget: Int get() = items.sumOf { it.second }
    val points: Int get() = totalTarget

    fun targetFor(formulaId: String): Int =
        items.firstOrNull { it.first.id == formulaId }?.second ?: 0

    fun isComplete(counts: Map<String, Int>): Boolean =
        items.all { (formula, target) -> (counts[formula.id] ?: 0) >= target }

    /** First unfinished formula, for auto-advance while counting. */
    fun currentFormula(counts: Map<String, Int>): DhikrFormula =
        items.firstOrNull { (formula, target) ->
            (counts[formula.id] ?: 0) < target
        }?.first ?: items.last().first
}

/**
 * The rotating tasbih challenges (v4.28 first, series in v4.29): one
 * 3-day cycle each, in order, wrapping back to the first after the
 * last. A cycle that ends unfinished restarts the next challenge from
 * zero with no points; finishing in time grants its points once.
 * The first entry is the v4.28 challenge unchanged (same id, so its
 * points grant key and a running cycle's progress carry over).
 */
object TasbihChallenges {
    const val DURATION_MILLIS: Long = 3L * 24 * 60 * 60 * 1000

    val all: List<TasbihChallengeDef> = listOf(
        TasbihChallengeDef(
            id = "first_4000",
            title = "تحدي الأذكار الأربعة",
            items = listOf(
                DhikrFormula.SUBHAN to 1000,
                DhikrFormula.ISTIGHFAR to 1000,
                DhikrFormula.HAMD to 1000,
                DhikrFormula.TAKBIR to 1000
            )
        ),
        TasbihChallengeDef(
            id = "salawat_4000",
            title = "تحدي الصلاة على النبي ﷺ",
            items = listOf(
                DhikrFormula.SALAWAT to 3000,
                DhikrFormula.ISTIGHFAR to 1000
            )
        ),
        TasbihChallengeDef(
            id = "tawhid_4000",
            title = "تحدي التوحيد",
            items = listOf(
                DhikrFormula.LAILAHA to 2000,
                DhikrFormula.SUBHAN_WABIHAMDIHI to 1000,
                DhikrFormula.HAWQALA to 1000
            )
        ),
        TasbihChallengeDef(
            id = "hamd_4000",
            title = "تحدي الحمد والشكر",
            items = listOf(
                DhikrFormula.HAMD to 2000,
                DhikrFormula.SUBHAN to 1000,
                DhikrFormula.TAKBIR to 1000
            )
        ),
        TasbihChallengeDef(
            id = "istighfar_4000",
            title = "تحدي الاستغفار",
            items = listOf(
                DhikrFormula.ISTIGHFAR to 3000,
                DhikrFormula.SALAWAT to 1000
            )
        ),
        TasbihChallengeDef(
            id = "baqiyat_4000",
            title = "تحدي الباقيات الصالحات",
            items = listOf(
                DhikrFormula.SUBHAN to 1000,
                DhikrFormula.HAMD to 1000,
                DhikrFormula.LAILAHA to 1000,
                DhikrFormula.TAKBIR to 1000
            )
        )
    )

    fun forIndex(index: Int): TasbihChallengeDef =
        all[((index % all.size) + all.size) % all.size]

    fun nextIndex(index: Int): Int =
        (((index + 1) % all.size) + all.size) % all.size
}

/**
 * The daily tasbih challenge (v4.30): renews every day at midnight,
 * easy (300 counts = 300 points) or medium (1000 = 1000) as chosen in
 * tasbih settings. The adhkar rotate by day so it is not the same
 * every day. Unfinished at midnight it restarts from zero with no
 * points; finishing grants its points once that day.
 */
object TasbihDailyChallenge {
    const val LEVEL_EASY = "easy"
    const val LEVEL_MEDIUM = "medium"

    private val easyVariants: List<TasbihChallengeDef> = listOf(
        TasbihChallengeDef(
            id = "daily_easy_1",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.SUBHAN_WABIHAMDIHI to 100,
                DhikrFormula.ISTIGHFAR to 100,
                DhikrFormula.SALAWAT to 100
            )
        ),
        TasbihChallengeDef(
            id = "daily_easy_2",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.SUBHAN to 100,
                DhikrFormula.HAMD to 100,
                DhikrFormula.TAKBIR to 100
            )
        ),
        TasbihChallengeDef(
            id = "daily_easy_3",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.LAILAHA to 100,
                DhikrFormula.HAWQALA to 100,
                DhikrFormula.ISTIGHFAR to 100
            )
        ),
        TasbihChallengeDef(
            id = "daily_easy_4",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.SALAWAT to 100,
                DhikrFormula.HAMD to 100,
                DhikrFormula.SUBHAN_WABIHAMDIHI to 100
            )
        )
    )

    private val mediumVariants: List<TasbihChallengeDef> = listOf(
        TasbihChallengeDef(
            id = "daily_medium_1",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.SUBHAN_WABIHAMDIHI to 300,
                DhikrFormula.ISTIGHFAR to 300,
                DhikrFormula.SALAWAT to 400
            )
        ),
        TasbihChallengeDef(
            id = "daily_medium_2",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.SUBHAN to 300,
                DhikrFormula.HAMD to 300,
                DhikrFormula.TAKBIR to 400
            )
        ),
        TasbihChallengeDef(
            id = "daily_medium_3",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.LAILAHA to 400,
                DhikrFormula.ISTIGHFAR to 300,
                DhikrFormula.HAWQALA to 300
            )
        ),
        TasbihChallengeDef(
            id = "daily_medium_4",
            title = "التحدي اليومي",
            items = listOf(
                DhikrFormula.SALAWAT to 400,
                DhikrFormula.HAMD to 300,
                DhikrFormula.SUBHAN_WABIHAMDIHI to 300
            )
        )
    )

    /** Today's challenge for [level]; variants rotate by day of year. */
    fun forDay(level: String, dayOfYear: Int): TasbihChallengeDef {
        val variants = if (level == LEVEL_MEDIUM) mediumVariants else easyVariants
        val index = ((dayOfYear % variants.size) + variants.size) % variants.size
        return variants[index]
    }

    fun levelLabel(level: String): String =
        if (level == LEVEL_MEDIUM) "متوسط" else "سهل"
}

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
    // Zad identity accents: royal gold/blue plus newer jewel tones.
    val hexList = listOf(
        "#d9a93f",
        "#f5d67b",
        "#b9821e",
        "#3d7bff",
        "#7db3ff",
        "#24468c",
        "#2fbf8f",
        "#c86dd7",
        "#35c4d8",
        "#e05d7a"
    )
    /** Recently added accents: settings shows a «جديد» badge under them. */
    val newHexes = setOf("#2fbf8f", "#c86dd7", "#35c4d8", "#e05d7a")
}
