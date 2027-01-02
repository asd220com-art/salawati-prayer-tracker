package com.salawati.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.BackgroundTheme
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.ui.components.DrawnIcon
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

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
    PROFILE("افتح بروفايلي"),
    MUSHAF("افتح المصحف")
}

private data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
    val action: AssistantAction? = null,
    // Stable identity for LazyColumn keys + item animations (v4.18).
    val id: Long = 0L
)

private data class AssistantReply(
    val text: String,
    val action: AssistantAction? = null,
    // True when the local memory cannot answer (general question):
    // the question then goes online with the user's own key (v4.17),
    // and [text] is the fallback shown when there is no key.
    val needsOnline: Boolean = false
)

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
    "أنا فين في الختمة؟",
    "وردي النهاردة إيه؟",
    "مواقيت الصلاة النهاردة",
    "فضل صلاة الفجر؟"
)

/**
 * Built-in assistant (v4.15, online option v4.17): questions about the
 * app and the user's own data are answered offline from the real app
 * state with simple Arabic keyword matching, and replies can take the
 * user to the matching page. General questions the local memory cannot
 * answer optionally go online through the user's OWN free OpenRouter
 * key (step one: every user brings their own key), stored only on the
 * device; without a key the assistant says so and explains how to add
 * one. No key is ever baked into the app or the repository.
 */
