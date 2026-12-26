package com.salawati.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppAccents
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.PageTitle
import com.salawati.app.ui.components.SectionHeading
import com.salawati.app.ui.theme.SalawatiColors

@Composable
fun SettingsScreen(
    state: UiState,
    accentColor: Color,
    onSelectAccent: (String) -> Unit,
    onExportJson: () -> String,
    onRequestImport: (String) -> Unit,
    onRequestRestoreBackup: (Int) -> Unit,
    onRequestWipe: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var backupText by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize()) {
        PageTitle(title = "الإعدادات", accentColor = accentColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            // Accent Color Swatches
            SectionHeading("لون التطبيق")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppAccents.hexList.forEach { hex ->
                    val color = SalawatiColors.parseHex(hex)
                    val isSelected = state.settings.accent.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = 3.dp,
                                color = if (isSelected) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { onSelectAccent(hex) }
                    )
                }
            }

            // Manual Backup
            SectionHeading("النسخ الاحتياطي")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SalawatiColors.CardBg)
                    .border(1.dp, SalawatiColors.CardBorderSoft, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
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
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor)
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
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Automatic Daily Backups
            SectionHeading("النسخ التلقائية")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SalawatiColors.CardBg)
                    .border(1.dp, SalawatiColors.CardBorderSoft, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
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
                                .padding(vertical = 10.dp),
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
                            .padding(vertical = 10.dp),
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

            // Save Status
            SectionHeading("حالة الحفظ")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SalawatiColors.CardBg)
                    .border(1.dp, SalawatiColors.CardBorderSoft, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                val verifiedLine = when (state.saveVerified) {
                    true -> "\nتم التأكد من الحفظ."
                    false -> "\nتعذّر التأكد من آخر حفظ."
                    null -> ""
                }
                val lastSave = state.settings.lastSave.ifBlank { "لم يتم بعد" }
                Text(
                    text = "الحفظ الدائم مفعّل: بياناتك تُحفظ في التطبيق وتبقى بعد إغلاقه.\nآخر حفظ: $lastSave$verifiedLine",
                    fontSize = 12.sp,
                    color = SalawatiColors.TextSecondary,
                    lineHeight = 20.sp
                )
            }

            // Wipe Data
            SectionHeading("البيانات")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SalawatiColors.Missed)
                    .clickable(onClick = onRequestWipe)
                    .padding(vertical = 12.dp),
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
                text = "صلواتي",
                fontSize = 12.sp,
                color = SalawatiColors.TextDim,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, bottom = 18.dp)
            )
        }
    }
}
