package com.salawati.app.quran

/**
 * Quran structure metadata (surah names/ayah counts/revelation type,
 * the 30 juz starts and the 604 Madinah-mushaf page starts) from the
 * Tanzil Project quran-data.xml v1.0 (CC BY, tanzil.net), converted
 * mechanically to Kotlin lists. The Quran text itself lives verbatim
 * in assets/quran/quran-uthmani.txt with its Tanzil notice.
 */
data class QuranSurah(
    val index: Int,
    val name: String,
    val ayahCount: Int,
    /** 0-based ordinal of this surah's first ayah in the whole Quran. */
    val startOrdinal: Int,
    val meccan: Boolean
)

object QuranMeta {
    const val TOTAL_AYAHS = 6236
    const val TOTAL_PAGES = 604

    val surahs: List<QuranSurah> = listOf(
        QuranSurah(1, "الفاتحة", 7, 0, true),
        QuranSurah(2, "البقرة", 286, 7, false),
        QuranSurah(3, "آل عمران", 200, 293, false),
        QuranSurah(4, "النساء", 176, 493, false),
        QuranSurah(5, "المائدة", 120, 669, false),
        QuranSurah(6, "الأنعام", 165, 789, true),
        QuranSurah(7, "الأعراف", 206, 954, true),
        QuranSurah(8, "الأنفال", 75, 1160, false),
        QuranSurah(9, "التوبة", 129, 1235, false),
        QuranSurah(10, "يونس", 109, 1364, true),
        QuranSurah(11, "هود", 123, 1473, true),
        QuranSurah(12, "يوسف", 111, 1596, true),
        QuranSurah(13, "الرعد", 43, 1707, false),
        QuranSurah(14, "ابراهيم", 52, 1750, true),
        QuranSurah(15, "الحجر", 99, 1802, true),
        QuranSurah(16, "النحل", 128, 1901, true),
        QuranSurah(17, "الإسراء", 111, 2029, true),
        QuranSurah(18, "الكهف", 110, 2140, true),
        QuranSurah(19, "مريم", 98, 2250, true),
        QuranSurah(20, "طه", 135, 2348, true),
        QuranSurah(21, "الأنبياء", 112, 2483, true),
        QuranSurah(22, "الحج", 78, 2595, false),
        QuranSurah(23, "المؤمنون", 118, 2673, true),
        QuranSurah(24, "النور", 64, 2791, false),
        QuranSurah(25, "الفرقان", 77, 2855, true),
        QuranSurah(26, "الشعراء", 227, 2932, true),
        QuranSurah(27, "النمل", 93, 3159, true),
        QuranSurah(28, "القصص", 88, 3252, true),
        QuranSurah(29, "العنكبوت", 69, 3340, true),
        QuranSurah(30, "الروم", 60, 3409, true),
        QuranSurah(31, "لقمان", 34, 3469, true),
        QuranSurah(32, "السجدة", 30, 3503, true),
        QuranSurah(33, "الأحزاب", 73, 3533, false),
        QuranSurah(34, "سبإ", 54, 3606, true),
        QuranSurah(35, "فاطر", 45, 3660, true),
        QuranSurah(36, "يس", 83, 3705, true),
        QuranSurah(37, "الصافات", 182, 3788, true),
        QuranSurah(38, "ص", 88, 3970, true),
        QuranSurah(39, "الزمر", 75, 4058, true),
        QuranSurah(40, "غافر", 85, 4133, true),
        QuranSurah(41, "فصلت", 54, 4218, true),
        QuranSurah(42, "الشورى", 53, 4272, true),
        QuranSurah(43, "الزخرف", 89, 4325, true),
        QuranSurah(44, "الدخان", 59, 4414, true),
        QuranSurah(45, "الجاثية", 37, 4473, true),
        QuranSurah(46, "الأحقاف", 35, 4510, true),
        QuranSurah(47, "محمد", 38, 4545, false),
        QuranSurah(48, "الفتح", 29, 4583, false),
        QuranSurah(49, "الحجرات", 18, 4612, false),
        QuranSurah(50, "ق", 45, 4630, true),
        QuranSurah(51, "الذاريات", 60, 4675, true),
        QuranSurah(52, "الطور", 49, 4735, true),
        QuranSurah(53, "النجم", 62, 4784, true),
        QuranSurah(54, "القمر", 55, 4846, true),
        QuranSurah(55, "الرحمن", 78, 4901, false),
        QuranSurah(56, "الواقعة", 96, 4979, true),
        QuranSurah(57, "الحديد", 29, 5075, false),
        QuranSurah(58, "المجادلة", 22, 5104, false),
        QuranSurah(59, "الحشر", 24, 5126, false),
        QuranSurah(60, "الممتحنة", 13, 5150, false),
        QuranSurah(61, "الصف", 14, 5163, false),
        QuranSurah(62, "الجمعة", 11, 5177, false),
        QuranSurah(63, "المنافقون", 11, 5188, false),
        QuranSurah(64, "التغابن", 18, 5199, false),
        QuranSurah(65, "الطلاق", 12, 5217, false),
        QuranSurah(66, "التحريم", 12, 5229, false),
        QuranSurah(67, "الملك", 30, 5241, true),
        QuranSurah(68, "القلم", 52, 5271, true),
        QuranSurah(69, "الحاقة", 52, 5323, true),
        QuranSurah(70, "المعارج", 44, 5375, true),
        QuranSurah(71, "نوح", 28, 5419, true),
        QuranSurah(72, "الجن", 28, 5447, true),
        QuranSurah(73, "المزمل", 20, 5475, true),
        QuranSurah(74, "المدثر", 56, 5495, true),
        QuranSurah(75, "القيامة", 40, 5551, true),
        QuranSurah(76, "الانسان", 31, 5591, false),
        QuranSurah(77, "المرسلات", 50, 5622, true),
        QuranSurah(78, "النبإ", 40, 5672, true),
        QuranSurah(79, "النازعات", 46, 5712, true),
        QuranSurah(80, "عبس", 42, 5758, true),
        QuranSurah(81, "التكوير", 29, 5800, true),
        QuranSurah(82, "الإنفطار", 19, 5829, true),
        QuranSurah(83, "المطففين", 36, 5848, true),
        QuranSurah(84, "الإنشقاق", 25, 5884, true),
        QuranSurah(85, "البروج", 22, 5909, true),
        QuranSurah(86, "الطارق", 17, 5931, true),
        QuranSurah(87, "الأعلى", 19, 5948, true),
        QuranSurah(88, "الغاشية", 26, 5967, true),
        QuranSurah(89, "الفجر", 30, 5993, true),
        QuranSurah(90, "البلد", 20, 6023, true),
        QuranSurah(91, "الشمس", 15, 6043, true),
        QuranSurah(92, "الليل", 21, 6058, true),
        QuranSurah(93, "الضحى", 11, 6079, true),
        QuranSurah(94, "الشرح", 8, 6090, true),
        QuranSurah(95, "التين", 8, 6098, true),
        QuranSurah(96, "العلق", 19, 6106, true),
        QuranSurah(97, "القدر", 5, 6125, true),
        QuranSurah(98, "البينة", 8, 6130, false),
        QuranSurah(99, "الزلزلة", 8, 6138, false),
        QuranSurah(100, "العاديات", 11, 6146, true),
        QuranSurah(101, "القارعة", 11, 6157, true),
        QuranSurah(102, "التكاثر", 8, 6168, true),
        QuranSurah(103, "العصر", 3, 6176, true),
        QuranSurah(104, "الهمزة", 9, 6179, true),
        QuranSurah(105, "الفيل", 5, 6188, true),
        QuranSurah(106, "قريش", 4, 6193, true),
        QuranSurah(107, "الماعون", 7, 6197, true),
        QuranSurah(108, "الكوثر", 3, 6204, true),
        QuranSurah(109, "الكافرون", 6, 6207, true),
        QuranSurah(110, "النصر", 3, 6213, false),
        QuranSurah(111, "المسد", 5, 6216, true),
        QuranSurah(112, "الإخلاص", 4, 6221, true),
        QuranSurah(113, "الفلق", 5, 6225, true),
        QuranSurah(114, "الناس", 6, 6230, true)
    )

