package com.salawati.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.salawati.app.auth.GoogleAuthManager
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.model.Prayer
import com.salawati.app.reminders.AdhanAlert
import com.salawati.app.reminders.AdhanPlayback
import com.salawati.app.reminders.ReminderScheduler
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.components.ConfirmDialogSheet
import com.salawati.app.ui.components.ChevronIcon
import com.salawati.app.ui.components.DrawnIcon
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.components.SalawatiBackground
import com.salawati.app.ui.components.ToastBanner
import com.salawati.app.ui.screens.AdhkarScreen
import com.salawati.app.ui.screens.AssistantAction
import com.salawati.app.ui.screens.AssistantScreen
import com.salawati.app.ui.screens.ZadRobotIcon
import com.salawati.app.ui.screens.AppTab
import com.salawati.app.ui.screens.HomeScreen
import com.salawati.app.ui.screens.MoreScreen
import com.salawati.app.ui.screens.MushafScreen
import com.salawati.app.ui.screens.PointsScreen
import com.salawati.app.ui.screens.OnboardingScreen
import com.salawati.app.ui.screens.PrayerStatusSheet
import com.salawati.app.ui.screens.PrayerTabScreen
import com.salawati.app.ui.screens.AdhanLibraryScreen
import com.salawati.app.ui.screens.PrayerSettingsScreen
import com.salawati.app.ui.screens.SalawatSettingsScreen
import com.salawati.app.ui.screens.ProfileScreen
import com.salawati.app.ui.screens.PrayersScreen
import com.salawati.app.ui.screens.QiblaScreen
import com.salawati.app.ui.screens.resolvedProfileName
import com.salawati.app.ui.screens.SettingsScreen
import com.salawati.app.ui.screens.StatsScreen
import com.salawati.app.ui.screens.StatsV3Screen
import com.salawati.app.ui.screens.TasbeehScreen
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.ui.theme.SalawatiTheme
import com.salawati.app.util.DateUtils
import java.util.Calendar
import com.salawati.app.update.AppUpdate
import com.salawati.app.update.UpdateCenter
import com.salawati.app.update.UpdateNotifier
import com.salawati.app.update.UpdateScheduler
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var vmRef: PrayerViewModel? = null

    companion object {
        /** Set by the quran-wird notification tap (v4.37). */
        val openMushafRequest =
            kotlinx.coroutines.flow.MutableStateFlow(false)
        const val EXTRA_OPEN_MUSHAF = "open_mushaf"
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_MUSHAF, false)) {
            openMushafRequest.value = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(EXTRA_OPEN_MUSHAF, false) == true) {
            openMushafRequest.value = true
        }
        ReminderScheduler.scheduleAll(applicationContext)
        // Background update checks + clear stale update notifications
        // once the installed version is the newest announced one.
        UpdateScheduler.schedule(applicationContext)
        UpdateNotifier.clearIfUpToDate(applicationContext)
        setContent {
            val vm: PrayerViewModel = viewModel()
            vmRef = vm
            val state by vm.state.collectAsState()
            val accentColor = remember(state.settings.accent) {
                SalawatiColors.parseHex(state.settings.accent)
            }
            val bgTheme = remember(state.settings.backgroundTheme) {
                BackgroundTheme.fromId(state.settings.backgroundTheme)
            }

            SalawatiTheme(accentColor = accentColor, bgTheme = bgTheme) {
                val baseDensity = LocalDensity.current
                val scaledDensity = remember(baseDensity, state.settings.fontScalePercent) {
                    Density(
                        baseDensity.density,
                        baseDensity.fontScale * (state.settings.fontScalePercent.coerceIn(80, 130) / 100f)
                    )
                }
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides scaledDensity
                ) {
                    SalawatiBackground(
                        theme = bgTheme,
                        accentColor = accentColor,
                        patternPercent = state.settings.backgroundPatternPercent
                    ) {
                        if (!state.settings.onboardingDone) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                AnimatedVisibility(
                                    visible = UpdateCenter.release != null,
                                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                                ) {
                                    UpdateTopBanner(onMessage = vm::showToast)
                                }
                                Box(modifier = Modifier.weight(1f)) {
                            OnboardingScreen(
                                accentColor = accentColor,
                                onContinueGuest = vm::completeOnboarding,
                                onGoogleSignedIn = vm::onGoogleSignedIn,
                                onShowToast = vm::showToast
                            )
                                }
                            }
                        } else {
                            SalawatiApp(
                                vm = vm,
                                accentColor = accentColor,
                                bgTheme = bgTheme
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vmRef?.refreshTodayIfNeeded()
        // Returning from background re-checks for an update right away
        // (throttled inside), instead of waiting for the hourly alarm.
        UpdateCenter.checkOnOpen(applicationContext)
        UpdateScheduler.schedule(applicationContext)
    }
}

private data class ConfirmDialogState(
    val title: String,
    val message: String,
    val confirmText: String,
    val onConfirm: () -> Unit
)

private enum class SubPage(val title: String) {
    PROFILE("بروفايلي"),
    MORE("المزيد"),
    SETTINGS("الإعدادات"),
    TRACKER("سجل الأيام"),
    PRAYER_SETTINGS("إعدادات الصلاة"),
    STATS_DETAIL("إحصائيات مفصلة"),
    QIBLA("اتجاه القبلة"),
    ASSISTANT("مساعد زاد"),
    SALAWAT_SETTINGS("تذكير الصلاة على النبي ﷺ"),
    ADHAN_LIBRARY("مكتبة أصوات المؤذنين"),
    POINTS("نقاطي"),
    MUSHAF("المصحف")
}

/** One entry in the real back stack: a bottom-nav tab, a sub page, or an adhkar reader. */
private sealed interface Dest {
    data class Tab(val tab: AppTab) : Dest
    data class Sub(val page: SubPage) : Dest
    data class Reader(val categoryId: String) : Dest
}

@Composable
private fun SalawatiApp(
    vm: PrayerViewModel,
    accentColor: Color,
    bgTheme: BackgroundTheme
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val adhanAlert by AdhanPlayback.active.collectAsState()

    // Real back stack: back always returns to the previous page, and the app
    // only exits from the home tab at the bottom of the stack.
    val backStack = remember { mutableStateListOf<Dest>(Dest.Tab(AppTab.HOME)) }
    val current: Dest = backStack.last()
    // Whether the muezzin library was opened for Fajr only (v4.21).
    var adhanLibraryForFajr by remember { mutableStateOf(false) }
    var activePrayerSheet by remember { mutableStateOf<Prayer?>(null) }
    fun push(dest: Dest) {
        activePrayerSheet = null
        if (backStack.last() == dest) return
        if (dest is Dest.Tab) {
            val existing = backStack.indexOf(dest)
            if (existing >= 0) {
                while (backStack.size > existing + 1) backStack.removeAt(backStack.lastIndex)
                return
            }
        }
        backStack.add(dest)
    }
    fun goBack() {
        activePrayerSheet = null
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }
    val openMushaf by MainActivity.openMushafRequest.collectAsState()
    LaunchedEffect(openMushaf) {
        if (openMushaf) {
            MainActivity.openMushafRequest.value = false
            push(Dest.Sub(SubPage.MUSHAF))
        }
    }
    BackHandler(enabled = backStack.size > 1) { goBack() }
    // Back while the prayer-status sheet is open closes only the sheet and
    // stays on the current page (declared after the stack handler so it
    // wins); the sheet must never linger over another screen.
    BackHandler(enabled = activePrayerSheet != null) { activePrayerSheet = null }
    var confirmDialog by remember { mutableStateOf<ConfirmDialogState?>(null) }

    // Reschedule alarms whenever reminder-related settings change.
    LaunchedEffect(state.settings) {
        ReminderScheduler.scheduleAll(context, state.settings)
    }

    // Ask for notification permission once (Android 13+).
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Automatic update check on app open (throttled inside UpdateCenter),
    // then about once a minute while the app stays open, so the banner
    // appears over any list/page the user is in (v4.27).
    LaunchedEffect(Unit) {
        UpdateCenter.checkOnOpen(context)
        while (true) {
            delay(30_000)
            // Midnight while the app stays open (v4.30): today's wird
            // and the daily challenge renew at 12am without reopening.
            vm.refreshTodayIfNeeded()
            vm.ensureDailyChallenge()
            UpdateCenter.checkPeriodic(context)
        }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2200)
            vm.clearToast()
        }
    }

    LaunchedEffect(state.corruptWarning) {
        if (state.corruptWarning) {
            vm.showToast("تعذّرت قراءة جزء من البيانات المحفوظة. تم الاحتفاظ بنسخة منه في الإعدادات.")
            vm.dismissCorruptWarning()
        }
    }

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Update banner sits in the layout flow at the very top: when it
            // appears it pushes the page content down by its own height,
            // and when it goes away the content returns to place. It never
            // floats over the cards.
            AnimatedVisibility(
                visible = UpdateCenter.release != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                UpdateTopBanner(onMessage = vm::showToast)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Soft page transitions (v4.17): the incoming page
                // fades/slides/scales in while the old one fades out.
                // Short and light; back stack and scrolling unchanged.
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (fadeIn(tween(260)) +
                            slideInHorizontally(tween(260)) { it / 6 } +
                            scaleIn(tween(260), initialScale = 0.98f)) togetherWith
                            (fadeOut(tween(180)) +
                                slideOutHorizontally(tween(180)) { -it / 6 })
                    },
                    label = "zadPage"
                ) { dest ->
                when (dest) {
                    is Dest.Reader -> AdhkarScreen(
                        state = state,
                        initialCategoryId = dest.categoryId,
                        onCompleteCategory = vm::completeAdhkar,
                        onToggleFavoriteCategory = vm::toggleFavoriteCategory,
                        onIncrementDhikr = { vm.incrementDhikr(it) },
                        onDhikrCompleted = { catId, itemId -> vm.awardDhikrXp(catId, itemId) },
                        onAdhkarProgress = { catId, itemId, done -> vm.setAdhkarProgress(catId, itemId, done) },
                        onResetAdhkar = vm::resetAdhkarCategory,
                        onSetReminder = vm::setAdhkarReminder,
                        onSetReminderTimes = { morning, evening ->
                            vm.updateSettings {
                                it.copy(adhkarMorningTime = morning, adhkarEveningTime = evening)
                            }
                        },
                        onSetVibration = { enabled, strength ->
                            vm.updateSettings {
                                it.copy(
                                    adhkarVibrationEnabled = enabled,
                                    adhkarVibrationStrength = strength
                                )
                            }
                        },
                        onBackFromReader = { goBack() }
                    )
                    is Dest.Sub -> when (dest.page) {
                        SubPage.PROFILE -> SubPageScaffold(title = SubPage.PROFILE.title, onBack = { goBack() }) {
                            ProfileScreen(
                                state = state,
                                onSaveName = vm::setProfileName,
                                onSelectAvatar = vm::setAvatar,
                                onGoogleSignedIn = vm::onGoogleSignedIn,
                                onRequestSignOut = {
                                    confirmDialog = ConfirmDialogState(
                                        title = "تسجيل الخروج",
                                        message = "سيتم تسجيل الخروج من حساب جوجل على هذا الجهاز، وستبقى بيانات صلواتك محفوظة على الجهاز وعلى حسابك.",
                                        confirmText = "خروج",
                                        onConfirm = {
                                            GoogleAuthManager.signOut(context) { vm.signOutProfile() }
                                        }
                                    )
                                },
                                onOpenPoints = { push(Dest.Sub(SubPage.POINTS)) }
                            )
                        }
                        SubPage.POINTS -> SubPageScaffold(title = SubPage.POINTS.title, onBack = { goBack() }) {
                            PointsScreen(state = state)
                        }
                        SubPage.MUSHAF -> SubPageScaffold(title = SubPage.MUSHAF.title, onBack = { goBack() }) {
                            MushafScreen(
                                state = state,
                                onSetLastPosition = vm::setQuranLastPosition,
                                onSetBookmark = vm::setQuranBookmark,
                                onStartKhatma = vm::startQuranKhatma,
                                onCancelKhatma = vm::cancelQuranKhatma,
                                onCompleteWird = vm::completeQuranWirdToday,
                                onAdvanceKhatma = vm::advanceQuranKhatmaTo,
                                onUpdateSettings = vm::updateSettings,
                                onShowToast = vm::showToast
                            )
                        }
                        SubPage.MORE -> SubPageScaffold(title = SubPage.MORE.title, onBack = { goBack() }) {
                            MoreScreen(
                                state = state,
                                onOpenSettings = { push(Dest.Sub(SubPage.SETTINGS)) },
                                onOpenStats = { push(Dest.Tab(AppTab.STATS)) },
                                onOpenQibla = { push(Dest.Sub(SubPage.QIBLA)) },
                                onOpenPrayerSettings = { push(Dest.Sub(SubPage.PRAYER_SETTINGS)) },
                                onOpenProfile = { push(Dest.Sub(SubPage.PROFILE)) },
                                onOpenSalawat = { push(Dest.Sub(SubPage.SALAWAT_SETTINGS)) },
                                onOpenMushaf = { push(Dest.Sub(SubPage.MUSHAF)) }
                            )
                        }
                        SubPage.SETTINGS -> SubPageScaffold(title = SubPage.SETTINGS.title, onBack = { goBack() }) {
                            SettingsScreen(
                                state = state,
                                accentColor = accentColor,
                                currentBgTheme = bgTheme,
                                onSelectAccent = vm::setAccent,
                                onSelectBackground = vm::setBackgroundTheme,
                                onGoogleSignedIn = vm::onGoogleSignedIn,
                                onRequestSignOut = {
                                    confirmDialog = ConfirmDialogState(
                                        title = "تسجيل الخروج",
                                        message = "سيتم تسجيل الخروج من حساب جوجل على هذا الجهاز، وستبقى بيانات صلواتك محفوظة على الجهاز وعلى حسابك.",
                                        confirmText = "خروج",
                                        onConfirm = {
                                            GoogleAuthManager.signOut(context) { vm.signOutProfile() }
                                        }
                                    )
                                },
                                onBackupToDrive = vm::backupToDrive,
                                onRestoreFromDrive = vm::restoreFromDrive,
                                onRequestWipe = {
                                    confirmDialog = ConfirmDialogState(
                                        title = "مسح كل البيانات",
                                        message = "ستُمسح كل الصلوات والأذكار والتسبيح وعداد الفوائت من هذا الجهاز، ولا يمكن التراجع.",
                                        confirmText = "مسح",
                                        onConfirm = { vm.wipeAllData() }
                                    )
                                },
                                onShowToast = vm::showToast,
                                onUpdateSettings = vm::updateSettings,
                                onExportJson = vm::exportJson,
                                onImportJson = vm::importJson
                            )
                        }
                        SubPage.PRAYER_SETTINGS -> SubPageScaffold(title = SubPage.PRAYER_SETTINGS.title, onBack = { goBack() }) {
                            PrayerSettingsScreen(
                                state = state,
                                onUpdateSettings = vm::updateSettings,
                                onSetAdhan = vm::setAdhanEnabled,
                                onSetSalawat = vm::setSalawatReminder,
                                onSetLocation = vm::setLocation,
                                onShowToast = vm::showToast,
                                onOpenSalawat = { push(Dest.Sub(SubPage.SALAWAT_SETTINGS)) },
                                onOpenAdhanLibrary = { forFajr ->
                                    adhanLibraryForFajr = forFajr
                                    push(Dest.Sub(SubPage.ADHAN_LIBRARY))
                                }
                            )
                        }
                        SubPage.ADHAN_LIBRARY -> SubPageScaffold(title = SubPage.ADHAN_LIBRARY.title, onBack = { goBack() }) {
                            AdhanLibraryScreen(
                                state = state,
                                forFajr = adhanLibraryForFajr,
                                onUpdateSettings = vm::updateSettings,
                                onShowToast = vm::showToast
                            )
                        }
                        SubPage.SALAWAT_SETTINGS -> SubPageScaffold(title = SubPage.SALAWAT_SETTINGS.title, onBack = { goBack() }) {
                            SalawatSettingsScreen(
                                state = state,
                                onUpdateSettings = vm::updateSettings,
                                onSetSalawat = vm::setSalawatReminder,
                                onShowToast = vm::showToast
                            )
                        }
                        SubPage.TRACKER -> SubPageScaffold(title = SubPage.TRACKER.title, onBack = { goBack() }) {
                            PrayersScreen(
                                state = state,
                                accentColor = accentColor,
                                onSelectDate = vm::selectDate,
                                onGoToToday = vm::goToToday,
                                onPrayerTap = { prayer ->
                                    if (vm.isFutureSelected()) {
                                        vm.showToast("هذا اليوم لم يأتِ بعد")
                                    } else {
                                        activePrayerSheet = prayer
                                    }
                                },
                                onToggleSunnah = vm::toggleSunnah
                            )
                        }
                        SubPage.STATS_DETAIL -> SubPageScaffold(title = SubPage.STATS_DETAIL.title, onBack = { goBack() }) {
                            StatsScreen(
                                state = state,
                                accentColor = accentColor,
                                onSelectPeriod = vm::setPeriod,
                                onQadaTap = vm::qadaTap,
                                onQadaUndo = vm::qadaUndo
                            )
                        }
                        SubPage.QIBLA -> SubPageScaffold(title = SubPage.QIBLA.title, onBack = { goBack() }) {
                            QiblaScreen(state = state)
                        }
                        SubPage.ASSISTANT -> SubPageScaffold(title = SubPage.ASSISTANT.title, onBack = { goBack() }) {
                            AssistantScreen(
                                state = state,
                                onNavigate = { action ->
                                    when (action) {
                                        AssistantAction.HOME -> push(Dest.Tab(AppTab.HOME))
                                        AssistantAction.PRAYER -> push(Dest.Tab(AppTab.PRAYER))
                                        AssistantAction.PRAYER_SETTINGS -> push(Dest.Sub(SubPage.PRAYER_SETTINGS))
                                        AssistantAction.ADHKAR -> push(Dest.Tab(AppTab.ADHKAR))
                                        AssistantAction.MORNING -> push(Dest.Reader("morning"))
                                        AssistantAction.EVENING -> push(Dest.Reader("evening"))
                                        AssistantAction.TASBEEH -> push(Dest.Tab(AppTab.TASBEEH))
                                        AssistantAction.STATS -> push(Dest.Tab(AppTab.STATS))
                                        AssistantAction.TRACKER -> push(Dest.Sub(SubPage.TRACKER))
                                        AssistantAction.QIBLA -> push(Dest.Sub(SubPage.QIBLA))
                                        AssistantAction.SETTINGS -> push(Dest.Sub(SubPage.SETTINGS))
                                        AssistantAction.MORE -> push(Dest.Sub(SubPage.MORE))
                                        AssistantAction.PROFILE -> push(Dest.Sub(SubPage.PROFILE))
                                        AssistantAction.MUSHAF -> push(Dest.Sub(SubPage.MUSHAF))
                                    }
                                }
                            )
                        }
                    }
                    is Dest.Tab -> when (dest.tab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            onNavigate = { push(Dest.Tab(it)) },
                            onOpenAdhkar = { categoryId -> push(Dest.Reader(categoryId)) },
                            onOpenProfile = { push(Dest.Sub(SubPage.PROFILE)) },
                            onOpenSettings = { push(Dest.Sub(SubPage.SETTINGS)) },
                            onTogglePrayer = { prayer ->
                                vm.goToToday()
                                activePrayerSheet = prayer
                            },
                            onOpenPoints = { push(Dest.Sub(SubPage.POINTS)) },
                            onOpenMushaf = { push(Dest.Sub(SubPage.MUSHAF)) }
                        )
                        AppTab.PRAYER -> PrayerTabScreen(
                            state = state,
                            onTogglePrayer = { prayer ->
                                vm.goToToday()
                                activePrayerSheet = prayer
                            },
                            onPrayerTap = { prayer ->
                                vm.goToToday()
                                activePrayerSheet = prayer
                            },
                            onToggleSunnah = { sunnah ->
                                vm.goToToday()
                                vm.toggleSunnah(sunnah)
                            },
                            onSetLocation = vm::setLocation,
                            onOpenTracker = { push(Dest.Sub(SubPage.TRACKER)) },
                            onOpenPrayerSettings = { push(Dest.Sub(SubPage.PRAYER_SETTINGS)) },
                            onShowToast = vm::showToast
                        )
                        AppTab.ADHKAR -> AdhkarScreen(
                            state = state,
                            initialCategoryId = null,
                            onCompleteCategory = vm::completeAdhkar,
                            onToggleFavoriteCategory = vm::toggleFavoriteCategory,
                            onIncrementDhikr = { vm.incrementDhikr(it) },
                            onDhikrCompleted = { catId, itemId -> vm.awardDhikrXp(catId, itemId) },
                            onAdhkarProgress = { catId, itemId, done -> vm.setAdhkarProgress(catId, itemId, done) },
                            onResetAdhkar = vm::resetAdhkarCategory,
                            onSetReminder = vm::setAdhkarReminder,
                            onSetReminderTimes = { morning, evening ->
                                vm.updateSettings {
                                    it.copy(adhkarMorningTime = morning, adhkarEveningTime = evening)
                                }
                            },
                            onSetVibration = { enabled, strength ->
                                vm.updateSettings {
                                    it.copy(
                                        adhkarVibrationEnabled = enabled,
                                        adhkarVibrationStrength = strength
                                    )
                                }
                            }
                        )
                        AppTab.TASBEEH -> TasbeehScreen(
                            state = state,
                            onIncrementDhikr = { vm.incrementDhikr(it) },
                            onSetTarget = { id, target -> vm.setTasbihTarget(id, target) },
                            onAddCustom = { name, target -> vm.addCustomDhikr(name, target) },
                            onDeleteCustom = { vm.deleteCustomDhikr(it) },
                            onResetToday = { vm.resetDhikrToday(it) },
                            onUpdateSettings = vm::updateSettings,
                            onEnsureChallenge = vm::ensureTasbihChallenge,
                            onIncrementChallenge = { vm.incrementTasbihChallenge(it) },
                            onEnsureDailyChallenge = vm::ensureDailyChallenge,
                            onIncrementDailyChallenge = { vm.incrementDailyChallenge(it) },
                            onSetDailyLevel = { vm.setDailyChallengeLevel(it) }
                        )
                        AppTab.STATS -> StatsV3Screen(
                            state = state,
                            onEditDay = { dateKey ->
                                vm.selectDate(dateKey)
                                push(Dest.Sub(SubPage.TRACKER))
                            },
                            onQadaTap = vm::qadaTap,
                            onQadaUndo = vm::qadaUndo,
                            onSetWeeklySummary = vm::setWeeklySummary,
                            onSaveNotes = vm::setStatsNotes
                        )
                    }
                }
                }
            }

            // Hidden on the assistant page (v4.34): its height used to
            // sit as an empty strip between the writing box and the
            // keyboard. The assistant has its own back arrow.
            if (current != Dest.Sub(SubPage.ASSISTANT)) {
                BottomNav3D(
                    tab = (backStack.lastOrNull { it is Dest.Tab } as? Dest.Tab)?.tab ?: AppTab.HOME,
                    subPageOpen = current !is Dest.Tab,
                    onSelect = { push(Dest.Tab(it)) }
                )
            }
        }

        PrayerStatusSheet(
            prayer = activePrayerSheet,
            onSelect = { status ->
                activePrayerSheet?.let { vm.setPrayerStatus(it, status) }
                activePrayerSheet = null
            },
            onDismiss = { activePrayerSheet = null }
        )

        val dlg = confirmDialog
        ConfirmDialogSheet(
            visible = dlg != null,
            title = dlg?.title.orEmpty(),
            message = dlg?.message.orEmpty(),
            confirmText = dlg?.confirmText.orEmpty(),
            onConfirm = {
                val action = dlg?.onConfirm
                confirmDialog = null
                action?.invoke()
            },
            onDismiss = { confirmDialog = null }
        )

        var showWhatsNew by remember { mutableStateOf(false) }
        LaunchedEffect(state.settings.onboardingDone) {
            val prefs = context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
            val current = AppUpdate.currentVersion(context)
            if (!state.settings.onboardingDone) {
                prefs.edit().putString("last_seen_version", current).apply()
            } else if (prefs.getString("last_seen_version", "") != current) {
                showWhatsNew = true
            }
        }
        if (showWhatsNew) {
            fun dismiss() {
                context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("last_seen_version", AppUpdate.currentVersion(context))
                    .apply()
                showWhatsNew = false
            }
            AlertDialog(
                onDismissRequest = { dismiss() },
                title = { Text(AppUpdate.WHATS_NEW_TITLE, fontWeight = FontWeight.Black) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = "الإصدار ${AppUpdate.currentVersion(context)}",
                            fontSize = 13.sp,
                            color = SalawatiColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = AppUpdate.WHATS_NEW_TEXT,
                            fontSize = 14.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dismiss() }) {
                        Text("تمام", fontWeight = FontWeight.Black)
                    }
                }
            )
        }


        // Friday weekly summary box: first open on Friday, once that day,
        // respecting the weekly-summary toggle. Real data for the past
        // 7 days (excluding this morning) vs the 7 before them.
        var showWeeklySummary by remember { mutableStateOf(false) }
        LaunchedEffect(state.settings.weeklySummaryEnabled, state.todayKey) {
            val prefs = context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
            val isFriday = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            if (isFriday && state.settings.weeklySummaryEnabled &&
                state.settings.onboardingDone &&
                prefs.getString("last_weekly_summary_date", "") != state.todayKey
            ) {
                showWeeklySummary = true
            }
        }
        if (showWeeklySummary) {
            val week = weeklyStats(state, 1)
            val prev = weeklyStats(state, 8)
            fun dismissWeekly() {
                context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
                    .edit().putString("last_weekly_summary_date", state.todayKey).apply()
                showWeeklySummary = false
            }
            AlertDialog(
                onDismissRequest = { dismissWeekly() },
                containerColor = Color(0xFF0B1E47),
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("جمعة مباركة 🌿", fontSize = 22.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                        Text("ملخص أسبوعك في زاد", fontSize = 15.sp, fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("الصلوات: ${week[0]} من 35", fontWeight = FontWeight.Bold, color = SalawatiColors.TextPrimary)
                        Text("أذكار الصباح: ${week[1]} من 7 أيام · المساء: ${week[2]} من 7 أيام", fontWeight = FontWeight.Bold, color = SalawatiColors.TextPrimary)
                        Text("مجموع الأذكار والتسبيح: ${week[3]}", fontWeight = FontWeight.Bold, color = SalawatiColors.TextPrimary)
                        Text("نقاط XP هذا الأسبوع: +${week[4]}", fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
                        Text(
                            when {
                                week[0] > prev[0] -> "▲ صلواتك زادت ${week[0] - prev[0]} عن الأسبوع اللي فات، بارك الله فيك"
                                week[0] < prev[0] -> "صلواتك أقل ${prev[0] - week[0]} من الأسبوع اللي فات، الأسبوع الجاي أحسن بإذن الله"
                                else -> "نفس مستوى الأسبوع اللي فات، واصل"
                            },
                            fontWeight = FontWeight.Bold, color = SalawatiColors.TextSecondary
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dismissWeekly() }) {
                        Text("بارك الله فيك", fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
                    }
                }
            )
        }

        if (state.pendingRestoreOffer) {
            AlertDialog(
                onDismissRequest = { vm.dismissRestoreOffer() },
                title = { Text("وجدنا نسخة احتياطية على حساب جوجل", fontWeight = FontWeight.Black) },
                text = {
                    Text("يوجد نسخة محفوظة من بيانات صلواتك على حساب جوجل. تحب تسترجعها على هذا الجهاز؟ سيتم استبدال البيانات الحالية بها.")
                },
                confirmButton = {
                    TextButton(onClick = { vm.restoreFromDrive() }) {
                        Text("استرجاع النسخة", fontWeight = FontWeight.Black)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.dismissRestoreOffer() }) { Text("لاحقاً") }
                }
            )
        }

        // Assistant welcome (v4.19): on a real app open the robot itself
        // grows and hops and says «أهلاً بيك يا {الاسم}» in a small
        // speech bubble attached to its icon — no separate square card.
        // Once per activity (returning from background does not
        // retrigger it), at most once per 15 minutes across quick
        // reopens, and it waits for the what's-new / Friday / restore
        // dialogs and yields to the adhan/iqama banner.
        var welcomeArmed by remember { mutableStateOf(false) }
        var welcomeVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(700)
            val last = context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
                .getLong("last_assistant_welcome_at", 0L)
            if (System.currentTimeMillis() - last >= 15 * 60 * 1000L) {
                welcomeArmed = true
            }
        }
        LaunchedEffect(
            welcomeArmed, showWhatsNew, showWeeklySummary,
            state.pendingRestoreOffer, adhanAlert, current
        ) {
            if (!welcomeArmed) return@LaunchedEffect
            if (current == Dest.Sub(SubPage.ASSISTANT) || adhanAlert != null) {
                welcomeVisible = false
                welcomeArmed = false
                return@LaunchedEffect
            }
            if (showWhatsNew || showWeeklySummary || state.pendingRestoreOffer) {
                return@LaunchedEffect
            }
            welcomeVisible = true
            context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
                .edit()
                .putLong("last_assistant_welcome_at", System.currentTimeMillis())
                .apply()
            delay(5200)
            welcomeVisible = false
            welcomeArmed = false
        }

        // Floating assistant robot (draggable since v4.20): drag it to
        // any place on the screen and the place is saved durably, so it
        // is still there after leaving and reopening the app. A tap
        // still opens the assistant; hidden while the assistant itself
        // is open so it never covers the chat input. While welcoming,
        // the robot grows and the greeting bubble stays attached to
        // its icon wherever it was left. Bounds keep it on screen,
        // above the bottom nav and below the top banners.
        if (current != Dest.Sub(SubPage.ASSISTANT)) {
            val fabShape = RoundedCornerShape(999.dp)
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = when {
                    fabPressed -> 0.9f
                    welcomeVisible -> 1.22f
                    else -> 1f
                },
                animationSpec = tween(320),
                label = "assistantFabScale"
            )
            val density = LocalDensity.current
            val robotPrefs = remember {
                context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
            }
            // Saved place as fractions (0..1) of the draggable range,
            // so it survives reopening and screen-size changes.
            // A saved fraction is only trusted inside 0..1. Anything
            // else (NaN, infinite, past either edge — v4.21 could
            // save a place that rendered off screen, and the icon
            // then never came back after reopening) is clamped back
            // inside here, and the corrected place is re-saved below
            // so the robot is always visible on open. Exactly -1
            // still means "never dragged" (the default place).
            fun sanitizeRobotFrac(raw: Float): Float = when {
                raw == -1f -> -1f
                raw.isNaN() || raw.isInfinite() -> -1f
                else -> raw.coerceIn(0f, 1f)
            }
            var robotXFrac by remember {
                // v4.21: the old fraction was mirrored by the RTL
                // offset bug, so migrate it once (1 - old) to keep
                // the robot exactly where he left it visually.
                val migrated = robotPrefs.getFloat("robot_x_frac_v2", -1f)
                val initial = if (migrated >= 0f) {
                    migrated
                } else {
                    val old = robotPrefs.getFloat("robot_x_frac", -1f)
                    if (old >= 0f) (1f - old).coerceIn(0f, 1f) else -1f
                }
                mutableFloatStateOf(sanitizeRobotFrac(initial))
            }
            var robotYFrac by remember {
                mutableFloatStateOf(
                    sanitizeRobotFrac(robotPrefs.getFloat("robot_y_frac", -1f))
                )
            }
            var dragging by remember { mutableStateOf(false) }
            fun saveRobotPlace() {
                robotPrefs.edit()
                    .putFloat("robot_x_frac_v2", sanitizeRobotFrac(robotXFrac))
                    .putFloat("robot_y_frac", sanitizeRobotFrac(robotYFrac))
                    .apply()
            }
            // Persist the sanitized place once on open, so a place
            // saved off screen by an older build is corrected for
            // good instead of being re-read every launch.
            LaunchedEffect(Unit) {
                if (robotXFrac >= 0f || robotYFrac >= 0f) saveRobotPlace()
            }
            val robotSizePx = with(density) { 62.dp.toPx() }
            val marginPx = with(density) { 8.dp.toPx() }
            // Top bound clears the status/update area; bottom bound
            // keeps the robot above the bottom navigation bar.
            val minXPx = marginPx
            val maxXPx = (rootSize.width - robotSizePx - marginPx)
                .coerceAtLeast(minXPx)
            val minYPx = with(density) {
                (if (UpdateCenter.release != null) 128.dp else 56.dp).toPx()
            }
            val maxYPx = (rootSize.height - robotSizePx -
                with(density) { 104.dp.toPx() }).coerceAtLeast(minYPx)
            // Default place (never dragged): where it always was —
            // the start side above the bottom nav.
            // Final pixel place is clamped to the bounds no matter
            // what was saved or dragged, so the icon can never sit
            // even partly off screen.
            val robotXPx = (if (robotXFrac < 0f) {
                // Never dragged: bottom-left, where it always was.
                minXPx + with(density) { 6.dp.toPx() }
            } else {
                minXPx + robotXFrac.coerceIn(0f, 1f) * (maxXPx - minXPx)
            }).coerceIn(minXPx, maxXPx)
            val robotYPx = (if (robotYFrac < 0f) {
                maxYPx
            } else {
                minYPx + robotYFrac.coerceIn(0f, 1f) * (maxYPx - minYPx)
            }).coerceIn(minYPx, maxYPx)
            // v4.22 root-cause fix. v4.21 pinned this subtree to
            // LTR so Modifier.offset moved physically right, but
            // the Box itself is placed by the RTL root: its
            // BiasAlignment(-1, -1) is "start", i.e. the RIGHT edge
            // in RTL. Right-edge base + a positive physical offset
            // pushed the robot off the right of the screen as the
            // fraction grew, and that place was saved — after
            // reopening, the icon was simply gone. Placement is
            // now absolute on both axes (AbsoluteAlignment.TopLeft
            // + absoluteOffset), so robotXPx/robotYPx are physical
            // pixels from the top-left corner in any layout
            // direction, exactly matching dragAmount (positive =
            // right/down). The LTR pin stays for the bubble maths
            // inside; the bubble text re-enters RTL.
            var bubbleSize by remember { mutableStateOf(IntSize.Zero) }
            val bubbleBelow = robotYPx < with(density) { 170.dp.toPx() }
            // Bubble never wider than the screen minus margins, so
            // its clamped offset can always keep it fully inside.
            val bubbleMaxWidth = if (rootSize.width > 0) {
                with(density) { (rootSize.width.toDp() - 16.dp).coerceAtMost(290.dp) }
            } else {
                290.dp
            }
            Box(
                modifier = Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset { IntOffset(robotXPx.toInt(), robotYPx.toInt()) }
                    .size(62.dp)
            ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                // Greeting bubble attached to the robot icon in its
                // current place: above it, or below it near the top,
                // and shifted so it never leaves the screen sideways.
                AnimatedVisibility(
                    visible = welcomeVisible,
                    enter = slideInVertically(tween(380)) { it / 2 } + fadeIn(tween(320)) +
                        scaleIn(tween(380), initialScale = 0.85f),
                    exit = slideOutVertically(tween(260)) { it / 2 } + fadeOut(tween(240)),
                    modifier = Modifier
                        .align(BiasAlignment(-1f, -1f))
                        .offset {
                            // Measured bubble size (not a guessed
                            // 290x76), centred on the robot and
                            // clamped inside the screen on both
                            // sides, above the robot or below it
                            // near the top — attached wherever the
                            // robot was left.
                            val bubbleW = if (bubbleSize.width > 0) {
                                bubbleSize.width.toFloat()
                            } else {
                                with(density) { 250.dp.toPx() }
                            }
                            val bubbleH = if (bubbleSize.height > 0) {
                                bubbleSize.height.toFloat()
                            } else {
                                with(density) { 72.dp.toPx() }
                            }
                            val gapPx = with(density) { 8.dp.toPx() }
                            val bubbleX = (robotSizePx / 2f - bubbleW / 2f)
                                .coerceIn(
                                    marginPx - robotXPx,
                                    (rootSize.width - bubbleW - marginPx - robotXPx)
                                        .coerceAtLeast(marginPx - robotXPx)
                                )
                            IntOffset(
                                bubbleX.toInt(),
                                if (bubbleBelow) {
                                    (robotSizePx + gapPx).toInt()
                                } else {
                                    -(bubbleH + gapPx).toInt()
                                }
                            )
                        }
                ) {
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    Column(
                        modifier = Modifier.onSizeChanged { bubbleSize = it },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (bubbleBelow) RobotBubbleTail(pointingUp = true)
                        CompositionLocalProvider(
                            LocalLayoutDirection provides LayoutDirection.Rtl
                        ) {
                        // Speech pill attached to the robot, not a card:
                        // fully rounded, with a little tail pointing
                        // into the robot icon.
                        Row(
                            modifier = Modifier
                                .widthIn(max = bubbleMaxWidth)
                                .shadow(
                                    12.dp, RoundedCornerShape(999.dp),
                                    ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.5f),
                                    spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.6f)
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF1C3468).copy(alpha = 0.97f),
                                            Color(0xFF0D1D40).copy(alpha = 0.98f)
                                        )
                                    )
                                )
                                .border(
                                    1.2.dp,
                                    SalawatiColors.Gold.copy(alpha = 0.85f),
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    welcomeVisible = false
                                    welcomeArmed = false
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "أهلاً بيك يا ${resolvedProfileName(state)} 🌿",
                                    fontSize = 15.5.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SalawatiColors.Gold
                                )
                                Text(
                                    (if (hour in 4..11) "صباح الخير" else "مساء الخير") +
                                        "، دوس عليّا لو محتاج أي حاجة ✕",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.TextPrimary
                                )
                            }
                        }
                        }
                        if (!bubbleBelow) RobotBubbleTail(pointingUp = false)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .graphicsLayer {
                            val s = if (dragging) 1.08f else fabScale
                            scaleX = s
                            scaleY = s
                        }
                        .shadow(
                            14.dp, fabShape,
                            ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.55f),
                            spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.65f)
                        )
                        .clip(fabShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF33599F), Color(0xFF0D1E42))
                            )
                        )
                        .border(1.4.dp, SalawatiColors.Gold, fabShape)
                        // Keys carry the bounds so the gesture never
                        // drags with stale min/max after a resize or
                        // the update banner appearing.
                        .pointerInput(rootSize, minXPx, maxXPx, minYPx, maxYPx) {
                            detectDragGestures(
                                onDragStart = {
                                    dragging = true
                                    welcomeVisible = false
                                    welcomeArmed = false
                                    // Materialise the default place so
                                    // dragging starts from where it is.
                                    if (robotXFrac < 0f) {
                                        robotXFrac = if (maxXPx > minXPx) {
                                            ((robotXPx - minXPx) / (maxXPx - minXPx))
                                                .coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                    }
                                    if (robotYFrac < 0f) {
                                        robotYFrac = if (maxYPx > minYPx) {
                                            ((robotYPx - minYPx) / (maxYPx - minYPx))
                                                .coerceIn(0f, 1f)
                                        } else {
                                            1f
                                        }
                                    }
                                },
                                onDragEnd = {
                                    dragging = false
                                    saveRobotPlace()
                                },
                                onDragCancel = {
                                    dragging = false
                                    saveRobotPlace()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (maxXPx > minXPx) {
                                        robotXFrac = (robotXFrac +
                                            dragAmount.x / (maxXPx - minXPx))
                                            .coerceIn(0f, 1f)
                                    }
                                    if (maxYPx > minYPx) {
                                        robotYFrac = (robotYFrac +
                                            dragAmount.y / (maxYPx - minYPx))
                                            .coerceIn(0f, 1f)
                                    }
                                }
                            )
                        }
                        .clickable(interactionSource = fabInteraction, indication = null) {
                            welcomeVisible = false
                            welcomeArmed = false
                            push(Dest.Sub(SubPage.ASSISTANT))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Hollow gold robot: blinks and floats on its own, and
                    // squeezes its eyes shut while pressed or dragged.
                    ZadRobotIcon(
                        modifier = Modifier.size(44.dp),
                        eyesClosed = fabPressed || dragging
                    )
                }
            }
            }
        }

        ToastBanner(
            message = state.toastMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
                .navigationBarsPadding()
        )

        // In-app adhan banner: slides from the top while Zad is open,
        // never covers the whole screen, and its stop button really
        // stops the sound (custom file, Fajr file, or default).
        AnimatedVisibility(
            visible = adhanAlert != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            adhanAlert?.let { alert ->
                AdhanTopBanner(
                    alert = alert,
                    onStop = { AdhanPlayback.stop(context) }
                )
            }
        }
    }
}




