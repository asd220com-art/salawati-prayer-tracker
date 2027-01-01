package com.salawati.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.salawati.app.auth.GoogleAuthManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.theme.SalawatiColors

/** People avatars drawn with Compose Canvas inside [AvatarCircle]. */
enum class PersonAvatar { MAN, WOMAN, YOUTH, GIRL, ELDER, BOY, IMAM, WOMAN2, MAN2 }

/** Ready-made avatar choices drawn in the navy/gold identity. */
data class AvatarOption(
    val id: String,
    val label: String,
    val kind: DrawnKind?,
    val person: PersonAvatar? = null
)

val AVATAR_OPTIONS = listOf(
    AvatarOption("man", "رجل", null, PersonAvatar.MAN),
    AvatarOption("woman", "امرأة", null, PersonAvatar.WOMAN),
    AvatarOption("youth", "شاب", null, PersonAvatar.YOUTH),
    AvatarOption("girl", "فتاة", null, PersonAvatar.GIRL),
    AvatarOption("elder", "شيخ", null, PersonAvatar.ELDER),
    AvatarOption("boy", "ولد", null, PersonAvatar.BOY),
    AvatarOption("imam", "إمام", null, PersonAvatar.IMAM),
    AvatarOption("woman2", "محجبة", null, PersonAvatar.WOMAN2),
    AvatarOption("man2", "رجل بعمامة", null, PersonAvatar.MAN2),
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
        .border(
            if (selected) 3.dp else 2.dp,
            if (selected) SalawatiColors.Gold else SalawatiColors.Gold.copy(alpha = 0.55f),
            CircleShape
        )
    if (onClick != null) modifier = modifier.clickable { onClick() }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            option.person != null -> {
                val person = option.person
                Canvas(modifier = Modifier.fillMaxSize()) { drawPersonAvatar(person) }
            }
            option.kind == null -> {
                Text(
                    name.take(1).ifBlank { "ع" },
                    color = Color.White,
                    fontSize = (size.value * 0.44f).sp,
                    fontWeight = FontWeight.Black
                )
            }
            else -> DrawnIcon(option.kind, modifier = Modifier.size(size * 0.68f))
        }
        // Glassy top light so every avatar reads as a raised 3D medallion.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.16f),
                        0.42f to Color.Transparent
                    )
                )
        )
    }
}