@Composable
fun AssistantScreen(
    state: UiState,
    onNavigate: (AssistantAction) -> Unit
) {
    val context = LocalContext.current
    val name = state.settings.profileName.ifBlank {
        state.settings.userProfile.displayName.ifBlank { "علاء" }
    }
    var showAssistantSettings by remember { mutableStateOf(false) }
    var keySaved by remember {
        mutableStateOf(AssistantKeyStore.get(context).isNotBlank())
    }
    val greeting = ChatMessage(
        fromUser = false,
        text = "أهلاً يا $name 🌿 أنا مساعد زاد. اسألني عن صلواتك ونقاطك وأذكارك، " +
            "أو إزاي تعمل أي حاجة في التطبيق، وأنا أجاوبك وأوديك للصفحة على طول. " +
            "والأسئلة العامة بره التطبيق أجاوبها بالنت لو حطيت مفتاحك المجاني من أيقونة الترس فوق.",
        id = 0L
    )
    // Restore the saved conversation (v4.32) so it survives closing
    // the app; first ever open starts with the greeting.
    val messages = remember {
        val saved = AssistantChatHistory.load(context)
        mutableStateListOf<ChatMessage>().apply {
            if (saved.isEmpty()) add(greeting) else addAll(saved)
        }
    }
    var showClearHistory by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var thinkingCount by remember { mutableIntStateOf(0) }
    var replyJob by remember { mutableStateOf<Job?>(null) }
    var robotTaps by remember { mutableIntStateOf(0) }
    var repliesArrived by remember { mutableIntStateOf(0) }
    val thinking = thinkingCount > 0

    fun ask(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        messages.add(ChatMessage(fromUser = true, text = q, id = System.currentTimeMillis()))
        AssistantChatHistory.save(context, messages)
        input = ""
        val reply = assistantAnswer(state, q)
        // The reply does not pop in instantly: the robot "thinks/types"
        // first, for a short realistic pause scaled with reply length.
        // Questions asked meanwhile queue in order, so replies never
        // pile up or arrive out of order; leaving the screen cancels
        // the pending reply with the composition scope.
        val previous = replyJob
        thinkingCount++
        replyJob = scope.launch {
            try {
                previous?.join()
                val startedAt = System.currentTimeMillis()
                val finalReply = if (reply.needsOnline) {
                    val apiKey = AssistantKeyStore.get(context)
                    if (apiKey.isBlank()) {
                        // No key: clear Arabic guidance, no silent failure.
                        reply
                    } else {
                        try {
                            val answer = withContext(Dispatchers.IO) {
                                askOpenRouter(apiKey, q)
                            }
                            AssistantReply(answer.trim().takeUnless { it.equals("null", true) || it.isBlank() } ?: "الرد وصل فاضي، حاول تسأل تاني.")
                        } catch (e: AssistantOnlineException) {
                            AssistantReply(e.message ?: "حصلت مشكلة في الاتصال، حاول تاني.")
                        }
                    }
                } else {
                    reply
                }
                // Keep the short "thinking/typing" feel even when the
                // network answers faster than the local pause.
                val minPause = (700L + finalReply.text.length * 2L).coerceIn(700L, 1200L)
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < minPause) delay(minPause - elapsed)
                messages.add(
                    ChatMessage(
                        fromUser = false,
                        text = finalReply.text,
                        action = finalReply.action,
                        id = System.currentTimeMillis() + 1
                    )
                )
                AssistantChatHistory.save(context, messages)
                // The header robot reacts when a reply lands (v4.18).
                repliesArrived++
            } finally {
                thinkingCount = (thinkingCount - 1).coerceAtLeast(0)
            }
        }
    }

    LaunchedEffect(messages.size, thinking) {
        val last = messages.lastIndex + if (thinking) 1 else 0
        if (last >= 0) listState.animateScrollToItem(last)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // Writing box glued above the keyboard (v4.34): nav-bar
            // padding only, imePadding lifts it exactly onto the
            // keyboard; the bottom nav is hidden on this page.
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp)
    ) {
        // Assistant header: the hollow robot lives here, blinking and
        // floating; tapping it makes it blink and bounce.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 9.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1C3468).copy(alpha = 0.92f), Color(0xFF0D1D40).copy(alpha = 0.95f))
                    )
                )
                .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZadRobotIcon(
                modifier = Modifier
                    .size(52.dp)
                    .clickable { robotTaps++ },
                thinking = thinking,
                tapSignal = robotTaps + repliesArrived
            )
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "مساعد زاد",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Text(
                    when {
                        thinking -> "بيفكّر وبيكتب…"
                        keySaved -> "جاهز أساعدك، والأسئلة العامة بالنت بمفتاحك"
                        else -> "جاهز أساعدك، اسألني عن أي حاجة في التطبيق"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
            }
            // Clear the saved conversation (v4.32).
            if (messages.size > 1) {
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF16336E).copy(alpha = 0.9f))
                        .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .clickable { showClearHistory = true }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "مسح السجل",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            // Assistant settings (online key) gear.
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF16336E).copy(alpha = 0.9f))
                    .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .clickable { showAssistantSettings = !showAssistantSettings },
                contentAlignment = Alignment.Center
            ) {
                DrawnIcon(DrawnKind.GEAR, modifier = Modifier.size(24.dp))
            }
        }

        AnimatedVisibility(
            visible = showAssistantSettings,
            enter = expandVertically(tween(280)) + fadeIn(tween(280)),
            exit = shrinkVertically(tween(220)) + fadeOut(tween(220))
        ) {
            AssistantOnlineSettings(
                keySaved = keySaved,
                onKeySavedChanged = { keySaved = it }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                Box(modifier = Modifier.animateItem()) {
                    MessageBubble(
                        msg = msg,
                        robotAnimated = index == messages.lastIndex && !thinking,
                        onNavigate = onNavigate
                    )
                }
            }
            // Always present so the typing bubble can animate OUT when
            // the reply arrives instead of vanishing (v4.18).
            item(key = "typing") {
                AnimatedVisibility(
                    visible = thinking,
                    enter = fadeIn(tween(240)) +
                        slideInVertically(tween(280)) { it / 2 } +
                        scaleIn(tween(280), initialScale = 0.92f),
                    exit = fadeOut(tween(200)) +
                        shrinkVertically(tween(220)) +
                        scaleOut(tween(200), targetScale = 0.92f)
                ) {
                    TypingBubble()
                }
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

    if (showClearHistory) {
        AlertDialog(
            onDismissRequest = { showClearHistory = false },
            title = { Text("مسح سجل المحادثات؟", fontWeight = FontWeight.Black) },
            text = { Text("هيتمسح كل كلامك مع المساعد من الجهاز، ومش هتقدر ترجع له.") },
            confirmButton = {
                TextButton(onClick = {
                    AssistantChatHistory.clear(context)
                    messages.clear()
                    messages.add(greeting)
                    showClearHistory = false
                }) { Text("مسح", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistory = false }) { Text("إلغاء") }
            }
        )
    }
}


/**
 * Online-assistant settings (v4.17, step one: every user brings their
 * own key). The key is a free OpenRouter key the user creates and
 * pastes here; it is stored only on this device in its own private
 * preferences file, never in the app payload, so it never enters the
 * Google Drive backup, and it is sent only to OpenRouter itself.
 */
@Composable
private fun AssistantOnlineSettings(
    keySaved: Boolean,
    onKeySavedChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var keyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 9.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1C3468).copy(alpha = 0.92f), Color(0xFF0D1D40).copy(alpha = 0.95f))
                )
            )
            .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            "المساعد بالنت (اختياري)",
            fontSize = 15.5.sp, fontWeight = FontWeight.Black,
            color = SalawatiColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            "أسئلة التطبيق وبياناتك بيجاوبها المساعد من غير نت زي ما هي. " +
                "الأسئلة العامة بره التطبيق بيجاوبها بالنت بمفتاحك المجاني من OpenRouter " +
                "(النماذج المجانية حدها 50 سؤال في اليوم). " +
                "المفتاح بيتحفظ على جهازك بس، ومش بيروح في النسخة الاحتياطية، " +
                "ومش بيتبعت غير لخدمة الذكاء نفسها مع سؤالك بس.",
            fontSize = 12.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "١) دوس الزرار اللي تحت واعمل حساب مجاني في OpenRouter.\n" +
                "٢) من صفحة المفاتيح دوس إنشاء مفتاح وانسخه.\n" +
                "٣) الصقه هنا ودوس حفظ، وبعدين اختبر الاتصال.",
            fontSize = 12.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(9.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)))
                .border(1.dp, Color(0xFFFFE9A8), RoundedCornerShape(14.dp))
                .clickable {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://openrouter.ai/keys"))
                        )
                    } catch (_: Throwable) {
                        status = "مش قادر أفتح المتصفح، افتح openrouter.ai/keys بنفسك."
                    }
                }
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "افتح موقع إنشاء المفتاح المجاني",
                fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color(0xFF2A1E03)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = keyInput,
            onValueChange = { keyInput = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    if (keySaved) "مفتاح محفوظ على جهازك — الصق مفتاح جديد للتغيير"
                    else "الصق مفتاح OpenRouter هنا",
                    color = SalawatiColors.TextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None
            else PasswordVisualTransformation(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = SalawatiColors.TextPrimary,
                unfocusedTextColor = SalawatiColors.TextPrimary,
                focusedBorderColor = SalawatiColors.Gold,
                unfocusedBorderColor = SalawatiColors.Gold.copy(alpha = 0.45f),
                focusedContainerColor = Color(0xFF0D1D40).copy(alpha = 0.9f),
                unfocusedContainerColor = Color(0xFF0D1D40).copy(alpha = 0.9f),
                cursorColor = SalawatiColors.Gold
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            AssistantSettingsButton(if (showKey) "إخفاء" else "إظهار", Modifier.weight(1f)) {
                showKey = !showKey
            }
            AssistantSettingsButton("حفظ المفتاح", Modifier.weight(1.4f)) {
                val k = keyInput.trim()
                if (k.isBlank()) {
                    status = "الصق المفتاح الأول وبعدين دوس حفظ."
                } else {
                    AssistantKeyStore.save(context, k)
                    keyInput = ""
                    onKeySavedChanged(true)
                    status = "اتحفظ المفتاح على جهازك ✓ دلوقتي اسأل أي سؤال عام وهيتجاوب بالنت."
                }
            }
            AssistantSettingsButton(
                if (testing) "بيختبر…" else "اختبار الاتصال",
                Modifier.weight(1.4f)
            ) {
                if (!testing) {
                    val k = keyInput.trim().ifBlank { AssistantKeyStore.get(context) }
                    if (k.isBlank()) {
                        status = "مفيش مفتاح لسه، الصقه أو احفظه الأول."
                    } else {
                        testing = true
                        status = "بيختبر الاتصال…"
                        scope.launch {
                            status = try {
                                val probe = withContext(Dispatchers.IO) { testOpenRouterKey(k) }
                                "الاتصال شغال والمفتاح سليم ✓ رد النموذج: $probe"
                            } catch (e: AssistantOnlineException) {
                                e.message ?: "الاتصال ما اشتغلش، حاول تاني."
                            } finally {
                                testing = false
                            }
                        }
                    }
                }
            }
            if (keySaved) {
                AssistantSettingsButton("حذف", Modifier.weight(1f)) {
                    AssistantKeyStore.clear(context)
                    keyInput = ""
                    onKeySavedChanged(false)
                    status = "اتحذف المفتاح من الجهاز، والمساعد هيرجع يجاوب عن التطبيق بس."
                }
            }
        }
        if (status.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                status,
                fontSize = 12.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold,
                color = SalawatiColors.Gold
            )
        }
    }
}

