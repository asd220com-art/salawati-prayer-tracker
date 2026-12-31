package com.salawati.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.DrawnIcon
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils

/** Where an assistant reply button takes the user. */
enum class AssistantAction(val label: String) {
    HOME("افتح الرئيسية"),
    PRAYER("افتح خانة الصلاة"),
    PRAYER_SETTINGS("افتح إعدادات الصلاة"),
    ADHKAR("افتح الأذكار"),
    MORNING("افتح أذكار الصباح"),
    EVENING("افتح أذكار المساء"),
    TASBEEH("افتح المسبحة"),
    STATS("افتح سجل الصلاة والإحصائيات"),
    TRACKER("افتح سجل الأيام"),
    QIBLA("افتح القبلة"),
    SETTINGS("افتح الإعدادات"),
    MORE("افتح المزيد"),
    PROFILE("افتح بروفايلي")
}

private data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
    val action: AssistantAction? = null
)

private data class AssistantReply(val text: String, val action: AssistantAction? = null)

private val SUGGESTIONS = listOf(
    "الصلاة الجاية إمتى؟",
    "صليت كام النهاردة؟",
    "نقاطي كام؟",
    "أذكار الصباح خلصتها؟",
    "إزاي أغيّر صوت المؤذن؟",
    "ملخص الأسبوع",
    "القبلة فين؟",
    "إزاي أحدّث التطبيق؟",
    "إزاي أعمل نسخة احتياطية؟",
    "مواقيت الصلاة النهاردة"
)

/**
 * Built-in assistant (v4.15): fully offline, no API keys. It answers from
 * the real app state with simple Arabic keyword matching and can take the
 * user to the matching page from inside the reply.
 */
@Composable
fun AssistantScreen(
    state: UiState,
    onNavigate: (AssistantAction) -> Unit
) {
    val name = state.settings.profileName.ifBlank {
        state.settings.userProfile.displayName.ifBlank { "علاء" }
    }
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                fromUser = false,
                text = "أهلاً يا $name 🌿 أنا مساعد زاد. اسألني عن صلواتك ونقاطك وأذكارك، " +
                    "أو إزاي تعمل أي حاجة في التطبيق، وأنا أجاوبك وأوديك للصفحة على طول."
            )
        )
    }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    fun ask(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        messages.add(ChatMessage(fromUser = true, text = q))
        val reply = assistantAnswer(state, q)
        messages.add(ChatMessage(fromUser = false, text = reply.text, action = reply.action))
        input = ""
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 14.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            itemsIndexed(messages) { _, msg ->
                MessageBubble(msg = msg, onNavigate = onNavigate)
            }
            item { Spacer(modifier = Modifier.height(2.dp)) }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            SUGGESTIONS.forEach { s ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF16336E).copy(alpha = 0.85f))
                        .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .clickable { ask(s) }
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(s, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SalawatiColors.TextPrimary)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "اسأل مساعد زاد…",
                        color = SalawatiColors.TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SalawatiColors.TextPrimary,
                    unfocusedTextColor = SalawatiColors.TextPrimary,
                    focusedBorderColor = SalawatiColors.Gold,
                    unfocusedBorderColor = SalawatiColors.Gold.copy(alpha = 0.45f),
                    focusedContainerColor = Color(0xFF0D1D40).copy(alpha = 0.9f),
                    unfocusedContainerColor = Color(0xFF0D1D40).copy(alpha = 0.9f),
                    cursorColor = SalawatiColors.Gold
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { ask(input) })
            )
            Spacer(modifier = Modifier.width(8.dp))
            val shape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .shadow(8.dp, shape, ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.5f), spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.6f))
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)))
                    .border(1.dp, Color(0xFFFFE9A8), shape)
                    .clickable { ask(input) },
                contentAlignment = Alignment.Center
            ) {
                // Send arrow points left in RTL (towards the conversation).
                Text("◀", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF2A1E03))
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage, onNavigate: (AssistantAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.fromUser) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!msg.fromUser) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF33599F), Color(0xFF0D1E42))))
                    .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.8f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                DrawnIcon(DrawnKind.CHAT, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(7.dp))
        }
        val shape = RoundedCornerShape(
            topStart = 18.dp, topEnd = 18.dp,
            bottomStart = if (msg.fromUser) 6.dp else 18.dp,
            bottomEnd = if (msg.fromUser) 18.dp else 6.dp
        )
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(
                    if (msg.fromUser) {
                        Brush.linearGradient(listOf(Color(0xFF8A6A1F), Color(0xFF6B5114)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFF1C3468).copy(alpha = 0.95f), Color(0xFF0D1D40).copy(alpha = 0.97f)))
                    }
                )
                .border(
                    1.dp,
                    if (msg.fromUser) SalawatiColors.Gold.copy(alpha = 0.8f)
                    else SalawatiColors.Gold.copy(alpha = 0.4f),
                    shape
                )
                .padding(horizontal = 13.dp, vertical = 10.dp)
        ) {
            Text(
                msg.text,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextPrimary
            )
            val action = msg.action
            if (action != null) {
                Spacer(modifier = Modifier.height(9.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)))
                        .border(1.dp, Color(0xFFFFE9A8), RoundedCornerShape(999.dp))
                        .clickable { onNavigate(action) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(action.label, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF2A1E03))
                }
            }
        }
    }
}

