package com.salawati.app.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.auth.GoogleCloudConfig
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppAccents
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.GlowingCard3D
import com.salawati.app.ui.components.IslamicPatternOverlay
import com.salawati.app.ui.components.PageTitle
import com.salawati.app.ui.components.SectionHeading
import com.salawati.app.ui.components.StarfieldOverlay
import com.salawati.app.ui.icons.AppIcons
import com.salawati.app.ui.theme.SalawatiColors

@Composable
fun SettingsScreen(
    state: UiState,
    accentColor: Color,
    currentBgTheme: BackgroundTheme,
    onSelectAccent: (String) -> Unit,
    onSelectBackground: (BackgroundTheme) -> Unit,
    onOpenProfileSheet: () -> Unit,
    onRequestSignOut: () -> Unit,
    onExportJson: () -> String,
    onRequestImport: (String) -> Unit,
    onRequestRestoreBackup: (Int) -> Unit,
    onRequestWipe: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var backupText by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val rewards = remember(state.data, state.sunnah, state.todayKey) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, state.todayKey)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PageTitle(title = "الإعدادات", accentColor = accentColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            // 1. User Profile Card
            SectionHeading("حساب المستخدم")
            GlowingCard3D(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfileSheet),
                tintColor = if (state.settings.userProfile.signedIn) {
                    accentColor.copy(alpha = 0.14f)
                } else {
                    SalawatiColors.CardBg
                },
                glowColor = accentColor,
                borderAlpha = 0.28f,
                elevation = 8.dp
            ) {
                val prof = state.settings.userProfile
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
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
                                    contentDescription = "حساب المستخدم",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (prof.signedIn) prof.displayName else "تسجيل الدخول بحساب Google",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    prof.signedIn && prof.email.isNotBlank() -> prof.email
                                    prof.signedIn -> "ملف شخصي محلي"
                                    else -> "اضغط لتسجيل الدخول وحفظ ملفك الشخصي"
                                },
                                fontSize = 12.sp,
                                color = SalawatiColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SalawatiColors.Gold.copy(alpha = 0.18f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "المستوى ${rewards.level} • ${rewards.xp} نقطة",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SalawatiColors.Gold
                                    )
                                }
                                if (prof.signedIn) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (prof.isGoogleConnected && GoogleCloudConfig.isConfigured) {
                                                "متصل بـ Drive"
                                            } else {
                                                "حفظ محلي"
                                            },
                                            fontSize = 11.sp,
                                            color = SalawatiColors.TextMuted
                                        )
                                    }
                                }
                            }
                        }

                        if (prof.signedIn) {
                            Icon(
                                imageVector = AppIcons.Edit,
                                contentDescription = "تعديل",
                                tint = SalawatiColors.Gold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (prof.signedIn) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = SalawatiColors.DividerSoft)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الأوسمة المفتوحة: ${rewards.unlockedCount}/${rewards.badges.size}",
                                fontSize = 12.sp,
                                color = SalawatiColors.TextSecondary
                            )
                            Text(
                                text = "تسجيل الخروج",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.MissedText,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onRequestSignOut)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Appearance & Themes
            SectionHeading("المظهر والثيمات")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = accentColor
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppAccents.hexList.forEach { hex ->
                            val color = SalawatiColors.parseHex(hex)
                            val isSelected = state.settings.accent.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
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
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = SalawatiColors.DividerSoft)
                    Spacer(modifier = Modifier.height(14.dp))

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
                                accentColor = accentColor,
                                onClick = { onSelectBackground(theme) }
                            )
                        }
                    }
                }
            }

            // 3. Backup & Sync
            SectionHeading("النسخ الاحتياطي والمزامنة")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = Color(0xFF4A8FE0)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    val verifiedLine = when (state.saveVerified) {
                        true -> "تم التأكد من الحفظ المحلي."
                        false -> "تعذّر التأكد من آخر حفظ."
                        null -> ""
                    }
                    val lastSave = state.settings.lastSave.ifBlank { "لم يتم بعد" }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Cloud,
                            contentDescription = null,
                            tint = Color(0xFF4A8FE0),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "آخر حفظ: $lastSave",
                            fontSize = 12.sp,
                            color = SalawatiColors.TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (verifiedLine.isNotEmpty()) {
                        Text(
                            text = verifiedLine,
                            fontSize = 11.sp,
                            color = SalawatiColors.JamaaText,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.25f))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(8.dp)
                        ) {
                            if (backupText.isEmpty()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "هنا يظهر نص النسخة الاحتياطية عند التصدير. للاستيراد الصق النص هنا.",
                                        fontSize = 12.sp,
                                        color = SalawatiColors.TextSecondary.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            BasicTextField(
                                value = backupText,
                                onValueChange = { backupText = it },
                                textStyle = TextStyle(
                                    color = SalawatiColors.TextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentColor)
                                .clickable {
                                    val json = onExportJson()
                                    backupText = json
                                    clipboard.setText(AnnotatedString(json))
                                    onShowToast("تم نسخ النسخة الاحتياطية")
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "تصدير ونسخ",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF2C5A63))
                                .clickable {
                                    val trimmed = backupText.trim()
                                    val parsed = PrayerStorage.parsePayload(trimmed)
                                    if (parsed == null) {
                                        onShowToast("النص غير صالح")
                                    } else {
                                        onRequestImport(trimmed)
                                    }
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "استيراد",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // 4. Automatic Daily Backups
            SectionHeading("النسخ التلقائية")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = Color.White.copy(alpha = 0.16f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (state.backups.isEmpty()) {
                        Text(
                            text = "لا توجد نسخ تلقائية بعد. تُنشأ أول نسخة عند أول فتح للتطبيق كل يوم.",
                            fontSize = 12.sp,
                            color = SalawatiColors.TextSecondary,
                            lineHeight = 18.sp
                        )
                    } else {
                        state.backups.forEachIndexed { idx, b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(b.t)
                                            if (b.tag.isNotBlank()) append(" (${b.tag})")
                                        },
                                        fontSize = 14.sp,
                                        color = SalawatiColors.TextPrimary
                                    )
                                    Text(
                                        text = "${b.days} يوم مسجّل",
                                        fontSize = 12.sp,
                                        color = SalawatiColors.TextSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF2C5A63))
                                        .clickable { onRequestRestoreBackup(idx) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "استرجاع",
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                }
                            }
                            if (idx < state.backups.lastIndex || state.settings.corruptRaw.isNotBlank()) {
                                HorizontalDivider(color = SalawatiColors.DividerSoft)
                            }
                        }
                    }
                    if (state.settings.corruptRaw.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "نسخة تالفة محفوظة",
                                    fontSize = 14.sp,
                                    color = SalawatiColors.TextPrimary
                                )
                                Text(
                                    text = "تعذّرت قراءتها، لكن النص محفوظ لمحاولة إصلاحه",
                                    fontSize = 12.sp,
                                    color = SalawatiColors.TextSecondary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF2C5A63))
                                    .clickable {
                                        backupText = state.settings.corruptRaw
                                        onShowToast("ظهر النص التالف في مربع النسخ الاحتياطي")
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "عرض",
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 5. Data & App Info
            SectionHeading("البيانات والتطبيق")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = SalawatiColors.Missed, spotColor = SalawatiColors.Missed)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SalawatiColors.Missed)
                    .clickable(onClick = onRequestWipe)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "مسح كل البيانات",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Text(
                text = "صلواتي  •  الإصدار 2.0.0",
                fontSize = 12.sp,
                color = SalawatiColors.TextDim,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 18.dp)
            )
        }
    }
}

@Composable
private fun BackgroundThemeCard(
    theme: BackgroundTheme,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .width(106.dp)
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
                .height(64.dp)
        ) {
            if (theme.hasIslamicPattern) {
                IslamicPatternOverlay(modifier = Modifier.fillMaxSize())
            }
            if (theme.hasStars) {
                StarfieldOverlay(modifier = Modifier.fillMaxSize())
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