/** Little diamond tail between the greeting bubble and the robot. */
@Composable
private fun RobotBubbleTail(pointingUp: Boolean) {
    Box(
        modifier = Modifier
            .offset(y = if (pointingUp) 5.dp else (-5).dp)
            .size(13.dp)
            .rotate(45f)
            .background(Color(0xFF10234C))
            .border(
                1.2.dp,
                SalawatiColors.Gold.copy(alpha = 0.85f),
                RoundedCornerShape(2.dp)
            )
    )
}

/** Past-week stats for the Friday summary: prayed, sabah, masaa, dhikr, XP. */
private fun weeklyStats(
    state: com.salawati.app.ui.UiState,
    fromOffset: Int
): IntArray {
    var prayed = 0; var sabah = 0; var masaa = 0; var dhikr = 0; var xp = 0
    for (i in fromOffset until fromOffset + 7) {
        val key = DateUtils.addDaysToKey(state.todayKey, -i)
        val day = state.data[key].orEmpty()
        val done = day.values.count { it == "jamaa" || it == "alone" }
        prayed += done
        if (done == 5) xp += 25
        day.values.forEach { if (it == "jamaa") xp += 20 else if (it == "alone") xp += 10 }
        xp += (state.sunnah[key]?.size ?: 0) * 5
        if (state.adhkarDone[key]?.contains("morning") == true) sabah++
        if (state.adhkarDone[key]?.contains("evening") == true) masaa++
        dhikr += state.dhikrCounts[key]?.values?.sum() ?: 0
        xp += state.settings.xpGrantKeys.count { it.startsWith("dhikr:$key:") } * 10
        xp += state.settings.xpGrantKeys.count { it.startsWith("adhkar-category:$key:") } * 25
    }
    return intArrayOf(prayed, sabah, masaa, dhikr, xp)
}

