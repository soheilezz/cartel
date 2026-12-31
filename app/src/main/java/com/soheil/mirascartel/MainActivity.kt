package com.soheil.mirascartel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import kotlin.random.Random
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.zIndex

private val Ink = Color(0xFF090B10)
private val Panel = Color(0xFF151922)
private val Panel2 = Color(0xFF202632)
private val Gold = Color(0xFFD8AD62)
private val Red = Color(0xFFB63D45)
private val Green = Color(0xFF3D9B70)
private val Cream = Color(0xFFF1E9D9)
private val Muted = Color(0xFF9AA3B1)
private val Lalezar = FontFamily(Font(R.font.lalezar))
// black lettering with a light halo so it stays readable on the red and green frames
private val OnFrame = TextStyle(fontFamily = Lalezar, shadow = Shadow(Color(0xCCFFE9A8), Offset.Zero, 14f))

private data class Role(val title: String, val team: String, val description: String)
private data class Player(val name: String, val role: Role)
private data class Mission(val number: Int, val size: Int)
private data class Snap(
    val phase: String, val mission: Int, val dealer: Int, val receiver: Int, val escort1: Int, val escort2: Int,
    val members: List<Int>, val cards: Map<Int, String>, val cardIndex: Int, val wanted: Set<Int>,
    val cartel: Int, val mexico: Int, val shotUsed: Boolean, val shotMessage: String, val out: Int,
    val skipped: Boolean, val status: String, val winner: String
)

private val roles = listOf(
    Role("پابلو", "کارتل", "رئیس کارتل. در شب اول دو نفر از سه مکزیکی را می‌شناسد."),
    Role("ماریا", "کارتل", "در شب اول پابلو و هکتور را می‌بیند، اما تشخیص نمی‌دهد کدام‌یک پابلو است."),
    Role("عضو کارتل ۱", "کارتل", "عضو تیم کارتل. با موفقیت محموله‌ها را به مقصد برسانید."),
    Role("عضو کارتل ۲", "کارتل", "عضو تیم کارتل. با موفقیت محموله‌ها را به مقصد برسانید."),
    Role("عضو کارتل ۳", "کارتل", "عضو تیم کارتل. با موفقیت محموله‌ها را به مقصد برسانید."),
    Role("سانتوس", "مکزیکی‌ها", "یک فرصت شلیک دارد. اگر پابلو را درست هدف بگیرد، مکزیکی‌ها فوراً برنده می‌شوند."),
    Role("هکتور", "مکزیکی‌ها", "در شب اول برای ماریا شبیه پابلو دیده می‌شود."),
    Role("خوزه", "مکزیکی‌ها", "پابلو در شب اول او را نمی‌شناسد.")
)

private val missions = listOf(
    Mission(1, 3), Mission(2, 3), Mission(3, 3),
    Mission(4, 4), Mission(5, 3), Mission(6, 4)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CartelApp() }
    }
}

