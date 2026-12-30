package com.salawati.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.salawati.app.model.PrayerStatus

object SalawatiColors {
    val BgTop = Color(0xFF0B1A38)
    val BgBottom = Color(0xFF060F22)
    val NavBg = Color(0xFF081630)
    val SheetBg = Color(0xFF122650)
    val HeatLabelBg = Color(0xFF1A3266)

    val TextPrimary = Color(0xFFF6F2E4)
    val TextSecondary = Color(0xFFA9BCE0)
    val TextMuted = Color(0xFFD6DFF2)
    val TextDim = Color(0xFF7D97C9)
    val NavInactive = Color(0xFF93A7C9)
    val HeatDay = Color(0xFF93A7C9)
    val Gold = Color(0xFFF3D27A)
    val GoldDeep = Color(0xFFD9A93F)
    val GoldDark = Color(0xFFB9821E)
    val NavyCardTop = Color(0xFF213C78)
    val NavyCardBottom = Color(0xFF0A1838)
    val GlowBlue = Color(0xFF2F7BFF)
    val GlowBlueLight = Color(0xFF7DB3FF)

    val CardBg = Color.White.copy(alpha = 0.06f)
    val CardBgSubtle = Color.White.copy(alpha = 0.04f)
    val CardBorder = Color.White.copy(alpha = 0.10f)
    val CardBorderSoft = Color.White.copy(alpha = 0.08f)
    val DividerSoft = Color.White.copy(alpha = 0.06f)
    val TrackBg = Color.White.copy(alpha = 0.10f)
    val BarBg = Color.White.copy(alpha = 0.08f)
    val OverlayDim = Color(0xFF050C0F).copy(alpha = 0.65f)

    val Jamaa = Color(0xFF4CB58F)
    val JamaaText = Color(0xFF6FD1AA)
    val JamaaBg = Jamaa.copy(alpha = 0.18f)

    val Alone = Color(0xFFE8B44F)
    val AloneText = Color(0xFFF0C56D)
    val AloneBg = Alone.copy(alpha = 0.18f)
    val AloneDarkText = Color(0xFF2A2208)

    val Missed = Color(0xFFE06C70)
    val MissedText = Color(0xFFEE8A8D)
    val MissedBg = Missed.copy(alpha = 0.18f)

    val NoneGray = Color(0xFF5F76A8)
    val HeatEmpty = Color.White.copy(alpha = 0.07f)

    fun statusColor(status: PrayerStatus): Color = when (status) {
        PrayerStatus.JAMAA -> Jamaa
        PrayerStatus.ALONE -> Alone
        PrayerStatus.MISSED -> Missed
        PrayerStatus.NONE -> NoneGray
    }

    fun statusTextColor(status: PrayerStatus): Color = when (status) {
        PrayerStatus.JAMAA -> JamaaText
        PrayerStatus.ALONE -> AloneText
        PrayerStatus.MISSED -> MissedText
        PrayerStatus.NONE -> TextSecondary
    }

    fun statusCardBg(status: PrayerStatus): Color = when (status) {
        PrayerStatus.JAMAA -> JamaaBg
        PrayerStatus.ALONE -> AloneBg
        PrayerStatus.MISSED -> MissedBg
        PrayerStatus.NONE -> CardBg
    }

    fun parseHex(hex: String, fallback: Color = Color(0xFFD9A93F)): Color {
        return try {
            val clean = hex.removePrefix("#")
            val value = clean.toLong(16)
            when (clean.length) {
                6 -> Color(0xFF000000 or value)
                8 -> Color(value)
                else -> fallback
            }
        } catch (_: Throwable) {
            fallback
        }
    }
}

@Composable
fun SalawatiTheme(
    accentColor: Color,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = accentColor,
        background = SalawatiColors.BgTop,
        surface = SalawatiColors.SheetBg,
        onPrimary = Color.White,
        onBackground = SalawatiColors.TextPrimary,
        onSurface = SalawatiColors.TextPrimary
    )
    val heavy = FontFamily.SansSerif
    val typography = Typography(
        headlineLarge = TextStyle(fontFamily = heavy, fontWeight = FontWeight.Black, fontSize = 30.sp),
        headlineMedium = TextStyle(fontFamily = heavy, fontWeight = FontWeight.Black, fontSize = 25.sp),
        titleLarge = TextStyle(fontFamily = heavy, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp),
        titleMedium = TextStyle(fontFamily = heavy, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp),
        bodyLarge = TextStyle(fontFamily = heavy, fontWeight = FontWeight.Bold, fontSize = 16.sp),
        bodyMedium = TextStyle(fontFamily = heavy, fontWeight = FontWeight.Bold, fontSize = 14.sp),
        bodySmall = TextStyle(fontFamily = heavy, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        labelLarge = TextStyle(fontFamily = heavy, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        content = content
    )
}