/** Arabic-insensitive matching: strips diacritics and unifies letter forms. */
private fun normalizeArabic(s: String): String =
    s.replace(Regex("[\\u064B-\\u0652\\u0670\\u0640]"), "")
        .replace('إ', 'ا').replace('أ', 'ا').replace('آ', 'ا')
        .replace('ة', 'ه').replace('ى', 'ي')
        .replace('ؤ', 'و').replace('ئ', 'ي')
        .lowercase()
        .trim()

private fun remainingText(diffMillis: Long): String {
    val totalMin = (diffMillis / 60_000L).coerceAtLeast(0)
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 && m > 0 -> "باقي $h ساعة و$m دقيقة"
        h > 0 -> "باقي $h ساعة"
        m > 0 -> "باقي $m دقيقة"
        else -> "باقي أقل من دقيقة"
    }
}

private fun assistantAnswer(state: UiState, rawQuery: String): AssistantReply {
    val q = normalizeArabic(rawQuery)
    fun has(vararg keys: String): Boolean = keys.any { q.contains(normalizeArabic(it)) }

    val settings = state.settings
    val today = state.data[state.todayKey].orEmpty()
    val prayedToday = PrayerViewModel.countPrayed(today)
    val doneAdhkarToday = state.adhkarDone[state.todayKey].orEmpty()
    val rewards = PrayerViewModel.computeRewards(
        state.data, state.sunnah, state.todayKey, settings.bonusXp
    )

    fun nextPrayerReply(): AssistantReply {
        val now = System.currentTimeMillis()
        val todayTimes = PrayerTimes.forDate(state.todayKey, settings)
        val tomorrowTimes = PrayerTimes.forDate(DateUtils.addDaysToKey(state.todayKey, 1), settings)
        val yesterdayTimes = PrayerTimes.forDate(DateUtils.addDaysToKey(state.todayKey, -1), settings)
        val next = PrayerTimes.next(todayTimes, tomorrowTimes, yesterdayTimes, now)
        val whenDay = if (next.isTomorrow) " بكرة" else ""
        return AssistantReply(
            "الصلاة الجاية هي ${next.prayer.arabicName}$whenDay الساعة " +
                "${PrayerTimes.formatTime(next.atMillis)}، و${remainingText(next.atMillis - now)}. " +
                "تقبّل الله منك 🌿",
            AssistantAction.PRAYER
        )
    }

    return when {
        has("السلام عليكم", "اهلا", "مرحبا", "صباح الخير", "مساء الخير", "ازيك") ->
            AssistantReply(
                "وعليكم السلام ورحمة الله 🌿 أهلاً بيك. اسألني عن الصلاة الجاية، " +
                    "أو صليت كام النهاردة، أو نقاطك، أو إزاي تعمل أي حاجة في التطبيق."
            )

        has("شكرا", "بارك الله", "جزاك") ->
            AssistantReply("وفيك بارك الله 🌿 أنا موجود لو احتجت أي حاجة تانية في التطبيق.")

        has("مين انت", "تقدر تعمل", "بتعمل ايه", "مساعده", "ساعدني") ->
            AssistantReply(
                "أنا مساعد زاد المدمج، بشتغل من غير إنترنت وأجاوبك من بياناتك الحقيقية. " +
                    "جرّب تسألني: الصلاة الجاية إمتى؟ صليت كام النهاردة؟ نقاطي كام؟ " +
                    "أذكار الصباح خلصتها؟ ملخص الأسبوع؟ أو إزاي أغيّر صوت المؤذن أو الخلفية أو أعمل نسخة احتياطية."
            )

        // Backup before update: «نسخة احتياطية» contains «نسخة».
        has("نسخه احتياط", "نسخ احتياط", "باك اب", "درايف", "drive", "استرجاع", "استرجع") -> {
            val signed = settings.userProfile.signedIn || settings.userProfile.isGoogleConnected
            AssistantReply(
                "النسخة الاحتياطية بتتحفظ على حساب جوجل بتاعك من الإعدادات، قسم «الحساب والنسخ الاحتياطي». " +
                    if (signed) {
                        "انت مسجّل دخول بجوجل، دوس «نسخة احتياطية على جوجل» وهتتحفظ، " +
                            "ومن نفس المكان تقدر تسترجعها على أي موبايل جديد."
                    } else {
                        "انت لسه مش مسجّل دخول بجوجل، سجّل من نفس القسم الأول وبعدين دوس «نسخة احتياطية على جوجل»."
                    },
                AssistantAction.SETTINGS
            )
        }

        has("تحديث", "احدث", "نسخه جديده", "اصدار جديد") ->
            AssistantReply(
                "التحديث بيوصلك لوحده: لو في نسخة جديدة هيظهر شريط فوق في التطبيق وإشعار في الستارة، " +
                    "دوس تحميل وهيكمل حتى لو خرجت من البرنامج، وبعدين دوس تثبيت. " +
                    "وتقدر تتحقق يدوياً من الإعدادات، قسم «التحديث وحول التطبيق»، زرار التحقق من نسخة جديدة.",
                AssistantAction.SETTINGS
            )

        has("صوت المؤذن", "المؤذن", "حجم صوت الاذان", "صوت الاذان", "اغير الاذان") -> {
            val sound = settings.adhanSoundName.ifBlank { "الصوت الافتراضي" }
            val fajr = settings.fajrAdhanSoundName.ifBlank { "نفس صوت باقي الصلوات" }
            AssistantReply(
                "من خانة الصلاة دوس أيقونة الترس فوق، هتلاقي اختيار صوت المؤذن وشريط «حجم صوت الأذان». " +
                    "حالياً الصوت: $sound، وحجم الصوت ${settings.adhanVolumePercent}٪، " +
                    "وصوت أذان الفجر: $fajr. تقدر تختار ملف صوت من جهازك لكل واحد فيهم لوحده.",
                AssistantAction.PRAYER_SETTINGS
            )
        }

        has("اقتراب", "قبل الصلاه", "تنبيه قبل", "يقرب وقت") ->
            AssistantReply(
                "تنبيه «اقترب وقت الصلاة» " +
                    if (settings.prePrayerReminderEnabled) {
                        "شغّال عندك قبل الصلاة بـ${settings.prePrayerReminderMinutes} دقيقة."
                    } else {
                        "مقفول عندك دلوقتي."
                    } +
                    " تتحكم فيه وتختار الدقائق (5 أو 10 أو 15 أو 20 أو 30) من إعدادات الصلاة، " +
                    "من أيقونة الترس في خانة الصلاة.",
                AssistantAction.PRAYER_SETTINGS
            )

        has("الصلاه علي النبي", "تذكير الصلاه", "صلي علي النبي") ->
            AssistantReply(
                "تذكير الصلاة على النبي ﷺ " +
                    if (settings.salawatEnabled) {
                        "شغّال عندك كل ${settings.salawatIntervalMin} دقيقة."
                    } else {
                        "مقفول عندك دلوقتي."
                    } +
                    " تفعّله أو تلغيه وتختار الفاصل من إعدادات الصلاة، " +
                    "وفيه ساعات هدوء بالليل عشان ما يزعجكش وانت نايم.",
                AssistantAction.PRAYER_SETTINGS
            )

        has("اهتزاز") -> {
            val strength = when (settings.adhkarVibrationStrength) {
                "light" -> "خفيف"
                "medium" -> "متوسط"
                else -> "عادي"
            }
            AssistantReply(
                "اهتزاز إتمام الذكر " +
                    if (settings.adhkarVibrationEnabled) "شغّال عندك وقوته $strength."
                    else "مقفول عندك دلوقتي." +
                    " تتحكم فيه من صفحة الأذكار، أيقونة الترس فوق، وتختار القوة خفيف أو متوسط أو عادي.",
                AssistantAction.ADHKAR
            )
        }

        has("ابحث", "بحث الاذكار", "ادور علي ذكر") ->
            AssistantReply(
                "من صفحة الأذكار دوس أيقونة البحث جنب الترس فوق، الكيبورد هيفتح على طول. " +
                    "البحث باسم الذكر نفسه، زي «أذكار الصباح» أو «النوم».",
                AssistantAction.ADHKAR
            )

        has("خلفيه", "لون التطبيق", "زخرفه", "الوان") -> {
            val bg = BackgroundTheme.fromId(settings.backgroundTheme)
            AssistantReply(
                "من الإعدادات، قسم «المظهر والخلفية»، تختار لون التطبيق والخلفية المزخرفة، " +
                    "وفيه شريط «ظهور زخرفة الخلفية» تتحكم بيه الخلفية تبان قد إيه ورا المربعات. " +
                    "خلفيتك الحالية: ${bg.label}، وظهور الزخرفة ${settings.backgroundPatternPercent}٪. " +
                    "ولون المربعات بيتغير مع الخلفية واللون اللي تختاره.",
                AssistantAction.SETTINGS
            )
        }

        has("حجم الخط", "الخط", "الكلام صغير", "الكلام كبير") ->
            AssistantReply(
                "حجم خط التطبيق الحالي ${settings.fontScalePercent}٪. " +
                    "تغيّره من الإعدادات، قسم «المظهر والخلفية»، بأزرار + و− من 80٪ لحد 130٪، " +
                    "وبيسري على التطبيق كله.",
                AssistantAction.SETTINGS
            )

        has("قبله", "اتجاه الكعبه", "الكعبه") -> {
            val bearing = PrayerTimes.qiblaBearing(settings.locationLat, settings.locationLon)
            val dirs = listOf(
                "الشمال", "الشمال الشرقي", "الشرق", "الجنوب الشرقي",
                "الجنوب", "الجنوب الغربي", "الغرب", "الشمال الغربي"
            )
            val dir = dirs[(((bearing + 22.5) % 360) / 45).toInt().coerceIn(0, 7)]
            AssistantReply(
                "اتجاه القبلة من موقعك (${settings.locationName}) حوالي ${bearing.toInt()}°، " +
                    "يعني ناحية $dir تقريباً. افتح صفحة القبلة وحط الموبايل أفقي والبوصلة هتظبطك على الاتجاه.",
                AssistantAction.QIBLA
            )
        }

        has("مسبحه", "تسبيح", "اسبح") -> {
            val todayDhikr = state.dhikrCounts[state.todayKey]?.values?.sum() ?: 0
            AssistantReply(
                "المسبحة في الشريط السفلي، فيها 8 صيغ وهدف 33 أو 100 واهتزاز مع العدّ. " +
                    "النهاردة عدّيت $todayDhikr مرة في الأذكار والتسبيح. تقبّل الله 🌿",
                AssistantAction.TASBEEH
            )
        }

        has("ملخص الاسبوع", "الاسبوع", "اسبوعي") -> {
            var prayed = 0; var sabah = 0; var masaa = 0; var dhikr = 0
            for (i in 0 until 7) {
                val key = DateUtils.addDaysToKey(state.todayKey, -i)
                prayed += PrayerViewModel.countPrayed(state.data[key])
                if (state.adhkarDone[key]?.contains("morning") == true) sabah++
                if (state.adhkarDone[key]?.contains("evening") == true) masaa++
                dhikr += state.dhikrCounts[key]?.values?.sum() ?: 0
            }
            AssistantReply(
                "ملخص آخر 7 أيام: صليت $prayed من 35 صلاة، " +
                    "أذكار الصباح $sabah من 7 أيام، والمساء $masaa من 7 أيام، " +
                    "ومجموع الأذكار والتسبيح $dhikr. " +
                    if (settings.weeklySummaryEnabled) {
                        "وملخص الجمعة شغّال، هيوصلك إشعار الجمعة 9 الصبح ومربع أول ما تفتح البرنامج."
                    } else {
                        "وملخص الجمعة مقفول عندك، تفعّله من خانة السجل."
                    },
                AssistantAction.STATS
            )
        }

        has("نقاطي", "نقط", "xp", "مستوي", "سلسله", "ايام متتاليه", "اوسمه") -> {
            val streak = PrayerViewModel.prayedStreak(state.data, state.todayKey)
            val jamaaStreak = PrayerViewModel.computeStreaks(state.data, state.todayKey)
            AssistantReply(
                "نقاطك ${rewards.xp} XP، ومستواك ${rewards.level} «${rewards.rankTitle}»، " +
                    "وفاضلك ${(rewards.nextLevelXp - rewards.xp).coerceAtLeast(0)} نقطة للمستوى الجاي. " +
                    "سلسلة أيامك اللي صليت فيها الخمسة: $streak يوم، " +
                    "وسلسلة الجماعة الحالية: ${jamaaStreak.current} يوم (أطول سلسلة ${jamaaStreak.best}). " +
                    "أوسمتك المفتوحة ${rewards.unlockedCount} من ${rewards.badges.size}.",
                AssistantAction.STATS
            )
        }

        has("اذكار الصباح", "صباح") && has("اذكار", "ذكر", "خلصت", "اتممت", "عملت") ->
            AssistantReply(
                if ("morning" in doneAdhkarToday) {
                    "أيوه، أتممت أذكار الصباح النهاردة، تقبّل الله منك 🌿"
                } else {
                    "لسه ما أتممتش أذكار الصباح النهاردة. دوس الزرار تحت وابدأ، " +
                        "وعدّادك بيتحفظ حتى لو خرجت ورجعت."
                },
                AssistantAction.MORNING
            )

        has("اذكار المساء", "مساء") && has("اذكار", "ذكر", "خلصت", "اتممت", "عملت") ->
            AssistantReply(
                if ("evening" in doneAdhkarToday) {
                    "أيوه، أتممت أذكار المساء النهاردة، تقبّل الله منك 🌿"
                } else {
                    "لسه ما أتممتش أذكار المساء النهاردة. دوس الزرار تحت وابدأ، " +
                        "وعدّادك بيتحفظ حتى لو خرجت ورجعت."
                },
                AssistantAction.EVENING
            )

        has("اذكار", "ذكر") ->
            AssistantReply(
                "الأذكار في الشريط السفلي، فيها تصنيفات حصن المسلم، والقلب على مربع التصنيف " +
                    "بيثبّته في أول الصفحة. النهاردة: أذكار الصباح " +
                    (if ("morning" in doneAdhkarToday) "خلصتها ✓" else "لسه") +
                    "، وأذكار المساء " +
                    (if ("evening" in doneAdhkarToday) "خلصتها ✓" else "لسه") + ".",
                AssistantAction.ADHKAR
            )

        has("مواقيت", "مواعيد الصلوات", "اوقات الصلاه", "مواعيد الصلاه") -> {
            val times = PrayerTimes.forDate(state.todayKey, settings)
            val lines = Prayer.entries.joinToString("، ") {
                "${it.arabicName} ${PrayerTimes.formatTime(times.timeOf(it))}"
            }
            AssistantReply(
                "مواقيت النهاردة في ${settings.locationName}: $lines، " +
                    "والشروق ${PrayerTimes.formatTime(times.sunrise)}.",
                AssistantAction.PRAYER
            )
        }

        has("صليت كام", "صلواتي النهارد", "حاله صلوات", "خلصت صلوات", "صليت ايه") -> {
            val lines = Prayer.entries.joinToString("\n") { p ->
                val st = PrayerStatus.fromId(today[p.id])
                "• ${p.arabicName}: ${st.cardLabel}"
            }
            AssistantReply(
                "النهاردة صليت $prayedToday من 5 صلوات:\n$lines" +
                    if (prayedToday == 5) "\nما شاء الله، يوم كامل 🌿" else "",
                AssistantAction.PRAYER
            )
        }

        has(
            "الصلاه الجايه", "الصلاه القادمه", "صلاه جايه", "امتي", "متي",
            "باقي قد", "موعد الصلاه", "وقت الصلاه", "الصلاه اللي جايه"
        ) -> nextPrayerReply()

        has("فوائت", "قضاء", "فاتني", "فاتتني") -> {
            val qada = PrayerViewModel.computeQada(state.data, settings)
            AssistantReply(
                if (qada.total == 0) {
                    "ما عندكش فوائت مطلوب قضاؤها، بارك الله فيك 🌿"
                } else {
                    "عليك ${qada.total} صلاة فائتة مطلوب قضاؤها. " +
                        "من خانة السجل هتلاقي عدد كل صلاة وتسجّل القضاء من هناك."
                },
                AssistantAction.STATS
            )
        }

        has("سجل", "احصائيات", "تقويم") ->
            AssistantReply(
                "خانة «السجل» في الشريط السفلي فيها سجل الصلاة والإحصائيات: تقويم الشهر، " +
                    "نسب الجماعة والفوائت، الأيام المتتالية، الأوسمة، وإحصائيات الأذكار. " +
                    "وسجل الأيام بشبكة الأيام الملوّنة من خانة الصلاة.",
                AssistantAction.STATS
            )

        has("بروفايل", "اسمي", "صورتي", "حسابي") -> {
            val displayName = settings.profileName.ifBlank {
                settings.userProfile.displayName.ifBlank { "علاء" }
            }
            AssistantReply(
                "بروفايلك باسم «$displayName» ونقاطك ${rewards.xp} XP. " +
                    "من دايرة الحساب فوق في الرئيسية تفتح البروفايل وتغيّر اسمك وصورة الدايرة.",
                AssistantAction.PROFILE
            )
        }

        has("اعدادات") ->
            AssistantReply(
                "الإعدادات العامة من أيقونة الترس فوق في الرئيسية، متقسمة أقسام مترابطة: " +
                    "المظهر والخلفية، الصلاة والأذكار والتذكيرات، الحساب والنسخ الاحتياطي، " +
                    "التحديث وحول التطبيق، والبيانات. وإعدادات الصلاة لوحدها من ترس خانة الصلاة، " +
                    "وإعدادات الأذكار من ترس صفحة الأذكار.",
                AssistantAction.SETTINGS
            )

        has("صلاه", "صلوات") -> nextPrayerReply()

        else ->
            AssistantReply(
                "مش متأكد إني فهمتك، أنا مساعد بسيط بيجاوب عن التطبيق نفسه. جرّب تسألني: " +
                    "«الصلاة الجاية إمتى؟» أو «صليت كام النهاردة؟» أو «نقاطي كام؟» " +
                    "أو «أذكار الصباح خلصتها؟» أو «إزاي أغيّر صوت المؤذن؟» " +
                    "أو «إزاي أعمل نسخة احتياطية؟» أو «ملخص الأسبوع»."
            )
    }
}
