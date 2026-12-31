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

private val Ink = Color(0xFF090B10)
private val Panel = Color(0xFF151922)
private val Panel2 = Color(0xFF202632)
private val Gold = Color(0xFFD8AD62)
private val Red = Color(0xFFB63D45)
private val Green = Color(0xFF3D9B70)
private val Cream = Color(0xFFF1E9D9)
private val Muted = Color(0xFF9AA3B1)
private val CardYellow = Color(0xFFF2C94C)

private data class Role(val title: String, val team: String, val description: String)
private data class Player(val name: String, val role: Role)
private data class Mission(val number: Int, val size: Int)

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
    var names by remember { mutableStateOf(List(8) { "" }) }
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
    var beforeShot by remember { mutableStateOf("receiver") }

    val currentMission = missions.getOrNull(missionIndex)
    val dealer = players.getOrNull(dealerIndex)
    val receiver = players.getOrNull(receiverIndex)
    val yesVotes = votes.count { it }

    fun nextEligibleDealer(start: Int, currentWanted: Set<Int>, missionNo: Int): Int {
        for (step in 0 until 8) {
            val idx = (start + step) % 8
            val blocked = currentWanted.contains(idx)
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
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF241A10), Ink, Color(0xFF050403)))
            )
        ) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Image(painterResource(R.drawable.title_banner), "میراث کارتل", Modifier.height(64.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        if (page != "home") TextButton(onClick = {
                            page = when (page) {
                                "setup" -> "home"
                                "reveal" -> "setup"
                                "rules" -> if (players.isNotEmpty()) "home" else "home"
                                "winner" -> "home"
                                "game" -> when (phase) {
                                    "receiver" -> "home"
                                    "vote" -> { phase = "receiver"; "game" }
                                    "escorts" -> { receiverEscort = -1; dealerEscort = -1; phase = "vote"; "game" }
                                    "shot" -> { phase = beforeShot; "game" }
                                    "cards" -> { receiverEscort = -1; dealerEscort = -1; cards = emptyMap(); cardIndex = 0; phase = "escorts"; "game" }
                                    "result" -> "game"
                                    else -> "home"
                                }
                                else -> "home"
                            }
                        }) { Text("‹ بازگشت", color = Gold) }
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
                            names = List(8) { "" }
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
                        Text("LOCAL PASS & PLAY  •  یک گوشی برای همه", color = Muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                    "setup" -> {
                        Header("فهرست بازیکنان", "نام هر هشت بازیکن را وارد کنید")
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.weight(1f)) {
                            itemsIndexed(names) { index, name ->
                                OutlinedTextField(
                                    value = name, onValueChange = { value -> names = names.toMutableList().also { it[index] = value } },
                                    label = { Text("بازیکن ${index + 1}") }, placeholder = { Text("نام بازیکن را وارد کنید") }, singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = fieldColors()
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(enabled = index > 0, onClick = {
                                        names = names.toMutableList().also { val t = it[index-1]; it[index-1] = it[index]; it[index] = t }
                                    }) { Text("↑ جابه‌جایی به بالا", color = Gold) }
                                    TextButton(enabled = index < 7, onClick = {
                                        names = names.toMutableList().also { val t = it[index+1]; it[index+1] = it[index]; it[index] = t }
                                    }) { Text("↓ پایین", color = Gold) }
                                }
                            }
                        }
                        ActionButton("تخصیص مخفی نقش‌ها", "ASSIGN SECRET ROLES") {
                            val shuffled = roles.shuffled()
                            players = names.mapIndexed { i, n -> Player(n.ifBlank { "بازیکن ${i + 1}" }, shuffled[i]) }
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
                                Surface(color = Panel2, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                                    Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        val isCartel = p.role.team == "کارتل"
                                        Image(painterResource(if (isCartel) R.drawable.logo_cartel else R.drawable.logo_mexico), null, Modifier.size(150.dp))
                                        Text(p.role.title, color = Cream, fontSize = 32.sp, fontWeight = FontWeight.Black)
                                        Text(p.role.description, color = Muted, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        ActionButton(if (revealIndex == 7) "پنهان کن و شروع بازی" else "پنهان کن و برو نفر بعدی") {
                            shown = false
                            if (revealIndex == 7) {
                                wanted = emptySet(); cartelPoints = 0; mexicoPoints = 0; shotUsed = false
                                winner = ""; shotMessage = ""
                                beginMission(0, Random.nextInt(8), emptySet())
                            } else revealIndex++
                        }
                    }
                    "game" -> {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("عملیات ${missionIndex + 1} از ۶  (تیم ${currentMission?.size ?: 3} نفره)", color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        ScoreStrip(cartelPoints, mexicoPoints)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("دیلر: ${dealer?.name ?: "—"}", color = Cream, fontWeight = FontWeight.Bold)
                            Text("رسیور: ${receiver?.name ?: "—"}", color = Cream, fontWeight = FontWeight.Bold)
                        }
                        if (!shotUsed && winner.isBlank() && phase != "cards" && phase != "shot") {
                            Row(Modifier.fillMaxWidth().border(1.dp, Gold, RoundedCornerShape(13.dp)).clickable { beforeShot = phase; phase = "shot" }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(painterResource(R.drawable.logo_santos), null, Modifier.size(56.dp), contentScale = ContentScale.Fit)
                                Text("فرصت شلیک سانتوس", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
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
                                Text("تعداد رأی موافق را وارد کن؛ حد نصاب ۵ از ۸ است.", color = Muted, fontSize = 12.sp)
                                var voteCount by remember(missionIndex, receiverIndex) { mutableIntStateOf(0) }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    TextButton(onClick = { voteCount = (voteCount - 1).coerceAtLeast(0) }) { Text("−", color = Gold, fontSize = 28.sp) }
                                    Text("$voteCount", color = Cream, fontSize = 38.sp, fontWeight = FontWeight.Black)
                                    TextButton(onClick = { voteCount = (voteCount + 1).coerceAtMost(8) }) { Text("+", color = Gold, fontSize = 28.sp) }
                                }
                                Text(if (voteCount >= 5) "رأی کافی است" else "کمتر از نصف + یک؛ عملیات رد می‌شود", color = if (voteCount >= 5) Green else Red, fontSize = 12.sp)
                                Spacer(Modifier.height(12.dp))
                                ActionButton("ثبت رأی‌ها", "CONFIRM VOTE") {
                                    if (voteCount >= 5) phase = "escorts"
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
                                        Surface(color = CardYellow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable {
                                            cards = cards + (idx to if (theft) "سرقت" else "موفق")
                                            cardIndex++
                                            if (cardIndex >= missionMembers.size) finishMission()
                                        }) {
                                            Text(if (theft) "سرقت محموله" else "ارسال موفق", color = if (theft) Color(0xFF9E0B12) else Color(0xFF0B5D2A), fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 22.dp))
                                        }
                                    }
                                }
                            }
                            "result" -> {
                                Text(statusMessage, color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text(if (skippedRound) "این عملیات بدون تشکیل تیم رد شد؛ وضعیت تحت تعقیب تغییری نکرد." else "اعضای این عملیات برای عملیات بعد تحت تعقیب ثبت می‌شوند.", color = Muted, fontSize = 12.sp)
                                if (winner.isNotBlank()) {
                                    ActionButton("اعلام برنده", "CASE CLOSED") { page = "winner" }
                                } else {
                                    ActionButton("عملیات بعدی", "NEXT OPERATION") {
                                        if (missionIndex < 5) beginMission(missionIndex + 1, if (skippedRound) dealerIndex else (dealerIndex + 1) % 8, wanted)
                                        else page = "winner"
                                    }
                                }
                            }
                        }
                        if (phase != "cards") {
                            val santos = players.indexOfFirst { it.role.title == "سانتوس" }
                            val selectable = players.indices.filter { i ->
                                when (phase) {
                                    "receiver" -> i != dealerIndex && i !in wanted
                                    "escorts" -> i != dealerIndex && i != receiverIndex && i != receiverEscort && i !in wanted
                                    "shot" -> i != santos
                                    else -> false
                                }
                            }.toSet()
                            PlayerGrid(players, selectable, wanted, dealerIndex, receiverIndex, receiverEscort, dealerEscort) { idx ->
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
                                            shotMessage = "شلیک اشتباه بود؛ بازی ادامه دارد."
                                            phase = beforeShot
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
                                "DEALER یک RECEIVER معرفی می‌کند؛ سپس تعداد رأی موافق وارد می‌شود. حد نصاب ۵ رأی از ۸ است.",
                                "اگر رأی به حد نصاب نرسد، عملیات رد می‌شود، محافظ انتخاب نمی‌شود و DEALER به نفر بعدی مجاز می‌رسد.",
                                "پس از تأیید، در عملیات سه‌نفره RECEIVER یک محافظ انتخاب می‌کند.",
                                "در عملیات چهارم RECEIVER یک محافظ و DEALER یک محافظ انتخاب می‌کنند؛ محافظ‌ها رأی‌گیری ندارند.",
                                "اعضای تیم عملیات قبلی تحت تعقیب‌اند. در عملیات دوم و سوم، افراد تحت تعقیب نمی‌توانند DEALER یا RECEIVER شوند؛ در عملیات چهارم DEALER نمی‌تواند تحت تعقیب باشد.",
                                "افراد تحت تعقیب در فهرست با نشان قرمز WANTED دیده می‌شوند و قابل انتخاب نیستند.",
                                "جای نمایش دو کارت ارسال و سرقت در هر نوبت به‌صورت تصادفی عوض می‌شود.",
                                "سانتوس در هر مرحله می‌تواند از گزینه شلیک استفاده کند؛ شلیک درست به پابلو برد فوری مکزیکی‌هاست.",
                                "هر کارت سرقت، امتیاز را به مکزیکی‌ها می‌دهد؛ فقط وقتی همه کارت‌ها موفق باشند، کارتل امتیاز می‌گیرد.",
                                "۴ امتیاز کارتل یا ۳ امتیاز مکزیکی‌ها بازی را تمام می‌کند. سانتوس با شلیک درست به پابلو فوراً برنده می‌شود."
                            )
                            itemsIndexed(ruleLines) { i, line ->
                                Surface(color = Panel, shape = RoundedCornerShape(12.dp)) {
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
                        Text("$winner برنده شد", color = Cream, fontSize = 34.sp, fontWeight = FontWeight.Black)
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
        TeamCard(R.drawable.logo_mexico, "MEXICO", mexico, 3, Color(0xFF0F2A1C), Green, Modifier.weight(1f))
        TeamCard(R.drawable.logo_cartel, "CARTEL", cartel, 4, Color(0xFF2E1014), Red, Modifier.weight(1f))
    }
}

@Composable
private fun TeamCard(logo: Int, label: String, points: Int, total: Int, bg: Color, edge: Color, modifier: Modifier) {
    Column(modifier.background(bg, RoundedCornerShape(15.dp)).border(1.dp, Gold, RoundedCornerShape(15.dp)).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(logo), label, Modifier.size(92.dp))
        Text(label, color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(total) { i ->
                Box(Modifier.size(28.dp).border(2.dp, if (i < points) edge else Gold, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                    if (i < points) Text("✕", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun PlayerGrid(players: List<Player>, selectable: Set<Int>, wanted: Set<Int>, dealer: Int, receiver: Int, escort1: Int, escort2: Int, onSelect: (Int) -> Unit) {
    var peek by remember { mutableStateOf<Int?>(null) }
    val select by rememberUpdatedState(onSelect)
    val canSelect by rememberUpdatedState(selectable)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        players.indices.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                pair.forEach { i ->
                    val player = players[i]
                    val tag = when {
                        peek == i -> player.role.title
                        i == dealer -> "دیلر"
                        i == receiver -> "رسیور"
                        i == escort1 || i == escort2 -> "محافظ"
                        i in wanted -> "WANTED"
                        else -> ""
                    }
                    val tagColor = if (peek == i) { if (player.role.team == "کارتل") Color(0xFFFF7A80) else Color(0xFF6FE0A5) } else if (i in wanted) Red else Gold
                    Column(
                        Modifier.weight(1f).height(60.dp)
                            .background(if (i in wanted) Color(0xFF3A151B) else Panel2, RoundedCornerShape(10.dp))
                            .border(1.dp, if (i in selectable) Gold else Color.Transparent, RoundedCornerShape(10.dp))
                            .pointerInput(i) {
                                detectTapGestures(
                                    onTap = { if (i in canSelect) select(i) },
                                    onLongPress = { peek = i },
                                    onPress = { tryAwaitRelease(); peek = null }
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Text(player.name, color = if (i in selectable) Cream else Muted, fontSize = 16.sp, maxLines = 1)
                        if (tag.isNotEmpty()) Text(tag, color = tagColor, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(title: String, subtitle: String = "", outlined: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) Red else Gold
    Surface(
        color = if (outlined) Color.Transparent else color,
        shape = RoundedCornerShape(13.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, color.copy(alpha = if (outlined) 0.8f else 0.2f), RoundedCornerShape(13.dp)).clickable { onClick() }
    ) {
        Text(title, color = if (outlined) color else Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 17.dp, vertical = 14.dp))
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Cream, unfocusedTextColor = Cream,
    focusedBorderColor = Gold, unfocusedBorderColor = Panel2,
    focusedLabelColor = Gold, unfocusedLabelColor = Muted,
    cursorColor = Gold
)
