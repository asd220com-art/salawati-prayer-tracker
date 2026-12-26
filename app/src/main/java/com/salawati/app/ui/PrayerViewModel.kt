package com.salawati.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppPayload
import com.salawati.app.model.AppSettings
import com.salawati.app.model.BackupEntry
import com.salawati.app.model.ComputedStats
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerCounts
import com.salawati.app.model.PrayerStatus
import com.salawati.app.model.QadaInfo
import com.salawati.app.model.StatsPeriod
import com.salawati.app.model.StreakInfo
import com.salawati.app.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UiState(
    val todayKey: String = DateUtils.todayKey(),
    val selectedDateKey: String = DateUtils.todayKey(),
    val data: Map<String, Map<String, String>> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val backups: List<BackupEntry> = emptyList(),
    val statsPeriod: StatsPeriod = StatsPeriod.ALL,
    val saveVerified: Boolean? = null,
    val toastMessage: String? = null,
    val lastUpdatedPrayerId: String? = null,
    val updateNonce: Int = 0,
    val corruptWarning: Boolean = false
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = PrayerStorage(application.applicationContext)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        val loaded = storage.load()
        val p = loaded.payload
        val today = DateUtils.todayKey()
        _state.value = UiState(
            todayKey = today,
            selectedDateKey = today,
            data = p.data,
            settings = p.settings,
            backups = p.backups,
            saveVerified = if (p.settings.lastSave.isNotBlank()) true else null,
            corruptWarning = loaded.corrupt
        )
        if (performDailyBackupIfNeeded()) {
            persist()
        }
    }

    fun selectDate(dateKey: String) {
        _state.update { it.copy(selectedDateKey = dateKey) }
    }

    fun goToToday() {
        val today = DateUtils.todayKey()
        _state.update { it.copy(todayKey = today, selectedDateKey = today) }
    }

    fun refreshTodayIfNeeded() {
        val nowToday = DateUtils.todayKey()
        if (nowToday != _state.value.todayKey) {
            _state.update { st ->
                val wasOnToday = st.selectedDateKey == st.todayKey
                st.copy(
                    todayKey = nowToday,
                    selectedDateKey = if (wasOnToday) nowToday else st.selectedDateKey
                )
            }
            if (performDailyBackupIfNeeded()) {
                persist()
            }
        }
    }

    fun isFutureSelected(): Boolean = _state.value.selectedDateKey > _state.value.todayKey

    fun setPrayerStatus(prayer: Prayer, status: PrayerStatus) {
        val dateKey = _state.value.selectedDateKey
        if (dateKey > _state.value.todayKey) {
            showToast("هذا اليوم لم يأتِ بعد")
            return
        }
        _state.update { st ->
            val newData = st.data.toMutableMap()
            val dayMap = (newData[dateKey] ?: emptyMap()).toMutableMap()
            if (status == PrayerStatus.NONE) {
                dayMap.remove(prayer.id)
            } else {
                dayMap[prayer.id] = status.id
            }
            if (dayMap.isEmpty()) {
                newData.remove(dateKey)
            } else {
                newData[dateKey] = dayMap
            }
            st.copy(
                data = newData,
                lastUpdatedPrayerId = prayer.id,
                updateNonce = st.updateNonce + 1
            )
        }
        persist()
    }

    fun setPeriod(period: StatsPeriod) {
        _state.update { it.copy(statsPeriod = period) }
    }

    fun setAccent(accentHex: String) {
        _state.update { it.copy(settings = it.settings.copy(accent = accentHex)) }
        persist()
    }

    fun qadaTap(prayer: Prayer) {
        val q = computeQada(_state.value.data, _state.value.settings)
        val remaining = q.remainingByPrayer[prayer.id] ?: 0
        if (remaining <= 0) {
            showToast("لا توجد فوائت من هذه الصلاة")
            return
        }
        _state.update { st ->
            val done = st.settings.qadaDone.toMutableMap()
            done[prayer.id] = (done[prayer.id] ?: 0) + 1
            val log = st.settings.qadaLog.toMutableList()
            log.add(prayer.id)
            st.copy(settings = st.settings.copy(qadaDone = done, qadaLog = log))
        }
        persist()
        showToast("تم تسجيل قضاء صلاة ${prayer.arabicName}")
    }

    fun qadaUndo() {
        _state.update { st ->
            val log = st.settings.qadaLog.toMutableList()
            if (log.isEmpty()) return@update st
            val lastId = log.removeAt(log.lastIndex)
            val done = st.settings.qadaDone.toMutableMap()
            val cur = done[lastId] ?: 0
            if (cur > 0) done[lastId] = cur - 1
            st.copy(settings = st.settings.copy(qadaDone = done, qadaLog = log))
        }
        persist()
    }

    fun exportJson(): String {
        val st = _state.value
        return PrayerStorage.serializePayload(
            AppPayload(
                v = 2,
                data = st.data,
                settings = st.settings,
                backups = st.backups
            )
        )
    }

    fun importJson(rawText: String): Boolean {
        val parsed = PrayerStorage.parsePayload(rawText) ?: return false
        _state.update {
            it.copy(
                data = parsed.data,
                settings = parsed.settings,
                backups = parsed.backups
            )
        }
        persist()
        showToast("تم الاستيراد")
        return true
    }

    fun restoreBackup(index: Int) {
        val st = _state.value
        val chosen = st.backups.getOrNull(index) ?: return
        val preSnapshot = snapshot("قبل الاسترجاع")
        val updatedBackups = buildList {
            add(preSnapshot)
            addAll(st.backups)
        }.take(4)

        _state.update {
            it.copy(
                data = chosen.data,
                settings = it.settings.copy(
                    qadaDone = chosen.qadaDone,
                    qadaLog = chosen.qadaLog
                ),
                backups = updatedBackups
            )
        }
        persist()
        showToast("تم الاسترجاع")
    }

    fun wipeAllData() {
        _state.update {
            it.copy(
                data = emptyMap(),
                settings = it.settings.copy(
                    qadaDone = emptyMap(),
                    qadaLog = emptyList()
                )
            )
        }
        persist()
        showToast("تم مسح البيانات")
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    fun dismissCorruptWarning() {
        _state.update { it.copy(corruptWarning = false) }
    }

    fun showToast(message: String) {
        _state.update { it.copy(toastMessage = message) }
    }

    private fun persist() {
        val ts = DateUtils.nowTimestamp()
        val st = _state.value
        val newSettings = st.settings.copy(lastSave = ts)
        val ok = storage.save(
            AppPayload(
                v = 2,
                data = st.data,
                settings = newSettings,
                backups = st.backups
            )
        )
        _state.update {
            it.copy(
                settings = newSettings,
                saveVerified = ok
            )
        }
    }

    private fun snapshot(tag: String): BackupEntry {
        val st = _state.value
        return BackupEntry(
            t = st.todayKey,
            tag = tag,
            days = st.data.size,
            data = st.data.mapValues { it.value.toMap() },
            qadaDone = st.settings.qadaDone.toMap(),
            qadaLog = st.settings.qadaLog.toList()
        )
    }

    private fun performDailyBackupIfNeeded(): Boolean {
        val st = _state.value
        if (st.data.isEmpty()) return false
        val already = st.backups.any { it.t == st.todayKey && it.tag.isEmpty() }
        if (already) return false
        val updated = buildList {
            add(snapshot(""))
            addAll(st.backups)
        }.take(4)
        _state.update { it.copy(backups = updated) }
        return true
    }

    companion object {
        fun countDone(dayMap: Map<String, String>?): Int {
            if (dayMap == null) return 0
            return Prayer.entries.count { !dayMap[it.id].isNullOrBlank() }
        }

        fun computeStats(
            data: Map<String, Map<String, String>>,
            todayKey: String,
            period: StatsPeriod
        ): ComputedStats {
            val n = when (period) {
                StatsPeriod.WEEK -> 7
                StatsPeriod.MONTH -> 30
                StatsPeriod.YEAR -> 365
                StatsPeriod.ALL -> {
                    val firstKey = data.entries
                        .filter { countDone(it.value) > 0 }
                        .minByOrNull { it.key }
                        ?.key
                    if (firstKey == null) 1
                    else (DateUtils.daysBetween(firstKey, todayKey) + 1).coerceAtLeast(1)
                }
            }

            val per = Prayer.entries.associate { it.id to IntArray(4) }.toMutableMap()
            val tot = IntArray(4)

            for (i in 0 until n) {
                val key = DateUtils.addDaysToKey(todayKey, -i)
                val day = data[key]
                Prayer.entries.forEach { p ->
                    val status = PrayerStatus.fromId(day?.get(p.id))
                    val idx = status.ordinal
                    per[p.id]!![idx]++
                    tot[idx]++
                }
            }

            return ComputedStats(
                daysCount = n,
                perPrayer = per.mapValues { (_, arr) ->
                    PrayerCounts(arr[0], arr[1], arr[2], arr[3])
                },
                totals = PrayerCounts(tot[0], tot[1], tot[2], tot[3])
            )
        }

        private fun isFullJamaa(dayMap: Map<String, String>?): Boolean {
            if (dayMap == null) return false
            return Prayer.entries.all { dayMap[it.id] == PrayerStatus.JAMAA.id }
        }

        fun computeStreaks(
            data: Map<String, Map<String, String>>,
            todayKey: String
        ): StreakInfo {
            var cur = 0
            var i = if (isFullJamaa(data[todayKey])) 0 else 1
            while (i < 4000 && isFullJamaa(data[DateUtils.addDaysToKey(todayKey, -i)])) {
                cur++
                i++
            }

            val fullKeys = data.entries
                .filter { isFullJamaa(it.value) }
                .map { it.key }
                .sorted()

            var best = 0
            var run = 0
            var prev: String? = null
            fullKeys.forEach { k ->
                if (prev != null && DateUtils.daysBetween(prev!!, k) == 1) {
                    run++
                } else {
                    run = 1
                }
                prev = k
                if (run > best) best = run
            }
            return StreakInfo(current = cur, best = best)
        }

        fun computeQada(
            data: Map<String, Map<String, String>>,
            settings: AppSettings
        ): QadaInfo {
            val missed = Prayer.entries.associate { it.id to 0 }.toMutableMap()
            data.values.forEach { day ->
                Prayer.entries.forEach { p ->
                    if (day[p.id] == PrayerStatus.MISSED.id) {
                        missed[p.id] = (missed[p.id] ?: 0) + 1
                    }
                }
            }
            val remaining = mutableMapOf<String, Int>()
            var total = 0
            Prayer.entries.forEach { p ->
                val x = ((missed[p.id] ?: 0) - (settings.qadaDone[p.id] ?: 0)).coerceAtLeast(0)
                remaining[p.id] = x
                total += x
            }
            return QadaInfo(remainingByPrayer = remaining, total = total)
        }
    }
}