@Composable
private fun CartelApp() {
    var page by remember { mutableStateOf("home") }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cartel", Context.MODE_PRIVATE) }
    var names by remember {
        val saved = prefs.getString("names", "").orEmpty().split("\n")
        mutableStateOf(List(8) { saved.getOrElse(it) { "" } })
    }
    var players by remember { mutableStateOf<List<Player>>(emptyList()) }
    var revealIndex by remember { mutableIntStateOf(0) }
    var missionIndex by remember { mutableIntStateOf(0) }
    var dealerIndex by remember { mutableIntStateOf(0) }
    var receiverIndex by remember { mutableIntStateOf(-1) }
    var dealerEscort by remember { mutableIntStateOf(-1) }
    var receiverEscort by remember { mutableIntStateOf(-1) }
    var phase by remember { mutableStateOf("dealer") }
    var votes by remember { mutableStateOf(List(8) { false }) }
    var missionMembers by remember { mutableStateOf<List<Int>>(emptyList()) }
    var wanted by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var cards by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var cartelPoints by remember { mutableIntStateOf(0) }
    var mexicoPoints by remember { mutableIntStateOf(0) }
    var shotUsed by remember { mutableStateOf(false) }
    var shotMessage by remember { mutableStateOf("") }
    var skippedRound by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var winner by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(List(8) { it }) }
    var santosOut by remember { mutableIntStateOf(-1) }
    var history by remember { mutableStateOf<List<Snap>>(emptyList()) }
    var beforeShot by remember { mutableStateOf("receiver") }

    val currentMission = missions.getOrNull(missionIndex)
    val dealer = players.getOrNull(dealerIndex)
    val receiver = players.getOrNull(receiverIndex)
    val yesVotes = votes.count { it }

    LaunchedEffect(names, order) {
        prefs.edit().putString("names", order.joinToString("\n") { names[it].replace("\n", " ") }).apply()
    }

    fun snap() = Snap(phase, missionIndex, dealerIndex, receiverIndex, dealerEscort, receiverEscort, missionMembers, cards, cardIndex,
        wanted, cartelPoints, mexicoPoints, shotUsed, shotMessage, santosOut, skippedRound, statusMessage, winner)
    fun remember_(s: Snap = snap()) { history = history + s }
    fun restore(s: Snap) {
        phase = s.phase; missionIndex = s.mission; dealerIndex = s.dealer; receiverIndex = s.receiver
        dealerEscort = s.escort1; receiverEscort = s.escort2; missionMembers = s.members; cards = s.cards; cardIndex = s.cardIndex
        wanted = s.wanted; cartelPoints = s.cartel; mexicoPoints = s.mexico; shotUsed = s.shotUsed; shotMessage = s.shotMessage
        santosOut = s.out; skippedRound = s.skipped; statusMessage = s.status; winner = s.winner
    }
    fun goBack() {
        when (page) {
            "setup", "rules" -> page = "home"
            "reveal" -> { if (revealIndex > 0) revealIndex-- else page = "setup" }
            else -> { if (page == "game" && phase == "shot") phase = beforeShot
                else if (history.isNotEmpty()) { restore(history.last()); history = history.dropLast(1); page = "game" }
                else if (page == "game") { revealIndex = 7; page = "reveal" }
                else page = "home" }
        }
    }

    fun nextEligibleDealer(start: Int, currentWanted: Set<Int>, missionNo: Int): Int {
        for (step in 0 until 8) {
            val idx = (start + step) % 8
            val blocked = currentWanted.contains(idx) || idx == santosOut
            if (!blocked) return idx
        }
        return start % 8
    }

    fun beginMission(index: Int, startDealer: Int, currentWanted: Set<Int>) {
        missionIndex = index
        dealerIndex = nextEligibleDealer(startDealer, currentWanted, index + 1)
        receiverIndex = -1
        dealerEscort = -1
        receiverEscort = -1
        missionMembers = emptyList()
        cards = emptyMap()
        cardIndex = 0
        votes = List(8) { false }
        phase = "receiver"
        statusMessage = ""
        skippedRound = false
        page = "game"
    }

    fun finishMission() {
        val skipped = cards.isEmpty()
        val stolen = cards.values.any { it == "سرقت" }
        if (!skipped) { if (stolen) mexicoPoints++ else cartelPoints++ }
        if (!skipped) wanted = missionMembers.toSet()
        val msg = if (skipped) "عملیات به دلیل رأی ناکافی رد شد؛ امتیازی ثبت نشد." else if (stolen) "محموله سرقت شد؛ امتیاز برای مکزیکی‌ها" else "محموله سالم رسید؛ امتیاز برای کارتل"
        statusMessage = msg
        winner = when {
            cartelPoints >= 4 -> "کارتل"
            mexicoPoints >= 3 -> "مکزیکی‌ها"
            missionIndex == 5 -> if (cartelPoints > mexicoPoints) "کارتل" else "مکزیکی‌ها"
            else -> ""
        }
        phase = "result"
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold, secondary = Red, background = Ink, surface = Panel,
            onPrimary = Ink, onSecondary = Cream, onBackground = Cream, onSurface = Cream
        )
    ) {
        ProvideTextStyle(TextStyle(fontFamily = Lalezar, shadow = Shadow(Color.Black, Offset(0f, 3f), 6f))) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            Image(painterResource(R.drawable.bg), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Text("میراث کارتل", color = Gold, fontSize = 34.sp)
                    Column(horizontalAlignment = Alignment.End) {
                        BackHandler(enabled = page != "home") { goBack() }
                        if (page != "home") TextButton(onClick = { goBack() }) { Text("‹ بازگشت", color = Gold, fontSize = 18.sp) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(Brush.horizontalGradient(listOf(Red, Gold, Color.Transparent))))
                Spacer(Modifier.height(18.dp))

                when (page) {
                    "home" -> {
                        Row(Modifier.fillMaxWidth()) {
                            Image(painterResource(R.drawable.logo_cartel), null, Modifier.weight(1f).aspectRatio(1f))
                            Image(painterResource(R.drawable.logo_mexico), null, Modifier.weight(1f).aspectRatio(1f))
                        }
                        Text("پرونده محرمانه", color = Gold, fontSize = 12.sp, letterSpacing = 3.sp)
                        Text("میراث یک کارتل", color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(14.dp))
                        Text("شش عملیات. هشت بازیکن. یک خیانتکار در هر سایه.", color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(28.dp))
                        ActionButton("شروع بازی جدید", "START NEW OPERATION") {
                            players = emptyList(); winner = ""; cartelPoints = 0; mexicoPoints = 0; shotUsed = false
                            page = "setup"
                        }
                        Spacer(Modifier.height(12.dp))
                        if (players.isNotEmpty() && winner.isBlank()) {
                            Spacer(Modifier.height(10.dp))
                            ActionButton("بازگشت به بازی", "RESUME CURRENT GAME") { page = "game" }
                        }
                        ActionButton("قوانین بازی", "FIELD MANUAL", outlined = true) { page = "rules" }
                        Spacer(Modifier.weight(1f))
                        Credit()
                    }
                    "setup" -> {
                        Header("فهرست بازیکنان", "نام هر هشت بازیکن را وارد کنید")
                        Text("دستهٔ ≡ را نگه دار و بکش بالا یا پایین", color = Gold, fontSize = 15.sp)
                        DragNames(names, order, { id, v -> names = names.toMutableList().also { it[id] = v } }, { order = it }, Modifier.weight(1f))
                        ActionButton("تخصیص مخفی نقش‌ها") {
                            val shuffled = roles.shuffled()
                            players = order.mapIndexed { i, id -> Player(names[id].ifBlank { "بازیکن ${id + 1}" }, shuffled[i]) }
                            revealIndex = 0
                            page = "reveal"
                        }
                    }
                    "reveal" -> {
                        var shown by remember(revealIndex) { mutableStateOf(false) }
                        val p = players[revealIndex]
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                            Header("توزیع نقش‌ها", "بازیکن ${revealIndex + 1} از ۸")
                            Text(p.name, color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(14.dp))
                            ActionButton(if (shown) "پنهان کردن نقش" else "نمایش نقش من", outlined = !shown) { shown = !shown }
                            AnimatedVisibility(visible = shown) {
                                val isCartel = p.role.team == "کارتل"
                                Framed(if (isCartel) R.drawable.card_cartel else R.drawable.card_mexico, Modifier.fillMaxWidth().padding(top = 12.dp).height(430.dp)) {
                                    Column(Modifier.padding(horizontal = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Image(painterResource(if (isCartel) R.drawable.logo_cartel else R.drawable.logo_mexico), null, Modifier.size(170.dp))
                                        Text(p.role.title, color = Gold, fontSize = 34.sp)
                                        Text(p.role.description, color = Cream, fontSize = 16.sp, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        ActionButton(if (revealIndex == 7) "پنهان کن و شروع بازی" else "پنهان کن و برو نفر بعدی") {
                            shown = false
                            if (revealIndex == 7) {
                                wanted = emptySet(); cartelPoints = 0; mexicoPoints = 0; shotUsed = false
                                winner = ""; shotMessage = ""; santosOut = -1; history = emptyList()
                                beginMission(0, Random.nextInt(8), emptySet())
                            } else revealIndex++
                        }
                    }
                    "game" -> {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("عملیات ${missionIndex + 1} از ۶  (تیم ${currentMission?.size ?: 3} نفره)", color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        ScoreStrip(cartelPoints, mexicoPoints)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Framed(R.drawable.bar_small, Modifier.weight(1f).height(48.dp)) { Text("♛ دیلر: ${dealer?.name ?: "—"}", color = Cream, fontSize = 17.sp, maxLines = 1) }
                            Framed(R.drawable.bar_small, Modifier.weight(1f).height(48.dp)) { Text("رسیور: ${receiver?.name ?: "—"}", color = Cream, fontSize = 17.sp, maxLines = 1) }
                        }
                        if (!shotUsed && winner.isBlank() && phase != "cards" && phase != "shot") {
                            Framed(R.drawable.banner_santos, Modifier.fillMaxWidth().height(96.dp).clickable { beforeShot = phase; phase = "shot" }) {
                                Text("فرصت شلیک سانتوس", color = Gold, fontSize = 23.sp, modifier = Modifier.padding(start = 70.dp))
                                Image(painterResource(R.drawable.logo_santos), null, Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(90.dp))
                            }
                        }
                        if (shotUsed && shotMessage.isNotBlank() && phase != "shotResult") Text(shotMessage, color = Muted, fontSize = 12.sp)

                        when (phase) {
                            "receiver" -> {
                                Text("DEALER، گیرنده را انتخاب کن", color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                            "vote" -> {
                                Text("رأی‌گیری برای تأیید DEALER و RECEIVER", color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("دیلر: ${dealer?.name}  |  رسیور: ${receiver?.name}", color = Gold, fontSize = 13.sp)
                                val alive = if (santosOut >= 0) 7 else 8
                                Text("تعداد رأی موافق را وارد کن؛ حد نصاب ۴ از $alive است.", color = Muted, fontSize = 12.sp)
                                var voteCount by remember(missionIndex, receiverIndex) { mutableIntStateOf(0) }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    TextButton(onClick = { voteCount = (voteCount - 1).coerceAtLeast(0) }) { Text("−", color = Gold, fontSize = 28.sp) }
                                    Text("$voteCount", color = Cream, fontSize = 38.sp, fontWeight = FontWeight.Black)
                                    TextButton(onClick = { voteCount = (voteCount + 1).coerceAtMost(alive) }) { Text("+", color = Gold, fontSize = 28.sp) }
                                }
                                Text(if (voteCount >= 4) "رأی کافی است" else "کمتر از نصف؛ عملیات رد می‌شود", color = if (voteCount >= 4) Green else Red, fontSize = 12.sp)
                                Spacer(Modifier.height(12.dp))
                                ActionButton("ثبت رأی‌ها", "CONFIRM VOTE") {
                                    remember_()
                                    if (voteCount >= 4) phase = "escorts"
                                    else {
                                        skippedRound = true
                                        dealerIndex = nextEligibleDealer((dealerIndex + 1) % 8, wanted, missionIndex + 1)
                                        statusMessage = "عملیات رد شد؛ هیچ محافظی انتخاب نمی‌شود. دیلر بعدی: ${players[dealerIndex].name}"
                                        phase = "result"
                                    }
                                }
                            }
                            "escorts" -> {
                                val who = if ((currentMission?.size ?: 3) == 3 || receiverEscort < 0) receiver?.name else dealer?.name
                                Text("$who، محافظ انتخاب کن", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            "shot" -> {
                                Text("سانتوس، هدف را انتخاب کن", color = Red, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                ActionButton("انصراف", outlined = true) { phase = beforeShot }
                            }
                            "shotResult" -> {
                                Text(shotMessage, color = Green, fontSize = 18.sp)
                                ActionButton("مشاهده نتیجه بازی", "VIEW RESULT") { page = "winner" }
                            }
                            "cards" -> {
                                if (cardIndex < missionMembers.size) {
                                    val idx = missionMembers[cardIndex]
                                    Text("انتخاب محرمانه کارت", color = Gold, fontSize = 12.sp)
                                    Text("${players[idx].name}، گوشی را بگیر.", color = Cream, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Text("یکی از دو کارت را انتخاب کن؛ انتخابت از بقیه مخفی می‌ماند.", color = Muted, fontSize = 12.sp)
                                    Spacer(Modifier.height(18.dp))
                                    val firstIsTheft = remember(idx, cardIndex) { Random.nextBoolean() }
                                    listOf(firstIsTheft, !firstIsTheft).forEach { theft ->
                                        Framed(R.drawable.frame_yellow, Modifier.fillMaxWidth().padding(bottom = 16.dp).height(130.dp).clickable {
                                            remember_()
                                            cards = cards + (idx to if (theft) "سرقت" else "موفق")
                                            cardIndex++
                                            if (cardIndex >= missionMembers.size) finishMission()
                                        }) {
                                            Text(if (theft) "سرقت محموله" else "ارسال موفق", color = Color.Black, fontSize = 36.sp, style = OnFrame, modifier = Modifier.padding(top = 10.dp))
                                        }
                                    }
                                }
                            }
                            "result" -> {
                                val stolen = cards.values.any { it == "سرقت" }
                                if (!skippedRound) Framed(if (stolen) R.drawable.frame_red else R.drawable.frame_green, Modifier.fillMaxWidth().height(130.dp)) {
                                    Text(if (stolen) "سرقت محموله" else "ارسال موفق", color = Color.Black, fontSize = 36.sp, style = OnFrame, modifier = Modifier.padding(top = 8.dp))
                                }
                                Text(statusMessage, color = Gold, fontSize = 19.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                Text(if (skippedRound) "این عملیات بدون تشکیل تیم رد شد؛ وضعیت تحت تعقیب تغییری نکرد." else "اعضای این عملیات برای عملیات بعد تحت تعقیب ثبت می‌شوند.", color = Muted, fontSize = 12.sp)
                                if (winner.isNotBlank()) {
                                    ActionButton("اعلام برنده", "CASE CLOSED") { page = "winner" }
                                } else {
                                    ActionButton("عملیات بعدی") {
                                        remember_()
                                        if (missionIndex < 5) beginMission(missionIndex + 1, if (skippedRound) dealerIndex else (dealerIndex + 1) % 8, wanted)
                                        else page = "winner"
                                    }
                                }
                            }
                        }
                        if (phase != "cards") {
                            val santos = players.indexOfFirst { it.role.title == "سانتوس" }
                            val selectable = players.indices.filter { i ->
                                i != santosOut && when (phase) {
                                    "receiver" -> i != dealerIndex && i !in wanted
                                    "escorts" -> i != dealerIndex && i != receiverIndex && i != receiverEscort
                                    "shot" -> i != santos
                                    else -> false
                                }
                            }.toSet()
                            PlayerGrid(players, selectable, wanted, santosOut, dealerIndex, receiverIndex, receiverEscort, dealerEscort) { idx ->
                                remember_(if (phase == "shot") snap().copy(phase = beforeShot) else snap())
                                when (phase) {
                                    "receiver" -> { receiverIndex = idx; votes = List(8) { false }; phase = "vote" }
                                    "escorts" -> if ((currentMission?.size ?: 3) == 3) {
                                        receiverEscort = idx
                                        missionMembers = listOf(dealerIndex, receiverIndex, idx)
                                        cardIndex = 0; cards = emptyMap(); phase = "cards"
                                    } else if (receiverEscort < 0) {
                                        receiverEscort = idx
                                    } else {
                                        dealerEscort = idx
                                        missionMembers = listOf(dealerIndex, receiverIndex, receiverEscort, idx)
                                        cardIndex = 0; cards = emptyMap(); phase = "cards"
                                    }
                                    "shot" -> {
                                        shotUsed = true
                                        if (players[idx].role.title == "پابلو") {
                                            winner = "مکزیکی‌ها"; shotMessage = "شلیک به پابلو موفق بود."; phase = "shotResult"
                                        } else {
                                            santosOut = santos
                                            shotMessage = "شلیک اشتباه بود؛ سانتوس از بازی حذف شد و بازی ۷ نفره ادامه دارد."
                                            val team = listOf(dealerIndex, receiverIndex, dealerEscort, receiverEscort)
                                            if (beforeShot == "receiver" && dealerIndex == santos) {
                                                dealerIndex = nextEligibleDealer((santos + 1) % 8, wanted, missionIndex + 1)
                                                phase = "receiver"
                                            } else if (beforeShot != "result" && santos in team) {
                                                if (dealerIndex == santos) dealerIndex = nextEligibleDealer((santos + 1) % 8, wanted, missionIndex + 1)
                                                receiverIndex = -1; dealerEscort = -1; receiverEscort = -1
                                                missionMembers = emptyList(); cards = emptyMap(); cardIndex = 0
                                                phase = "receiver"
                                            } else phase = beforeShot
                                        }
                                    }
                                }
                            }
                            Text("برای دیدن نقش، اسم را نگه دارید", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                        }
                    }
                    "rules" -> {
                        Header("راهنمای عملیات", "قوانین ثبت‌شده در این نسخه")
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val ruleLines = listOf(
                                "۸ بازیکن: ۵ نفر کارتل و ۳ نفر مکزیکی.",
                                "ترتیب عملیات‌ها: ۳، ۳، ۳، ۴، ۳ و ۴ نفر.",
                                "اولین DEALER به‌صورت تصادفی از بین ۸ بازیکن انتخاب می‌شود؛ ترتیب بازی از همان نفر ادامه دارد.",
                                "DEALER یک RECEIVER معرفی می‌کند؛ سپس تعداد رأی موافق وارد می‌شود. حد نصاب ۴ رأی از ۸ است.",
                                "اگر رأی به حد نصاب نرسد، عملیات رد می‌شود، محافظ انتخاب نمی‌شود و DEALER به نفر بعدی مجاز می‌رسد.",
                                "پس از تأیید، در عملیات سه‌نفره RECEIVER یک محافظ انتخاب می‌کند.",
                                "در عملیات چهارم RECEIVER یک محافظ و DEALER یک محافظ انتخاب می‌کنند؛ محافظ‌ها رأی‌گیری ندارند.",
                                "اعضای تیم عملیات قبلی تحت تعقیب‌اند و نمی‌توانند DEALER یا RECEIVER شوند؛ فقط به‌عنوان محافظ قابل انتخاب‌اند.",
                                "افراد تحت تعقیب با نشان WANTED دیده می‌شوند.",
                                "جای نمایش دو کارت ارسال و سرقت در هر نوبت به‌صورت تصادفی عوض می‌شود.",
                                "سانتوس یک بار شلیک دارد؛ اگر پابلو را بزند مکزیکی‌ها برنده‌اند، وگرنه سانتوس حذف می‌شود و بازی ۷ نفره ادامه دارد.",
                                "هر کارت سرقت، امتیاز را به مکزیکی‌ها می‌دهد؛ فقط وقتی همه کارت‌ها موفق باشند، کارتل امتیاز می‌گیرد.",
                                "۴ امتیاز کارتل یا ۳ امتیاز مکزیکی‌ها بازی را تمام می‌کند. سانتوس با شلیک درست به پابلو فوراً برنده می‌شود."
                            )
                            itemsIndexed(ruleLines) { i, line ->
                                Surface(color = Panel.copy(alpha = 0.92f), shape = RoundedCornerShape(12.dp), modifier = Modifier.border(1.dp, Gold, RoundedCornerShape(12.dp))) {
                                    Row(Modifier.padding(13.dp), verticalAlignment = Alignment.Top) {
                                        Text("%02d".format(i + 1), color = Gold, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(12.dp))
                                        Text(line, color = Cream, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                        ActionButton("بازگشت", "BACK") { page = "home" }
                    }
                    "winner" -> {
                        Spacer(Modifier.height(40.dp))
                        Text("CASE CLOSED", color = Gold, fontSize = 12.sp, letterSpacing = 3.sp)
                        Framed(R.drawable.banner_santos, Modifier.fillMaxWidth().height(130.dp)) { Text("تیم $winner برنده شد", color = Gold, fontSize = 28.sp) }
                        ScoreStrip(cartelPoints, mexicoPoints)
                        Spacer(Modifier.height(24.dp))
                        ActionButton("شروع بازی جدید", "NEW FILE") { page = "setup" }
                        ActionButton("صفحه اصلی", "HOME", outlined = true) { page = "home" }
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Text(title, color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    Text(subtitle, color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ScoreStrip(cartel: Int, mexico: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // RTL: the first child is on the right
        TeamCard(R.drawable.logo_mexico, "MEXICO", mexico, 3, R.drawable.card_mexico, Modifier.weight(1f))
        TeamCard(R.drawable.logo_cartel, "CARTEL", cartel, 4, R.drawable.card_cartel, Modifier.weight(1f))
    }
}

@Composable
private fun Credit() {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Soheil Ezzati", color = Gold, fontSize = 20.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/soheil_ezzati"))) }
        }.padding(6.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PhotoCamera, "Instagram", tint = Cream, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("@soheil_ezzati", color = Cream, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun TeamCard(logo: Int, label: String, points: Int, total: Int, frame: Int, modifier: Modifier) {
    Framed(frame, modifier.height(210.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 18.dp)) {
            Image(painterResource(logo), label, Modifier.size(120.dp))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(total) { i ->
                    Framed(R.drawable.score_box, Modifier.size(31.dp)) { if (i < points) Text("✕", color = Color.White, fontSize = 18.sp) }
                }
            }
        }
    }
}

@Composable
private fun Framed(frame: Int, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Image(painterResource(frame), null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
        content()
    }
}

@Composable
private fun DragNames(names: List<String>, order: List<Int>, onName: (Int, String) -> Unit, onOrder: (List<Int>) -> Unit, modifier: Modifier) {
    var dragging by remember { mutableStateOf<Int?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val current by rememberUpdatedState(order)
    val save by rememberUpdatedState(onOrder)
    val pitch = with(LocalDensity.current) { 62.dp.toPx() }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        order.forEachIndexed { position, id ->
            key(id) {
                val active = dragging == id
                Framed(if (active) R.drawable.row_selected else R.drawable.row_normal,
                    Modifier.fillMaxWidth().height(56.dp).zIndex(if (active) 1f else 0f).graphicsLayer { translationY = if (dragging == id) offset else 0f }.rotate(if (active) -1.5f else 0f)
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(64.dp).fillMaxHeight().pointerInput(id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragging = id; offset = 0f },
                                onDragEnd = { dragging = null },
                                onDragCancel = { dragging = null },
                                onDrag = { change, amount ->
                                    change.consume()
                                    offset += amount.y
                                    val from = current.indexOf(id)
                                    val to = if (offset > pitch / 2) from + 1 else if (offset < -pitch / 2) from - 1 else from
                                    if (to != from && to in current.indices) {
                                        save(current.toMutableList().also { it.add(to, it.removeAt(from)) })
                                        offset -= (to - from) * pitch
                                    }
                                }
                            )
                        }, contentAlignment = Alignment.Center) { Text("≡ ${position + 1}", color = Gold, fontSize = 22.sp) }
                        BasicTextField(
                            value = names[id], onValueChange = { onName(id, it) }, singleLine = true, cursorBrush = SolidColor(Gold),
                            textStyle = TextStyle(color = Cream, fontSize = 20.sp, fontFamily = Lalezar, textAlign = TextAlign.Center),
                            modifier = Modifier.weight(1f),
                            decorationBox = { field ->
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    if (names[id].isEmpty()) Text("نام بازیکن", color = Muted, fontSize = 18.sp)
                                    field()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerGrid(players: List<Player>, selectable: Set<Int>, wanted: Set<Int>, out: Int, dealer: Int, receiver: Int, escort1: Int, escort2: Int, onSelect: (Int) -> Unit) {
    var peek by remember { mutableStateOf<Int?>(null) }
    val select by rememberUpdatedState(onSelect)
    val canSelect by rememberUpdatedState(selectable)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        players.indices.forEach { i ->
                    val player = players[i]
                    val tag = when {
                        peek == i -> player.role.title
                        i == out -> "حذف شد"
                        i == dealer -> "دیلر"
                        i == receiver -> "رسیور"
                        i == escort1 || i == escort2 -> "محافظ"
                        i in wanted -> "WANTED"
                        else -> ""
                    }
                    val tagColor = if (peek == i) { if (player.role.team == "کارتل") Color(0xFFFF7A80) else Color(0xFF6FE0A5) } else if (i in wanted) Red else Gold
                    Framed(
                        if (i in wanted) R.drawable.row_wanted else if (i == dealer || i == receiver || i in selectable) R.drawable.row_selected else R.drawable.row_normal,
                        Modifier.fillMaxWidth().height(46.dp)
                            .pointerInput(i) {
                                detectTapGestures(
                                    onTap = { if (i in canSelect) select(i) },
                                    onLongPress = { peek = i },
                                    onPress = { tryAwaitRelease(); peek = null }
                                )
                            },
                    ) {
                        Text(player.name, color = if (i == out) Muted else Cream, fontSize = 19.sp, maxLines = 1)
                        if (tag.isNotEmpty()) Text(tag, color = tagColor, fontSize = 15.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 30.dp))
                    }
        }
    }
}

@Composable
private fun ActionButton(title: String, subtitle: String = "", outlined: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    Framed(if (danger) R.drawable.row_wanted else R.drawable.button_back, Modifier.fillMaxWidth().padding(vertical = 3.dp).height(58.dp).clickable { onClick() }) {
        Text(title, color = if (outlined) Cream else Gold, fontSize = 21.sp, textAlign = TextAlign.Center)
    }
}
