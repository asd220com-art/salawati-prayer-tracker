package com.salawati.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.salawati.app.auth.DriveBackupManager
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppPayload
import com.salawati.app.model.AppSettings
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.model.BackupEntry
import com.salawati.app.model.BadgeInfo
import com.salawati.app.model.ComputedStats
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerCounts
import com.salawati.app.model.PrayerStatus
import com.salawati.app.model.QadaInfo
import com.salawati.app.model.RewardsInfo
import com.salawati.app.model.StatsPeriod
import com.salawati.app.model.StreakInfo
import com.salawati.app.model.SunnahPrayer
import com.salawati.app.model.UserProfile
import com.salawati.app.quran.QuranKhatma
import com.salawati.app.quran.QuranMeta
import com.salawati.app.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val todayKey: String = DateUtils.todayKey(),
    val selectedDateKey: String = DateUtils.todayKey(),
    val data: Map<String, Map<String, String>> = emptyMap(),
    val sunnah: Map<String, Set<String>> = emptyMap(),
    val dhikrCounts: Map<String, Map<String, Int>> = emptyMap(),
    val adhkarDone: Map<String, Set<String>> = emptyMap(),
    val adhkarProgress: Map<String, Map<String, Int>> = emptyMap(),
    val settings: AppSettings = AppSettings(),
    val backups: List<BackupEntry> = emptyList(),
    val statsPeriod: StatsPeriod = StatsPeriod.ALL,
    val saveVerified: Boolean? = null,
    val toastMessage: String? = null,
    val lastUpdatedPrayerId: String? = null,
    val updateNonce: Int = 0,
    val corruptWarning: Boolean = false,
    val driveBusy: Boolean = false,
    val pendingRestoreOffer: Boolean = false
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
            sunnah = p.sunnah,
            dhikrCounts = p.dhikrCounts,
            adhkarDone = p.adhkarDone,
            adhkarProgress = p.adhkarProgress,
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
            // Midnight passed while the app was open (v4.30): today's
            // wird counts and «تم» are keyed by date so they reset on
            // their own; the daily challenge resets here too.
            ensureDailyChallenge()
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
        val prevDay = _state.value.data[dateKey]
        val wasComplete = countDone(prevDay) == 5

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

        val nowComplete = countDone(_state.value.data[dateKey]) == 5
        if (!wasComplete && nowComplete) {
            showToast("ما شاء الله! أتممت صلوات اليوم كاملة (+25 XP)")
        } else if (status == PrayerStatus.JAMAA) {
            showToast("+20 XP — تقبّل الله صلاتك في جماعة")
        } else if (status == PrayerStatus.ALONE) {
            showToast("+10 XP — تقبّل الله صلاتك")
        }
    }

    fun toggleSunnah(sunnahPrayer: SunnahPrayer) {
        val dateKey = _state.value.selectedDateKey
        if (dateKey > _state.value.todayKey) {
            showToast("هذا اليوم لم يأتِ بعد")
            return
        }
        var added = false
        _state.update { st ->
            val newSunnah = st.sunnah.toMutableMap()
            val daySet = (newSunnah[dateKey] ?: emptySet()).toMutableSet()
            if (daySet.contains(sunnahPrayer.id)) {
                daySet.remove(sunnahPrayer.id)
                added = false
            } else {
                daySet.add(sunnahPrayer.id)
                added = true
            }
            if (daySet.isEmpty()) {
                newSunnah.remove(dateKey)
            } else {
                newSunnah[dateKey] = daySet
            }
            st.copy(sunnah = newSunnah)
        }
        persist()
        if (added) {
            showToast("+5 XP — ${sunnahPrayer.label} ${sunnahPrayer.prayer.arabicName}")
        }
    }

    fun setPrayerStatusForDate(dateKey: String, prayer: Prayer, status: PrayerStatus) {
        if (dateKey > _state.value.todayKey) {
            showToast("هذا اليوم لم يأتِ بعد")
            return
        }
        _state.update { st ->
            val newData = st.data.toMutableMap()
            val dayMap = (newData[dateKey] ?: emptyMap()).toMutableMap()
            if (status == PrayerStatus.NONE) dayMap.remove(prayer.id)
            else dayMap[prayer.id] = status.id
            if (dayMap.isEmpty()) newData.remove(dateKey) else newData[dateKey] = dayMap
            st.copy(data = newData, lastUpdatedPrayerId = prayer.id, updateNonce = st.updateNonce + 1)
        }
        persist()
    }

    fun togglePrayerDoneToday(prayer: Prayer) {
        val today = _state.value.todayKey
        val cur = PrayerStatus.fromId(_state.value.data[today]?.get(prayer.id))
        val next = if (cur == PrayerStatus.JAMAA || cur == PrayerStatus.ALONE) {
            PrayerStatus.NONE
        } else PrayerStatus.ALONE
        setPrayerStatusForDate(today, prayer, next)
        if (next == PrayerStatus.ALONE) showToast("تقبّل الله صلاة ${prayer.arabicName}")
    }

    fun incrementDhikr(formulaId: String, by: Int = 1) {
        if (by <= 0) return
        refreshTodayIfNeeded()
        val today = _state.value.todayKey
        _state.update { st ->
            val all = st.dhikrCounts.toMutableMap()
            val day = (all[today] ?: emptyMap()).toMutableMap()
            day[formulaId] = (day[formulaId] ?: 0) + by
            all[today] = day
            st.copy(dhikrCounts = all)
        }
        persist()
    }

    /** v4.26: save the user's daily tasbih goal for one dhikr. */
    fun setTasbihTarget(dhikrId: String, target: Int) {
        val goal = target.coerceIn(1, 100_000)
        updateSettings { st ->
            st.copy(tasbihTargets = st.tasbihTargets + (dhikrId to goal))
        }
    }

    /**
     * v4.26: add the user's own dhikr to the tasbih with its daily goal.
     * Returns the new id so the screen can select it right away.
     */
    fun addCustomDhikr(name: String, target: Int): String {
        val cleanName = name.trim().take(80)
        val id = "custom_" + System.currentTimeMillis().toString(36)
        if (cleanName.isBlank()) return id
        val goal = target.coerceIn(1, 100_000)
        updateSettings { st ->
            st.copy(
                customTasbihDhikr = st.customTasbihDhikr +
                    com.salawati.app.model.CustomDhikr(id = id, name = cleanName),
                tasbihTargets = st.tasbihTargets + (id to goal)
            )
        }
        return id
    }

    /**
     * v4.26: remove a user-added dhikr from the tasbih grid. It is
     * archived, not erased, so its past counts keep their name in
     * statistics. Built-in formulas cannot be deleted.
     */
    fun deleteCustomDhikr(dhikrId: String) {
        updateSettings { st ->
            st.copy(
                customTasbihDhikr = st.customTasbihDhikr.map { d ->
                    if (d.id == dhikrId) d.copy(archived = true) else d
                }
            )
        }
    }

    /** v4.26: zero today's count for one dhikr (from its dialog). */
    fun resetDhikrToday(dhikrId: String) {
        val today = _state.value.todayKey
        _state.update { st ->
            val all = st.dhikrCounts.toMutableMap()
            val day = (all[today] ?: emptyMap()).toMutableMap()
            day.remove(dhikrId)
            if (day.isEmpty()) all.remove(today) else all[today] = day
            st.copy(dhikrCounts = all)
        }
        persist()
    }

    /**
     * v4.28/v4.29: start the tasbih challenge cycle on first sight, and
     * when its 3 days pass move to the next challenge in the rotating
     * series from zero — finished or not. An unfinished expired cycle
     * earns nothing; a finished one already took its points. Cycles
     * skipped while away advance the series by that many steps and keep
     * the 3-day schedule aligned. A cycle running from v4.28 has index
     * 0 (the first challenge), so its progress is untouched. Safe to
     * call on every screen open.
     */
    fun ensureTasbihChallenge() {
        val now = System.currentTimeMillis()
        val st = _state.value.settings
        val start = st.tasbihChallengeStartMillis
        val duration = com.salawati.app.model.TasbihChallenges.DURATION_MILLIS
        if (start > 0L && start <= now && now < start + duration) return
        val elapsedCycles = if (start > 0L && start <= now) {
            ((now - start) / duration).toInt().coerceAtLeast(1)
        } else {
            0
        }
        val series = com.salawati.app.model.TasbihChallenges
        var newIndex = st.tasbihChallengeIndex
        repeat(elapsedCycles) { newIndex = series.nextIndex(newIndex) }
        val newStart = if (elapsedCycles > 0) {
            start + elapsedCycles * duration
        } else {
            now
        }
        _state.update { cur ->
            cur.copy(
                settings = cur.settings.copy(
                    tasbihChallengeStartMillis = newStart,
                    tasbihChallengeCounts = emptyMap(),
                    tasbihChallengeCompleted = false,
                    tasbihChallengeIndex = newIndex
                )
            )
        }
        persist()
    }

    /**
     * v4.28/v4.29: one tap counted toward the current challenge in the
     * series. Challenge counts are separate from today's wird (daily
     * goals and «تم» are untouched); the tap is also logged in
     * dhikrCounts under "challenge:<id>" so statistics include it
     * without double-counting points. Finishing the whole challenge
     * inside its cycle grants its points exactly once.
     */
    fun incrementTasbihChallenge(formulaId: String) {
        ensureTasbihChallenge()
        val challenge = com.salawati.app.model.TasbihChallenges
            .forIndex(_state.value.settings.tasbihChallengeIndex)
        val target = challenge.targetFor(formulaId)
        if (target <= 0) return
        val before = _state.value.settings
        if (before.tasbihChallengeCompleted) return
        val current = before.tasbihChallengeCounts[formulaId] ?: 0
        if (current >= target) return
        val today = _state.value.todayKey
        var justCompleted = false
        var finishedFormula = false
        _state.update { st ->
            val counts = st.settings.tasbihChallengeCounts.toMutableMap()
            counts[formulaId] = current + 1
            finishedFormula = current + 1 >= target
            justCompleted = challenge.isComplete(counts)
            val all = st.dhikrCounts.toMutableMap()
            val day = (all[today] ?: emptyMap()).toMutableMap()
            val statsId = "challenge:$formulaId"
            day[statsId] = (day[statsId] ?: 0) + 1
            all[today] = day
            st.copy(
                dhikrCounts = all,
                settings = st.settings.copy(
                    tasbihChallengeCounts = counts,
                    tasbihChallengeCompleted = justCompleted
                )
            )
        }
        persist()
        if (justCompleted) {
            val granted = grantBonusXp(
                "tasbih-challenge:${challenge.id}:" +
                    _state.value.settings.tasbihChallengeStartMillis,
                challenge.points
            )
            showToast(
                if (granted > 0) {
                    "ما شاء الله! أتممت ${challenge.title} " +
                        "(+${challenge.points} نقطة) ✓ تم"
                } else {
                    "ما شاء الله! أتممت ${challenge.title} ✓ تم"
                }
            )
        } else if (finishedFormula) {
            val label = com.salawati.app.model.DhikrFormula
                .fromId(formulaId)?.label ?: ""
            showToast("أتممت $label في التحدي ✓")
        }
    }

    /**
     * v4.30: start today's daily challenge, or reset it when the date
     * moved on (midnight, app open or not). Counts and granted points
     * belong to one date only; goals/targets elsewhere are untouched
     * and history stays in dhikrCounts. Safe to call often.
     */
    fun ensureDailyChallenge() {
        val today = DateUtils.todayKey()
        val st = _state.value.settings
        if (st.tasbihDailyChallengeDate == today) return
        _state.update { cur ->
            cur.copy(
                settings = cur.settings.copy(
                    tasbihDailyChallengeDate = today,
                    tasbihDailyChallengeCounts = emptyMap(),
                    tasbihDailyChallengeGrantedPoints = 0
                )
            )
        }
        persist()
    }

    /** Today's daily challenge definition for the chosen level. */
    fun dailyChallengeDef(): com.salawati.app.model.TasbihChallengeDef {
        val dayOfYear = java.util.Calendar.getInstance()
            .get(java.util.Calendar.DAY_OF_YEAR)
        return com.salawati.app.model.TasbihDailyChallenge.forDay(
            _state.value.settings.tasbihDailyChallengeLevel,
            dayOfYear
        )
    }

    /**
     * v4.30: choose the daily challenge level in tasbih settings.
     * Counts already done today carry over; if they already finish
     * the new level its points are granted (minus any already granted
     * today, so switching level never pays twice for the same day).
     */
    fun setDailyChallengeLevel(level: String) {
        ensureDailyChallenge()
        val clean = if (level ==
            com.salawati.app.model.TasbihDailyChallenge.LEVEL_MEDIUM
        ) {
            com.salawati.app.model.TasbihDailyChallenge.LEVEL_MEDIUM
        } else {
            com.salawati.app.model.TasbihDailyChallenge.LEVEL_EASY
        }
        if (_state.value.settings.tasbihDailyChallengeLevel == clean) return
        _state.update { cur ->
            cur.copy(
                settings = cur.settings.copy(tasbihDailyChallengeLevel = clean)
            )
        }
        persist()
        val challenge = dailyChallengeDef()
        if (challenge.isComplete(
                _state.value.settings.tasbihDailyChallengeCounts
            )
        ) {
            grantDailyChallengePoints(challenge)
        }
    }

    /** Grant today's daily-challenge points once (top-up on level switch). */
    private fun grantDailyChallengePoints(
        challenge: com.salawati.app.model.TasbihChallengeDef
    ): Int {
        val already = _state.value.settings.tasbihDailyChallengeGrantedPoints
        val amount = (challenge.points - already).coerceAtLeast(0)
        if (amount <= 0) return 0
        _state.update { st ->
            st.copy(
                settings = st.settings.copy(
                    bonusXp = st.settings.bonusXp + amount,
                    tasbihDailyChallengeGrantedPoints = already + amount
                )
            )
        }
        persist()
        return amount
    }

    /**
     * v4.30: one tap counted toward today's daily challenge, separate
     * from today's wird and from the 3-day challenge. The tap is also
     * logged in dhikrCounts under "challenge:<id>" so statistics
     * include it without double-counting points. Finishing grants the
     * level's points once that day.
     */
    fun incrementDailyChallenge(formulaId: String) {
        refreshTodayIfNeeded()
        ensureDailyChallenge()
        val challenge = dailyChallengeDef()
        val target = challenge.targetFor(formulaId)
        if (target <= 0) return
        val before = _state.value.settings
        if (challenge.isComplete(before.tasbihDailyChallengeCounts)) return
        val current = before.tasbihDailyChallengeCounts[formulaId] ?: 0
        if (current >= target) return
        val today = _state.value.todayKey
        var justCompleted = false
        var finishedFormula = false
        _state.update { st ->
            val counts = st.settings.tasbihDailyChallengeCounts.toMutableMap()
            counts[formulaId] = current + 1
            finishedFormula = current + 1 >= target
            justCompleted = challenge.isComplete(counts)
            val all = st.dhikrCounts.toMutableMap()
            val day = (all[today] ?: emptyMap()).toMutableMap()
            val statsId = "challenge:$formulaId"
            day[statsId] = (day[statsId] ?: 0) + 1
            all[today] = day
            st.copy(
                dhikrCounts = all,
                settings = st.settings.copy(
                    tasbihDailyChallengeCounts = counts
                )
            )
        }
        persist()
        if (justCompleted) {
            val granted = grantDailyChallengePoints(challenge)
            showToast(
                if (granted > 0) {
                    "ما شاء الله! أتممت التحدي اليومي " +
                        "(+$granted نقطة) ✓ تم"
                } else {
                    "ما شاء الله! أتممت التحدي اليومي ✓ تم"
                }
            )
        } else if (finishedFormula) {
            val label = com.salawati.app.model.DhikrFormula
                .fromId(formulaId)?.label ?: ""
            showToast("أتممت $label في التحدي اليومي ✓")
        }
    }

    /**
     * Awards bonus XP once per grant key (persisted), so resetting or
     * re-reading the same dhikr on the same day cannot farm points.
     * Returns the XP granted (0 when already granted).
     */
    private fun grantBonusXp(key: String, amount: Int): Int {
        if (_state.value.settings.xpGrantKeys.contains(key)) return 0
        _state.update { st ->
            st.copy(
                settings = st.settings.copy(
                    bonusXp = st.settings.bonusXp + amount,
                    xpGrantKeys = st.settings.xpGrantKeys + key
                )
            )
        }
        persist()
        return amount
    }

    /** +10 XP for finishing one dhikr card, once per day/category/item. */
    fun awardDhikrXp(categoryId: String, itemId: String) {
        val today = _state.value.todayKey
        val granted = grantBonusXp("dhikr:$today:$categoryId:$itemId", 10)
        if (granted > 0) showToast("+10 XP — بارك الله فيك")
    }

    fun completeAdhkar(categoryId: String) {
        val today = _state.value.todayKey
        if (_state.value.adhkarDone[today]?.contains(categoryId) == true) return
        _state.update { st ->
            val all = st.adhkarDone.toMutableMap()
            val day = (all[today] ?: emptySet()).toMutableSet()
            day.add(categoryId)
            all[today] = day
            st.copy(adhkarDone = all)
        }
        persist()
        val granted = grantBonusXp("adhkar-category:$today:$categoryId", 25)
        showToast(
            if (granted > 0) "بارك الله فيك، أتممت الأذكار (+25 XP)"
            else "بارك الله فيك، أتممت الأذكار"
        )
    }

    /**
     * Persist one adhkar card's repetitions done today, so leaving the
     * reader, switching tabs or closing the app never resets the counter.
     */
    fun setAdhkarProgress(categoryId: String, itemId: String, doneReps: Int) {
        val key = "${_state.value.todayKey}|$categoryId"
        _state.update { st ->
            val all = st.adhkarProgress.toMutableMap()
            val cat = (all[key] ?: emptyMap()).toMutableMap()
            if (doneReps <= 0) cat.remove(itemId) else cat[itemId] = doneReps
            if (cat.isEmpty()) all.remove(key) else all[key] = cat
            st.copy(adhkarProgress = all)
        }
        persist()
    }

    /** «تصفير الأذكار»: clear today's saved progress for one category. */
    fun resetAdhkarCategory(categoryId: String) {
        val today = _state.value.todayKey
        _state.update { st ->
            val progress = st.adhkarProgress.toMutableMap()
            progress.remove("$today|$categoryId")
            val done = st.adhkarDone.toMutableMap()
            val day = (done[today] ?: emptySet()).toMutableSet()
            day.remove(categoryId)
            if (day.isEmpty()) done.remove(today) else done[today] = day
            st.copy(adhkarProgress = progress, adhkarDone = done)
        }
        persist()
    }

    fun toggleFavoriteAdhkar(itemId: String) {
        _state.update { st ->
            val favs = st.settings.favoriteAdhkar.toMutableSet()
            if (favs.contains(itemId)) favs.remove(itemId) else favs.add(itemId)
            st.copy(settings = st.settings.copy(favoriteAdhkar = favs))
        }
        persist()
    }

    /** Heart on a category card: pin/unpin that adhkar category. */
    fun toggleFavoriteCategory(categoryId: String) {
        var pinned = false
        _state.update { st ->
            val favs = st.settings.favoriteCategories.toMutableSet()
            if (favs.contains(categoryId)) favs.remove(categoryId)
            else {
                favs.add(categoryId)
                pinned = true
            }
            st.copy(settings = st.settings.copy(favoriteCategories = favs))
        }
        persist()
        showToast(
            if (pinned) "اتضاف التصنيف للمفضلة ❤"
            else "اتشال التصنيف من المفضلة"
        )
    }

    // ---- Mushaf + khatma (v4.37) ----

    /** Auto-saved last read position; called as the reader scrolls. */
    fun setQuranLastPosition(surah: Int, ayah: Int) {
        val s = surah.coerceIn(1, 114)
        val a = ayah.coerceIn(1, QuranMeta.surah(s).ayahCount)
        val cur = _state.value.settings
        if (cur.quranLastSurah == s && cur.quranLastAyah == a) return
        _state.update { st ->
            st.copy(settings = st.settings.copy(quranLastSurah = s, quranLastAyah = a))
        }
        persist()
    }

    fun setQuranBookmark(surah: Int, ayah: Int) {
        val s = surah.coerceIn(1, 114)
        val a = ayah.coerceIn(1, QuranMeta.surah(s).ayahCount)
        _state.update { st ->
            st.copy(
                settings = st.settings.copy(
                    quranBookmarkSurah = s, quranBookmarkAyah = a
                )
            )
        }
        persist()
        showToast("اتحفظت العلامة عند ${QuranMeta.labelOf(s, a)} 🔖")
    }

    /**
     * Starts a khatma of [days] days, either from Al-Fatiha or from the
     * last read position. A fresh id each time, so its +1000 completion
     * points can be granted once per khatma.
     */
    fun startQuranKhatma(days: Int, fromLastPosition: Boolean) {
        val cleanDays = days.coerceIn(1, 3650)
        val cur = _state.value.settings
        val startOrdinal = if (fromLastPosition && cur.quranLastSurah in 1..114) {
            QuranMeta.ordinalOf(cur.quranLastSurah, cur.quranLastAyah)
        } else {
            0
        }
        _state.update { st ->
            st.copy(
                settings = st.settings.copy(
                    quranKhatmaId = System.currentTimeMillis(),
                    quranKhatmaStartDate = _state.value.todayKey,
                    quranKhatmaDays = cleanDays,
                    quranKhatmaStartOrdinal = startOrdinal,
                    quranKhatmaProgressOrdinal = startOrdinal,
                    quranKhatmaCompleted = false
                )
            )
        }
        persist()
        showToast("بدأت ختمة $cleanDays يوم، ربنا يتقبل 🌿")
    }

    fun cancelQuranKhatma() {
        _state.update { st ->
            st.copy(
                settings = st.settings.copy(
                    quranKhatmaId = 0L,
                    quranKhatmaStartDate = "",
                    quranKhatmaDays = 0,
                    quranKhatmaStartOrdinal = 0,
                    quranKhatmaProgressOrdinal = 0,
                    quranKhatmaCompleted = false
                )
            )
        }
        persist()
        showToast("اتلغت الختمة")
    }

    /**
     * Advances khatma progress to just past [ordinal] (the ayah the
     * user actually reached). Grants today's wird points (+50, once
     * per date) when today's target is reached, and the khatma points
     * (+1000, once per khatma) at the very end. Never moves backwards.
     */
    fun advanceQuranKhatmaTo(ordinal: Int) {
        val cur = _state.value.settings
        val info = QuranKhatma.info(cur, _state.value.todayKey) ?: return
        if (info.completed) return
        val target = (ordinal + 1).coerceIn(
            cur.quranKhatmaProgressOrdinal, QuranMeta.TOTAL_AYAHS
        )
        if (target <= cur.quranKhatmaProgressOrdinal) return
        applyQuranProgress(target)
    }

    /** «أتممت ورد النهاردة»: progress jumps to today's wird target. */
    fun completeQuranWirdToday() {
        val cur = _state.value.settings
        val info = QuranKhatma.info(cur, _state.value.todayKey) ?: return
        if (info.completed || info.wirdDoneToday) return
        applyQuranProgress(info.wirdEndOrdinal)
    }

    private fun applyQuranProgress(targetOrdinal: Int) {
        val today = _state.value.todayKey
        val before = QuranKhatma.info(_state.value.settings, today) ?: return
        val target = targetOrdinal.coerceIn(0, QuranMeta.TOTAL_AYAHS)
        val finishedKhatma = target >= QuranMeta.TOTAL_AYAHS
        val wirdReached = target >= before.wirdEndOrdinal
        _state.update { st ->
            st.copy(
                settings = st.settings.copy(
                    quranKhatmaProgressOrdinal = target,
                    quranKhatmaCompleted = st.settings.quranKhatmaCompleted ||
                        finishedKhatma,
                    quranWirdDoneDates = if (wirdReached) {
                        st.settings.quranWirdDoneDates + today
                    } else {
                        st.settings.quranWirdDoneDates
                    }
                )
            )
        }
        persist()
        var granted = 0
        if (wirdReached) {
            granted += grantBonusXp("quran-wird:$today", QuranKhatma.WIRD_POINTS)
        }
        if (finishedKhatma) {
            granted += grantBonusXp(
                "quran-khatma:${_state.value.settings.quranKhatmaId}",
                QuranKhatma.KHATMA_POINTS
            )
            showToast(
                if (granted > 0) {
                    "ما شاء الله، أتممت الختمة 🎉 (+$granted نقطة)"
                } else {
                    "ما شاء الله، أتممت الختمة 🎉"
                }
            )
        } else if (wirdReached) {
            showToast(
                if (granted > 0) {
                    "أتممت ورد النهاردة ✓ (+$granted نقطة)"
                } else {
                    "أتممت ورد النهاردة ✓"
                }
            )
        }
    }

    fun setProfileName(name: String) {
        val clean = name.trim().take(30)
        _state.update { it.copy(settings = it.settings.copy(profileName = clean)) }
        persist()
        showToast(if (clean.isBlank()) "تم حفظ الاسم" else "أهلاً بك يا ${clean.substringBefore(" ")}")
    }

    fun setAvatar(avatarId: String) {
        _state.update { it.copy(settings = it.settings.copy(avatarId = avatarId)) }
        persist()
    }

    fun setAdhanEnabled(prayer: Prayer, enabled: Boolean) {
        _state.update { st ->
            val map = st.settings.adhanEnabled.toMutableMap()
            map[prayer.id] = enabled
            st.copy(settings = st.settings.copy(adhanEnabled = map))
        }
        persist()
    }

    fun setSalawatReminder(enabled: Boolean, intervalMin: Int? = null) {
        _state.update { st ->
            st.copy(
                settings = st.settings.copy(
                    salawatEnabled = enabled,
                    salawatIntervalMin = intervalMin ?: st.settings.salawatIntervalMin
                )
            )
        }
        persist()
    }

    fun setAdhkarReminder(enabled: Boolean) {
        // Keep the legacy master flag and the per-period flags in sync so
        // older screens and the new Prayer Settings screen agree.
        _state.update {
            it.copy(
                settings = it.settings.copy(
                    adhkarReminderEnabled = enabled,
                    adhkarMorningEnabled = enabled,
                    adhkarEveningEnabled = enabled
                )
            )
        }
        persist()
    }

    /** Generic settings update used by the Prayer Settings screen. */
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _state.update { st ->
            var next = transform(st.settings)
            // Keep the legacy adhkar master flag derived from the
            // per-period flags whenever either of them is on.
            next = next.copy(
                adhkarReminderEnabled =
                    next.adhkarMorningEnabled || next.adhkarEveningEnabled
            )
            st.copy(settings = next)
        }
        persist()
    }

    fun setStatsNotes(notes: String) {
        _state.update { it.copy(settings = it.settings.copy(statsNotes = notes)) }
        persist()
    }

    fun setWeeklySummary(enabled: Boolean) {
        _state.update { it.copy(settings = it.settings.copy(weeklySummaryEnabled = enabled)) }
        persist()
    }

    fun setLocation(lat: Double, lon: Double, name: String) {
        _state.update {
            it.copy(
                settings = it.settings.copy(
                    locationLat = lat,
                    locationLon = lon,
                    locationName = name
                )
            )
        }
        persist()
    }

    fun setPeriod(period: StatsPeriod) {
        _state.update { it.copy(statsPeriod = period) }
    }

    fun setAccent(accentHex: String) {
        _state.update {
            it.copy(
                settings = it.settings.copy(
                    accent = accentHex,
                    // First use hides its «جديد» badge for good.
                    seenNewItems = it.settings.seenNewItems + "accent:${accentHex.lowercase()}"
                )
            )
        }
        persist()
    }

    fun setBackgroundTheme(theme: BackgroundTheme) {
        _state.update {
            it.copy(
                settings = it.settings.copy(
                    backgroundTheme = theme.id,
                    seenNewItems = it.settings.seenNewItems + "bg:${theme.id}"
                )
            )
        }
        persist()
        showToast("تم تطبيق خلفية ${theme.label}")
    }

    fun completeOnboarding() {
        _state.update { it.copy(settings = it.settings.copy(onboardingDone = true)) }
        persist()
    }

    fun onGoogleSignedIn(displayName: String, email: String) {
        val cleanName = displayName.trim().ifBlank { "مستخدم زاد" }
        val profile = UserProfile(
            signedIn = true,
            displayName = cleanName,
            email = email.trim(),
            isGoogleConnected = true,
            lastSyncTime = _state.value.settings.userProfile.lastSyncTime
        )
        _state.update {
            it.copy(
                settings = it.settings.copy(
                    onboardingDone = true,
                    userProfile = profile
                )
            )
        }
        persist()
        showToast("أهلاً بك يا $cleanName")
        checkDriveBackupAfterSignIn()
    }

    private fun checkDriveBackupAfterSignIn() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                try {
                    DriveBackupManager.findBackup(app) != null
                } catch (_: Throwable) {
                    false
                }
            }
            if (found) {
                _state.update { it.copy(pendingRestoreOffer = true) }
            }
        }
    }

    fun dismissRestoreOffer() {
        _state.update { it.copy(pendingRestoreOffer = false) }
    }

    fun backupToDrive() {
        if (_state.value.driveBusy) return
        val app = getApplication<Application>()
        val json = exportJson()
        _state.update { it.copy(driveBusy = true) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    DriveBackupManager.uploadBackup(app, json)
                }
                val ts = DateUtils.nowTimestamp()
                _state.update { st ->
                    st.copy(
                        driveBusy = false,
                        settings = st.settings.copy(
                            userProfile = st.settings.userProfile.copy(
                                isGoogleConnected = true,
                                lastSyncTime = ts
                            )
                        )
                    )
                }
                persist()
                showToast("تم حفظ النسخة الاحتياطية على حساب جوجل")
            } catch (e: Throwable) {
                _state.update { it.copy(driveBusy = false) }
                showToast(e.message ?: "تعذّر حفظ النسخة على حساب جوجل")
            }
        }
    }

    fun restoreFromDrive() {
        if (_state.value.driveBusy) return
        val app = getApplication<Application>()
        _state.update { it.copy(driveBusy = true, pendingRestoreOffer = false) }
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    DriveBackupManager.downloadBackup(app)
                }
                if (json.isNullOrBlank()) {
                    _state.update { it.copy(driveBusy = false) }
                    showToast("لا توجد نسخة احتياطية على حساب جوجل بعد")
                    return@launch
                }
                val parsed = PrayerStorage.parsePayload(json)
                if (parsed == null) {
                    _state.update { it.copy(driveBusy = false) }
                    showToast("النسخة الموجودة على حساب جوجل غير صالحة")
                    return@launch
                }
                _state.update { st ->
                    st.copy(
                        driveBusy = false,
                        data = parsed.data,
                        sunnah = parsed.sunnah,
                        dhikrCounts = parsed.dhikrCounts,
                        adhkarDone = parsed.adhkarDone,
                        adhkarProgress = parsed.adhkarProgress,
                        backups = parsed.backups,
                        settings = parsed.settings.copy(
                            onboardingDone = true,
                            userProfile = st.settings.userProfile.copy(
                                isGoogleConnected = true,
                                lastSyncTime = DateUtils.nowTimestamp()
                            )
                        )
                    )
                }
                persist()
                showToast("تم استرجاع النسخة من حساب جوجل بنجاح")
            } catch (e: Throwable) {
                _state.update { it.copy(driveBusy = false) }
                showToast(e.message ?: "تعذّر استرجاع النسخة من حساب جوجل")
            }
        }
    }

    fun signOutProfile() {
        _state.update {
            it.copy(settings = it.settings.copy(userProfile = UserProfile()))
        }
        persist()
        showToast("تم تسجيل الخروج")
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
                sunnah = st.sunnah,
                settings = st.settings,
                backups = st.backups,
                dhikrCounts = st.dhikrCounts,
                adhkarDone = st.adhkarDone,
                adhkarProgress = st.adhkarProgress
            )
        )
    }

    fun importJson(rawText: String): Boolean {
        val parsed = PrayerStorage.parsePayload(rawText) ?: return false
        _state.update { st ->
            st.copy(
                data = parsed.data,
                sunnah = parsed.sunnah,
                dhikrCounts = parsed.dhikrCounts,
                adhkarDone = parsed.adhkarDone,
                adhkarProgress = parsed.adhkarProgress,
                settings = parsed.settings.copy(
                    onboardingDone = true,
                    userProfile = if (parsed.settings.userProfile.signedIn) {
                        parsed.settings.userProfile
                    } else {
                        st.settings.userProfile
                    }
                ),
                backups = parsed.backups
            )
        }
        persist()
        showToast("تم الاستيراد بنجاح")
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
                sunnah = chosen.sunnah,
                dhikrCounts = chosen.dhikrCounts,
                adhkarDone = chosen.adhkarDone,
                adhkarProgress = chosen.adhkarProgress,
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
                sunnah = emptyMap(),
                dhikrCounts = emptyMap(),
                adhkarDone = emptyMap(),
                adhkarProgress = emptyMap(),
                settings = it.settings.copy(
                    qadaDone = emptyMap(),
                    qadaLog = emptyList(),
                    bonusXp = 0,
                    xpGrantKeys = emptySet(),
                    quranLastSurah = 0,
                    quranLastAyah = 0,
                    quranBookmarkSurah = 0,
                    quranBookmarkAyah = 0,
                    quranKhatmaId = 0L,
                    quranKhatmaStartDate = "",
                    quranKhatmaDays = 0,
                    quranKhatmaStartOrdinal = 0,
                    quranKhatmaProgressOrdinal = 0,
                    quranKhatmaCompleted = false,
                    quranWirdDoneDates = emptySet()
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
                sunnah = st.sunnah,
                settings = newSettings,
                backups = st.backups,
                dhikrCounts = st.dhikrCounts,
                adhkarDone = st.adhkarDone,
                adhkarProgress = st.adhkarProgress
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
            sunnah = st.sunnah.mapValues { it.value.toSet() },
            qadaDone = st.settings.qadaDone.toMap(),
            qadaLog = st.settings.qadaLog.toList(),
            dhikrCounts = st.dhikrCounts.mapValues { it.value.toMap() },
            adhkarDone = st.adhkarDone.mapValues { it.value.toSet() },
            adhkarProgress = st.adhkarProgress.mapValues { it.value.toMap() }
        )
    }

    private fun performDailyBackupIfNeeded(): Boolean {
        val st = _state.value
        if (st.data.isEmpty() && st.sunnah.isEmpty() && st.dhikrCounts.isEmpty()) return false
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
        private val MOTIVATIONAL_QUOTES = listOf(
            "«صلاة الجماعة تفضل صلاة الفذ بسبع وعشرين درجة»",
            "«ركعتا الفجر خيرٌ من الدنيا وما فيها»",
            "«من صلى البردين دخل الجنة»",
            "«أقرب ما يكون العبد من ربه وهو ساجد»",
            "«إن الصلاة كانت على المؤمنين كتاباً موقوتاً»",
            "«بشّر المشّائين في الظلم إلى المساجد بالنور التام يوم القيامة»",
            "«أحب الأعمال إلى الله الصلاة على وقتها»"
        )

        private val LEVEL_THRESHOLDS = listOf(
            0 to "مبتدئ",
            100 to "مجتهد",
            300 to "مواظب",
            600 to "حريص",
            1000 to "مُتقِن",
            1600 to "قدوة",
            2500 to "إمام الهمة"
        )

        /** Prayed = jamaa or alone (missed does not count as prayed). */
        fun countPrayed(dayMap: Map<String, String>?): Int {
            if (dayMap == null) return 0
            return Prayer.entries.count {
                dayMap[it.id] == PrayerStatus.JAMAA.id || dayMap[it.id] == PrayerStatus.ALONE.id
            }
        }

        fun prayedStreak(data: Map<String, Map<String, String>>, todayKey: String): Int {
            var cur = 0
            var i = if (countPrayed(data[todayKey]) == 5) 0 else 1
            while (i < 4000 && countPrayed(data[DateUtils.addDaysToKey(todayKey, -i)]) == 5) {
                cur++
                i++
            }
            return cur
        }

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

        fun computeRewards(
            data: Map<String, Map<String, String>>,
            sunnah: Map<String, Set<String>>,
            todayKey: String,
            bonusXp: Int = 0
        ): RewardsInfo {
            // Prayer/sunnah XP is derived from the records themselves, so
            // each prayer earns once per day: changing its status only
            // reflects the new status, clearing removes it, and re-marking
            // can never double-count. Adhkar XP arrives via [bonusXp],
            // granted once per persisted grant key.
            var xp = bonusXp.coerceAtLeast(0)
            var totalLogged = 0
            var totalJamaa = 0
            var fullDays = 0
            var fajrJamaa = 0

            data.values.forEach { day ->
                val done = countDone(day)
                totalLogged += done
                if (done == 5) xp += 25
                if (isFullJamaa(day)) fullDays++
                if (day[Prayer.FAJR.id] == PrayerStatus.JAMAA.id) fajrJamaa++
                Prayer.entries.forEach { p ->
                    when (day[p.id]) {
                        PrayerStatus.JAMAA.id -> {
                            xp += 20
                            totalJamaa++
                        }
                        PrayerStatus.ALONE.id -> xp += 10
                    }
                }
            }

            val totalSunnah = sunnah.values.sumOf { it.size }
            xp += totalSunnah * 5

            val streaks = computeStreaks(data, todayKey)

            var levelIdx = 0
            for (i in LEVEL_THRESHOLDS.indices) {
                if (xp >= LEVEL_THRESHOLDS[i].first) levelIdx = i
            }
            val currentMin = LEVEL_THRESHOLDS[levelIdx].first
            val nextTarget = if (levelIdx < LEVEL_THRESHOLDS.lastIndex) {
                LEVEL_THRESHOLDS[levelIdx + 1].first
            } else {
                currentMin + 1000
            }

            val badges = listOf(
                BadgeInfo("first", "البداية المباركة", "سجّل أول صلاة", totalLogged >= 1),
                BadgeInfo("full_day", "يوم في جماعة", "5 صلوات جماعة بيوم", fullDays >= 1),
                BadgeInfo("streak_3", "همة 3 أيام", "سلسلة 3 أيام جماعة", streaks.best >= 3),
                BadgeInfo("streak_7", "أسبوع ذهبي", "سلسلة 7 أيام جماعة", streaks.best >= 7),
                BadgeInfo("sunnah_10", "محبّ السنن", "أدِّ 10 سنن ونوافل", totalSunnah >= 10),
                BadgeInfo("fajr_7", "نور الفجر", "7 صلوات فجر جماعة", fajrJamaa >= 7),
                BadgeInfo("jamaa_50", "رواد المسجد", "50 صلاة في جماعة", totalJamaa >= 50),
                BadgeInfo("streak_30", "الثبات العظيم", "سلسلة 30 يوم جماعة", streaks.best >= 30)
            )

            val daySeed = DateUtils.dayNumber(todayKey) % MOTIVATIONAL_QUOTES.size
            val quote = MOTIVATIONAL_QUOTES[daySeed]

            return RewardsInfo(
                xp = xp,
                level = levelIdx + 1,
                rankTitle = LEVEL_THRESHOLDS[levelIdx].second,
                currentLevelMinXp = currentMin,
                nextLevelXp = nextTarget,
                totalSunnah = totalSunnah,
                badges = badges,
                unlockedCount = badges.count { it.unlocked },
                dailyQuote = quote
            )
        }
    }
}
