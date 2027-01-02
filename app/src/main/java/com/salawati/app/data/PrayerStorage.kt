package com.salawati.app.data

import android.content.Context
import com.salawati.app.model.AppPayload
import com.salawati.app.model.AppSettings
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.model.BackupEntry
import com.salawati.app.model.CustomDhikr
import com.salawati.app.model.CustomReminder
import com.salawati.app.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject

class PrayerStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    data class LoadResult(
        val payload: AppPayload,
        val corrupt: Boolean = false
    )

    fun load(): LoadResult {
        val raw = prefs.getString(KEY_DATA, null) ?: return LoadResult(AppPayload())
        if (raw.isBlank()) return LoadResult(AppPayload())
        val parsed = parsePayload(raw)
        if (parsed == null) {
            val fallback = AppPayload(
                settings = AppSettings(corruptRaw = raw.take(400_000))
            )
            save(fallback)
            return LoadResult(fallback, corrupt = true)
        }
        return LoadResult(parsed, corrupt = false)
    }

    fun save(payload: AppPayload): Boolean {
        return try {
            val json = serializePayload(payload)
            prefs.edit().putString(KEY_DATA, json).commit()
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        private const val PREFS_NAME = "salawati_prefs"
        private const val KEY_DATA = "prayers_data_v1"

        fun serializePayload(p: AppPayload): String {
            val root = JSONObject()
            root.put("v", 2)
            root.put("data", mapOfMapsToJson(p.data))
            root.put("sunnah", mapOfSetsToJson(p.sunnah))
            root.put("dhikrCounts", mapOfIntMapsToJson(p.dhikrCounts))
            root.put("adhkarDone", mapOfSetsToJson(p.adhkarDone))
            root.put("adhkarProgress", mapOfIntMapsToJson(p.adhkarProgress))

            val st = JSONObject()
            st.put("accent", p.settings.accent)
            st.put("backgroundTheme", p.settings.backgroundTheme)
            st.put("onboardingDone", p.settings.onboardingDone)

            val prof = JSONObject()
            prof.put("signedIn", p.settings.userProfile.signedIn)
            prof.put("displayName", p.settings.userProfile.displayName)
            prof.put("email", p.settings.userProfile.email)
            prof.put("isGoogleConnected", p.settings.userProfile.isGoogleConnected)
            prof.put("lastSyncTime", p.settings.userProfile.lastSyncTime)
            st.put("userProfile", prof)

            val qDone = JSONObject()
            p.settings.qadaDone.forEach { (k, v) -> qDone.put(k, v) }
            st.put("qadaDone", qDone)
            val qLog = JSONArray()
            p.settings.qadaLog.forEach { qLog.put(it) }
            st.put("qadaLog", qLog)
            st.put("lastSave", p.settings.lastSave)
            st.put("corruptRaw", p.settings.corruptRaw)
            val adhanObj = JSONObject()
            p.settings.adhanEnabled.forEach { (k, v) -> adhanObj.put(k, v) }
            st.put("adhanEnabled", adhanObj)
            st.put("salawatEnabled", p.settings.salawatEnabled)
            st.put("salawatIntervalMin", p.settings.salawatIntervalMin)
            st.put("quietStartHour", p.settings.quietStartHour)
            st.put("quietEndHour", p.settings.quietEndHour)
            st.put("adhkarReminderEnabled", p.settings.adhkarReminderEnabled)
            st.put("weeklySummaryEnabled", p.settings.weeklySummaryEnabled)
            st.put("locationLat", p.settings.locationLat)
            st.put("locationLon", p.settings.locationLon)
            st.put("locationName", p.settings.locationName)
            val favArr = JSONArray()
            p.settings.favoriteAdhkar.forEach { favArr.put(it) }
            st.put("favoriteAdhkar", favArr)
            st.put("profileName", p.settings.profileName)
            st.put("avatarId", p.settings.avatarId)
            // Prayer settings screen fields (additive; v stays 2).
            st.put("prayerNotificationsEnabled", p.settings.prayerNotificationsEnabled)
            st.put("useGpsLocation", p.settings.useGpsLocation)
            st.put("manualTimesEnabled", p.settings.manualTimesEnabled)
            val manualObj = JSONObject()
            p.settings.manualTimes.forEach { (k, v) -> manualObj.put(k, v) }
            st.put("manualTimes", manualObj)
            st.put("adhanSoundUri", p.settings.adhanSoundUri)
            st.put("adhanSoundName", p.settings.adhanSoundName)
            st.put("fajrAdhanSoundUri", p.settings.fajrAdhanSoundUri)
            st.put("fajrAdhanSoundName", p.settings.fajrAdhanSoundName)
            st.put("adhkarMorningEnabled", p.settings.adhkarMorningEnabled)
            st.put("adhkarMorningTime", p.settings.adhkarMorningTime)
            st.put("adhkarEveningEnabled", p.settings.adhkarEveningEnabled)
            st.put("adhkarEveningTime", p.settings.adhkarEveningTime)
            st.put("wirdMorningEnabled", p.settings.wirdMorningEnabled)
            st.put("wirdMorningTime", p.settings.wirdMorningTime)
            st.put("wirdEveningEnabled", p.settings.wirdEveningEnabled)
            st.put("wirdEveningTime", p.settings.wirdEveningTime)
            st.put("kahfEnabled", p.settings.kahfEnabled)
            st.put("kahfTime", p.settings.kahfTime)
            val customArr = JSONArray()
            p.settings.customReminders.forEach { r ->
                val ro = JSONObject()
                ro.put("id", r.id)
                ro.put("title", r.title)
                ro.put("hour", r.hour)
                ro.put("minute", r.minute)
                ro.put("enabled", r.enabled)
                customArr.put(ro)
            }
            st.put("customReminders", customArr)
            st.put("fontScalePercent", p.settings.fontScalePercent)
            st.put("statsNotes", p.settings.statsNotes)
            st.put("backgroundPatternPercent", p.settings.backgroundPatternPercent)
            st.put("adhanVolumePercent", p.settings.adhanVolumePercent)
            val favCatArr = JSONArray()
            p.settings.favoriteCategories.forEach { favCatArr.put(it) }
            st.put("favoriteCategories", favCatArr)
            val seenArr = JSONArray()
            p.settings.seenNewItems.forEach { seenArr.put(it) }
            st.put("seenNewItems", seenArr)
            st.put("prePrayerReminderEnabled", p.settings.prePrayerReminderEnabled)
            st.put("prePrayerReminderMinutes", p.settings.prePrayerReminderMinutes)
            st.put("adhkarVibrationEnabled", p.settings.adhkarVibrationEnabled)
            st.put("adhkarVibrationStrength", p.settings.adhkarVibrationStrength)
            st.put("salawatPauseEnabled", p.settings.salawatPauseEnabled)
            st.put("salawatPauseStart", p.settings.salawatPauseStart)
            st.put("salawatPauseEnd", p.settings.salawatPauseEnd)
            st.put("prayerTimeOffsetSeconds", p.settings.prayerTimeOffsetSeconds)
            // v4.37 mushaf + khatma (additive; v stays 2).
            st.put("quranLastSurah", p.settings.quranLastSurah)
            st.put("quranLastAyah", p.settings.quranLastAyah)
            st.put("quranBookmarkSurah", p.settings.quranBookmarkSurah)
            st.put("quranBookmarkAyah", p.settings.quranBookmarkAyah)
            st.put("quranNightMode", p.settings.quranNightMode)
            st.put("quranFontSize", p.settings.quranFontSize)
            st.put("quranKhatmaId", p.settings.quranKhatmaId)
            st.put("quranKhatmaStartDate", p.settings.quranKhatmaStartDate)
            st.put("quranKhatmaDays", p.settings.quranKhatmaDays)
            st.put("quranKhatmaStartOrdinal", p.settings.quranKhatmaStartOrdinal)
            st.put("quranKhatmaProgressOrdinal", p.settings.quranKhatmaProgressOrdinal)
            st.put("quranKhatmaCompleted", p.settings.quranKhatmaCompleted)
            val wirdArr = JSONArray()
            p.settings.quranWirdDoneDates.forEach { wirdArr.put(it) }
            st.put("quranWirdDoneDates", wirdArr)
            st.put("quranReminderEnabled", p.settings.quranReminderEnabled)
            st.put("quranReminderTime", p.settings.quranReminderTime)
            st.put("salawatSoundUri", p.settings.salawatSoundUri)
            st.put("salawatSoundName", p.settings.salawatSoundName)
            st.put("iqamaEnabled", p.settings.iqamaEnabled)
            st.put("iqamaDelayMinutes", p.settings.iqamaDelayMinutes)
            st.put("iqamaSoundUri", p.settings.iqamaSoundUri)
            st.put("iqamaSoundName", p.settings.iqamaSoundName)
            st.put("bonusXp", p.settings.bonusXp)
            val xpArr = JSONArray()
            p.settings.xpGrantKeys.forEach { xpArr.put(it) }
            st.put("xpGrantKeys", xpArr)
            // v4.26 tasbih: per-dhikr daily goals + user-added adhkar.
            val tasbihObj = JSONObject()
            p.settings.tasbihTargets.forEach { (k, v) -> if (v > 0) tasbihObj.put(k, v) }
            st.put("tasbihTargets", tasbihObj)
            val customDhikrArr = JSONArray()
            p.settings.customTasbihDhikr.forEach { d ->
                val dObj = JSONObject()
                dObj.put("id", d.id)
                dObj.put("name", d.name)
                dObj.put("archived", d.archived)
                customDhikrArr.put(dObj)
            }
            st.put("customTasbihDhikr", customDhikrArr)
            st.put("tasbihStyle", p.settings.tasbihStyle)
            st.put("tasbihVibrationEnabled", p.settings.tasbihVibrationEnabled)
            // v4.28 tasbih challenge cycle.
            st.put("tasbihChallengeStartMillis", p.settings.tasbihChallengeStartMillis)
            val challengeObj = JSONObject()
            p.settings.tasbihChallengeCounts.forEach { (k, v) ->
                if (v > 0) challengeObj.put(k, v)
            }
            st.put("tasbihChallengeCounts", challengeObj)
            st.put("tasbihChallengeCompleted", p.settings.tasbihChallengeCompleted)
            st.put("tasbihChallengeIndex", p.settings.tasbihChallengeIndex)
            // v4.30 daily tasbih challenge.
            st.put("tasbihDailyChallengeLevel", p.settings.tasbihDailyChallengeLevel)
            st.put("tasbihDailyChallengeDate", p.settings.tasbihDailyChallengeDate)
            val dailyChallengeObj = JSONObject()
            p.settings.tasbihDailyChallengeCounts.forEach { (k, v) ->
                if (v > 0) dailyChallengeObj.put(k, v)
            }
            st.put("tasbihDailyChallengeCounts", dailyChallengeObj)
            st.put(
                "tasbihDailyChallengeGrantedPoints",
                p.settings.tasbihDailyChallengeGrantedPoints
            )
            root.put("settings", st)

            val bks = JSONArray()
            p.backups.forEach { b ->
                val bo = JSONObject()
                bo.put("t", b.t)
                bo.put("tag", b.tag)
                bo.put("days", b.days)
                bo.put("data", mapOfMapsToJson(b.data))
                bo.put("sunnah", mapOfSetsToJson(b.sunnah))
                val bqd = JSONObject()
                b.qadaDone.forEach { (k, v) -> bqd.put(k, v) }
                bo.put("qadaDone", bqd)
                val bql = JSONArray()
                b.qadaLog.forEach { bql.put(it) }
                bo.put("qadaLog", bql)
                bo.put("dhikrCounts", mapOfIntMapsToJson(b.dhikrCounts))
                bo.put("adhkarDone", mapOfSetsToJson(b.adhkarDone))
                bo.put("adhkarProgress", mapOfIntMapsToJson(b.adhkarProgress))
                bks.put(bo)
            }
            root.put("backups", bks)
            return root.toString()
        }

        fun parsePayload(raw: String): AppPayload? {
            return try {
                val trimmed = raw.trim()
                if (!trimmed.startsWith("{")) return null
                val o = JSONObject(trimmed)
                if (o.optInt("v", 0) in 2..3) {
                    val dataObj = o.optJSONObject("data") ?: return null
                    val dataMap = jsonToMapOfMaps(dataObj)
                    val sunnahMap = jsonToMapOfSets(o.optJSONObject("sunnah"))
                    val stObj = o.optJSONObject("settings") ?: JSONObject()
                    val profObj = stObj.optJSONObject("userProfile")
                    val profile = if (profObj != null) {
                        UserProfile(
                            signedIn = profObj.optBoolean("signedIn", false),
                            displayName = profObj.optString("displayName", ""),
                            email = profObj.optString("email", ""),
                            isGoogleConnected = profObj.optBoolean("isGoogleConnected", false),
                            lastSyncTime = profObj.optString("lastSyncTime", "")
                        )
                    } else UserProfile()
                    val settings = AppSettings(
                        accent = stObj.optString("accent", "#d9a93f").ifBlank { "#d9a93f" },
                        backgroundTheme = stObj.optString(
                            "backgroundTheme",
                            BackgroundTheme.ISLAMIC_NIGHT.id
                        ).ifBlank { BackgroundTheme.ISLAMIC_NIGHT.id },
                        onboardingDone = stObj.optBoolean("onboardingDone", false),
                        userProfile = profile,
                        qadaDone = jsonToIntMap(stObj.optJSONObject("qadaDone")),
                        qadaLog = jsonToStringList(stObj.optJSONArray("qadaLog")),
                        lastSave = stObj.optString("lastSave", ""),
                        corruptRaw = stObj.optString("corruptRaw", ""),
                        adhanEnabled = jsonToBoolMap(stObj.optJSONObject("adhanEnabled")),
                        salawatEnabled = stObj.optBoolean("salawatEnabled", false),
                        salawatIntervalMin = stObj.optInt("salawatIntervalMin", 30),
                        quietStartHour = stObj.optInt("quietStartHour", 23),
                        quietEndHour = stObj.optInt("quietEndHour", 6),
                        adhkarReminderEnabled = stObj.optBoolean("adhkarReminderEnabled", true),
                        weeklySummaryEnabled = stObj.optBoolean("weeklySummaryEnabled", true),
                        locationLat = stObj.optDouble("locationLat", 29.6000),
                        locationLon = stObj.optDouble("locationLon", 32.3167),
                        locationName = stObj.optString("locationName", "مصر — العين السخنة")
                            .ifBlank { "مصر — العين السخنة" },
                        favoriteAdhkar = jsonToStringList(stObj.optJSONArray("favoriteAdhkar")).toSet(),
                        profileName = stObj.optString("profileName", ""),
                        avatarId = stObj.optString("avatarId", "letter").ifBlank { "letter" },
                        // Prayer settings fields; missing keys (old backups)
                        // fall back to the model defaults.
                        prayerNotificationsEnabled = stObj.optBoolean("prayerNotificationsEnabled", true),
                        useGpsLocation = stObj.optBoolean("useGpsLocation", true),
                        manualTimesEnabled = stObj.optBoolean("manualTimesEnabled", false),
                        manualTimes = jsonToStringMap(stObj.optJSONObject("manualTimes")),
                        adhanSoundUri = stObj.optString("adhanSoundUri", ""),
                        adhanSoundName = stObj.optString("adhanSoundName", ""),
                        fajrAdhanSoundUri = stObj.optString("fajrAdhanSoundUri", ""),
                        fajrAdhanSoundName = stObj.optString("fajrAdhanSoundName", ""),
                        adhkarMorningEnabled = stObj.optBoolean(
                            "adhkarMorningEnabled",
                            stObj.optBoolean("adhkarReminderEnabled", true)
                        ),
                        adhkarMorningTime = stObj.optString("adhkarMorningTime", "06:00")
                            .ifBlank { "06:00" },
                        adhkarEveningEnabled = stObj.optBoolean(
                            "adhkarEveningEnabled",
                            stObj.optBoolean("adhkarReminderEnabled", true)
                        ),
                        adhkarEveningTime = stObj.optString("adhkarEveningTime", "17:30")
                            .ifBlank { "17:30" },
                        wirdMorningEnabled = stObj.optBoolean("wirdMorningEnabled", false),
                        wirdMorningTime = stObj.optString("wirdMorningTime", "07:00")
                            .ifBlank { "07:00" },
                        wirdEveningEnabled = stObj.optBoolean("wirdEveningEnabled", false),
                        wirdEveningTime = stObj.optString("wirdEveningTime", "18:30")
                            .ifBlank { "18:30" },
                        kahfEnabled = stObj.optBoolean("kahfEnabled", true),
                        kahfTime = stObj.optString("kahfTime", "09:00").ifBlank { "09:00" },
                        customReminders = parseCustomReminders(stObj.optJSONArray("customReminders")),
                        fontScalePercent = stObj.optInt("fontScalePercent", 100).coerceIn(80, 130),
                        statsNotes = stObj.optString("statsNotes", ""),
                        backgroundPatternPercent = stObj.optInt("backgroundPatternPercent", 50).coerceIn(0, 100),
                        adhanVolumePercent = stObj.optInt("adhanVolumePercent", 100).coerceIn(0, 100),
                        favoriteCategories = jsonToStringList(stObj.optJSONArray("favoriteCategories")).toSet(),
                        seenNewItems = jsonToStringList(stObj.optJSONArray("seenNewItems")).toSet(),
                        prePrayerReminderEnabled = stObj.optBoolean("prePrayerReminderEnabled", true),
                        prePrayerReminderMinutes = stObj.optInt("prePrayerReminderMinutes", 10).coerceIn(1, 60),
                        adhkarVibrationEnabled = stObj.optBoolean("adhkarVibrationEnabled", true),
                        adhkarVibrationStrength = stObj.optString("adhkarVibrationStrength", "normal")
                            .takeIf { it in setOf("light", "medium", "normal") } ?: "normal",
                        salawatPauseEnabled = stObj.optBoolean("salawatPauseEnabled", false),
                        salawatPauseStart = stObj.optString("salawatPauseStart", "23:00")
                            .ifBlank { "23:00" },
                        salawatPauseEnd = stObj.optString("salawatPauseEnd", "06:00")
                            .ifBlank { "06:00" },
                        prayerTimeOffsetSeconds = stObj.optInt(
                            "prayerTimeOffsetSeconds", 0
                        ).coerceIn(-300, 300),
                        quranLastSurah = stObj.optInt("quranLastSurah", 0).coerceIn(0, 114),
                        quranLastAyah = stObj.optInt("quranLastAyah", 0).coerceIn(0, 286),
                        quranBookmarkSurah = stObj.optInt("quranBookmarkSurah", 0).coerceIn(0, 114),
                        quranBookmarkAyah = stObj.optInt("quranBookmarkAyah", 0).coerceIn(0, 286),
                        quranNightMode = stObj.optBoolean("quranNightMode", false),
                        quranFontSize = stObj.optInt("quranFontSize", 28).coerceIn(20, 44),
                        quranKhatmaId = stObj.optLong("quranKhatmaId", 0L).coerceAtLeast(0L),
                        quranKhatmaStartDate = stObj.optString("quranKhatmaStartDate", ""),
                        quranKhatmaDays = stObj.optInt("quranKhatmaDays", 0).coerceIn(0, 3650),
                        quranKhatmaStartOrdinal = stObj.optInt(
                            "quranKhatmaStartOrdinal", 0
                        ).coerceIn(0, 6236),
                        quranKhatmaProgressOrdinal = stObj.optInt(
                            "quranKhatmaProgressOrdinal", 0
                        ).coerceIn(0, 6236),
                        quranKhatmaCompleted = stObj.optBoolean("quranKhatmaCompleted", false),
                        quranWirdDoneDates = jsonToStringList(
                            stObj.optJSONArray("quranWirdDoneDates")
                        ).toSet(),
                        quranReminderEnabled = stObj.optBoolean("quranReminderEnabled", false),
                        quranReminderTime = stObj.optString("quranReminderTime", "07:00")
                            .ifBlank { "07:00" },
                        salawatSoundUri = stObj.optString("salawatSoundUri", ""),
                        salawatSoundName = stObj.optString("salawatSoundName", ""),
                        iqamaEnabled = stObj.optBoolean("iqamaEnabled", false),
                        iqamaDelayMinutes = stObj.optInt("iqamaDelayMinutes", 10).coerceIn(1, 60),
                        iqamaSoundUri = stObj.optString("iqamaSoundUri", ""),
                        iqamaSoundName = stObj.optString("iqamaSoundName", ""),
                        bonusXp = stObj.optInt("bonusXp", 0).coerceAtLeast(0),
                        xpGrantKeys = jsonToStringList(stObj.optJSONArray("xpGrantKeys")).toSet(),
                        tasbihTargets = jsonToIntMap(stObj.optJSONObject("tasbihTargets"))
                            .filterValues { it > 0 },
                        customTasbihDhikr = parseCustomDhikr(
                            stObj.optJSONArray("customTasbihDhikr")
                        ),
                        tasbihStyle = stObj.optString("tasbihStyle", "hilal"),
                        tasbihVibrationEnabled = stObj.optBoolean(
                            "tasbihVibrationEnabled", true
                        ),
                        tasbihChallengeStartMillis = stObj.optLong(
                            "tasbihChallengeStartMillis", 0L
                        ).coerceAtLeast(0L),
                        tasbihChallengeCounts = jsonToIntMap(
                            stObj.optJSONObject("tasbihChallengeCounts")
                        ).filterValues { it > 0 },
                        tasbihChallengeCompleted = stObj.optBoolean(
                            "tasbihChallengeCompleted", false
                        ),
                        tasbihChallengeIndex = stObj.optInt(
                            "tasbihChallengeIndex", 0
                        ).coerceAtLeast(0),
                        tasbihDailyChallengeLevel = stObj.optString(
                            "tasbihDailyChallengeLevel", "easy"
                        ).let { if (it == "medium") "medium" else "easy" },
                        tasbihDailyChallengeDate = stObj.optString(
                            "tasbihDailyChallengeDate", ""
                        ),
                        tasbihDailyChallengeCounts = jsonToIntMap(
                            stObj.optJSONObject("tasbihDailyChallengeCounts")
                        ).filterValues { it > 0 },
                        tasbihDailyChallengeGrantedPoints = stObj.optInt(
                            "tasbihDailyChallengeGrantedPoints", 0
                        ).coerceAtLeast(0)
                    )
                    val backups = parseBackups(o.optJSONArray("backups"))
                    AppPayload(
                        v = 2,
                        data = dataMap,
                        sunnah = sunnahMap,
                        settings = settings,
                        backups = backups,
                        dhikrCounts = jsonToMapOfIntMaps(o.optJSONObject("dhikrCounts")),
                        adhkarDone = jsonToMapOfSets(o.optJSONObject("adhkarDone")),
                        adhkarProgress = jsonToMapOfIntMaps(o.optJSONObject("adhkarProgress"))
                    )
                } else {
                    val dataMap = jsonToMapOfMaps(o)
                    AppPayload(v = 2, data = dataMap)
                }
            } catch (_: Throwable) {
                null
            }
        }

        private fun mapOfMapsToJson(map: Map<String, Map<String, String>>): JSONObject {
            val outer = JSONObject()
            map.forEach { (dateKey, dayMap) ->
                val inner = JSONObject()
                dayMap.forEach { (pid, status) ->
                    inner.put(pid, status)
                }
                outer.put(dateKey, inner)
            }
            return outer
        }

        private fun mapOfSetsToJson(map: Map<String, Set<String>>): JSONObject {
            val outer = JSONObject()
            map.forEach { (dateKey, set) ->
                if (set.isNotEmpty()) {
                    val arr = JSONArray()
                    set.forEach { arr.put(it) }
                    outer.put(dateKey, arr)
                }
            }
            return outer
        }

        private fun jsonToMapOfMaps(obj: JSONObject): Map<String, Map<String, String>> {
            val result = mutableMapOf<String, Map<String, String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val inner = obj.optJSONObject(dateKey) ?: continue
                val dayMap = mutableMapOf<String, String>()
                val pKeys = inner.keys()
                while (pKeys.hasNext()) {
                    val pid = pKeys.next()
                    val value = inner.optString(pid, "")
                    if (value.isNotBlank()) dayMap[pid] = value
                }
                result[dateKey] = dayMap
            }
            return result
        }

        private fun jsonToMapOfSets(obj: JSONObject?): Map<String, Set<String>> {
            if (obj == null) return emptyMap()
            val result = mutableMapOf<String, Set<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val arr = obj.optJSONArray(dateKey) ?: continue
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "")
                    if (v.isNotBlank()) set.add(v)
                }
                if (set.isNotEmpty()) result[dateKey] = set
            }
            return result
        }

        private fun jsonToIntMap(obj: JSONObject?): Map<String, Int> {
            if (obj == null) return emptyMap()
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = obj.optInt(k, 0)
            }
            return result
        }

        private fun jsonToStringList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotBlank()) result.add(s)
            }
            return result
        }

        private fun mapOfIntMapsToJson(map: Map<String, Map<String, Int>>): JSONObject {
            val outer = JSONObject()
            map.forEach { (dateKey, dayMap) ->
                val inner = JSONObject()
                dayMap.forEach { (fid, count) -> if (count > 0) inner.put(fid, count) }
                if (inner.length() > 0) outer.put(dateKey, inner)
            }
            return outer
        }

        private fun jsonToMapOfIntMaps(obj: JSONObject?): Map<String, Map<String, Int>> {
            if (obj == null) return emptyMap()
            val result = mutableMapOf<String, Map<String, Int>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val inner = jsonToIntMap(obj.optJSONObject(dateKey))
                    .filterValues { it > 0 }
                if (inner.isNotEmpty()) result[dateKey] = inner
            }
            return result
        }

        private fun jsonToBoolMap(obj: JSONObject?): Map<String, Boolean> {
            if (obj == null) return emptyMap()
            val result = mutableMapOf<String, Boolean>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = obj.optBoolean(k, true)
            }
            return result
        }

        private fun jsonToStringMap(obj: JSONObject?): Map<String, String> {
            if (obj == null) return emptyMap()
            val result = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "")
                if (v.isNotBlank()) result[k] = v
            }
            return result
        }

        private fun parseCustomReminders(arr: JSONArray?): List<CustomReminder> {
            if (arr == null) return emptyList()
            val list = mutableListOf<CustomReminder>()
            for (i in 0 until arr.length()) {
                val ro = arr.optJSONObject(i) ?: continue
                val id = ro.optString("id", "")
                val title = ro.optString("title", "").trim()
                if (id.isBlank() || title.isBlank()) continue
                list.add(
                    CustomReminder(
                        id = id,
                        title = title,
                        hour = ro.optInt("hour", 8).coerceIn(0, 23),
                        minute = ro.optInt("minute", 0).coerceIn(0, 59),
                        enabled = ro.optBoolean("enabled", true)
                    )
                )
            }
            return list
        }

        private fun parseCustomDhikr(arr: JSONArray?): List<CustomDhikr> {
            if (arr == null) return emptyList()
            val list = mutableListOf<CustomDhikr>()
            for (i in 0 until arr.length()) {
                val dObj = arr.optJSONObject(i) ?: continue
                val id = dObj.optString("id", "")
                val name = dObj.optString("name", "").trim()
                if (id.isBlank() || name.isBlank()) continue
                if (list.any { it.id == id }) continue
                list.add(
                    CustomDhikr(
                        id = id,
                        name = name,
                        archived = dObj.optBoolean("archived", false)
                    )
                )
            }
            return list
        }

        private fun parseBackups(arr: JSONArray?): List<BackupEntry> {
            if (arr == null) return emptyList()
            val list = mutableListOf<BackupEntry>()
            for (i in 0 until arr.length()) {
                val bo = arr.optJSONObject(i) ?: continue
                val dataObj = bo.optJSONObject("data") ?: JSONObject()
                list.add(
                    BackupEntry(
                        t = bo.optString("t", ""),
                        tag = bo.optString("tag", ""),
                        days = bo.optInt("days", dataObj.length()),
                        data = jsonToMapOfMaps(dataObj),
                        sunnah = jsonToMapOfSets(bo.optJSONObject("sunnah")),
                        qadaDone = jsonToIntMap(bo.optJSONObject("qadaDone")),
                        qadaLog = jsonToStringList(bo.optJSONArray("qadaLog")),
                        dhikrCounts = jsonToMapOfIntMaps(bo.optJSONObject("dhikrCounts")),
                        adhkarDone = jsonToMapOfSets(bo.optJSONObject("adhkarDone")),
                        adhkarProgress = jsonToMapOfIntMaps(bo.optJSONObject("adhkarProgress"))
                    )
                )
            }
            return list
        }
    }
}