@Composable
private fun AssistantSettingsButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF16336E).copy(alpha = 0.9f))
            .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text, fontSize = 13.sp, fontWeight = FontWeight.Black,
            color = SalawatiColors.TextPrimary
        )
    }
}


/**
 * Assistant chat history (v4.32): kept locally only in its own
 * private preferences, capped at the last 200 messages. It is NOT
 * part of the app payload, so it never enters the Drive/file backup,
 * and nothing from it is sent online — only the current question is.
 */
private object AssistantChatHistory {
    private const val PREFS = "zad_assistant_chat"
    private const val KEY = "messages_json"
    private const val MAX_MESSAGES = 200

    fun load(context: Context): List<ChatMessage> = try {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty()
        if (raw.isBlank()) emptyList() else {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val text = safeJsonText(o, "text")
                    if (text.isBlank()) continue
                    add(
                        ChatMessage(
                            fromUser = o.optBoolean("fromUser", false),
                            text = text,
                            action = runCatching {
                                AssistantAction.valueOf(o.optString("action"))
                            }.getOrNull(),
                            id = o.optLong("id", i.toLong())
                        )
                    )
                }
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun save(context: Context, messages: List<ChatMessage>) {
        try {
            val arr = JSONArray()
            messages.takeLast(MAX_MESSAGES).forEach { m ->
                arr.put(
                    JSONObject()
                        .put("fromUser", m.fromUser)
                        .put("text", m.text)
                        .put("action", m.action?.name ?: JSONObject.NULL)
                        .put("id", m.id)
                )
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, arr.toString()).apply()
        } catch (_: Exception) {
            // History is a convenience; never break the chat for it.
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }
}

/**
 * The user's own OpenRouter key, kept in its own private preferences
 * file on the device only. It is deliberately NOT part of the app
 * payload, so it never enters the Google Drive backup, and it is
 * never logged.
 */
private object AssistantKeyStore {
    private const val PREFS = "zad_assistant"
    private const val KEY = "openrouter_api_key"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty().trim()

    fun save(context: Context, key: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, key.trim()).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }
}

private class AssistantOnlineException(message: String) : Exception(message)

private fun openRouterConnection(path: String, apiKey: String): HttpURLConnection =
    (URL("https://openrouter.ai/api/v1$path").openConnection() as HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 45000
        setRequestProperty("Authorization", "Bearer $apiKey")
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("X-Title", "Zad")
    }

private fun onlineErrorFor(code: Int): AssistantOnlineException = when (code) {
    401, 403 -> AssistantOnlineException(
        "المفتاح مش سليم أو اتلغى. راجع المفتاح من أيقونة الترس فوق، أو اعمل مفتاح جديد مجاني."
    )
    429 -> AssistantOnlineException(
        "الحد المجاني لأسئلة النت خلص دلوقتي (50 سؤال في اليوم للمفتاح المجاني) " +
            "أو النموذج مشغول. حاول بعد شوية أو بكرة، وأسئلة التطبيق شغالة من غير نت زي ما هي."
    )
    402 -> AssistantOnlineException(
        "حساب OpenRouter محتاج رصيد للنماذج المدفوعة، لكن النماذج المجانية شغالة بالمفتاح المجاني. " +
            "راجع حسابك أو حاول تاني بعد شوية."
    )
    404, 408, 500, 502, 503, 504 -> AssistantOnlineException(
        "النموذج المجاني مشغول دلوقتي، حاول تسأل تاني بعد شوية."
    )
    else -> AssistantOnlineException(
        "خدمة الذكاء ردت بخطأ، حاول تاني بعد شوية."
    )
}

/**
 * Reads a text field safely. org.json's optString turns a JSON null
 * into the literal word "null" (the v4.30 bug ALaa saw when a free
 * reasoning model returned content:null), so never use it directly
 * on model output. Handles plain strings and content-part arrays.
 */
private fun safeJsonText(obj: JSONObject?, field: String): String {
    if (obj == null || obj.isNull(field)) return ""
    return when (val v = obj.opt(field)) {
        is String -> v.trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
        is JSONArray -> buildString {
            for (i in 0 until v.length()) {
                val part = v.optJSONObject(i)
                val t = safeJsonText(part, "text").ifBlank { safeJsonText(part, "content") }
                if (t.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append(t)
                }
            }
        }.trim()
        else -> ""
    }
}

/** Extracts the reply text, or "" when the model returned none. */
private fun extractOnlineReply(raw: String): String {
    val root = JSONObject(raw)
    // OpenRouter can return HTTP 200 with an embedded error object.
    val error = root.optJSONObject("error")
    if (error != null) {
        val code = error.optInt("code", 0)
        if (code != 0) throw onlineErrorFor(code)
        throw AssistantOnlineException("النموذج المجاني مشغول دلوقتي، حاول تسأل تاني بعد شوية.")
    }
    val choice = root.optJSONArray("choices")?.optJSONObject(0)
    val message = choice?.optJSONObject("message")
    val content = safeJsonText(message, "content")
    if (content.isNotBlank()) return content
    // Some free reasoning models put the answer only in reasoning.
    // Use it only when it actually reads like an Arabic reply, never
    // raw English chain-of-thought.
    val reasoning = safeJsonText(message, "reasoning")
        .ifBlank { safeJsonText(message, "reasoning_content") }
    if (reasoning.isNotBlank() && reasoning.any { it in '\u0600'..'\u06FF' }) {
        return reasoning
    }
    return ""
}

private fun openRouterChat(apiKey: String, model: String, question: String, maxTokens: Int): String {
    val body = JSONObject().apply {
        put("model", model)
        put("max_tokens", maxTokens)
        put("temperature", 0.4)
        // Keep reasoning models from spending the whole budget on
        // hidden thinking and returning content:null.
        put("reasoning", JSONObject().put("effort", "low").put("exclude", true))
        put(
            "messages",
            JSONArray()
                .put(
                    JSONObject()
                        .put("role", "system")
                        .put(
                            "content",
                            "أنت مساعد تطبيق «زاد» الإسلامي. رد بالعربية البسيطة وباختصار، " +
                                "في نطاق التطبيق والدين بشكل عام. لا تدّعِ معرفة بيانات " +
                                "المستخدم الشخصية لأنها لا تصلك. في مسائل الفتوى والحلال " +
                                "والحرام المختلف فيها نبّه بلطف أن الفتوى تؤخذ من أهل العلم. " +
                                "لا تخترع أحاديث أو آيات، وإن لم تكن متأكداً قل ذلك."
                        )
                )
                .put(JSONObject().put("role", "user").put("content", question))
        )
    }
    val conn = openRouterConnection("/chat/completions", apiKey)
    try {
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        if (code !in 200..299) {
            // Read (and discard) the error body; the user only ever
            // sees the clear Arabic message for the status code.
            runCatching { conn.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() }
            throw onlineErrorFor(code)
        }
        val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
        return extractOnlineReply(raw)
    } finally {
        conn.disconnect()
    }
}

/**
 * Asks a free OpenRouter model. Only the user's question itself is
 * sent, never their prayer/adhkar data or profile. The system prompt
 * keeps replies short, Arabic, and inside the app's scope, and makes
 * clear that fatwa belongs to qualified scholars.
 */
private fun askOpenRouter(apiKey: String, question: String): String {
    try {
        val first = openRouterChat(apiKey, "openrouter/free", question, 1500)
        if (first.isNotBlank()) return first
        // Empty reply (e.g. reasoning-only model): retry once on a
        // specific free non-reasoning model before giving up.
        val retry = openRouterChat(
            apiKey, "meta-llama/llama-3.3-70b-instruct:free", question, 1500
        )
        if (retry.isNotBlank()) return retry
        throw AssistantOnlineException(
            "الرد وصل فاضي من النموذج المجاني، حاول تسأل تاني بعد شوية."
        )
    } catch (e: AssistantOnlineException) {
        throw e
    } catch (e: IOException) {
        throw AssistantOnlineException(
            "مفيش إنترنت دلوقتي أو الاتصال قطع، فمش قادر أجاوب على السؤال ده. " +
                "أسئلة التطبيق شغالة من غير نت زي ما هي."
        )
    } catch (e: Exception) {
        throw AssistantOnlineException("حصلت مشكلة وأنا بجيب الرد، حاول تاني.")
    }
}

/**
 * Real connection test: validates the key, then asks one tiny
 * question so the user knows the whole path works before asking.
 * Returns the model's short reply. Uses one free question.
 */
private fun testOpenRouterKey(apiKey: String): String {
    val conn = openRouterConnection("/key", apiKey)
    try {
        conn.requestMethod = "GET"
        val code = conn.responseCode
        if (code !in 200..299) throw onlineErrorFor(code)
        conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
    } catch (e: AssistantOnlineException) {
        throw e
    } catch (e: IOException) {
        throw AssistantOnlineException(
            "مفيش إنترنت دلوقتي أو الاتصال قطع. وصّل النت وحاول تاني."
        )
    } finally {
        conn.disconnect()
    }
    return askOpenRouter(apiKey, "رد بكلمة واحدة بس: تمام")
}

@Composable
private fun MessageBubble(msg: ChatMessage, robotAnimated: Boolean, onNavigate: (AssistantAction) -> Unit) {
    // Replies (and questions) rise in softly instead of popping (v4.18):
    // fade + gentle slide up + slight scale, once per message.
    var appeared by remember(msg.id) { mutableStateOf(false) }
    LaunchedEffect(msg.id) { appeared = true }
    AnimatedVisibility(
        visible = appeared,
        enter = fadeIn(tween(300)) +
            slideInVertically(tween(340)) { it / 3 } +
            scaleIn(tween(340), initialScale = 0.92f)
    ) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.fromUser) Arrangement.Start else Arrangement.End,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!msg.fromUser) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF33599F), Color(0xFF0D1E42))))
                    .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.8f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                ZadRobotIcon(
                    modifier = Modifier.size(30.dp),
                    animate = robotAnimated,
                    // Latest reply's robot blinks/bounces as it lands.
                    tapSignal = if (robotAnimated && msg.id > 0) msg.id.toInt() else 0
                )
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
}


