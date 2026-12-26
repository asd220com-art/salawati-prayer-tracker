package com.salawati.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus

object AppIcons {
    private fun strokeIcon(name: String, paths: List<String>, strokeWidth: Float = 1.8f): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        paths.forEach { d ->
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    private fun fillIcon(name: String, paths: List<String>): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        paths.forEach { d ->
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = SolidColor(Color.White)
            )
        }
        return builder.build()
    }

    val Fajr: ImageVector by lazy {
        strokeIcon("Fajr", listOf("M20 14.5A8 8 0 019.5 4 8 8 0 1020 14.5z"))
    }

    val Dhuhr: ImageVector by lazy {
        strokeIcon(
            "Dhuhr",
            listOf(
                "M12 7.5a4.5 4.5 0 100 9 4.5 4.5 0 000-9z",
                "M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M4.9 19.1l1.8-1.8M17.3 6.7l1.8-1.8"
            )
        )
    }

    val Asr: ImageVector by lazy {
        strokeIcon(
            "Asr",
            listOf(
                "M12 7a5 5 0 100 10 5 5 0 000-10z",
                "M12 3v0.5M12 20.5v0.5M3 12h0.5M20.5 12h0.5M5.6 5.6l0.4 0.4M18 18l0.4 0.4M5.6 18.4l0.4-0.4M18 6l0.4-0.4"
            )
        )
    }

    val Maghrib: ImageVector by lazy {
        strokeIcon("Maghrib", listOf("M5 15a7 7 0 0114 0M3 15h18M6 18.5h12M9 22h6"))
    }

    val Isha: ImageVector by lazy {
        strokeIcon("Isha", listOf("M19 14.5A7.5 7.5 0 019.5 5a7.5 7.5 0 109.5 9.5zM17 3v4M15 5h4"))
    }

    val Group: ImageVector by lazy {
        fillIcon(
            "Group",
            listOf(
                "M12 3.4a2.6 2.6 0 100 5.2 2.6 2.6 0 000-5.2z",
                "M5.5 5.8a2.2 2.2 0 100 4.4 2.2 2.2 0 000-4.4z",
                "M18.5 5.8a2.2 2.2 0 100 4.4 2.2 2.2 0 000-4.4z",
                "M8.5 11.5h7a1.5 1.5 0 011.5 1.5v4.5h-2V22h-6v-4.5h-2V13a1.5 1.5 0 011.5-1.5zM2 12h5l-1 2v3H4v3H2zm15 0h5v8h-2v-3h-2v-3z"
            )
        )
    }

    val One: ImageVector by lazy {
        fillIcon(
            "One",
            listOf(
                "M12 2.5a3 3 0 100 6 3 3 0 000-6z",
                "M8.5 10h7a1.5 1.5 0 011.5 1.5V17h-2.5v5h-5v-5H7v-5.5A1.5 1.5 0 018.5 10z"
            )
        )
    }

    val Miss: ImageVector by lazy {
        fillIcon(
            "Miss",
            listOf("M12 2a10 10 0 100 20 10 10 0 000-20zm4.5 12.9l-1.4 1.4L12 13.4l-3.1 2.9-1.4-1.4L10.6 12 7.5 9l1.4-1.4L12 10.6l3.1-3 1.4 1.4-3.1 3z")
        )
    }

    val None: ImageVector by lazy {
        fillIcon(
            "None",
            listOf("M12 3a9 9 0 100 18 9 9 0 000-18zm0 2a7 7 0 110 14 7 7 0 010-14z")
        )
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check", listOf("M5 13l4.5 4.5L19 7"), strokeWidth = 2.6f)
    }

    val Star: ImageVector by lazy {
        fillIcon(
            "Star",
            listOf("M12 2l2.9 6.26L22 9.27l-5 4.87L18.18 22 12 18.56 5.82 22 7 14.14l-5-4.87 7.1-1.01z")
        )
    }

    val Trophy: ImageVector by lazy {
        fillIcon(
            "Trophy",
            listOf("M19 5h-2V3H7v2H5c-1.1 0-2 .9-2 2v1c0 2.55 1.92 4.63 4.39 4.94A5.01 5.01 0 0011 15.9V19H7v2h10v-2h-4v-3.1a5.01 5.01 0 003.61-2.96C19.08 12.63 21 10.55 21 8V7c0-1.1-.9-2-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8zm14 0c0 1.3-.84 2.4-2 2.82V7h2v1z")
        )
    }

    val Person: ImageVector by lazy {
        fillIcon(
            "Person",
            listOf("M12 4a4 4 0 100 8 4 4 0 000-8zm0 10c-4.42 0-8 1.79-8 4v2h16v-2c0-2.21-3.58-4-8-4z")
        )
    }

    val Cloud: ImageVector by lazy {
        fillIcon(
            "Cloud",
            listOf("M19.35 10.04A7.49 7.49 0 0012 4C9.11 4 6.6 5.64 5.35 8.04A5.994 5.994 0 000 14c0 3.31 2.69 6 6 6h13c2.76 0 5-2.24 5-5 0-2.64-2.05-4.78-4.65-4.96z")
        )
    }

    val Palette: ImageVector by lazy {
        fillIcon(
            "Palette",
            listOf("M12 3a9 9 0 000 18c.83 0 1.5-.67 1.5-1.5 0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99 0-.83.67-1.5 1.5-1.5H16c2.76 0 5-2.24 5-5 0-4.42-4.03-8-9-8zM6.5 12a1.5 1.5 0 110-3 1.5 1.5 0 010 3zm3-4a1.5 1.5 0 110-3 1.5 1.5 0 010 3zm5 0a1.5 1.5 0 110-3 1.5 1.5 0 010 3zm3 4a1.5 1.5 0 110-3 1.5 1.5 0 010 3z")
        )
    }

    val NavPrayers: ImageVector by lazy {
        fillIcon(
            "NavPrayers",
            listOf("M18.5 14.5A7 7 0 019.5 5.5a6.9 6.9 0 01.7-3A9 9 0 1021.5 13.8a6.9 6.9 0 01-3 .7z")
        )
    }

    val NavStats: ImageVector by lazy {
        fillIcon(
            "NavStats",
            listOf("M4 20h4v-7H4zm6 0h4V4h-4zm6 0h4v-11h-4z")
        )
    }

    val NavSettings: ImageVector by lazy {
        fillIcon(
            "NavSettings",
            listOf("M3 6h9v2H3zm13 0h5v2h-5zM12 4h4v6h-4zM3 16h5v2H3zm9 0h9v2h-9zM8 14h4v6H8z")
        )
    }

    val Edit: ImageVector by lazy {
        fillIcon(
            "Edit",
            listOf("M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 000-1.41l-2.34-2.34a1 1 0 00-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z")
        )
    }

    fun forPrayer(prayer: Prayer): ImageVector = when (prayer) {
        Prayer.FAJR -> Fajr
        Prayer.DHUHR -> Dhuhr
        Prayer.ASR -> Asr
        Prayer.MAGHRIB -> Maghrib
        Prayer.ISHA -> Isha
    }

    fun forStatus(status: PrayerStatus): ImageVector = when (status) {
        PrayerStatus.JAMAA -> Group
        PrayerStatus.ALONE -> One
        PrayerStatus.MISSED -> Miss
        PrayerStatus.NONE -> None
    }
}
