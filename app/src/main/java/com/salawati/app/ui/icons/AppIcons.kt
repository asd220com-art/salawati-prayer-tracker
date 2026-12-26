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
        strokeIcon(
            "Fajr",
            listOf("M20 14.5A8 8 0 019.5 4 8 8 0 1020 14.5z")
        )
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
        strokeIcon(
            "Maghrib",
            listOf("M5 15a7 7 0 0114 0M3 15h18M6 18.5h12M9 22h6")
        )
    }

    val Isha: ImageVector by lazy {
        strokeIcon(
            "Isha",
            listOf("M19 14.5A7.5 7.5 0 019.5 5a7.5 7.5 0 109.5 9.5zM17 3v4M15 5h4")
        )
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

    val NavPrayers: ImageVector by lazy {
        fillIcon(
            "NavPrayers",
            listOf("M4 5h16v3.5H4zM4 10.3h16v3.5H4zM4 15.5h16V19H4z")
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
