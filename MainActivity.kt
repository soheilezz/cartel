package com.soheil.mirascartel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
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
    var statusMessage by remember { mutableStateOf("") }
    var winner by remember { mutableStateOf("") }
    var showShotPicker by remember { mutableStateOf(false) }
    var peekedPlayer by remember { mutableIntStateOf(-1) }
    var missionSkipped by remember { mutableStateOf(false) }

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
        page = "game"
    }

    fun finishMission() {
        val stolen = cards.values.any { it == "سرقت" }
        if (stolen) mexicoPoints++ else cartelPoints++
        wanted = missionMembers.toSet()
        val msg = if (stolen) "محموله سرقت شد؛ امتیاز برای مکزیکی‌ها" else "محموله سالم رسید؛ امتیاز برای کارتل"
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
                Brush.verticalGradient(listOf(Color(0xFF2A1B12), Color(0xFF100D0B), Color(0xFF050505)))
            )
        ) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("C A R T E L   L E G A C Y", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                        Text("میراث کارتل", color = Cream, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    }
                    Text("CLASSIFIED  •  08", color = Muted, fontSize = 9.sp)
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
                            page = "setup"
                        }
                        Spacer(Modifier.height(12.dp))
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
                            }
                        }
                        ActionButton("تخصیص مخفی نقش‌ها", "ASSIGN SECRET ROLES") {
                            val shuffled = roles.shuffled()
                            players = names.mapIndexed { i, n -> Player(n.ifBlank { "بازیکن ${i + 1}" }, shuffled[i]) }
                            revealIndex = 0
                            dealerIndex = Random.nextInt(8)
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
                        if (!shown) {
                            ActionButton("نمایش نقش من", "REVEAL MY IDENTITY") { shown = true }
                            ActionButton("رد کردن مخفیانه", "SKIP WITHOUT REVEAL", outlined = true) {
                                if (revealIndex == 7) {
                                    wanted = emptySet(); cartelPoints = 0; mexicoPoints = 0; shotUsed = false
                                    beginMission(0, dealerIndex, emptySet())
                                } else revealIndex++
                            }
                        } else {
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
                                    beginMission(0, 0, emptySet())
                                } else revealIndex++
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("به بازیکنان دیگر اجازه ندهید صفحه نقش شما را ببینند.", color = Muted, fontSize = 11.sp)
                    }
                    "game" -> {
                        Header("عملیات ${missionIndex + 1} از ۶", "هدف: تشکیل تیم ${currentMission?.size ?: 3} نفره")
                        ScoreStrip(cartelPoints, mexicoPoints)
                        SantosShootButton(enabled = !shotUsed) { showShotPicker = true }
                        Text("برای دیدن نقش بازیکن، انگشتت را روی اسمش نگه دار.", color = Muted, fontSize = 10.sp)
                        LazyColumn(Modifier.heightIn(max = 100.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            itemsIndexed(players) { idx, p ->
                                Text(p.name + if (wanted.contains(idx)) "   WANTED" else "", color = if (wanted.contains(idx)) Red else Cream,
                                    modifier = Modifier.fillMaxWidth().pointerInput(idx, peekedPlayer) {
                                        detectTapGestures(onLongPress = { peekedPlayer = idx }, onPress = { tryAwaitRelease(); if (peekedPlayer == idx) peekedPlayer = -1 })
                                    }.padding(vertical = 3.dp))
                                if (peekedPlayer == idx) Text("${p.role.title} • ${p.role.team}", color = Gold, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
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
                                val candidates = players.indices.filter { it != dealerIndex && !(missionIndex in listOf(1,2) && wanted.contains(it)) }
                                PlayerChoices(players, candidates, wanted) { idx -> receiverIndex = idx; votes = List(8) { false }; phase = "vote" }
                            }
                            "vote" -> {
                                Text("رأی‌گیری برای تأیید DEALER و RECEIVER", color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("دیلر: ${dealer?.name}  |  رسیور: ${receiver?.name}", color = Gold, fontSize = 13.sp)
                                Text("تعداد رأی‌های موافق را وارد کن؛ حد نصاب ۵ از ۸ است.", color = Muted, fontSize = 12.sp)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    VoteCountButton("−") { votes = List(8) { it < (yesVotes - 1).coerceAtLeast(0) } }
                                    Text("$yesVotes", color = Gold, fontSize = 38.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 24.dp))
                                    VoteCountButton("+") { votes = List(8) { it < (yesVotes + 1).coerceAtMost(8) } }
                                }
                                Text(if (yesVotes >= 5) "حد نصاب تأیید شد" else "رأی هنوز به حد نصاب نرسیده", color = if (yesVotes >= 5) Green else Red, fontWeight = FontWeight.Bold)
                                ActionButton("ثبت رأی‌ها", "CONFIRM VOTE") {
                                    if (yesVotes >= 5) phase = "escorts"
                                    else {
                                        receiverIndex = -1
                                        votes = List(8) { false }
                                        phase = "receiver"
                                        statusMessage = "رأی رد شد؛ عملیات رد شد و دیلر به نفر بعدی می‌رسد."
                                        dealerIndex = (dealerIndex + 1) % 8
                                        missionMembers = emptyList()
                                        missionSkipped = true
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
                                        cardIndex = 0; cards = emptyMap(); phase = "cards"
                                    }
                                } else if (receiverEscort < 0) {
                                    Text("${receiver?.name}، محافظ اول را انتخاب کن.", color = Gold)
                                    PlayerChoices(players, eligible, wanted) { idx -> receiverEscort = idx }
                                } else if (dealerEscort < 0) {
                                    Text("${dealer?.name}، محافظ دوم را انتخاب کن.", color = Gold)
                                    PlayerChoices(players, eligible, wanted) { idx ->
                                        dealerEscort = idx
                                        missionMembers = listOf(dealerIndex, receiverIndex, receiverEscort, idx)
                                        cardIndex = 0; cards = emptyMap(); phase = "cards"
                                    }
                                }
                            }
                            "shot" -> { cardIndex = 0; cards = emptyMap(); phase = "cards" }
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
                                    CardChoiceButton("ارسال موفق", Green) {
                                        cards = cards + (idx to "موفق"); cardIndex++
                                        if (cardIndex >= missionMembers.size) finishMission()
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    CardChoiceButton("سرقت محموله", Red) {
                                        cards = cards + (idx to "سرقت"); cardIndex++
                                        if (cardIndex >= missionMembers.size) finishMission()
                                    }
                                }
                            }
                            "result" -> {
                                Text(statusMessage, color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                ScoreStrip(cartelPoints, mexicoPoints)
                                Text("اعضای این عملیات برای عملیات بعد تحت تعقیب ثبت می‌شوند.", color = Muted, fontSize = 12.sp)
                                if (winner.isNotBlank()) {
                                    ActionButton("اعلام برنده", "CASE CLOSED") { page = "winner" }
                                } else {
                                    ActionButton("عملیات بعدی", "NEXT OPERATION") {
                                        if (missionIndex < 5) {
                                            val nextDealer = if (missionSkipped) dealerIndex else (dealerIndex + 1) % 8
                                            missionSkipped = false
                                            beginMission(missionIndex + 1, nextDealer, wanted)
                                        } else page = "winner"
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
                                "DEALER یک RECEIVER معرفی می‌کند؛ سپس رأی‌گیری فقط برای تأیید این دو انجام می‌شود.",
                                "پس از تأیید، در عملیات سه‌نفره RECEIVER یک محافظ انتخاب می‌کند.",
                                "در عملیات چهارم RECEIVER یک محافظ و DEALER یک محافظ انتخاب می‌کنند؛ محافظ‌ها رأی‌گیری ندارند.",
                                "اعضای تیم عملیات قبلی تحت تعقیب‌اند. در عملیات دوم و سوم، افراد تحت تعقیب نمی‌توانند DEALER یا RECEIVER شوند؛ در عملیات چهارم DEALER نمی‌تواند تحت تعقیب باشد.",
                                "هر کارت سرقت، امتیاز را به مکزیکی‌ها می‌دهد؛ فقط وقتی همه کارت‌ها موفق باشند، کارتل امتیاز می‌گیرد.",
                                "۴ امتیاز کارتل یا ۳ امتیاز مکزیکی‌ها بازی را تمام می‌کند. سانتوس با شلیک درست به پابلو فوراً برنده می‌شود."
                            )
                            itemsIndexed(ruleLines) { i, line ->
                                Surface(color = Panel, shape = RoundedCornerShape(12.dp)) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.Top) {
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
            if (showShotPicker) {
                AlertDialog(onDismissRequest = { showShotPicker = false }, containerColor = Panel,
                    title = { Text("سانتوس؛ هدف را انتخاب کن", color = Gold) },
                    text = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        players.forEach { p -> if (p.role.title != "سانتوس") Text(p.name, color = Cream, modifier = Modifier.fillMaxWidth().clickable {
                            showShotPicker = false; shotUsed = true
                            if (p.role.title == "پابلو") { winner = "مکزیکی‌ها"; shotMessage = "شلیک به پابلو موفق بود."; phase = "shotResult" }
                            else { shotMessage = "شلیک اشتباه بود."; dealerIndex = nextEligibleDealer((dealerIndex + 1) % 8, wanted, missionIndex + 1); receiverIndex = -1; phase = "receiver" }
                        }.padding(10.dp)) }
                    } }, confirmButton = { TextButton(onClick = { showShotPicker = false }) { Text("بستن", color = Gold) } })
            }
        }
    }
}

@Composable
private fun VoteCountButton(label: String, onClick: () -> Unit) {
    Surface(color = Panel2, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(52.dp).border(1.dp, Gold, RoundedCornerShape(10.dp)).clickable { onClick() }) {
        Box(contentAlignment = Alignment.Center) { Text(label, color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun SantosShootButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(color = Color(0xFF21140F), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Red, RoundedCornerShape(14.dp)).clickable(enabled = enabled) { onClick() }) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(painterResource(R.drawable.santos_emblem), contentDescription = "Santos", modifier = Modifier.size(50.dp), contentScale = ContentScale.Fit)
            Column(Modifier.weight(1f)) {
                Text("فرصت شلیک سانتوس", color = Gold, fontWeight = FontWeight.Black, fontSize = 16.sp)
                Text(if (enabled) "هر زمان در طول بازی" else "فرصت شلیک استفاده شده", color = Muted, fontSize = 10.sp)
            }
            Text("SHOOT", color = if (enabled) Red else Muted, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun CardChoiceButton(title: String, textColor: Color, onClick: () -> Unit) {
    Surface(color = Gold, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().clickable { onClick() }.border(1.dp, Color(0xFFFFD98A), RoundedCornerShape(13.dp))) {
        Text(title, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.padding(18.dp))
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
        TeamScoreCard("CARTEL", cartel, 4, R.drawable.cartel_emblem, Color(0xFF351D25), Modifier.weight(1f))
        TeamScoreCard("MEXICO", mexico, 3, R.drawable.mexico_emblem, Color(0xFF18352B), Modifier.weight(1f))
    }
}

@Composable
private fun TeamScoreCard(title: String, score: Int, total: Int, logo: Int, tint: Color, modifier: Modifier) {
    Surface(color = tint, shape = RoundedCornerShape(14.dp), modifier = modifier.border(1.dp, Gold.copy(alpha=.65f), RoundedCornerShape(14.dp))) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.Image(painterResource(logo), contentDescription = title, modifier = Modifier.size(48.dp), contentScale = ContentScale.Fit)
            Text(title, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(total) { i ->
                    Box(Modifier.size(15.dp).border(1.dp, Gold, RoundedCornerShape(3.dp)).background(if (i < score) Gold else Color.Transparent, RoundedCornerShape(3.dp)), contentAlignment = Alignment.Center) {
                        if (i < score) Text("×", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerChoices(players: List<Player>, candidates: List<Int>, wanted: Set<Int> = emptySet(), onSelect: (Int) -> Unit) {
    LazyColumn(Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        itemsIndexed(candidates) { _, idx ->
            val blocked = wanted.contains(idx)
            Surface(color = if (blocked) Color(0xFF351719) else Panel2, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable(enabled = !blocked) { onSelect(idx) }) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(players[idx].name, color = if (blocked) Muted else Cream, modifier = Modifier.weight(1f))
                    Text(if (blocked) "WANTED" else "انتخاب", color = if (blocked) Red else Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
