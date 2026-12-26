package com.salawati.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.salawati.app.model.PrayerStatus

object SalawatiColors {
    val BgTop = Color(0xFF0E1D24)
    val BgBottom = Color(0xFF14272F)
    val NavBg = Color(0xFF0B171D)
    val SheetBg = Color(0xFF17303A)
    val HeatLabelBg = Color(0xFF1A3A45)

    val TextPrimary = Color(0xFFEEF3F2)
    val TextSecondary = Color(0xFF93A8A8)
    val TextMuted = Color(0xFFCFDCDC)
    val TextDim = Color(0xFF5F7476)
    val NavInactive = Color(0xFF6F8587)
    val HeatDay = Color(0xFF7B9091)
    val Gold = Color(0xFFE6D3A3)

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

    val NoneGray = Color(0xFF5D6E73)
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

    fun parseHex(hex: String, fallback: Color = Color(0xFF3AA596)): Color {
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
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
