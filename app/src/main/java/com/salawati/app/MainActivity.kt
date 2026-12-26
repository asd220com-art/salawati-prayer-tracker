package com.salawati.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.salawati.app.model.Prayer
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.components.ConfirmDialogSheet
import com.salawati.app.ui.components.ToastBanner
import com.salawati.app.ui.icons.AppIcons
import com.salawati.app.ui.screens.PrayerStatusSheet
import com.salawati.app.ui.screens.PrayersScreen
import com.salawati.app.ui.screens.SettingsScreen
import com.salawati.app.ui.screens.StatsScreen
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.ui.theme.SalawatiTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var vmRef: PrayerViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PrayerViewModel = viewModel()
            vmRef = vm
            val state by vm.state.collectAsState()
            val accentColor = remember(state.settings.accent) {
                SalawatiColors.parseHex(state.settings.accent)
            }

            SalawatiTheme(accentColor = accentColor) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SalawatiApp(vm = vm, accentColor = accentColor)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vmRef?.refreshTodayIfNeeded()
    }
}

private data class ConfirmDialogState(
    val title: String,
    val message: String,
    val confirmText: String,
    val onConfirm: () -> Unit
)

@Composable
private fun SalawatiApp(
    vm: PrayerViewModel,
    accentColor: Color
) {
    val state by vm.state.collectAsState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()

    var activePrayerSheet by remember { mutableStateOf<Prayer?>(null) }
    var confirmDialog by remember { mutableStateOf<ConfirmDialogState?>(null) }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(1800)
            vm.clearToast()
        }
    }

    LaunchedEffect(state.corruptWarning) {
        if (state.corruptWarning) {
            vm.showToast("تعذّرت قراءة جزء من البيانات المحفوظة. تم الاحتفاظ بنسخة منه في الإعدادات.")
            vm.dismissCorruptWarning()
        }
    }

    val bgBrush = remember {
        Brush.verticalGradient(listOf(SalawatiColors.BgTop, SalawatiColors.BgBottom))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                when (page) {
                    0 -> PrayersScreen(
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
                        }
                    )
                    1 -> StatsScreen(
                        state = state,
                        accentColor = accentColor,
                        onSelectPeriod = vm::setPeriod,
                        onQadaTap = vm::qadaTap,
                        onQadaUndo = vm::qadaUndo
                    )
                    2 -> SettingsScreen(
                        state = state,
                        accentColor = accentColor,
                        onSelectAccent = vm::setAccent,
                        onExportJson = vm::exportJson,
                        onRequestImport = { raw ->
                            confirmDialog = ConfirmDialogState(
                                title = "استيراد نسخة احتياطية",
                                message = "سيتم استبدال بياناتك الحالية بالنسخة الملصقة. هل أنت متأكد؟",
                                confirmText = "استيراد",
                                onConfirm = { vm.importJson(raw) }
                            )
                        },
                        onRequestRestoreBackup = { idx ->
                            val b = state.backups.getOrNull(idx)
                            if (b != null) {
                                confirmDialog = ConfirmDialogState(
                                    title = "استرجاع نسخة",
                                    message = "سيتم استبدال بياناتك الحالية بنسخة ${b.t} (${b.days} يوم). يتم حفظ بياناتك الحالية كنسخة قبل الاسترجاع.",
                                    confirmText = "استرجاع",
                                    onConfirm = { vm.restoreBackup(idx) }
                                )
                            }
                        },
                        onRequestWipe = {
                            confirmDialog = ConfirmDialogState(
                                title = "مسح كل البيانات",
                                message = "ستُمسح كل الصلوات المسجلة وعداد الفوائت، ولا يمكن التراجع.",
                                confirmText = "مسح",
                                onConfirm = { vm.wipeAllData() }
                            )
                        },
                        onShowToast = vm::showToast
                    )
                }
            }

            // Bottom Navigation Bar
            HorizontalDivider(color = SalawatiColors.CardBorderSoft)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SalawatiColors.NavBg)
                    .navigationBarsPadding()
                    .height(54.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavTabItem(
                    label = "الصلوات",
                    icon = AppIcons.NavPrayers,
                    selected = pagerState.currentPage == 0,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } }
                )
                NavTabItem(
                    label = "الإحصائيات",
                    icon = AppIcons.NavStats,
                    selected = pagerState.currentPage == 1,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } }
                )
                NavTabItem(
                    label = "الإعدادات",
                    icon = AppIcons.NavSettings,
                    selected = pagerState.currentPage == 2,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { scope.launch { pagerState.animateScrollToPage(2) } }
                )
            }
        }

        // Prayer Status Bottom Sheet
        PrayerStatusSheet(
            prayer = activePrayerSheet,
            onSelect = { status ->
                activePrayerSheet?.let { vm.setPrayerStatus(it, status) }
                activePrayerSheet = null
            },
            onDismiss = { activePrayerSheet = null }
        )

        // Confirm Dialog Bottom Sheet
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

        // Toast Banner
        ToastBanner(
            message = state.toastMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp)
                .navigationBarsPadding()
        )
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (selected) accentColor else SalawatiColors.NavInactive
    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = tint
        )
    }
}
