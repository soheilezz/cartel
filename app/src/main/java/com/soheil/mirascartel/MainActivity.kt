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
import kotlin.random.Random

private val Ink = Color(0xFF090B10)
private val Panel = Color(0xFF151922)
private val Panel2 = Color(0xFF202632)
private val Gold = Color(0xFFD8AD62)
private val Red = Color(0xFFB63D45)
private val Green = Color(0xFF3D9B70)
private val Cream = Color(0xFFF1E9D9)
private val Muted = Color(0xFF9AA3B1)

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

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold, secondary = Red, background = Ink, surface = Panel,
            onPrimary = Ink, onSecondary = Cream, onBackground = Cream, onSurface = Cream
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF171B24), Ink, Color(0xFF07080B)))
            )
        ) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("C A R T E L   L E G A C Y", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                        Text("میراث کارتل", color = Cream, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    }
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
                                    "escorts" -> { phase = "vote"; "game" }
                                    "shot" -> { phase = "escorts"; "game" }
                                    "cards" -> { phase = "shot"; "game" }
                                    "result" -> "game"
                                    else -> "home"
                                }
                                else -> "home"
                            }
                        }) { Text("‹ بازگشت", color = Gold) }
                        Text("CLASSIFIED  •  08", color = Muted, fontSize = 9.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(Brush.horizontalGradient(listOf(Red, Gold, Color.Transparent))))
                Spacer(Modifier.height(18.dp))

                when (page) {
                    "home" -> {
                        Spacer(Modifier.height(30.dp))
                        Text("پرونده محرمانه", color = Gold, fontSize = 12.sp, letterSpacing = 3.sp)
                        Text("میراث یک\nکارتل", color = Cream, fontSize = 43.sp, lineHeight = 48.sp, fontWeight = FontWeight.Black)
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
                        Header("توزیع نقش‌ها", "گوشی را فقط به بازیکن نمایش‌داده‌شده بدهید")
                        Spacer(Modifier.height(28.dp))
                        Text("بازیکن ${revealIndex + 1} از ۸", color = Gold, fontSize = 12.sp)
                        Text(players.getOrNull(revealIndex)?.name ?: "", color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(18.dp))
                        var shown by remember(revealIndex) { mutableStateOf(false) }
                        ActionButton(if (shown) "پنهان کردن نقش" else "نمایش نقش من", if (shown) "HIDE IDENTITY" else "REVEAL MY IDENTITY", outlined = !shown) { shown = !shown }
                        AnimatedVisibility(visible = shown) {
                            Column {

                            val p = players[revealIndex]
                            Surface(color = Panel2, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (p.role.team == "کارتل") "CARTEL" else "MEXICAN", color = if (p.role.team == "کارتل") Red else Green, fontSize = 11.sp, letterSpacing = 3.sp)
                                    Text(p.role.title, color = Cream, fontSize = 32.sp, fontWeight = FontWeight.Black)
                                    Spacer(Modifier.height(10.dp))
                                    Text(p.role.description, color = Muted, textAlign = TextAlign.Center)
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            ActionButton(if (revealIndex == 7) "پایان توزیع و شروع بازی" else "مخفی کن و نفر بعدی", "HIDE & PASS PHONE") {
                                if (revealIndex == 7) {
                                    wanted = emptySet(); cartelPoints = 0; mexicoPoints = 0; shotUsed = false
                                    val randomDealer = Random.nextInt(8)
                                    beginMission(0, randomDealer, emptySet())
                                } else revealIndex++
                            }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("به بازیکنان دیگر اجازه ندهید صفحه نقش شما را ببینند.", color = Muted, fontSize = 11.sp)
                    }
                    "game" -> {
                        Header("عملیات ${missionIndex + 1} از ۶", "هدف: تشکیل تیم ${currentMission?.size ?: 3} نفره")
                        ScoreStrip(cartelPoints, mexicoPoints)
                        if (!shotUsed) {
                            val santosIndex = players.indexOfFirst { it.role.title == "سانتوس" }
                            if (santosIndex >= 0) {
                                Spacer(Modifier.height(8.dp))
                                ActionButton("فرصت شلیک سانتوس", "SANTOS SPECIAL ACTION", outlined = true, danger = true) {
                                    dealerIndex = santosIndex
                                    phase = "shot"
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        if (phase == "receiver" || phase == "vote" || phase == "escorts" || phase == "cards" || phase == "shot") {
                            Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("DEALER", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                                    Text(dealer?.name ?: "—", color = Cream, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Text("تحت تعقیب: ${wanted.mapNotNull { players.getOrNull(it)?.name }.joinToString().ifBlank { "هیچ‌کس" }}", color = Muted, fontSize = 10.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))

                        when (phase) {
                            "receiver" -> {
                                Text("DEALER، گیرنده را انتخاب کن", color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                val candidates = players.indices.filter { it != dealerIndex }
                                PlayerChoices(players, candidates, wanted) { idx -> receiverIndex = idx; votes = List(8) { false }; phase = "vote" }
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
                                Text("انتخاب محافظ‌ها", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("محافظ‌ها رأی‌گیری ندارند.", color = Muted, fontSize = 12.sp)
                                val needed = (currentMission?.size ?: 3) - 2
                                val chosen = listOfNotNull(receiverEscort.takeIf { it >= 0 }, dealerEscort.takeIf { it >= 0 })
                                val eligible = players.indices.filter { it != dealerIndex && it != receiverIndex && it !in chosen }
                                if (needed == 1) {
                                    Text("${receiver?.name}، یک محافظ انتخاب کن.", color = Gold)
                                    PlayerChoices(players, eligible, wanted) { idx ->
                                        receiverEscort = idx
                                        missionMembers = listOf(dealerIndex, receiverIndex, idx)
                                        phase = "shot"
                                    }
                                } else if (receiverEscort < 0) {
                                    Text("${receiver?.name}، محافظ اول را انتخاب کن.", color = Gold)
                                    PlayerChoices(players, eligible, wanted) { idx -> receiverEscort = idx }
                                } else if (dealerEscort < 0) {
                                    Text("${dealer?.name}، محافظ دوم را انتخاب کن.", color = Gold)
                                    PlayerChoices(players, eligible, wanted) { idx ->
                                        dealerEscort = idx
                                        missionMembers = listOf(dealerIndex, receiverIndex, receiverEscort, idx)
                                        phase = "shot"
                                    }
                                }
                            }
                            "shot" -> {
                                Text("نوبت محرمانه DEALER", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("اگر DEALER سانتوس است، می‌تواند اکنون شلیک کند؛ در غیر این صورت ادامه عملیات را بزنید.", color = Muted)
                                ActionButton("ادامه بدون شلیک", "CONTINUE MISSION", outlined = true) { cardIndex = 0; cards = emptyMap(); phase = "cards" }
                                if (dealer?.role?.title == "سانتوس" && !shotUsed) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("سانتوس: هدف خود را مخفیانه انتخاب کن.", color = Cream)
                                    PlayerChoices(players, players.indices.filter { it != dealerIndex }) { target ->
                                        shotUsed = true
                                        if (players[target].role.title == "پابلو") {
                                            winner = "مکزیکی‌ها"; shotMessage = "شلیک به پابلو موفق بود."; phase = "shotResult"
                                        } else {
                                            shotMessage = "شلیک اشتباه بود. نوبت دیلر به نفر بعدی مجاز می‌رسد."
                                            val next = nextEligibleDealer((dealerIndex + 1) % 8, wanted, missionIndex + 1)
                                            dealerIndex = next
                                            phase = "receiver"
                                            receiverIndex = -1
                                        }
                                    }
                                }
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
                                    ActionButton(if (firstIsTheft) "سرقت محموله" else "ارسال موفق", if (firstIsTheft) "CARGO STOLEN" else "SUCCESSFUL DELIVERY", outlined = firstIsTheft, danger = firstIsTheft) {
                                        cards = cards + (idx to if (firstIsTheft) "سرقت" else "موفق")
                                        cardIndex++
                                        if (cardIndex >= missionMembers.size) finishMission()
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    ActionButton(if (firstIsTheft) "ارسال موفق" else "سرقت محموله", if (firstIsTheft) "SUCCESSFUL DELIVERY" else "CARGO STOLEN", outlined = !firstIsTheft, danger = !firstIsTheft) {
                                        cards = cards + (idx to if (firstIsTheft) "موفق" else "سرقت")
                                        cardIndex++
                                        if (cardIndex >= missionMembers.size) finishMission()
                                    }
                                }
                            }
                            "result" -> {
                                Text(statusMessage, color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                ScoreStrip(cartelPoints, mexicoPoints)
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
        Surface(color = Color(0xFF351D25), shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(1f).border(1.dp, Red.copy(alpha = 0.55f), RoundedCornerShape(15.dp))) {
            Column(Modifier.padding(14.dp)) {
                Text("♠  CARTEL", color = Color(0xFFE18A8E), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("$cartel / 4", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Black)
                LinearProgressIndicator(progress = { (cartel / 4f).coerceIn(0f,1f) }, color = Red, trackColor = Ink, modifier = Modifier.fillMaxWidth())
            }
        }
        Surface(color = Color(0xFF18352B), shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(1f).border(1.dp, Green.copy(alpha = 0.55f), RoundedCornerShape(15.dp))) {
            Column(Modifier.padding(14.dp)) {
                Text("♦  MEXICANS", color = Color(0xFF83D2A8), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("$mexico / 3", color = Cream, fontSize = 26.sp, fontWeight = FontWeight.Black)
                LinearProgressIndicator(progress = { (mexico / 3f).coerceIn(0f,1f) }, color = Green, trackColor = Ink, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PlayerChoices(players: List<Player>, candidates: List<Int>, wanted: Set<Int> = emptySet(), onSelect: (Int) -> Unit) {
    LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        itemsIndexed(candidates) { _, idx ->
            val blocked = idx in wanted
            Surface(color = if (blocked) Color(0xFF351B22) else Panel2, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable(enabled = !blocked) { onSelect(idx) }) {
                Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(players[idx].name, color = if (blocked) Muted else Cream, modifier = Modifier.weight(1f))
                    if (blocked) Text("WANTED", color = Red, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    else Text("انتخاب", color = Gold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ActionButton(title: String, subtitle: String, outlined: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) Red else Gold
    Surface(
        color = if (outlined) Color.Transparent else color,
        shape = RoundedCornerShape(13.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, color.copy(alpha = if (outlined) 0.8f else 0.2f), RoundedCornerShape(13.dp)).clickable { onClick() }
    ) {
        Column(Modifier.padding(horizontal = 17.dp, vertical = 13.dp)) {
            Text(title, color = if (outlined) color else Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = if (outlined) Muted else Ink.copy(alpha = 0.7f), fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Cream, unfocusedTextColor = Cream,
    focusedBorderColor = Gold, unfocusedBorderColor = Panel2,
    focusedLabelColor = Gold, unfocusedLabelColor = Muted,
    cursorColor = Gold
)