/**
 * Zad's assistant robot (v4.16): a hollow (outline-only, transparent
 * inside) gold robot drawn on Canvas in the app's drawn-icon style.
 * It blinks on its own, floats gently, sways its antenna, reacts to
 * taps with a blink and a bounce, and while [thinking] its antenna
 * light pulses. Only the instances that pass [animate] run the loops,
 * so a long chat does not animate every bubble avatar.
 */
@Composable
fun ZadRobotIcon(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    thinking: Boolean = false,
    eyesClosed: Boolean = false,
    tapSignal: Int = 0
) {
    val transition = rememberInfiniteTransition(label = "zadRobot")
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = if (thinking) 1600 else 3600
                1f at 0
                1f at (durationMillis * 0.86f).toInt()
                0.08f at (durationMillis * 0.92f).toInt()
                1f at (durationMillis * 0.97f).toInt()
                1f at durationMillis
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "robotBlink"
    )
    val floatPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (thinking) 1100 else 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robotFloat"
    )
    val pressEye by animateFloatAsState(
        targetValue = if (eyesClosed) 0.08f else 1f,
        animationSpec = tween(120),
        label = "robotPressEye"
    )
    val tapScale = remember { Animatable(1f) }
    val tapEye = remember { Animatable(1f) }
    LaunchedEffect(tapSignal) {
        if (tapSignal > 0) {
            launch {
                tapEye.animateTo(0.08f, tween(90))
                tapEye.animateTo(1f, tween(160))
            }
            tapScale.animateTo(1.14f, tween(110))
            tapScale.animateTo(0.96f, tween(110))
            tapScale.animateTo(1f, tween(140))
        }
    }
    val eyeOpen = if (animate) minOf(blink, pressEye, tapEye.value) else minOf(pressEye, tapEye.value)
    val bobPx = if (animate) sin(floatPhase) * 3f else 0f
    val sway = if (animate) sin(floatPhase * 0.5f) else 0f
    val antennaPulse = if (thinking && animate) 0.75f + 0.45f * (0.5f + 0.5f * sin(floatPhase * 2f)) else 1f

    Canvas(
        modifier = modifier.graphicsLayer {
            translationY = bobPx
            scaleX = tapScale.value
            scaleY = tapScale.value
        }
    ) {
        val w = size.width
        val h = size.height
        val gold = Brush.verticalGradient(
            listOf(Color(0xFFFFF0B3), SalawatiColors.Gold, SalawatiColors.GoldDark)
        )
        val stroke = w * 0.065f
        val headLeft = w * 0.16f
        val headTop = h * 0.30f
        val headW = w * 0.68f
        val headH = h * 0.52f
        val corner = CornerRadius(w * 0.16f, w * 0.16f)

        // Antenna: sways gently, its light pulses while thinking.
        val antennaBase = Offset(w * 0.5f, headTop)
        val antennaTip = Offset(w * (0.5f + 0.07f * sway), h * 0.13f)
        drawLine(gold, antennaBase, antennaTip, strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
        drawCircle(
            gold,
            radius = w * 0.055f * antennaPulse,
            center = antennaTip,
            style = Stroke(width = stroke * 0.75f)
        )
        if (thinking) {
            drawCircle(SalawatiColors.Gold, radius = w * 0.028f * antennaPulse, center = antennaTip)
        }

        // Ears: hollow side knobs.
        drawRoundRect(
            gold,
            topLeft = Offset(w * 0.055f, h * 0.47f),
            size = Size(w * 0.09f, h * 0.2f),
            cornerRadius = CornerRadius(w * 0.045f, w * 0.045f),
            style = Stroke(width = stroke * 0.85f)
        )
        drawRoundRect(
            gold,
            topLeft = Offset(w * 0.855f, h * 0.47f),
            size = Size(w * 0.09f, h * 0.2f),
            cornerRadius = CornerRadius(w * 0.045f, w * 0.045f),
            style = Stroke(width = stroke * 0.85f)
        )

        // Head: outline only, transparent inside (مفرّغ).
        drawRoundRect(
            gold,
            topLeft = Offset(headLeft, headTop),
            size = Size(headW, headH),
            cornerRadius = corner,
            style = Stroke(width = stroke)
        )

        // Eyes: gold ovals that squash shut when blinking.
        val eyeR = w * 0.062f
        val eyeY = h * 0.52f
        listOf(w * 0.36f, w * 0.64f).forEach { eyeX ->
            val eyeH = (eyeR * 2f * eyeOpen).coerceAtLeast(stroke * 0.55f)
            drawOval(
                gold,
                topLeft = Offset(eyeX - eyeR, eyeY - eyeH / 2f),
                size = Size(eyeR * 2f, eyeH)
            )
        }

        // Mouth: a small smile, or a tiny "o" while thinking.
        if (thinking) {
            drawCircle(
                gold,
                radius = w * 0.035f,
                center = Offset(w * 0.5f, h * 0.70f),
                style = Stroke(width = stroke * 0.7f)
            )
        } else {
            drawArc(
                gold,
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.40f, h * 0.60f),
                size = Size(w * 0.20f, h * 0.16f),
                style = Stroke(width = stroke * 0.8f, cap = StrokeCap.Round)
            )
        }

        // Chin/neck hint under the head.
        drawLine(
            gold,
            Offset(w * 0.42f, h * 0.90f),
            Offset(w * 0.58f, h * 0.90f),
            strokeWidth = stroke * 0.8f,
            cap = StrokeCap.Round
        )
    }
}