@Composable
fun ProfileScreen(
    state: UiState,
    onSaveName: (String) -> Unit,
    onSelectAvatar: (String) -> Unit,
    onGoogleSignedIn: (String, String) -> Unit = { _, _ -> },
    onRequestSignOut: () -> Unit = {},
    onOpenPoints: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showAllAvatars by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }
    val signInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            val account = GoogleAuthManager.accountFromResult(result.data)
            signInError = null
            onGoogleSignedIn(account.displayName.orEmpty(), account.email.orEmpty())
        } catch (e: Throwable) {
            signInError = e.message ?: "ما تمش تسجيل الدخول، جرّب تاني"
        }
    }
    val name = resolvedProfileName(state)
    var nameInput by remember(state.settings.profileName) { mutableStateOf(name) }
    val prof = state.settings.userProfile
    val rewards = remember(state.data, state.sunnah, state.todayKey, state.settings.bonusXp) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, state.todayKey, state.settings.bonusXp)
    }
    val streak = remember(state.data, state.todayKey) {
        PrayerViewModel.prayedStreak(state.data, state.todayKey)
    }

    // One compact page at 100%; with enlarged font it scrolls instead of
    // squeezing the cards.
    val bigFont = state.settings.fontScalePercent > 100
    val profileScroll = rememberSessionScrollState("profile")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (bigFont) Modifier.verticalScroll(profileScroll) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Card3D(contentPadding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarCircle(
                    avatarId = state.settings.avatarId,
                    name = name,
                    size = 78.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (prof.signedIn) {
                            prof.email.ifBlank { prof.displayName }
                        } else {
                            "بتستخدم زاد من غير حساب جوجل"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        StatPill("نقاطي ♛ ${rewards.xp}") { onOpenPoints() }
                        StatPill("سلسلة الأيام $streak")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        Card3D(contentPadding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "اسمك",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "هناديك بيه في التحية: صباح الخير يا $name",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(30) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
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
                Spacer(modifier = Modifier.width(8.dp))
                GoldButton3D(
                    text = "حفظ",
                    modifier = Modifier.width(92.dp)
                ) { onSaveName(nameInput.trim()) }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        Card3D(contentPadding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "صورة الدائرة",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "تظهر في دائرة حسابك فوق الرئيسية",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            (if (showAllAvatars) AVATAR_OPTIONS else AVATAR_OPTIONS.take(10))
                .chunked(5).forEachIndexed { rowIndex, rowOptions ->
                if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowOptions.forEach { option ->
                        val isSelected = state.settings.avatarId == option.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            AvatarCircle(
                                avatarId = option.id,
                                name = name,
                                size = 52.dp,
                                selected = isSelected
                            ) { onSelectAvatar(option.id) }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                option.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) {
                                    SalawatiColors.Gold
                                } else {
                                    SalawatiColors.TextSecondary
                                },
                                maxLines = 1
                            )
                        }
                    }
                    // Keep the last, shorter row aligned with the grid above.
                    repeat(5 - rowOptions.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
            Spacer(modifier = Modifier.height(9.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SalawatiColors.Gold.copy(alpha = 0.12f))
                    .border(
                        1.dp, SalawatiColors.Gold.copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { showAllAvatars = !showAllAvatars }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (showAllAvatars) "عرض أقل ‹" else "عرض المزيد من الشخصيات ›",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.Gold
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Sign in / out box (v4.34): same Google flow as Settings,
        // data stays on the device either way.
        Card3D(contentPadding = 12.dp) {
            if (prof.signedIn) {
                Text(
                    "مسجل بحساب جوجل",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Text(
                    prof.email.ifBlank { prof.displayName },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(9.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFE05B5B), Color(0xFFB03030))
                            )
                        )
                        .clickable { onRequestSignOut() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "تسجيل الخروج",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
                Text(
                    "بيانات صلواتك هتفضل محفوظة على الجهاز وعلى حسابك.",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary,
                    modifier = Modifier.padding(top = 7.dp)
                )
            } else {
                Text(
                    "مش مسجل بحساب",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Text(
                    "سجل بحساب جوجل عشان نسختك الاحتياطية تتحفظ على حسابك.",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(9.dp))
                GoldButton3D(text = "تسجيل الدخول بحساب جوجل") {
                    signInError = null
                    signInLauncher.launch(GoogleAuthManager.signInIntent(context))
                }
                if (signInError != null) {
                    Text(
                        signInError!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF8A8A),
                        modifier = Modifier.padding(top = 7.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun StatPill(text: String, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .background(SalawatiColors.Gold.copy(alpha = 0.14f))
            .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = SalawatiColors.TextPrimary,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// People avatars: layered Canvas drawing (fractions of the circle size) with
// skin/cloth gradients, soft shadows and a top light for a real 3D feel.
// ---------------------------------------------------------------------------

private fun DrawScope.ovalF(cx: Float, cy: Float, rx: Float, ry: Float, brush: Brush) {
    val s = size.minDimension
    drawOval(
        brush = brush,
        topLeft = Offset((cx - rx) * s, (cy - ry) * s),
        size = Size(2f * rx * s, 2f * ry * s)
    )
}

private fun DrawScope.ovalF(cx: Float, cy: Float, rx: Float, ry: Float, color: Color) {
    val s = size.minDimension
    drawOval(
        color = color,
        topLeft = Offset((cx - rx) * s, (cy - ry) * s),
        size = Size(2f * rx * s, 2f * ry * s)
    )
}

private fun DrawScope.lineF(
    x1: Float, y1: Float, x2: Float, y2: Float,
    color: Color, widthF: Float
) {
    val s = size.minDimension
    drawLine(
        color = color,
        start = Offset(x1 * s, y1 * s),
        end = Offset(x2 * s, y2 * s),
        strokeWidth = widthF * s,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.arcF(
    cx: Float, cy: Float, rx: Float, ry: Float,
    startAngle: Float, sweepAngle: Float,
    color: Color, widthF: Float
) {
    val s = size.minDimension
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset((cx - rx) * s, (cy - ry) * s),
        size = Size(2f * rx * s, 2f * ry * s),
        style = Stroke(width = widthF * s, cap = StrokeCap.Round)
    )
}

private fun DrawScope.vGradF(light: Color, dark: Color, y0: Float, y1: Float): Brush {
    val s = size.minDimension
    return Brush.verticalGradient(listOf(light, dark), startY = y0 * s, endY = y1 * s)
}

private fun DrawScope.skinBrush(light: Color, mid: Color, shadow: Color): Brush {
    val s = size.minDimension
    return Brush.radialGradient(
        colors = listOf(light, mid, shadow),
        center = Offset(0.42f * s, 0.28f * s),
        radius = 0.46f * s
    )
}

/** Shoulders/clothing mass clipped by the avatar circle. */
private fun DrawScope.bust(light: Color, dark: Color) {
    ovalF(0.5f, 1.16f, 0.47f, 0.44f, vGradF(light, dark, 0.70f, 1.05f))
    // Side shading + a soft top sheen on the cloth.
    ovalF(0.16f, 0.95f, 0.20f, 0.30f, Color.Black.copy(alpha = 0.14f))
    ovalF(0.84f, 0.95f, 0.20f, 0.30f, Color.Black.copy(alpha = 0.14f))
    ovalF(0.5f, 0.76f, 0.30f, 0.07f, Color.White.copy(alpha = 0.16f))
}

private fun DrawScope.neck(mid: Color, shadow: Color) {
    val s = size.minDimension
    drawRoundRect(
        brush = vGradF(shadow, mid, 0.54f, 0.76f),
        topLeft = Offset(0.435f * s, 0.54f * s),
        size = Size(0.13f * s, 0.22f * s),
        cornerRadius = CornerRadius(0.05f * s, 0.05f * s)
    )
    // Shadow the chin casts on the neck.
    ovalF(0.5f, 0.62f, 0.075f, 0.045f, Color(0xFF7A4A28).copy(alpha = 0.35f))
}

private fun DrawScope.ears(mid: Color, shadow: Color) {
    ovalF(0.298f, 0.45f, 0.042f, 0.058f, mid)
    ovalF(0.702f, 0.45f, 0.042f, 0.058f, mid)
    ovalF(0.302f, 0.45f, 0.020f, 0.032f, shadow.copy(alpha = 0.55f))
    ovalF(0.698f, 0.45f, 0.020f, 0.032f, shadow.copy(alpha = 0.55f))
}

/** Face oval with radial skin gradient and a forehead highlight. */
private fun DrawScope.head(
    light: Color, mid: Color, shadow: Color,
    cx: Float = 0.5f, cy: Float = 0.42f, rx: Float = 0.205f, ry: Float = 0.235f
) {
    ovalF(cx, cy, rx, ry, skinBrush(light, mid, shadow))
    ovalF(cx - 0.07f, cy - 0.13f, 0.095f, 0.065f, Color.White.copy(alpha = 0.20f))
}

private fun DrawScope.faceFeatures(
    browColor: Color,
    lipColor: Color,
    eyeScale: Float = 1f,
    cheekAlpha: Float = 0.16f,
    lashes: Boolean = false,
    fullLips: Boolean = false,
    mouthY: Float = 0.545f
) {
    val ink = Color(0xFF2B1B12)
    // Brows
    arcF(0.425f, 0.392f, 0.044f, 0.030f, 195f, 150f, browColor, 0.020f)
    arcF(0.575f, 0.392f, 0.044f, 0.030f, 195f, 150f, browColor, 0.020f)
    // Eyes: white, iris, pupil, sparkle
    for (ex in listOf(0.425f, 0.575f)) {
        ovalF(ex, 0.435f, 0.031f * eyeScale, 0.037f * eyeScale, Color.White)
        ovalF(ex, 0.438f, 0.017f * eyeScale, 0.021f * eyeScale, Color(0xFF4A2C17))
        ovalF(ex, 0.438f, 0.009f * eyeScale, 0.012f * eyeScale, ink)
        ovalF(ex - 0.007f, 0.428f, 0.006f, 0.006f, Color.White)
        // Upper lid line
        arcF(ex, 0.435f, 0.032f * eyeScale, 0.038f * eyeScale, 185f, 170f, ink, 0.011f)
        if (lashes) {
            val dir = if (ex < 0.5f) -1f else 1f
            lineF(ex + dir * 0.026f, 0.414f, ex + dir * 0.042f, 0.400f, ink, 0.009f)
            lineF(ex + dir * 0.012f, 0.402f, ex + dir * 0.022f, 0.386f, ink, 0.009f)
        }
    }
    // Nose: soft shadow line + base
    lineF(0.502f, 0.462f, 0.494f, 0.512f, Color(0xFF9A5F36).copy(alpha = 0.55f), 0.013f)
    arcF(0.5f, 0.508f, 0.026f, 0.016f, 25f, 130f, Color(0xFF9A5F36).copy(alpha = 0.5f), 0.010f)
    // Cheeks
    ovalF(0.372f, 0.512f, 0.038f, 0.026f, Color(0xFFF28BA8).copy(alpha = cheekAlpha))
    ovalF(0.628f, 0.512f, 0.038f, 0.026f, Color(0xFFF28BA8).copy(alpha = cheekAlpha))
    // Mouth
    if (fullLips) {
        ovalF(0.5f, mouthY + 0.012f, 0.040f, 0.020f, lipColor)
        arcF(0.5f, mouthY - 0.006f, 0.042f, 0.026f, 25f, 130f, lipColor.copy(alpha = 0.85f), 0.014f)
        ovalF(0.5f, mouthY + 0.016f, 0.020f, 0.008f, Color.White.copy(alpha = 0.35f))
    } else {
        arcF(0.5f, mouthY - 0.012f, 0.048f, 0.034f, 25f, 130f, lipColor, 0.017f)
    }
}

private fun DrawScope.drawPersonAvatar(person: PersonAvatar) {
    when (person) {
        PersonAvatar.MAN -> {
            val skinL = Color(0xFFF3C294); val skinM = Color(0xFFE0A26E); val skinS = Color(0xFFB97A4A)
            val hair = Color(0xFF2E1D12); val hairLight = Color(0xFF4A2F1B)
            bust(Color(0xFFFFF6DC), Color(0xFFDCC08A)) // cream thobe
            // Gold placket + buttons
            lineF(0.5f, 0.75f, 0.5f, 1.0f, Color(0xFFB98A2E).copy(alpha = 0.8f), 0.014f)
            ovalF(0.5f, 0.80f, 0.013f, 0.013f, Color(0xFF8A6414))
            ovalF(0.5f, 0.88f, 0.013f, 0.013f, Color(0xFF8A6414))
            neck(skinM, skinS)
            ears(skinM, skinS)
            // Hair mass behind, beard, then the face leaves both as crescents.
            ovalF(0.5f, 0.375f, 0.228f, 0.252f, vGradF(hairLight, hair, 0.12f, 0.62f))
            ovalF(0.5f, 0.55f, 0.202f, 0.190f, vGradF(hairLight, Color(0xFF1D1108), 0.40f, 0.75f))
            head(skinL, skinM, skinS, cy = 0.415f, rx = 0.190f, ry = 0.218f)
            // Hair cap band + sheen
            arcF(0.5f, 0.405f, 0.198f, 0.222f, 178f, 184f, hair, 0.082f)
            arcF(0.5f, 0.385f, 0.175f, 0.200f, 205f, 110f, Color.White.copy(alpha = 0.20f), 0.030f)
            faceFeatures(browColor = hair, lipColor = Color(0xFF8A4B34), mouthY = 0.552f)
            // Moustache over the smile
            arcF(0.468f, 0.532f, 0.036f, 0.020f, 15f, 150f, hair, 0.026f)
            arcF(0.532f, 0.532f, 0.036f, 0.020f, 15f, 150f, hair, 0.026f)
            // Beard texture strokes
            arcF(0.5f, 0.565f, 0.165f, 0.150f, 35f, 110f, Color.White.copy(alpha = 0.10f), 0.020f)
            arcF(0.5f, 0.585f, 0.130f, 0.115f, 40f, 100f, Color.Black.copy(alpha = 0.22f), 0.018f)
        }

        PersonAvatar.WOMAN -> {
            val skinL = Color(0xFFF8D3AC); val skinM = Color(0xFFF0BC8C); val skinS = Color(0xFFCE9160)
            val hijabL = Color(0xFF3E9AA8); val hijabD = Color(0xFF14505E)
            bust(Color(0xFF5B4A8A), Color(0xFF33255E))
            // Hijab drape over the shoulders, then the head wrap.
            ovalF(0.5f, 0.82f, 0.35f, 0.40f, vGradF(hijabL, hijabD, 0.48f, 1.05f))
            ovalF(0.5f, 0.43f, 0.288f, 0.328f, skinBrush(hijabL, Color(0xFF22707E), hijabD))
            // Drape folds
            arcF(0.5f, 0.80f, 0.27f, 0.30f, 35f, 110f, Color.Black.copy(alpha = 0.18f), 0.022f)
            arcF(0.5f, 0.80f, 0.20f, 0.23f, 40f, 100f, Color.White.copy(alpha = 0.14f), 0.018f)
            // Face opening with a gold trim ring
            head(skinL, skinM, skinS, cy = 0.43f, rx = 0.190f, ry = 0.222f)
            arcF(0.5f, 0.43f, 0.202f, 0.234f, 0f, 360f, SalawatiColors.Gold.copy(alpha = 0.85f), 0.013f)
            // Cream undercap band across the forehead
            arcF(0.5f, 0.43f, 0.188f, 0.220f, 183f, 174f, Color(0xFFFFF3D6), 0.042f)
            arcF(0.5f, 0.43f, 0.188f, 0.220f, 200f, 90f, Color.White.copy(alpha = 0.35f), 0.016f)
            faceFeatures(
                browColor = Color(0xFF5A3A22), lipColor = Color(0xFFC95D72),
                cheekAlpha = 0.30f, lashes = true, fullLips = true, mouthY = 0.555f
            )
            // Gold brooch on the drape
            ovalF(0.665f, 0.735f, 0.030f, 0.030f, SalawatiColors.Gold)
            ovalF(0.665f, 0.735f, 0.016f, 0.016f, Color(0xFFB03A5B))
            ovalF(0.655f, 0.725f, 0.008f, 0.008f, Color.White.copy(alpha = 0.8f))
        }

        PersonAvatar.YOUTH -> {
            val skinL = Color(0xFFF0BE8E); val skinM = Color(0xFFDE9E64); val skinS = Color(0xFFB4743E)
            val hair = Color(0xFF1E140C); val hairLight = Color(0xFF3D2716)
            bust(Color(0xFF3E8FE0), Color(0xFF1B4F9C)) // blue hoodie
            // Hood resting behind the neck
            arcF(0.5f, 0.66f, 0.205f, 0.165f, 5f, 170f, Color(0xFF17457F), 0.075f)
            neck(skinM, skinS)
            ears(skinM, skinS)
            head(skinL, skinM, skinS)
            // Swept fringe hair
            val s = size.minDimension
            val fringe = Path().apply {
                moveTo(0.292f * s, 0.42f * s)
                quadraticTo(0.285f * s, 0.155f * s, 0.52f * s, 0.150f * s)
                quadraticTo(0.725f * s, 0.160f * s, 0.708f * s, 0.40f * s)
                quadraticTo(0.615f * s, 0.295f * s, 0.50f * s, 0.332f * s)
                quadraticTo(0.385f * s, 0.295f * s, 0.292f * s, 0.42f * s)
                close()
            }
            drawPath(fringe, brush = vGradF(hairLight, hair, 0.14f, 0.42f))
            arcF(0.5f, 0.30f, 0.185f, 0.145f, 200f, 105f, Color.White.copy(alpha = 0.22f), 0.028f)
            faceFeatures(
                browColor = hair, lipColor = Color(0xFF9A5138),
                eyeScale = 1.08f, cheekAlpha = 0.20f, mouthY = 0.552f
            )
            // Freckles
            for ((fx, fy) in listOf(0.40f to 0.50f, 0.44f to 0.515f, 0.56f to 0.515f, 0.60f to 0.50f)) {
                ovalF(fx, fy, 0.007f, 0.007f, Color(0xFF9A5F36).copy(alpha = 0.5f))
            }
            // Hoodie drawstrings + pocket
            lineF(0.462f, 0.755f, 0.452f, 0.875f, Color.White.copy(alpha = 0.9f), 0.015f)
            lineF(0.538f, 0.755f, 0.548f, 0.875f, Color.White.copy(alpha = 0.9f), 0.015f)
            ovalF(0.452f, 0.885f, 0.012f, 0.012f, SalawatiColors.Gold)
            ovalF(0.548f, 0.885f, 0.012f, 0.012f, SalawatiColors.Gold)
            arcF(0.5f, 1.02f, 0.20f, 0.13f, 195f, 150f, Color.Black.copy(alpha = 0.20f), 0.020f)
        }

        PersonAvatar.GIRL -> {
            val skinL = Color(0xFFFBDCB8); val skinM = Color(0xFFF4C491); val skinS = Color(0xFFD69C66)
            val hijabL = Color(0xFFF6B8CE); val hijabD = Color(0xFFD96C9B)
            bust(Color(0xFF7FC8A9), Color(0xFF3E8A6B))
            ovalF(0.5f, 0.82f, 0.35f, 0.40f, vGradF(hijabL, hijabD, 0.48f, 1.05f))
            ovalF(0.5f, 0.43f, 0.288f, 0.328f, skinBrush(hijabL, Color(0xFFEE93B4), hijabD))
            arcF(0.5f, 0.80f, 0.27f, 0.30f, 35f, 110f, Color(0xFFA83E6E).copy(alpha = 0.22f), 0.022f)
            arcF(0.5f, 0.80f, 0.20f, 0.23f, 40f, 100f, Color.White.copy(alpha = 0.22f), 0.018f)
            // Rounder, younger face
            head(skinL, skinM, skinS, cy = 0.435f, rx = 0.198f, ry = 0.218f)
            arcF(0.5f, 0.435f, 0.210f, 0.230f, 0f, 360f, Color.White.copy(alpha = 0.75f), 0.012f)
            // White undercap band with lace dots
            arcF(0.5f, 0.435f, 0.196f, 0.216f, 183f, 174f, Color.White, 0.040f)
            for (dx in listOf(-0.13f, -0.065f, 0f, 0.065f, 0.13f)) {
                ovalF(0.5f + dx, 0.245f + kotlin.math.abs(dx) * 0.28f, 0.010f, 0.010f,
                    Color(0xFFEE93B4).copy(alpha = 0.8f))
            }
            faceFeatures(
                browColor = Color(0xFF6B4426), lipColor = Color(0xFFD96C8A),
                eyeScale = 1.28f, cheekAlpha = 0.42f, lashes = true, mouthY = 0.560f
            )
            // Flower pin on the hijab
            val px = 0.715f; val py = 0.295f
            for ((ox, oy) in listOf(0f to -0.034f, 0.032f to -0.011f, 0.020f to 0.028f, -0.020f to 0.028f, -0.032f to -0.011f)) {
                ovalF(px + ox, py + oy, 0.021f, 0.021f, Color.White)
            }
            ovalF(px, py, 0.017f, 0.017f, SalawatiColors.Gold)
            ovalF(px - 0.006f, py - 0.006f, 0.006f, 0.006f, Color.White.copy(alpha = 0.85f))
        }

        PersonAvatar.ELDER -> {
            val skinL = Color(0xFFF0C08E); val skinM = Color(0xFFDE9E64); val skinS = Color(0xFFAE703E)
            val whiteL = Color(0xFFFBF8EF); val whiteD = Color(0xFFB4B9C6)
            bust(Color(0xFF9A7A52), Color(0xFF5C4630)) // brown galabeya
            lineF(0.5f, 0.78f, 0.5f, 1.0f, Color(0xFF3E2E1E).copy(alpha = 0.7f), 0.014f)
            neck(skinM, skinS)
            ears(skinM, skinS)
            // White side hair + long white beard over the chest
            ovalF(0.305f, 0.40f, 0.052f, 0.115f, vGradF(whiteL, whiteD, 0.28f, 0.52f))
            ovalF(0.695f, 0.40f, 0.052f, 0.115f, vGradF(whiteL, whiteD, 0.28f, 0.52f))
            ovalF(0.5f, 0.605f, 0.208f, 0.245f, vGradF(whiteL, whiteD, 0.40f, 0.86f))
            head(skinL, skinM, skinS, cy = 0.41f, rx = 0.186f, ry = 0.212f)
            // Prayer cap (taqiyah) with a gold band
            val s = size.minDimension
            drawArc(
                brush = vGradF(Color(0xFFFFF6DC), Color(0xFFE3CD96), 0.13f, 0.36f),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(0.295f * s, 0.135f * s),
                size = Size(0.41f * s, 0.40f * s)
            )
            arcF(0.5f, 0.335f, 0.205f, 0.200f, 180f, 180f, SalawatiColors.GoldDeep, 0.034f)
            arcF(0.5f, 0.325f, 0.180f, 0.175f, 205f, 100f, Color.White.copy(alpha = 0.45f), 0.024f)
            for (dx in listOf(-0.12f, -0.06f, 0f, 0.06f, 0.12f)) {
                ovalF(0.5f + dx, 0.175f + kotlin.math.abs(dx) * 0.55f, 0.009f, 0.009f,
                    SalawatiColors.GoldDeep.copy(alpha = 0.8f))
            }
            // Forehead lines + white brows
            arcF(0.5f, 0.375f, 0.105f, 0.045f, 200f, 140f, Color(0xFF9A5F36).copy(alpha = 0.35f), 0.010f)
            faceFeatures(
                browColor = Color(0xFFEDEAE0), lipColor = Color(0xFF8A4B34),
                eyeScale = 0.95f, cheekAlpha = 0.10f, mouthY = 0.552f
            )
            // White moustache + beard strands
            arcF(0.468f, 0.532f, 0.037f, 0.021f, 15f, 150f, whiteL, 0.028f)
            arcF(0.532f, 0.532f, 0.037f, 0.021f, 15f, 150f, whiteL, 0.028f)
            arcF(0.5f, 0.60f, 0.160f, 0.190f, 40f, 100f, Color(0xFF8E95A6).copy(alpha = 0.35f), 0.018f)
            arcF(0.5f, 0.63f, 0.115f, 0.150f, 45f, 90f, Color.White.copy(alpha = 0.55f), 0.016f)
            // Glasses: gold-brown rims, bridge and temples
            val rim = Color(0xFF6B4A1E)
            arcF(0.425f, 0.435f, 0.064f, 0.064f, 0f, 360f, rim, 0.016f)
            arcF(0.575f, 0.435f, 0.064f, 0.064f, 0f, 360f, rim, 0.016f)
            lineF(0.489f, 0.428f, 0.511f, 0.428f, rim, 0.014f)
            lineF(0.361f, 0.428f, 0.305f, 0.418f, rim, 0.012f)
            lineF(0.639f, 0.428f, 0.695f, 0.418f, rim, 0.012f)
            // Lens glint
            lineF(0.395f, 0.462f, 0.435f, 0.408f, Color.White.copy(alpha = 0.35f), 0.014f)
            lineF(0.545f, 0.462f, 0.585f, 0.408f, Color.White.copy(alpha = 0.35f), 0.014f)
        }

        PersonAvatar.BOY -> {
            val skinL = Color(0xFFFBD9AE); val skinM = Color(0xFFF2BE86); val skinS = Color(0xFFD69C66)
            val hair = Color(0xFF3A2413); val hairLight = Color(0xFF5C3B20)
            bust(Color(0xFF3ED598), Color(0xFF1E8A5F))
            neck(skinM, skinS)
            ears(skinM, skinS)
            head(skinL, skinM, skinS, cy = 0.44f, rx = 0.205f, ry = 0.215f)
            arcF(0.5f, 0.43f, 0.212f, 0.222f, 178f, 184f, hair, 0.088f)
            arcF(0.5f, 0.405f, 0.185f, 0.195f, 205f, 110f, Color.White.copy(alpha = 0.22f), 0.030f)
            faceFeatures(
                browColor = hair, lipColor = Color(0xFFB05A44),
                eyeScale = 1.3f, cheekAlpha = 0.45f, mouthY = 0.565f
            )
            ovalF(0.5f, 0.80f, 0.045f, 0.045f, SalawatiColors.Gold)
            ovalF(0.515f, 0.79f, 0.038f, 0.038f, Color(0xFF2AA876))
        }

        PersonAvatar.IMAM -> {
            val skinL = Color(0xFFF3C294); val skinM = Color(0xFFE0A26E); val skinS = Color(0xFFB97A4A)
            val hair = Color(0xFF241610); val hairLight = Color(0xFF40301F)
            bust(Color(0xFF173B2A), Color(0xFF0A2016))
            lineF(0.5f, 0.74f, 0.5f, 1.0f, SalawatiColors.Gold.copy(alpha = 0.85f), 0.016f)
            neck(skinM, skinS)
            ears(skinM, skinS)
            ovalF(0.5f, 0.55f, 0.205f, 0.195f, vGradF(hairLight, Color(0xFF140B05), 0.40f, 0.75f))
            head(skinL, skinM, skinS, cy = 0.415f, rx = 0.190f, ry = 0.218f)
            val s = size.minDimension
            drawArc(
                brush = vGradF(Color.White, Color(0xFFD8DEEA), 0.10f, 0.34f),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(0.275f * s, 0.105f * s),
                size = Size(0.45f * s, 0.42f * s)
            )
            arcF(0.5f, 0.315f, 0.225f, 0.210f, 180f, 180f, SalawatiColors.GoldDeep, 0.030f)
            ovalF(0.5f, 0.165f, 0.028f, 0.028f, SalawatiColors.Gold)
            ovalF(0.510f, 0.158f, 0.023f, 0.023f, Color(0xFFF4F6FB))
            faceFeatures(browColor = hair, lipColor = Color(0xFF8A4B34), mouthY = 0.552f)
            arcF(0.468f, 0.532f, 0.036f, 0.020f, 15f, 150f, hair, 0.026f)
            arcF(0.532f, 0.532f, 0.036f, 0.020f, 15f, 150f, hair, 0.026f)
        }

        PersonAvatar.WOMAN2 -> {
            val skinL = Color(0xFFF8D3AC); val skinM = Color(0xFFF0BC8C); val skinS = Color(0xFFCE9160)
            val hijabL = Color(0xFF8A5FBF); val hijabD = Color(0xFF4A2E7A)
            bust(Color(0xFF2E2A6E), Color(0xFF181445))
            ovalF(0.5f, 0.82f, 0.35f, 0.40f, vGradF(hijabL, hijabD, 0.48f, 1.05f))
            ovalF(0.5f, 0.43f, 0.288f, 0.328f, skinBrush(hijabL, Color(0xFF6B45A8), hijabD))
            arcF(0.5f, 0.80f, 0.27f, 0.30f, 35f, 110f, Color.Black.copy(alpha = 0.18f), 0.022f)
            arcF(0.5f, 0.80f, 0.20f, 0.23f, 40f, 100f, Color.White.copy(alpha = 0.16f), 0.018f)
            for ((dx, dy) in listOf(-0.20f to 0.72f, 0.20f to 0.72f, -0.13f to 0.86f, 0.13f to 0.86f)) {
                ovalF(0.5f + dx, dy, 0.012f, 0.012f, SalawatiColors.Gold.copy(alpha = 0.85f))
            }
            head(skinL, skinM, skinS, cy = 0.43f, rx = 0.190f, ry = 0.222f)
            arcF(0.5f, 0.43f, 0.202f, 0.234f, 0f, 360f, SalawatiColors.Gold.copy(alpha = 0.85f), 0.013f)
            arcF(0.5f, 0.43f, 0.188f, 0.220f, 183f, 174f, Color(0xFF2E1A52), 0.040f)
            faceFeatures(
                browColor = Color(0xFF4A2C17), lipColor = Color(0xFFB84A68),
                cheekAlpha = 0.32f, lashes = true, fullLips = true, mouthY = 0.555f
            )
            ovalF(0.665f, 0.735f, 0.028f, 0.028f, SalawatiColors.Gold)
            ovalF(0.665f, 0.735f, 0.014f, 0.014f, Color(0xFF6B45A8))
        }

        PersonAvatar.MAN2 -> {
            val skinL = Color(0xFFF0BE8E); val skinM = Color(0xFFDE9E64); val skinS = Color(0xFFB4743E)
            val hair = Color(0xFF2E1D12)
            bust(Color(0xFF7A4A22), Color(0xFF4A2C12))
            lineF(0.5f, 0.75f, 0.5f, 1.0f, SalawatiColors.Gold.copy(alpha = 0.8f), 0.014f)
            neck(skinM, skinS)
            ears(skinM, skinS)
            ovalF(0.5f, 0.55f, 0.200f, 0.185f, vGradF(Color(0xFF4A2F1B), Color(0xFF1D1108), 0.40f, 0.75f))
            head(skinL, skinM, skinS, cy = 0.42f, rx = 0.190f, ry = 0.215f)
            // Wrapped white turban: stacked bands over the head.
            ovalF(0.5f, 0.30f, 0.250f, 0.150f, vGradF(Color.White, Color(0xFFC9D2E4), 0.15f, 0.45f))
            arcF(0.5f, 0.33f, 0.245f, 0.145f, 180f, 180f, Color(0xFF9AA8C2).copy(alpha = 0.7f), 0.020f)
            arcF(0.5f, 0.27f, 0.230f, 0.130f, 185f, 170f, Color(0xFF9AA8C2).copy(alpha = 0.55f), 0.018f)
            arcF(0.5f, 0.355f, 0.248f, 0.148f, 8f, 164f, SalawatiColors.GoldDeep, 0.022f)
            ovalF(0.5f, 0.205f, 0.026f, 0.026f, Color(0xFFB03A5B))
            ovalF(0.492f, 0.197f, 0.009f, 0.009f, Color.White.copy(alpha = 0.85f))
            faceFeatures(browColor = hair, lipColor = Color(0xFF8A4B34), mouthY = 0.555f)
            arcF(0.468f, 0.535f, 0.036f, 0.020f, 15f, 150f, hair, 0.026f)
            arcF(0.532f, 0.535f, 0.036f, 0.020f, 15f, 150f, hair, 0.026f)
        }
    }
}