@Composable
private fun UpdateTopBanner(onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val release = UpdateCenter.release ?: return
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(10.dp, shape, ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.5f), spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.6f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF16336E), Color(0xFF0A1E4A))))
            .border(1.2.dp, SalawatiColors.Gold.copy(alpha = 0.8f), shape)
            .padding(horizontal = 13.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "توجد نسخة جديدة من زاد: ${release.version}",
                    fontSize = 15.sp, lineHeight = 20.sp, maxLines = 2,
                    fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary
                )
                Text(
                    when {
                        UpdateCenter.downloading -> "جارٍ تحميل النسخة الجديدة…"
                        UpdateCenter.error != null -> UpdateCenter.error!!
                        UpdateCenter.needsInstallPermission -> "اسمح لزاد بالتثبيت مرة واحدة عشان يكمل التحديث"
                        UpdateCenter.downloadedFile != null -> "التحميل خلص، دوس تثبيت"
                        else -> "دوس تحميل وهيتثبت بعد ما يخلص"
                    },
                    fontSize = 12.sp, lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold, color = SalawatiColors.Gold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)))
                    .border(1.dp, Color(0xFFFFE9A8), RoundedCornerShape(999.dp))
                    .clickable(enabled = !UpdateCenter.downloading) {
                        when {
                            UpdateCenter.needsInstallPermission -> UpdateCenter.openPermissionSettings(context)
                            UpdateCenter.downloadedFile != null -> UpdateCenter.install(context)
                            else -> UpdateCenter.downloadAndInstall(context, onMessage)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    when {
                        UpdateCenter.downloading -> "${(UpdateCenter.progress * 100).toInt()}%"
                        UpdateCenter.needsInstallPermission -> "السماح بالتثبيت"
                        UpdateCenter.downloadedFile != null -> "تثبيت"
                        UpdateCenter.error != null -> "إعادة المحاولة"
                        else -> "تحميل"
                    },
                    fontSize = 13.sp, maxLines = 1,
                    fontWeight = FontWeight.Black, color = Color(0xFF2A1E03)
                )
            }
            if (!UpdateCenter.downloading) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { UpdateCenter.dismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontSize = 15.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextSecondary)
                }
            }
        }
        if (UpdateCenter.downloading) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(UpdateCenter.progress.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(SalawatiColors.GoldDeep, SalawatiColors.Gold, Color(0xFFFFEEB0))))
                )
            }
        }
    }
}