    /** Juz number (1..30) -> (surah, ayah) where it starts. */
    val juzStarts: List<Pair<Int, Int>> = listOf(
        1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148, 5 to 82, 6 to 111, 7 to 88, 8 to 41, 9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1, 18 to 75, 21 to 1, 23 to 1, 25 to 21, 27 to 56, 29 to 46, 33 to 31, 36 to 28, 39 to 32, 41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1
    )

    /** 0-based ayah ordinal where each Madinah page (1..604) starts. */
    val pageStartOrdinals: List<Int> = listOf(
        0, 7, 12, 23, 31, 36, 44, 55, 64, 68, 76, 83,
        90, 95, 100, 108, 112, 119, 126, 133, 141, 148, 152, 160,
        170, 176, 183, 188, 193, 197, 203, 209, 217, 222, 226, 231,
        237, 240, 244, 252, 255, 259, 263, 266, 271, 276, 281, 288,
        289, 293, 302, 308, 315, 322, 330, 338, 345, 354, 363, 370,
        376, 384, 393, 401, 408, 414, 425, 433, 441, 446, 450, 458,
        466, 473, 479, 487, 493, 499, 504, 507, 512, 516, 519, 526,
        530, 537, 544, 552, 558, 567, 572, 579, 584, 587, 594, 598,
        606, 614, 620, 627, 633, 640, 647, 655, 663, 668, 671, 674,
        678, 682, 686, 692, 700, 705, 710, 714, 719, 726, 733, 739,
        745, 751, 758, 764, 772, 777, 782, 789, 797, 807, 816, 824,
        833, 841, 848, 857, 862, 870, 879, 883, 890, 899, 907, 913,
        920, 926, 931, 935, 940, 946, 954, 965, 976, 984, 991, 997,
        1005, 1011, 1021, 1027, 1035, 1041, 1049, 1058, 1074, 1084, 1091, 1097,
        1103, 1109, 1113, 1117, 1124, 1132, 1141, 1149, 1160, 1168, 1176, 1185,
        1193, 1200, 1205, 1212, 1221, 1229, 1235, 1241, 1248, 1255, 1261, 1266,
        1271, 1275, 1282, 1289, 1296, 1303, 1307, 1314, 1321, 1328, 1334, 1341,
        1346, 1352, 1357, 1364, 1370, 1378, 1384, 1389, 1397, 1406, 1417, 1425,
        1434, 1442, 1452, 1461, 1470, 1478, 1485, 1492, 1501, 1510, 1518, 1526,
        1535, 1544, 1554, 1561, 1570, 1581, 1590, 1600, 1610, 1618, 1626, 1633,
        1639, 1648, 1659, 1665, 1674, 1682, 1691, 1699, 1707, 1712, 1720, 1725,
        1735, 1741, 1749, 1755, 1760, 1768, 1774, 1783, 1792, 1802, 1817, 1833,
        1853, 1872, 1892, 1907, 1915, 1927, 1935, 1943, 1955, 1965, 1973, 1980,
        1988, 1994, 2003, 2011, 2019, 2029, 2036, 2046, 2056, 2067, 2078, 2087,
        2095, 2104, 2115, 2125, 2133, 2144, 2155, 2160, 2167, 2174, 2185, 2193,
        2201, 2214, 2223, 2237, 2250, 2261, 2275, 2288, 2301, 2314, 2326, 2345,
        2360, 2385, 2399, 2412, 2424, 2435, 2446, 2461, 2473, 2483, 2493, 2507,
        2518, 2527, 2540, 2555, 2564, 2573, 2584, 2595, 2600, 2610, 2618, 2625,
        2633, 2641, 2650, 2659, 2667, 2673, 2690, 2700, 2715, 2732, 2747, 2762,
        2777, 2791, 2801, 2811, 2818, 2822, 2827, 2834, 2844, 2849, 2852, 2857,
        2866, 2875, 2887, 2898, 2910, 2922, 2932, 2951, 2971, 2992, 3015, 3043,
        3068, 3091, 3115, 3138, 3159, 3172, 3181, 3194, 3203, 3214, 3222, 3235,
        3247, 3257, 3265, 3273, 3280, 3287, 3295, 3302, 3311, 3322, 3329, 3336,
        3346, 3354, 3363, 3370, 3378, 3385, 3392, 3403, 3414, 3424, 3433, 3441,
        3450, 3459, 3469, 3480, 3488, 3497, 3503, 3514, 3523, 3533, 3539, 3548,
        3555, 3563, 3568, 3576, 3583, 3587, 3595, 3606, 3613, 3620, 3628, 3637,
        3645, 3654, 3663, 3671, 3678, 3690, 3698, 3704, 3717, 3732, 3745, 3759,
        3775, 3788, 3812, 3839, 3864, 3890, 3914, 3941, 3970, 3986, 3996, 4012,
        4031, 4053, 4063, 4068, 4079, 4089, 4098, 4105, 4114, 4125, 4132, 4140,
        4149, 4158, 4166, 4173, 4182, 4191, 4199, 4210, 4218, 4229, 4238, 4247,
        4256, 4264, 4272, 4282, 4287, 4294, 4303, 4316, 4323, 4335, 4347, 4358,
        4372, 4385, 4398, 4414, 4432, 4453, 4473, 4486, 4495, 4505, 4515, 4524,
        4530, 4538, 4545, 4556, 4564, 4574, 4583, 4592, 4598, 4606, 4611, 4616,
        4623, 4630, 4645, 4665, 4681, 4705, 4726, 4749, 4766, 4784, 4810, 4828,
        4852, 4873, 4895, 4917, 4941, 4968, 4995, 5029, 5055, 5078, 5086, 5093,
        5099, 5104, 5110, 5115, 5125, 5129, 5135, 5142, 5150, 5155, 5161, 5168,
        5177, 5185, 5192, 5199, 5208, 5217, 5222, 5229, 5236, 5241, 5253, 5267,
        5286, 5313, 5331, 5357, 5385, 5414, 5429, 5447, 5460, 5475, 5494, 5512,
        5542, 5570, 5596, 5616, 5641, 5672, 5702, 5727, 5758, 5800, 5829, 5854,
        5882, 5909, 5931, 5963, 5993, 6016, 6043, 6072, 6098, 6125, 6137, 6155,
        6176, 6193, 6207, 6221
    )

