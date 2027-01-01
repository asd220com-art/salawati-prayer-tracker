package com.salawati.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.auth.GoogleAuthManager
import com.salawati.app.model.AppAccents
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.GlowingCard3D
import com.salawati.app.ui.components.BackgroundPatternOverlay
import com.salawati.app.ui.components.PageTitle
import com.salawati.app.ui.components.SectionHeading
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.ChevronIcon
import com.salawati.app.ui.components.GoldDivider
import com.salawati.app.ui.components.ZadLogo
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.icons.AppIcons
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.update.AppUpdate
import com.salawati.app.update.ReleaseInfo
import com.salawati.app.update.UpdateCenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsScreen(
    state: UiState,
    accentColor: Color,
    currentBgTheme: BackgroundTheme,
    onSelectAccent: (String) -> Unit,
    onSelectBackground: (BackgroundTheme) -> Unit,
    onGoogleSignedIn: (name: String, email: String) -> Unit,
    onRequestSignOut: () -> Unit,
    onBackupToDrive: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onRequestWipe: () -> Unit,
    onShowToast: (String) -> Unit,
    onUpdateSettings: ((com.salawati.app.model.AppSettings) -> com.salawati.app.model.AppSettings) -> Unit = {},
    onExportJson: () -> String = { "" },
    onImportJson: (String) -> Boolean = { false }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberSessionScrollState("settings")
    val rewards = remember(state.data, state.sunnah, state.todayKey, state.settings.bonusXp) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, state.todayKey, state.settings.bonusXp)
    }
    val prof = state.settings.userProfile
    val currentVersion = remember { AppUpdate.currentVersion(context) }

    var signingIn by remember { mutableStateOf(false) }
    val signInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        signingIn = false
        try {
            val account = GoogleAuthManager.accountFromResult(result.data)
            onGoogleSignedIn(account.displayName.orEmpty(), account.email.orEmpty())
        } catch (e: Throwable) {
            onShowToast(e.message ?: "تعذّر تسجيل الدخول بجوجل")
        }
    }
    fun launchGoogleSignIn() {
        signingIn = true
        try {
            signInLauncher.launch(GoogleAuthManager.signInIntent(context))
        } catch (e: Throwable) {
            signingIn = false
            onShowToast("تعذّر فتح تسجيل الدخول بجوجل على هذا الجهاز")
        }
    }

    var confirmRestore by remember { mutableStateOf(false) }

    // Local file backup (v4.23): works immediately with no Google
    // account and no Cloud setup — export the same payload JSON to a
    // file the user picks, import it back the same way.
    var localBusy by remember { mutableStateOf(false) }
    var pendingImportText by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        localBusy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(onExportJson().toByteArray(Charsets.UTF_8))
                    } != null
                } catch (_: Throwable) {
                    false
                }
            }
            localBusy = false
            onShowToast(
                if (ok) "تم حفظ النسخة الاحتياطية في الملف"
                else "تعذّر حفظ الملف، جرّب مكان تاني"
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        localBusy = true
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)?.readText()
                } catch (_: Throwable) {
                    null
                }
            }
            localBusy = false
            if (text.isNullOrBlank()) {
                onShowToast("تعذّرت قراءة الملف، اختر ملف نسخة زاد")
            } else {
                pendingImportText = text
            }
        }
    }

    // Update check state
    var checkingUpdate by remember { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateMessage by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var showInstallPermissionHelp by remember { mutableStateOf(false) }

    fun startInstall(file: File) {
        if (AppUpdate.canInstallPackages(context)) {
            try {
                AppUpdate.installApk(context, file)
            } catch (e: Throwable) {
                onShowToast("تعذّر فتح مثبّت التحديث")
            }
        } else {
            showInstallPermissionHelp = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PageTitle(title = "الإعدادات", accentColor = accentColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 13.dp, vertical = 2.dp)
        ) {
            // 2. Appearance & Themes
            SectionHeading("المظهر والخلفية")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = accentColor
            ) {
                Column(modifier = Modifier.padding(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Palette,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "لون التطبيق",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppAccents.hexList.forEach { hex ->
                            val color = SalawatiColors.parseHex(hex)
                            val isSelected = state.settings.accent.equals(hex, ignoreCase = true)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .shadow(
                                            elevation = if (isSelected) 10.dp else 2.dp,
                                            shape = CircleShape,
                                            ambientColor = color,
                                            spotColor = color
                                        )
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.15f),
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectAccent(hex) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = AppIcons.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (hex.lowercase() in AppAccents.newHexes &&
                                    "accent:${hex.lowercase()}" !in state.settings.seenNewItems) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    NewBadge()
                                } else {
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(11.dp))
                    HorizontalDivider(color = SalawatiColors.DividerSoft)
                    Spacer(modifier = Modifier.height(9.dp))

                    Text(
                        text = "الخلفية والزخرفة",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BackgroundTheme.entries.forEach { theme ->
                            val selected = theme == currentBgTheme
                            BackgroundThemeCard(
                                theme = theme,
                                selected = selected,
                                showNewBadge = theme.isNew &&
                                    "bg:${theme.id}" !in state.settings.seenNewItems,
                                accentColor = accentColor,
                                patternPercent = state.settings.backgroundPatternPercent,
                                onClick = { onSelectBackground(theme) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ظهور زخرفة الخلفية",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextPrimary
                        )
                        Text(
                            text = "${state.settings.backgroundPatternPercent}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = SalawatiColors.Gold
                        )
                    }
                    var patternDraft by remember(state.settings.backgroundPatternPercent) {
                        mutableFloatStateOf(state.settings.backgroundPatternPercent.toFloat())
                    }
                    Slider(
                        value = patternDraft,
                        onValueChange = { patternDraft = it },
                        onValueChangeFinished = {
                            onUpdateSettings {
                                it.copy(
                                    backgroundPatternPercent =
                                        patternDraft.toInt().coerceIn(0, 100)
                                )
                            }
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = SalawatiColors.Gold,
                            activeTrackColor = SalawatiColors.Gold,
                            inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "مخفية",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextSecondary
                        )
                        Text(
                            "ظاهرة على الآخر",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextSecondary
                        )
                    }
                }
            }


            // Font scale for the whole app (moved here from prayer settings;
            // applied globally in MainActivity via LocalDensity, so every
            // screen, dialog and in-app banner scales by the same ratio)
            
            Card3D(corner = 16.dp, contentPadding = 9.dp) {
                Text(
                    "حجم خط التطبيق",
                    color = SalawatiColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "يكبر ويصغر نصوص التطبيق كله بنفس النسبة في كل الصفحات.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FontStepButtonSettings(text = "−", enabled = state.settings.fontScalePercent > 80) {
                        onUpdateSettings {
                            it.copy(fontScalePercent = (it.fontScalePercent - 10).coerceIn(80, 130))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${state.settings.fontScalePercent}%",
                            color = SalawatiColors.TextPrimary,
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "إعادة ضبط 100%",
                            color = SalawatiColors.Gold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings { it.copy(fontScalePercent = 100) } }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    FontStepButtonSettings(text = "+", enabled = state.settings.fontScalePercent < 130) {
                        onUpdateSettings {
                            it.copy(fontScalePercent = (it.fontScalePercent + 10).coerceIn(80, 130))
                        }
                    }
                }
            }

            // 1. Google account
            SectionHeading("الحساب والنسخ الاحتياطي")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = if (prof.signedIn) accentColor.copy(alpha = 0.14f) else SalawatiColors.CardBg,
                glowColor = accentColor,
                borderAlpha = 0.28f,
                elevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .shadow(8.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(accentColor, SalawatiColors.Gold.copy(alpha = 0.85f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (prof.signedIn && prof.displayName.isNotBlank()) {
                                Text(
                                    text = prof.displayName.take(1),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = AppIcons.Person,
                                    contentDescription = "حساب جوجل",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (prof.signedIn) prof.displayName else "تسجيل الدخول بحساب جوجل",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    prof.signedIn && prof.email.isNotBlank() -> prof.email
                                    prof.signedIn -> "متصل بحساب جوجل"
                                    else -> "سجّل دخولك لحفظ نسخة احتياطية على حسابك"
                                },
                                fontSize = 12.sp,
                                color = SalawatiColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SalawatiColors.Gold.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "المستوى ${rewards.level} • ${rewards.xp} نقطة • الأوسمة ${rewards.unlockedCount}/${rewards.badges.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.Gold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    if (prof.signedIn) {
                        Text(
                            text = "تسجيل الخروج",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.MissedText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onRequestSignOut)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    } else {
                        SettingsActionButton(
                            text = if (signingIn) "جارٍ تسجيل الدخول…" else "تسجيل الدخول بحساب جوجل",
                            background = Color.White,
                            textColor = Color(0xFF1A2426),
                            enabled = !signingIn,
                            onClick = { launchGoogleSignIn() }
                        )
                    }
                }
            }

            // 3. Google Drive backup
            
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = Color(0xFF4A8FE0)
            ) {
                Column(modifier = Modifier.padding(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Cloud,
                            contentDescription = null,
                            tint = Color(0xFF4A8FE0),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (prof.signedIn) {
                                "الحساب: ${prof.email.ifBlank { prof.displayName }}"
                            } else {
                                "سجّل الدخول بحساب جوجل أولاً لتفعيل النسخة الاحتياطية"
                            },
                            fontSize = 13.sp,
                            color = SalawatiColors.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "آخر حفظ على حساب جوجل: ${prof.lastSyncTime.ifBlank { "لم يتم بعد" }}",
                        fontSize = 12.sp,
                        color = SalawatiColors.TextSecondary
                    )
                    Text(
                        text = "تُحفظ النسخة في مساحة التطبيق الخاصة على Google Drive، وتقدر تسترجعها على أي موبايل جديد بعد تسجيل الدخول بنفس الحساب." +
                            if (prof.signedIn) {
                                ""
                            } else {
                                " ولو تسجيل الدخول رفض، فإعداد Google Cloud لسه ما اكتملش من صاحب التطبيق — النسخة المحلية بملف تحت شغالة على طول من غير حساب."
                            },
                        fontSize = 11.sp,
                        color = SalawatiColors.TextSecondary,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (state.driveBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "جارٍ الاتصال بحساب جوجل…",
                                fontSize = 13.sp,
                                color = SalawatiColors.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SettingsActionButton(
                                text = "حفظ نسخة الآن",
                                background = accentColor,
                                textColor = Color.White,
                                enabled = prof.signedIn && !state.driveBusy,
                                onClick = onBackupToDrive
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            SettingsActionButton(
                                text = "استرجاع النسخة",
                                background = Color(0xFF24468C),
                                textColor = Color.White,
                                enabled = prof.signedIn && !state.driveBusy,
                                onClick = { confirmRestore = true }
                            )
                        }
                    }
                }
            }

            // Local file backup: no account, no Cloud setup needed.
            Spacer(modifier = Modifier.height(10.dp))
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = SalawatiColors.Gold
            ) {
                Column(modifier = Modifier.padding(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Cloud,
                            contentDescription = null,
                            tint = SalawatiColors.Gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "نسخة احتياطية بملف على هاتفك",
                            fontSize = 13.sp,
                            color = SalawatiColors.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "احفظ كل بياناتك في ملف تختار مكانه بنفسك، واسترجعه في أي وقت أو على موبايل جديد. شغالة فوراً من غير حساب جوجل.",
                        fontSize = 11.sp,
                        color = SalawatiColors.TextSecondary,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (localBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "جارٍ التعامل مع الملف…",
                                fontSize = 13.sp,
                                color = SalawatiColors.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SettingsActionButton(
                                text = "حفظ نسخة في ملف",
                                background = accentColor,
                                textColor = Color.White,
                                enabled = !localBusy,
                                onClick = {
                                    try {
                                        exportLauncher.launch("zad-backup-${state.todayKey}.json")
                                    } catch (_: Throwable) {
                                        onShowToast("تعذّر فتح اختيار مكان الحفظ")
                                    }
                                }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            SettingsActionButton(
                                text = "استرجاع من ملف",
                                background = Color(0xFF24468C),
                                textColor = Color.White,
                                enabled = !localBusy,
                                onClick = {
                                    try {
                                        importLauncher.launch(
                                            arrayOf("application/json", "text/plain", "*/*")
                                        )
                                    } catch (_: Throwable) {
                                        onShowToast("تعذّر فتح اختيار الملف")
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 4. App update
            SectionHeading("التحديث وحول التطبيق")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = accentColor
            ) {
                Column(modifier = Modifier.padding(9.dp)) {
                    Text(
                        text = "الإصدار الحالي: $currentVersion",
                        fontSize = 13.sp,
                        color = SalawatiColors.TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    if (updateMessage.isNotBlank()) {
                        Text(
                            text = updateMessage,
                            fontSize = 12.sp,
                            color = SalawatiColors.TextSecondary,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    if (downloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            color = accentColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "جارٍ تنزيل التحديث… ${(downloadProgress * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = SalawatiColors.TextMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingsActionButton(
                        text = when {
                            UpdateCenter.checking -> "جارٍ التحقق…"
                            UpdateCenter.downloading -> "جارٍ التنزيل… ${(UpdateCenter.progress * 100).toInt()}%"
                            UpdateCenter.downloadedFile != null -> "تثبيت التحديث الآن"
                            UpdateCenter.release != null -> "في نسخة جديدة فوق، دوس تحميل"
                            else -> "تحقق من نسخة جديدة"
                        },
                        background = accentColor,
                        textColor = Color.White,
                        enabled = !UpdateCenter.checking && !UpdateCenter.downloading,
                        onClick = {
                            // Same path as the automatic check: if a newer
                            // release exists the top banner appears with
                            // download + progress + install.
                            updateMessage = ""
                            UpdateCenter.checkManual(context) { msg -> updateMessage = msg }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Card3D(modifier = Modifier.fillMaxWidth()) {
                ZadLogo(
                    modifier = Modifier.fillMaxWidth(),
                    showTagline = true
                )
                GoldDivider(modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = "الإصدار $currentVersion",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            // 5. Data
            SectionHeading("البيانات")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = SalawatiColors.Missed, spotColor = SalawatiColors.Missed)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SalawatiColors.Missed)
                    .clickable(onClick = onRequestWipe)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "مسح كل البيانات",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("استرجاع النسخة من حساب جوجل") },
            text = {
                Text("سيتم استبدال بياناتك الحالية على هذا الجهاز بالنسخة المحفوظة على حساب جوجل. هل أنت متأكد؟")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    onRestoreFromDrive()
                }) { Text("استرجاع") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) { Text("إلغاء") }
            }
        )
    }

    if (pendingImportText != null) {
        AlertDialog(
            onDismissRequest = { pendingImportText = null },
            title = { Text("استرجاع النسخة من الملف") },
            text = {
                Text("سيتم استبدال بياناتك الحالية على هذا الجهاز بالنسخة الموجودة في الملف. هل أنت متأكد؟")
            },
            confirmButton = {
                TextButton(onClick = {
                    val text = pendingImportText
                    pendingImportText = null
                    if (text == null || !onImportJson(text)) {
                        onShowToast("الملف ده مش نسخة زاد صالحة")
                    }
                }) { Text("استرجاع") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportText = null }) { Text("إلغاء") }
            }
        )
    }

    val release = availableRelease
    if (release != null) {
        AlertDialog(
            onDismissRequest = { if (!downloading) availableRelease = null },
            title = { Text("يوجد إصدار جديد: ${release.version}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = release.notes.ifBlank { AppUpdate.WHATS_NEW_TEXT },
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )
                    if (downloading) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            color = accentColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "جارٍ التنزيل… ${(downloadProgress * 100).toInt()}%",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = {
                        downloading = true
                        downloadProgress = 0f
                        scope.launch {
                            try {
                                val file = withContext(Dispatchers.IO) {
                                    AppUpdate.downloadUpdate(context, release) { progress ->
                                        scope.launch { downloadProgress = progress }
                                    }
                                }
                                downloading = false
                                downloadedApk = file
                                availableRelease = null
                                updateMessage = "تم تنزيل الإصدار ${release.version}. اضغط «تثبيت التحديث الآن» لإكمال التثبيت."
                                startInstall(file)
                            } catch (e: Throwable) {
                                downloading = false
                                onShowToast("تعذّر تنزيل التحديث. حاول مرة أخرى.")
                            }
                        }
                    }
                ) { Text("تنزيل وتثبيت") }
            },
            dismissButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = { availableRelease = null }
                ) { Text("لاحقاً") }
            }
        )
    }

    if (showInstallPermissionHelp) {
        AlertDialog(
            onDismissRequest = { showInstallPermissionHelp = false },
            title = { Text("السماح بتثبيت التحديث") },
            text = {
                Text(
                    "عشان التطبيق يقدر يثبّت التحديث بنفسه، لازم تسمح له مرة واحدة بالتثبيت من هذا المصدر. " +
                        "هنفتح لك الإعدادات دلوقتي، فعّل خيار «السماح من هذا المصدر» لزاد، " +
                        "وبعدين ارجع واضغط «تثبيت التحديث الآن»."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showInstallPermissionHelp = false
                    try {
                        AppUpdate.openInstallPermissionSettings(context)
                    } catch (e: Throwable) {
                        onShowToast("تعذّر فتح الإعدادات")
                    }
                }) { Text("فتح الإعدادات") }
            },
            dismissButton = {
                TextButton(onClick = { showInstallPermissionHelp = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SettingsActionButton(
    text: String,
    background: Color,
    textColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) background else background.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BackgroundThemeCard(
    theme: BackgroundTheme,
    selected: Boolean,
    showNewBadge: Boolean = theme.isNew,
    accentColor: Color,
    patternPercent: Int = 50,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .width(86.dp)
            .shadow(
                elevation = if (selected) 8.dp else 2.dp,
                shape = shape,
                ambientColor = if (selected) accentColor else Color.Black,
                spotColor = if (selected) accentColor else Color.Black
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(theme.topColorHex), Color(theme.bottomColorHex))
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else Color.White.copy(alpha = 0.14f),
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val ornament = Color(theme.patternColorHex)
            val ornamentColor = Color(
                red = ornament.red * 0.55f + accentColor.red * 0.45f,
                green = ornament.green * 0.55f + accentColor.green * 0.45f,
                blue = ornament.blue * 0.55f + accentColor.blue * 0.45f
            )
            if (patternPercent > 0) {
                BackgroundPatternOverlay(
                    kind = theme.patternKind,
                    modifier = Modifier.fillMaxSize(),
                    color = ornamentColor,
                    alphaScale = patternPercent.coerceIn(0, 100) / 50f
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showNewBadge) {
                NewBadge()
                Spacer(modifier = Modifier.height(3.dp))
            }
            Text(
                text = theme.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) SalawatiColors.Gold else SalawatiColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FontStepButtonSettings(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                if (enabled) Brush.verticalGradient(
                    listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)
                ) else Brush.verticalGradient(
                    listOf(Color(0xFF2A3A5E), Color(0xFF16264A))
                )
            )
            .border(1.dp, SalawatiColors.Gold.copy(alpha = if (enabled) 0.9f else 0.3f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 22.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Black,
            color = if (enabled) Color(0xFF2A1E03) else SalawatiColors.TextMuted
        )
    }
}


@Composable
private fun NewBadge() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)
                )
            )
            .padding(horizontal = 7.dp, vertical = 1.dp)
    ) {
        Text(
            text = "جديد",
            fontSize = 9.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFF2A1E03)
        )
    }
}