/** "Typing" bubble shown while the robot thinks before replying. */
@Composable
private fun TypingBubble() {
    val transition = rememberInfiniteTransition(label = "typingDots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "typingPhase"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF33599F), Color(0xFF0D1E42))))
                .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.8f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            ZadRobotIcon(modifier = Modifier.size(30.dp), thinking = true)
        }
        Spacer(modifier = Modifier.width(7.dp))
        val shape = RoundedCornerShape(
            topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp
        )
        Row(
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1C3468).copy(alpha = 0.95f), Color(0xFF0D1D40).copy(alpha = 0.97f))
                    )
                )
                .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.4f), shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "بيكتب",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
            Spacer(modifier = Modifier.width(7.dp))
            repeat(3) { i ->
                val lift = (0.5f + 0.5f * sin(phase - i * 0.9f))
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .graphicsLayer { translationY = -lift * 5f }
                        .size(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SalawatiColors.Gold.copy(alpha = 0.45f + 0.55f * lift))
                )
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

    // General questions the local memory cannot answer go online with
    // the user's own key (v4.17); app how-to questions stay local.
    val appHowTo = has(
        "ازاي اغير", "ازاي اعمل", "ازاي احدث", "ازاي اضيف", "ازاي اشغل",
        "اعدادات", "في التطبيق", "في البرنامج"
    )
    val generalQuestion = has(
        "فضل", "حكم", "دعاء", "اشرح", "شرح", "معنى", "حديث", "ايه في القران",
        "قصه", "من هو", "لماذا", "ليه", "الوضوء", "التيمم", "الزكاه",
        "الصيام", "رمضان", "الحج", "العمره", "الجنازه", "الاستخاره",
        "الرقية", "الرقية الشرعية", "كيف اصلي", "ازاي اصلي", "سنه", "بدعه",
        "حلال", "حرام", "فتوى", "القيامه", "الجنه", "النار", "الملائكه"
    )
    if (generalQuestion && !appHowTo) {
        return AssistantReply(
            text = "السؤال ده بره ذاكرتي المحلية، وأقدر أجاوبه بالنت لو حطيت مفتاحك " +
                "المجاني من OpenRouter: دوس أيقونة الترس فوق في شاشة المساعد، " +
                "وهتلاقي شرح خطوة بخطوة وزرار يفتح موقع إنشاء المفتاح (50 سؤال مجاناً في اليوم). " +
                "لحد ما تحطه، اسألني عن التطبيق نفسه: الصلاة الجاية، نقاطك، أذكارك، ملخص الأسبوع.",
            needsOnline = true
        )
    }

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
        // Mushaf/khatma (v4.37): answered from the real saved state,
        // before anything that could send the question online.
        has("ختمه", "ختمتي", "وردي", "ورد اليوم", "ورد النهارد", "اخر موضع",
            "وقفت فين", "وقفت عند", "المصحف", "اكمل قراءه", "اكمل من حيث") -> {
            val khatma = com.salawati.app.quran.QuranKhatma.info(settings, state.todayKey)
            val lastLabel = if (settings.quranLastSurah in 1..114) {
                com.salawati.app.quran.QuranMeta.labelOf(
                    settings.quranLastSurah, settings.quranLastAyah
                )
            } else {
                null
            }
            val text = when {
                khatma == null && lastLabel == null ->
                    "لسه مابدأتش قراءة في المصحف. افتح المصحف من الرئيسية، " +
                        "وابدأ من الفاتحة أو اعمل ختمة: ورد اليوم +50 نقطة، " +
                        "وإتمام الختمة +1000 نقطة 🌿"
                khatma == null ->
                    "آخر موضع وقفت عنده: $lastLabel. ولسه مفيش ختمة شغالة، " +
                        "تقدر تبدأ ختمة من صفحة المصحف وتختار مدتها، " +
                        "وورد اليوم عليها +50 نقطة وإتمامها +1000 نقطة 🌿"
                khatma.completed ->
                    "أتممت ختمتك 🎉 بارك الله فيك. آخر موضع: " +
                        (lastLabel ?: "نهاية المصحف") +
                        ". تقدر تبدأ ختمة جديدة من صفحة المصحف."
                else -> {
                    val wird = if (khatma.wirdDoneToday) {
                        "ورد النهاردة تم ✓"
                    } else {
                        "ورد النهاردة: " +
                            com.salawati.app.quran.QuranKhatma.rangeLabel(
                                khatma.wirdStartOrdinal, khatma.wirdEndOrdinal
                            ) + " (صفحة ${khatma.wirdStartPage} لحد ${khatma.wirdEndPage})"
                    }
                    "انت في الختمة عند ${khatma.percent}٪، باقي " +
                        "${khatma.remainingAyahs} آية (${khatma.remainingPages} صفحة)، " +
                        "وموعد الإتمام حسب خطتك ${khatma.expectedFinishKey}. $wird. " +
                        "إتمام الورد +50 نقطة وإتمام الختمة +1000 نقطة 🌿"
                }
            }
            AssistantReply(text, AssistantAction.MUSHAF)
        }

        has("السلام عليكم", "اهلا", "مرحبا", "صباح الخير", "مساء الخير", "ازيك") ->
            AssistantReply(
                "وعليكم السلام ورحمة الله 🌿 أهلاً بيك. اسألني عن الصلاة الجاية، " +
                    "أو صليت كام النهاردة، أو نقاطك، أو إزاي تعمل أي حاجة في التطبيق."
            )

        has("شكرا", "بارك الله", "جزاك") ->
            AssistantReply("وفيك بارك الله 🌿 أنا موجود لو احتجت أي حاجة تانية في التطبيق.")

        has("مين انت", "تقدر تعمل", "بتعمل ايه", "مساعده", "ساعدني") ->
            AssistantReply(
                "أنا مساعد زاد المدمج، أجاوبك عن التطبيق وبياناتك الحقيقية من غير إنترنت، " +
                    "والأسئلة العامة أجاوبها بالنت لو حطيت مفتاحك المجاني من أيقونة الترس فوق. " +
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
                "من خانة الصلاة دوس أيقونة الترس فوق، هتلاقي اختيار صوت المؤذن وشريط «حجم صوت الأذان والتذكيرات» اللي بيتحكم في الأذان والصلاة على النبي واقتراب الصلاة والإقامة. " +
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
                    " دوس على خانته في الرئيسية: الصوت مدمج جوه التطبيق نفسه، " +
                    "وتقدر تختار صوتاً من ملفاتك ووقت التكرار من نافذة الوقت، " +
                    if (settings.salawatPauseEnabled) {
                        "وفترة التوقف عندك شغالة من ${settings.salawatPauseStart} " +
                            "لحد ${settings.salawatPauseEnd} فالتذكير ساكت فيها، " +
                            "وتقدر تغيّرها أو تقفلها من نفس الصفحة، " +
                            "صوت بس من غير إشعار في الستارة."
                    } else {
                        "وبيشتغل طول اليوم، صوت بس من غير إشعار في الستارة. " +
                            "ولو عايز فترة التذكير ميشتغلش فيها، فعّل «فترة توقف " +
                            "التذكير» في نفس الصفحة واختار وقت البداية والنهاية بنفسك."
                    },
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
                "المسبحة في الشريط السفلي: الدائرة في النص للعدّ، وتحتتها مربعات الأذكار، " +
                    "دوس على أي مربع عشان تظبط هدف اليوم أو تبدأ تعدّه، وتقدر تضيف ذكر من عندك، " +
                    "ولما تخلّص وردك بيظهر «تم» في المربع. " +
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
                text = "مش متأكد إني فهمتك من ذاكرتي المحلية. لو حطيت مفتاحك المجاني " +
                    "من أيقونة الترس فوق أقدر أجاوب الأسئلة العامة بالنت. " +
                    "وجرّب تسألني عن التطبيق: «الصلاة الجاية إمتى؟» أو «صليت كام النهاردة؟» " +
                    "أو «نقاطي كام؟» أو «أذكار الصباح خلصتها؟» أو «إزاي أغيّر صوت المؤذن؟» " +
                    "أو «ملخص الأسبوع».",
                needsOnline = true
            )
    }
}
