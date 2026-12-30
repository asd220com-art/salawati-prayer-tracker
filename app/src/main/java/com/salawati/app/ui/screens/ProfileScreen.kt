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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.DrawnIcon
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.components.GoldButton3D
import com.salawati.app.ui.components.ScreenHeader3D
import com.salawati.app.ui.theme.SalawatiColors

/** Ready-made avatar choices drawn in the navy/gold identity. */
data class AvatarOption(val id: String, val label: String, val kind: DrawnKind?)

val AVATAR_OPTIONS = listOf(
    AvatarOption("letter", "حرف اسمي", null),
    AvatarOption("mosque", "مسجد", DrawnKind.MOSQUE),
    AvatarOption("moon", "هلال", DrawnKind.MOON),
    AvatarOption("book", "مصحف", DrawnKind.BOOK),
    AvatarOption("beads", "مسبحة", DrawnKind.BEADS),
    AvatarOption("sun", "شمس", DrawnKind.SUN),
    AvatarOption("heart", "قلب", DrawnKind.HEART),
    AvatarOption("compass", "بوصلة", DrawnKind.COMPASS)
)

/**
 * The name used in greetings: the name the user set in the profile first,
 * then the Google account name, otherwise «علاء». The Latin account handle
 * "ALaa" is never shown in the Arabic greeting.
 */
fun resolvedProfileName(state: UiState): String {
    val custom = state.settings.profileName.trim()
    if (custom.isNotBlank()) return custom.substringBefore(" ")
    val google = state.settings.userProfile.displayName.trim().substringBefore(" ")
    if (google.isNotBlank() && !google.equals("ALaa", ignoreCase = true)) return google
    return "علاء"
}

@Composable
fun AvatarCircle(
    avatarId: String,
    name: String,
    size: Dp = 48.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val option = AVATAR_OPTIONS.firstOrNull { it.id == avatarId } ?: AVATAR_OPTIONS.first()
    var modifier = Modifier
        .size(size)
        .shadow(
            10.dp, CircleShape,
            ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.6f),
            spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.7f)
        )
        .clip(CircleShape)
        .background(
            Brush.radialGradient(
                listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))
            )
        )
        .border(if (selected) 3.dp else 2.dp, SalawatiColors.Gold, CircleShape)
    if (onClick != null) modifier = modifier.clickable { onClick() }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (option.kind == null) {
            Text(
                name.take(1).ifBlank { "ع" },
                color = Color.White,
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.Black
            )
        } else {
            DrawnIcon(option.kind, modifier = Modifier.size(size * 0.68f))
        }
    }
}

@Composable
fun ProfileScreen(
    state: UiState,
    onSaveName: (String) -> Unit,
    onSelectAvatar: (String) -> Unit,
    onOpenMore: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val name = resolvedProfileName(state)
    var nameInput by remember(state.settings.profileName) { mutableStateOf(name) }
    val prof = state.settings.userProfile
    val rewards = remember(state.data, state.sunnah, state.todayKey) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, state.todayKey)
    }
    val streak = remember(state.data, state.todayKey) {
        PrayerViewModel.prayedStreak(state.data, state.todayKey)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        ScreenHeader3D("بروفايلي", "اسمك وصورتك في زاد")
        Card3D {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AvatarCircle(
                    avatarId = state.settings.avatarId,
                    name = name,
                    size = 96.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.Gold
                )
                Text(
                    if (prof.signedIn) {
                        prof.email.ifBlank { prof.displayName }
                    } else {
                        "بتستخدم زاد من غير حساب جوجل"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "نقاطي ♛ ${rewards.xp} · سلسلة الأيام $streak",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.TextPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Card3D {
            Text(
                "اسمك",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
            Text(
                "هو ده الاسم اللي هناديك بيه في التحية: صباح الخير يا $name",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(30) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SalawatiColors.TextPrimary,
                    unfocusedTextColor = SalawatiColors.TextPrimary,
                    focusedBorderColor = SalawatiColors.Gold,
                    unfocusedBorderColor = Color(0xFF3D5A94),
                    cursorColor = SalawatiColors.Gold,
                    focusedContainerColor = Color.Black.copy(alpha = 0.25f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.25f)
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            GoldButton3D(text = "حفظ الاسم") { onSaveName(nameInput.trim()) }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Card3D {
            Text(
                "صورة الدائرة",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
            Text(
                "اختر الشكل اللي يظهر في دائرة حسابك فوق الرئيسية",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            AVATAR_OPTIONS.chunked(4).forEach { rowOptions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowOptions.forEach { option ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AvatarCircle(
                                avatarId = option.id,
                                name = name,
                                size = 62.dp,
                                selected = state.settings.avatarId == option.id
                            ) { onSelectAvatar(option.id) }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                option.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (state.settings.avatarId == option.id) {
                                    SalawatiColors.Gold
                                } else {
                                    SalawatiColors.TextSecondary
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Card3D(onClick = onOpenMore) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "المزيد",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        "القبلة، المؤذن والتذكيرات، والنسخة الاحتياطية على جوجل",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
                Text("‹", fontSize = 24.sp, fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card3D(onClick = onOpenSettings) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "الإعدادات",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        "الحساب، المظهر، التحديثات، ومعلومات التطبيق",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
                Text("‹", fontSize = 24.sp, fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