    fun surah(index: Int): QuranSurah = surahs[index.coerceIn(1, 114) - 1]

    fun ordinalOf(surah: Int, ayah: Int): Int {
        val s = surah(surah)
        return s.startOrdinal + ayah.coerceIn(1, s.ayahCount) - 1
    }

    /** (surah, ayah) for a 0-based ordinal, clamped to the Quran. */
    fun positionOf(ordinal: Int): Pair<Int, Int> {
        val o = ordinal.coerceIn(0, TOTAL_AYAHS - 1)
        var lo = 0
        var hi = surahs.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (surahs[mid].startOrdinal <= o) lo = mid else hi = mid - 1
        }
        val s = surahs[lo]
        return s.index to (o - s.startOrdinal + 1)
    }

    fun pageOfOrdinal(ordinal: Int): Int {
        val o = ordinal.coerceIn(0, TOTAL_AYAHS - 1)
        var lo = 0
        var hi = pageStartOrdinals.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (pageStartOrdinals[mid] <= o) lo = mid else hi = mid - 1
        }
        return lo + 1
    }

    fun juzOfOrdinal(ordinal: Int): Int {
        var juz = 1
        for ((i, start) in juzStarts.withIndex()) {
            if (ordinalOf(start.first, start.second) <= ordinal) juz = i + 1 else break
        }
        return juz
    }

    fun labelOf(surah: Int, ayah: Int): String = "سورة ${surah(surah).name}، الآية $ayah"
}
