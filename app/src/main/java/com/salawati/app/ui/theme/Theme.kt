package com.salawati.app.ui.theme

import android.content.Context
import android.util.Base64
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.salawati.app.model.PrayerStatus
import java.io.File

/**
 * «زاد» royal identity: deep royal navy backgrounds, royal-blue gradient
 * cards, luxurious gold for actions/headings, light gold accents and warm
 * white body text. The object keeps its historical name so every screen
 * picks up the new identity without touching business logic.
 */
object SalawatiColors {
    val BgTop = Color(0xFF0A1B3D)
    val BgBottom = Color(0xFF040B1E)
    val NavBg = Color(0xFF071331)
    val SheetBg = Color(0xFF10234D)
    val HeatLabelBg = Color(0xFF1B3570)

    val TextPrimary = Color(0xFFFFF8E7)
    val TextSecondary = Color(0xFFB9C8E8)
    val TextMuted = Color(0xFFDCE6F7)
    val TextDim = Color(0xFF8498C4)
    val NavInactive = Color(0xFF9DB0D4)
    val HeatDay = Color(0xFF9DB0D4)
    val Gold = Color(0xFFF5D67B)
    val GoldLight = Color(0xFFFFECB3)
    val GoldDeep = Color(0xFFD9A93F)
    val GoldDark = Color(0xFFA9781A)
    val NavyCardTop = Color(0xFF24468C)
    val NavyCardMid = Color(0xFF142E63)
    val NavyCardBottom = Color(0xFF081A3E)
    val GlowBlue = Color(0xFF3D7BFF)
    val GlowBlueLight = Color(0xFF8FBAFF)

    val CardBg = Color.White.copy(alpha = 0.06f)
    val CardBgSubtle = Color.White.copy(alpha = 0.04f)
    val CardBorder = Color.White.copy(alpha = 0.10f)
    val CardBorderSoft = Color.White.copy(alpha = 0.08f)
    val DividerSoft = Color.White.copy(alpha = 0.06f)
    val TrackBg = Color.White.copy(alpha = 0.10f)
    val BarBg = Color.White.copy(alpha = 0.08f)
    val OverlayDim = Color(0xFF02061A).copy(alpha = 0.68f)

    val Jamaa = Color(0xFF4CB58F)
    val JamaaText = Color(0xFF7AD9B2)
    val JamaaBg = Jamaa.copy(alpha = 0.18f)

    val Alone = Color(0xFFE8B44F)
    val AloneText = Color(0xFFF0C56D)
    val AloneBg = Alone.copy(alpha = 0.18f)
    val AloneDarkText = Color(0xFF2A2208)

    val Missed = Color(0xFFE06C70)
    val MissedText = Color(0xFFEE8A8D)
    val MissedBg = Missed.copy(alpha = 0.18f)

    val NoneGray = Color(0xFF647CAE)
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

/** Decodes the embedded Noto Kufi Arabic subset to cache once per install. */
private fun zadFontFamily(context: Context): FontFamily {
    return try {
        fun fontFile(name: String, data: String): File {
            val file = File(context.cacheDir, name)
            if (!file.exists() || file.length() == 0L) {
                file.writeBytes(Base64.decode(data.filter { !it.isWhitespace() }, Base64.DEFAULT))
            }
            return file
        }
        FontFamily(
            Font(fontFile("zad-kufi-regular.ttf", ZadFontData.REGULAR), FontWeight.Normal),
            Font(fontFile("zad-kufi-regular.ttf", ZadFontData.REGULAR), FontWeight.Medium),
            Font(fontFile("zad-kufi-bold.ttf", ZadFontData.BOLD), FontWeight.Bold),
            Font(fontFile("zad-kufi-bold.ttf", ZadFontData.BOLD), FontWeight.ExtraBold),
            Font(fontFile("zad-kufi-bold.ttf", ZadFontData.BOLD), FontWeight.Black)
        )
    } catch (_: Throwable) {
        FontFamily.SansSerif
    }
}

@Composable
fun SalawatiTheme(
    accentColor: Color,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val family = remember(context) { zadFontFamily(context) }
    val scheme = darkColorScheme(
        primary = accentColor,
        secondary = SalawatiColors.Gold,
        background = SalawatiColors.BgTop,
        surface = SalawatiColors.SheetBg,
        onPrimary = Color(0xFF2A1E03),
        onBackground = SalawatiColors.TextPrimary,
        onSurface = SalawatiColors.TextPrimary
    )
    fun style(weight: FontWeight, size: Int, line: Int = (size * 1.45f).toInt()) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp
    )
    val typography = Typography(
        headlineLarge = style(FontWeight.Black, 30),
        headlineMedium = style(FontWeight.Black, 25),
        titleLarge = style(FontWeight.ExtraBold, 21),
        titleMedium = style(FontWeight.ExtraBold, 17),
        bodyLarge = style(FontWeight.Bold, 16, 26),
        bodyMedium = style(FontWeight.Bold, 14, 23),
        bodySmall = style(FontWeight.Bold, 12, 19),
        labelLarge = style(FontWeight.ExtraBold, 14)
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = typography
    ) {
        // Bare Text() calls inherit the Zad font family from here.
        CompositionLocalProvider(
            LocalTextStyle provides TextStyle(
                fontFamily = family,
                color = SalawatiColors.TextPrimary
            ),
            content = content
        )
    }
}
