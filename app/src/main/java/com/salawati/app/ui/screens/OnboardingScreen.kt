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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.auth.GoogleCloudConfig
import com.salawati.app.ui.components.GlowingCard3D
import com.salawati.app.ui.components.SheetGrabHandle
import com.salawati.app.ui.components.SheetOverlay
import com.salawati.app.ui.icons.AppIcons
import com.salawati.app.ui.theme.SalawatiColors

@Composable
fun OnboardingScreen(
    accentColor: Color,
    onContinueGuest: () -> Unit,
    onSignInProfile: (name: String, email: String, isGoogle: Boolean) -> Unit
) {
    var showProfileSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Hero Branding
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(22.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF1E444D),
                                    Color(0xFF0E2228)
                                )
                            )
                        )
                        .border(
                            2.dp,
                            Brush.verticalGradient(
                                listOf(
                                    SalawatiColors.Gold.copy(alpha = 0.85f),
                                    accentColor.copy(alpha = 0.7f)
                                )
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.NavPrayers,
                        contentDescription = "صلواتي",
                        tint = SalawatiColors.Gold,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = "أهلاً بك في صلواتي",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.Gold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "تتبّع صلواتك اليومية والسنن، راقب تقدّمك وإحصائياتك، وحافظ على وردك اليومي بنظام الحوافز والأوسمة.",
                    fontSize = 14.sp,
                    color = SalawatiColors.TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 23.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(26.dp))

                // Quick Feature Highlights
                GlowingCard3D(
                    modifier = Modifier.fillMaxWidth(),
                    tintColor = Color.White.copy(alpha = 0.05f),
                    glowColor = accentColor
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OnboardingFeatureRow(
                            icon = AppIcons.Group,
                            iconColor = SalawatiColors.Jamaa,
                            text = "تتبّع الصلوات الخمس والسنن بسهولة"
                        )
                        OnboardingFeatureRow(
                            icon = AppIcons.Trophy,
                            iconColor = SalawatiColors.Gold,
                            text = "نقاط ومستويات وأوسمة لتحفيز الاستمرار"
                        )
                        OnboardingFeatureRow(
                            icon = AppIcons.Cloud,
                            iconColor = Color(0xFF4A8FE0),
                            text = "نسخ احتياطي تلقائي وحساب مستخدم خاص بك"
                        )
                    }
                }
            }

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(10.dp, RoundedCornerShape(18.dp), spotColor = Color.White.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .clickable { showProfileSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4285F4).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF4285F4)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "تسجيل الدخول بحساب Google",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A2426)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onContinueGuest),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "المتابعة بدون تسجيل",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextPrimary
                    )
                }

                if (!GoogleCloudConfig.isConfigured) {
                    Text(
                        text = "ملاحظة: المزامنة السحابية التلقائية مع Google Drive تتفعل فور ربط معرّف OAuth من Google Cloud.",
                        fontSize = 11.sp,
                        color = SalawatiColors.TextSecondary.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }

        // Profile Sign-In Sheet
        ProfileSignInSheet(
            visible = showProfileSheet,
            accentColor = accentColor,
            initialName = "",
            initialEmail = "",
            onSubmit = { name, email ->
                showProfileSheet = false
                onSignInProfile(name, email, GoogleCloudConfig.isConfigured)
            },
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            color = SalawatiColors.TextPrimary
        )
    }
}

@Composable
fun ProfileSignInSheet(
    visible: Boolean,
    accentColor: Color,
    initialName: String,
    initialEmail: String,
    onSubmit: (name: String, email: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(visible, initialName) { mutableStateOf(initialName) }
    var email by remember(visible, initialEmail) { mutableStateOf(initialEmail) }

    SheetOverlay(visible = visible, onDismiss = onDismiss) {
        SheetGrabHandle()
        Text(
            text = "حساب المستخدم",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.Gold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (GoogleCloudConfig.isConfigured) {
                "سجّل بحساب Google لمزامنة النسخ الاحتياطية تلقائياً."
            } else {
                "أنشئ ملفك الشخصي الآن. ربط Google Drive السحابي يتفعل تلقائياً عند إضافة OAuth Client ID."
            },
            fontSize = 12.sp,
            color = SalawatiColors.TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(16.dp))

        ProfileInputField(
            value = name,
            onValueChange = { name = it },
            placeholder = "الاسم (مثال: أحمد محمد)",
            accentColor = accentColor
        )
        Spacer(modifier = Modifier.height(10.dp))
        ProfileInputField(
            value = email,
            onValueChange = { email = it },
            placeholder = "البريد الإلكتروني (اختياري)",
            accentColor = accentColor
        )
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accentColor)
                .clickable { onSubmit(name, email) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "حفظ ومتابعة",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "إلغاء",
                fontSize = 14.sp,
                color = SalawatiColors.TextSecondary
            )
        }
    }
}

@Composable
private fun ProfileInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    accentColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontSize = 14.sp,
                color = SalawatiColors.TextSecondary.copy(alpha = 0.7f)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = SalawatiColors.TextPrimary,
                fontSize = 15.sp
            ),
            cursorBrush = SolidColor(accentColor),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
