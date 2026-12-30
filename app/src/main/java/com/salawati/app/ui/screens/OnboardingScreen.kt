package com.salawati.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.auth.GoogleAuthManager
import com.salawati.app.ui.components.GlowingCard3D
import com.salawati.app.ui.icons.AppIcons
import com.salawati.app.ui.theme.SalawatiColors

@Composable
fun OnboardingScreen(
    accentColor: Color,
    onContinueGuest: () -> Unit,
    onGoogleSignedIn: (name: String, email: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var signingIn by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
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

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(22.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF1D3A75),
                                    Color(0xFF081A3E)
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
                        contentDescription = "زاد",
                        tint = SalawatiColors.Gold,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = "أهلاً بك في زاد",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.Gold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "زاد يومك بالطاعة والذكر — مواقيت الصلاة والمؤذن، متابعة صلواتك، الأذكار والمسبحة، وإحصائيات تحفّزك على الاستمرار.",
                    fontSize = 14.sp,
                    color = SalawatiColors.TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 23.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(26.dp))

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
                            text = "نسخة احتياطية على حساب جوجل ترجع لها على أي موبايل"
                        )
                    }
                }
            }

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
                        .clickable(enabled = !signingIn) {
                            signingIn = true
                            try {
                                launcher.launch(GoogleAuthManager.signInIntent(context))
                            } catch (e: Throwable) {
                                signingIn = false
                                onShowToast("تعذّر فتح تسجيل الدخول بجوجل على هذا الجهاز")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (signingIn) {
                        CircularProgressIndicator(
                            color = Color(0xFF4285F4),
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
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
                                text = "تسجيل الدخول بحساب جوجل",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A2426)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                        .clickable(enabled = !signingIn, onClick = onContinueGuest),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "المتابعة بدون تسجيل الآن",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextPrimary
                    )
                }

                Text(
                    text = "بتسجيل الدخول تقدر تحفظ نسخة احتياطية من صلواتك على حساب جوجل وتسترجعها لو غيّرت موبايلك.",
                    fontSize = 11.sp,
                    color = SalawatiColors.TextSecondary.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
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