@Composable
private fun AdhanTopBanner(alert: AdhanAlert, onStop: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                16.dp, shape,
                ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.55f),
                spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF16336E), Color(0xFF0A1E4A), Color(0xFF050F28))
                )
            )
            .border(1.4.dp, SalawatiColors.Gold.copy(alpha = 0.9f), shape)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF33599F), Color(0xFF0D1E42))
                    )
                )
                .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) {
            DrawnIcon(DrawnKind.MOSQUE, modifier = Modifier.size(34.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (alert.isIqama) {
                    "إقامة صلاة ${alert.prayerName}"
                } else {
                    "حان الآن موعد أذان ${alert.prayerName}"
                },
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
            Text(
                if (alert.isIqama) {
                    "قد قامت الصلاة، قد قامت الصلاة"
                } else {
                    "حي على الصلاة، حي على الفلاح"
                },
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SalawatiColors.Gold
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)
                    )
                )
                .border(1.dp, Color(0xFFFFE9A8), RoundedCornerShape(999.dp))
                .clickable { onStop() }
                .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (alert.isIqama) "إيقاف الإقامة" else "إيقاف الأذان",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF2A1E03)
            )
        }
    }
}

@Composable
private fun SubPageScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF1C3468), Color(0xFF0D1D40))))
                    .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                ChevronIcon(pointsRight = true, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
        }
        Box(modifier = Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun BottomNav3D(
    tab: AppTab,
    subPageOpen: Boolean,
    onSelect: (AppTab) -> Unit
) {
    val items = listOf(
        AppTab.HOME to DrawnKind.HOME,
        AppTab.PRAYER to DrawnKind.CLOCK,
        AppTab.ADHKAR to DrawnKind.BOOK,
        AppTab.TASBEEH to DrawnKind.BEADS,
        AppTab.STATS to DrawnKind.TROPHY
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1E47), Color(0xFF040B1E))
                )
            )
            .border(1.dp, Brush.horizontalGradient(listOf(Color.Transparent, SalawatiColors.Gold.copy(alpha = 0.65f), Color.Transparent)), RoundedCornerShape(0.dp))
            .navigationBarsPadding()
            .heightIn(min = 80.dp)
            .padding(horizontal = 5.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (itemTab, kind) ->
            val selected = tab == itemTab && !subPageOpen
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        if (selected) Brush.verticalGradient(
                            listOf(
                                SalawatiColors.Gold.copy(alpha = 0.22f),
                                SalawatiColors.Gold.copy(alpha = 0.05f)
                            )
                        ) else Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        )
                    )
                    .clickable { onSelect(itemTab) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                DrawnIcon(kind = kind, modifier = Modifier.size(24.dp))
                Box(
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .size(width = if (selected) 16.dp else 0.dp, height = 3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(SalawatiColors.Gold)
                )
                Text(
                    itemTab.label,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) SalawatiColors.Gold else SalawatiColors.NavInactive
                )
            }
        }
    }
}
