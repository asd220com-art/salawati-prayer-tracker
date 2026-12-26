package com.salawati.app.data

import android.content.Context
import com.salawati.app.model.AppPayload
import com.salawati.app.model.AppSettings
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.model.BackupEntry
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
                if (o.optInt("v", 0) == 2) {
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
                        accent = stObj.optString("accent", "#3aa596").ifBlank { "#3aa596" },
                        backgroundTheme = stObj.optString(
                            "backgroundTheme",
                            BackgroundTheme.ISLAMIC_NIGHT.id
                        ).ifBlank { BackgroundTheme.ISLAMIC_NIGHT.id },
                        onboardingDone = stObj.optBoolean("onboardingDone", false),
                        userProfile = profile,
                        qadaDone = jsonToIntMap(stObj.optJSONObject("qadaDone")),
                        qadaLog = jsonToStringList(stObj.optJSONArray("qadaLog")),
                        lastSave = stObj.optString("lastSave", ""),
                        corruptRaw = stObj.optString("corruptRaw", "")
                    )
                    val backups = parseBackups(o.optJSONArray("backups"))
                    AppPayload(
                        v = 2,
                        data = dataMap,
                        sunnah = sunnahMap,
                        settings = settings,
                        backups = backups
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
                        qadaLog = jsonToStringList(bo.optJSONArray("qadaLog"))
                    )
                )
            }
            return list
        }
    }
}
