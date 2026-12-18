package com.ahmed.taqsima.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ahmed.taqsima.Tab
import com.ahmed.taqsima.TaqsimaViewModel
import com.ahmed.taqsima.data.formatEgp
import com.ahmed.taqsima.data.mvpTally
import com.ahmed.taqsima.data.parseDecimal
import com.ahmed.taqsima.data.parseEgpToPiasters
import com.ahmed.taqsima.data.summarizePayments
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val TeamNameColors = listOf(
    Color(0xFFEF4444), // red
    Color(0xFF3B82F6), // blue
    Color(0xFF22C55E), // green
    Color(0xFFF59E0B), // amber
)
val TeamNamesAr = listOf("الأحمر", "الأزرق", "الأخضر", "الأصفر")

@Composable
fun BottomBar(vm: TaqsimaViewModel) {
    val tabs = listOf(
        Tab.ATTENDANCE to "الحضور",
        Tab.TEAMS to "الفرق",
        Tab.MATCH to "الماتش",
        Tab.PAYMENTS to "الحساب",
        Tab.HISTORY to "السجل",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        tabs.forEach { (tab, label) ->
            val selected = vm.tab == tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) PitchGreen else Color.Transparent)
                    .clickable { vm.selectTab(tab) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) TealDarkText else MutedText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ScreenTitle(title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BallLogo(40.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MutedText, fontSize = 13.sp)
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
}

@Composable
private fun Chip(label: String, selected: Boolean, color: Color = PitchGreen, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) color else ElevatedSurface)
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) TealDarkText else TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun NumberField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = MutedText, fontSize = 13.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.heightIn(min = 56.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = AppBackground,
            unfocusedContainerColor = AppBackground,
            focusedBorderColor = PitchGreen,
            unfocusedBorderColor = ElevatedSurface,
            cursorColor = PitchGreen,
        ),
        shape = RoundedCornerShape(12.dp),
    )
}

// ---------------------------------------------------------------------------
// Attendance
// ---------------------------------------------------------------------------

@Composable
fun AttendanceScreen(vm: TaqsimaViewModel, onEditNames: () -> Unit) {
    val roster = vm.roster()
    val presentCount = roster.count { it.name !in vm.absentNames }
    var guestName by remember { mutableStateOf("") }
    var guestLevel by remember { mutableStateOf(2) }
    var showGuestForm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        ScreenTitle("الحضور", "علّم على اللي حاضر النهاردة")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PitchGreen)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "حاضر $presentCount من ${roster.size}",
                color = TealDarkText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (roster.isEmpty()) {
            Text(
                "لسه مفيش أسماء محفوظة — عدّل الأسماء الأول",
                color = MutedText,
                fontSize = 15.sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        roster.forEach { entry ->
            val present = entry.name !in vm.absentNames
            val accent = LevelAccents[entry.levelIndex % LevelAccents.size]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (present) CardSurface else AppBackground)
                    .clickable { vm.togglePresent(entry.name) }
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (present) PitchGreen else ElevatedSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (present) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = "حاضر",
                            tint = TealDarkText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    entry.name + if (entry.isGuest) " (ضيف)" else "",
                    color = if (present) TextPrimary else MutedText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    vm.levelNames.getOrElse(entry.levelIndex) { "" },
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (entry.isGuest) {
                    IconButton(onClick = { vm.removeGuest(entry.name) }) {
                        Icon(Icons.Filled.Close, contentDescription = "شيل الضيف", tint = ErrorColor)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (showGuestForm) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = guestName,
                        onValueChange = { guestName = it },
                        label = { Text("اسم الضيف", color = MutedText) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = AppBackground,
                            unfocusedContainerColor = AppBackground,
                            focusedBorderColor = PitchGreen,
                            unfocusedBorderColor = ElevatedSurface,
                            cursorColor = PitchGreen,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("مستواه", color = MutedText, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        vm.levelNames.forEachIndexed { idx, name ->
                            Chip(name, selected = guestLevel == idx) { guestLevel = idx }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (vm.rosterWarning.isNotEmpty()) {
                        Text(
                            vm.rosterWarning,
                            color = ErrorColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Button(
                        onClick = {
                            if (vm.addGuest(guestName, guestLevel)) {
                                guestName = ""
                                showGuestForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchGreen,
                            contentColor = TealDarkText,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("ضيفه للحاضرين", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { showGuestForm = !showGuestForm },
                modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2563EB),
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("ضيف جديد", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            OutlinedButton(
                onClick = onEditNames,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("تعديل الأسماء", color = TealAccent, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("عدد الفرق", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(2, 3, 4).forEach { count ->
                Chip("$count فرق", selected = vm.teamCount == count) { vm.updateTeamCount(count) }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = { vm.drawFromAttendance() },
            enabled = presentCount >= vm.teamCount,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PitchGreen,
                contentColor = TealDarkText,
                disabledContainerColor = ElevatedSurface,
                disabledContentColor = MutedText,
            ),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("اعمل التقسيمة", fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        if (presentCount < vm.teamCount) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "محتاج حاضرين على الأقل قد عدد الفرق",
                color = MutedText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = { vm.openManualTeams() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                "أدخل الفرق بنفسي ✋",
                color = TealAccent,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            "من غير قرعة: ركّب فريق ١ وفريق ٢ بإيدك اسم اسم",
            color = MutedText,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ---------------------------------------------------------------------------
// Match day
// ---------------------------------------------------------------------------

@Composable
fun MatchScreen(vm: TaqsimaViewModel, onGoSplit: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(vm.timerFinished, vm.matchEndedThreeNil) {
        if (vm.timerFinished || vm.matchEndedThreeNil) {
            repeat(3) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                kotlinx.coroutines.delay(350)
            }
        }
    }
    var drawPickNeeded by remember { mutableStateOf(false) }
    var showMvp by remember { mutableStateOf(false) }
    var savedFlash by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        ScreenTitle("يوم الماتش", "العداد والنتيجة والفائز يكمل")

        if (vm.matchTeams.size < 2) {
            Text(
                "لسه مفيش تقسيمة مختارة — اعمل تقسيمة واختار اقتراح ودوّس «العب بالتقسيمة دي»",
                color = MutedText,
                fontSize = 15.sp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onGoSplit,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchGreen,
                    contentColor = TealDarkText,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("روح للتقسيمة", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            return@Column
        }

        val a = vm.rotation.playingA
        val b = vm.rotation.playingB
        val waiting = vm.waitingQueue.ifEmpty {
            if (vm.matchTeams.size >= 3) listOf(vm.rotation.waiting) else emptyList()
        }

        // Timer
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (vm.timerFinished) Color(0xFF7F1D1D) else CardSurface,
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val mm = vm.remainingSeconds / 60
                val ss = vm.remainingSeconds % 60
                Text(
                    "%d:%02d".format(mm, ss),
                    color = if (vm.timerFinished) Color.White else Color(0xFFFBBF24),
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (vm.timerFinished) "انتهى الوقت!" else "الوقت المتبقي",
                    color = MutedText,
                    fontSize = 14.sp,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 7, 10, 15).forEach { minutes ->
                        Chip("$minutes د", selected = vm.timerMinutes == minutes) {
                            vm.updateTimerMinutes(minutes)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { vm.startPauseTimer() },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchGreen,
                            contentColor = TealDarkText,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            if (vm.timerRunning) "إيقاف مؤقت" else "ابدأ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                    }
                    OutlinedButton(
                        onClick = { vm.resetTimer() },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("تصفير", color = TealAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Score
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScoreCard(
                teamIdx = a,
                names = vm.matchTeams.getOrElse(a) { emptyList() },
                score = vm.scoreA,
                wins = vm.wins.getOrElse(a) { 0 },
                modifier = Modifier.weight(1f),
                onGoal = { delta -> vm.addGoal(true, delta) },
            )
            ScoreCard(
                teamIdx = b,
                names = vm.matchTeams.getOrElse(b) { emptyList() },
                score = vm.scoreB,
                wins = vm.wins.getOrElse(b) { 0 },
                modifier = Modifier.weight(1f),
                onGoal = { delta -> vm.addGoal(false, delta) },
            )
        }

        if (vm.matchEndedThreeNil) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF7F1D1D))
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "انتهى الماتش ٣-٠! 🏆",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "الفريق ${TeamNamesAr.getOrElse(if (vm.scoreA == 3) a else b) { "" }} كسب والعداد وقف — احفظ النتيجة عشان الفائز يكمل",
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (waiting.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardSurface)
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "الفائز يكمل",
                        color = Color(0xFFFBBF24),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "اللي بره ${waiting.joinToString(" و") { "الفريق ${TeamNamesAr.getOrElse(it) { "" }}" }}، يدخل مكان الخسران",
                        color = MutedText,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (drawPickNeeded) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "تعادل! مين يكمل؟",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(a, b).forEach { teamIdx ->
                    Button(
                        onClick = {
                            if (vm.recordMatch(drawWinner = teamIdx)) {
                                drawPickNeeded = false
                                savedFlash = true
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TeamNameColors[teamIdx % TeamNameColors.size],
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            "الفريق ${TeamNamesAr.getOrElse(teamIdx) { "" }} يكمل",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                if (vm.recordMatch()) {
                    savedFlash = true
                    drawPickNeeded = false
                } else {
                    drawPickNeeded = true
                }
            },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PitchGreen,
                contentColor = TealDarkText,
            ),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(if (vm.matchEndedThreeNil) "احفظ النتيجة — الفائز يكمل" else "حفظ النتيجة في السجل", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        if (savedFlash) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "اتحفظت ✅ والماتش اللي بعده جاهز",
                color = PitchGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            LaunchedEffect(savedFlash) {
                kotlinx.coroutines.delay(2500)
                savedFlash = false
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = { showMvp = !showMvp },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFBBF24))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                if (vm.selectedMvp.isBlank()) "تصويت نجم الماتش"
                else "نجم الماتش: ${vm.selectedMvp}",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }
        if (showMvp) {
            Spacer(modifier = Modifier.height(10.dp))
            val allPlayers = vm.matchTeams.flatten()
            allPlayers.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { name ->
                        Chip(name, selected = vm.selectedMvp == name, color = Color(0xFFFBBF24)) {
                            vm.selectMvp(name)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                "النجم بيتحفظ مع نتيجة الماتش الجاية",
                color = MutedText,
                fontSize = 12.sp,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ScoreCard(
    teamIdx: Int,
    names: List<String>,
    score: Int,
    wins: Int,
    modifier: Modifier = Modifier,
    onGoal: (Int) -> Unit,
) {
    val color = TeamNameColors[teamIdx % TeamNameColors.size]
    Card(
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "الفريق ${TeamNamesAr.getOrElse(teamIdx) { "" }}",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "$score",
                color = Color.White,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                names.joinToString("، "),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
            if (wins > 0) {
                Text("كسب $wins", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onGoal(1) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0F172A),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("جول +", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onGoal(-1) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("-", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Manual teams (أدخل الفرق بنفسي)
// ---------------------------------------------------------------------------

val TeamNumbersAr = listOf("١", "٢", "٣", "٤")

@Composable
fun ManualTeamsScreen(vm: TaqsimaViewModel) {
    var typed by remember { mutableStateOf(List(4) { "" }) }
    val unassigned = vm.unassignedPresent()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        ScreenTitle("الفرق بنفسي", "ركّب كل فريق بإيدك — فريق ١ وفريق ٢ وهكذا")

        Text("عدد الفرق", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(2, 3, 4).forEach { count ->
                Chip("$count فرق", selected = vm.manualTeamCount == count) {
                    vm.updateManualTeamCount(count)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "الأعداد مش لازم تبقى قد بعض — العدد مكتوب على كل فريق. الفرق بتتحفظ لوحدها حتى لو قفلت التطبيق.",
            color = MutedText,
            fontSize = 13.sp,
        )

        if (vm.manualWarning.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF7F1D1D))
                    .padding(12.dp),
            ) {
                Text(
                    vm.manualWarning,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Present players not in any team yet — nobody gets forgotten.
        Spacer(modifier = Modifier.height(14.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    if (unassigned.isEmpty()) "كل الحاضرين اتوزعوا ✅"
                    else "لسه مش في فريق (${unassigned.size}) — دوّس على رقم الفريق",
                    color = if (unassigned.isEmpty()) PitchGreen else Color(0xFFFBBF24),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                unassigned.forEach { name ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            name,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        (0 until vm.manualTeamCount).forEach { teamIdx ->
                            Chip(
                                "فريق ${TeamNumbersAr[teamIdx]}",
                                selected = true,
                                color = TeamNameColors[teamIdx % TeamNameColors.size],
                            ) { vm.addToManualTeam(name, teamIdx) }
                        }
                    }
                }
            }
        }

        vm.manualTeams.forEachIndexed { teamIdx, team ->
            val color = TeamNameColors[teamIdx % TeamNameColors.size]
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
                    .border(2.dp, color, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "فريق ${TeamNumbersAr[teamIdx]} — ${TeamNamesAr.getOrElse(teamIdx) { "" }}",
                            color = color,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${team.size} لاعب",
                            color = MutedText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (team.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("لسه فاضي — ضيف من اللي فوق أو اكتب اسم تحت", color = MutedText, fontSize = 14.sp)
                    }
                    team.forEach { name ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                name,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            (0 until vm.manualTeamCount).filter { it != teamIdx }.forEach { other ->
                                TextButton(onClick = { vm.moveManualPlayer(name, other) }) {
                                    Text(
                                        "لفريق ${TeamNumbersAr[other]}",
                                        color = TeamNameColors[other % TeamNameColors.size],
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            IconButton(onClick = { vm.removeFromManualTeam(name) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "شيل $name من الفريق",
                                    tint = ErrorColor,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = typed.getOrElse(teamIdx) { "" },
                            onValueChange = { value ->
                                typed = typed.mapIndexed { i, old -> if (i == teamIdx) value else old }
                            },
                            label = { Text("اكتب اسم لاعب", color = MutedText, fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = AppBackground,
                                unfocusedContainerColor = AppBackground,
                                focusedBorderColor = color,
                                unfocusedBorderColor = ElevatedSurface,
                                cursorColor = color,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        )
                        Button(
                            onClick = {
                                if (vm.addToManualTeam(typed.getOrElse(teamIdx) { "" }, teamIdx)) {
                                    typed = typed.mapIndexed { i, old -> if (i == teamIdx) "" else old }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = color,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(52.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text("ضيف", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = { vm.playManualTeams() },
            enabled = vm.playableManualTeams().size >= 2,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PitchGreen,
                contentColor = TealDarkText,
                disabledContainerColor = ElevatedSurface,
                disabledContentColor = MutedText,
            ),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("العب بالفرق دي ⚽", fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        if (vm.playableManualTeams().size < 2) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "محتاج فريقين على الأقل فيهم لعيبة",
                color = MutedText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { vm.clearManualTeams() },
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("امسح الفرق وابدأ من جديد", color = ErrorColor, fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = { vm.closeManualTeams() },
                modifier = Modifier.height(52.dp),
            ) {
                Text("رجوع للقرعة", color = TealAccent, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ---------------------------------------------------------------------------
// Payments
// ---------------------------------------------------------------------------

@Composable
fun PaymentsScreen(vm: TaqsimaViewModel, onShare: (String) -> Unit) {
    LaunchedEffect(Unit) { vm.ensurePayers() }
    val total = vm.paymentTotalPiasters()
    val summary = summarizePayments(total, vm.payers)
    var editingPartial by remember { mutableStateOf<String?>(null) }
    var partialText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        ScreenTitle("حساب الملعب", "سعر الساعة × لعبنا قد إيه، على كل فرد")

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(
                value = vm.rateText,
                label = "سعر الساعة (جنيه)",
                modifier = Modifier.weight(1.2f),
                onChange = { vm.updateRateText(it) },
            )
            NumberField(
                value = vm.hoursText,
                label = "ساعات",
                modifier = Modifier.weight(0.8f),
                onChange = { vm.updateHoursText(it) },
            )
            NumberField(
                value = vm.minutesText,
                label = "دقائق زيادة",
                modifier = Modifier.weight(0.8f),
                onChange = { vm.updateMinutesText(it) },
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("1" to "ساعة", "1.5" to "ساعة ونص", "2" to "ساعتين", "2.5" to "ساعتين ونص")
                .forEach { (value, label) ->
                    Chip(label, selected = vm.hoursText == value && vm.minutesText.isBlank()) {
                        vm.updateHoursText(value)
                        vm.updateMinutesText("")
                    }
                }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "الإجمالي: ${formatEgp(total)} جنيه",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "لعبنا ${vm.hoursLabel()} — على ${summary.payerCount} فرد" +
                        if (summary.payerCount > 0) {
                            " — نصيب الفرد حوالي ${formatEgp(summary.results.firstOrNull { !it.excluded }?.sharePiasters ?: 0L)} جنيه"
                        } else "",
                    color = MutedText,
                    fontSize = 14.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "اتجمع: ${formatEgp(summary.collectedPiasters)}",
                        color = PitchGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Text(
                        "الباقي: ${formatEgp(summary.remainingPiasters)}",
                        color = if (summary.remainingPiasters == 0L && total > 0) PitchGreen
                        else Color(0xFFFBBF24),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("مين دفع ومين لأ", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { vm.refreshPayersFromPresent() }) {
                Text("حدّث من الحاضرين", color = TealAccent, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            "دوس على الاسم لو دفع كله — دوس مطوّل أو «جزء» لو دفع جزء — «مش هيدفع» للضيف أو اللي هتشيله" +
                if (vm.payerSourceManual) "\nالقائمة دي من الفرق اللي دخلتها بنفسك" else "",
            color = MutedText,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))

        summary.results.forEach { result ->
            val payer = vm.payers.firstOrNull { it.name == result.name }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSurface)
                    .border(
                        width = 1.dp,
                        color = when {
                            result.excluded -> Color.Transparent
                            result.isSettled && total > 0 -> PitchGreen
                            else -> Color.Transparent
                        },
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(enabled = !result.excluded) { vm.togglePayerPaid(result.name) }
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                result.excluded -> ElevatedSurface
                                result.isSettled && total > 0 -> PitchGreen
                                result.paidPiasters > 0 -> Color(0xFFFBBF24)
                                else -> ElevatedSurface
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!result.excluded && result.isSettled && total > 0) {
                        Icon(Icons.Filled.Check, contentDescription = "دفع", tint = TealDarkText, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        result.name,
                        color = if (result.excluded) MutedText else TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        when {
                            result.excluded -> "مش هيدفع"
                            total == 0L -> "دخّل سعر الساعة الأول"
                            result.isSettled -> "دفع ${formatEgp(result.paidPiasters)} جنيه ✅"
                            result.paidPiasters > 0 ->
                                "دفع ${formatEgp(result.paidPiasters)} — باقي عليه ${formatEgp(result.owedPiasters)}"
                            else -> "عليه ${formatEgp(result.owedPiasters)} جنيه"
                        },
                        color = MutedText,
                        fontSize = 13.sp,
                    )
                }
                if (!result.excluded) {
                    TextButton(onClick = {
                        editingPartial = result.name
                        partialText = if ((payer?.paidPiasters ?: 0L) > 0) {
                            formatEgp(payer?.paidPiasters ?: 0L)
                        } else ""
                    }) {
                        Text("جزء", color = TealAccent, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = { vm.togglePayerExcluded(result.name) }) {
                    Text(
                        if (result.excluded) "هيدفع" else "مش هيدفع",
                        color = if (result.excluded) PitchGreen else ErrorColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (editingPartial == result.name) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberField(
                        value = partialText,
                        label = "دفع كام جنيه؟",
                        modifier = Modifier.weight(1f),
                        onChange = { partialText = it },
                    )
                    Button(
                        onClick = {
                            vm.setPayerPaidAmount(result.name, parseEgpToPiasters(partialText))
                            editingPartial = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchGreen,
                            contentColor = TealDarkText,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text("احفظ", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val text = com.ahmed.taqsima.data.formatPaymentText(
                        summary,
                        parseDecimal(vm.rateText),
                        vm.hoursLabel(),
                    )
                    onShare(text)
                },
                modifier = Modifier.weight(1f).height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchGreen,
                    contentColor = TealDarkText,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("شارك الحساب", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            OutlinedButton(
                onClick = { vm.resetPayments() },
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("تصفير الدفع", color = ErrorColor, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ---------------------------------------------------------------------------
// History
// ---------------------------------------------------------------------------

@Composable
fun HistoryScreen(vm: TaqsimaViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        ScreenTitle("السجل", "الماتشات اللي اتحفظت ونجومها")

        val tally = mvpTally(vm.history)
        if (tally.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFBBF24))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "نجوم الماتشات",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        tally.joinToString("  •  ") { "${it.first} ×${it.second}" },
                        color = MutedText,
                        fontSize = 14.sp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (vm.history.isEmpty()) {
            Text(
                "لسه مفيش ماتشات محفوظة — العب واحفظ النتيجة من شاشة الماتش",
                color = MutedText,
                fontSize = 15.sp,
            )
        }

        val dateFormat = remember {
            SimpleDateFormat("EEEE d MMMM — h:mm a", Locale("ar", "EG"))
        }
        vm.history.forEach { record ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        dateFormat.format(Date(record.timestampMs)),
                        color = MutedText,
                        fontSize = 13.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "${record.teamA.joinToString("، ")}  ${record.scoreA} — ${record.scoreB}  ${record.teamB.joinToString("، ")}",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "الفائز: ${record.winnerTeamNames.joinToString("، ")}",
                        color = PitchGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (record.mvp.isNotBlank()) {
                        Text("⭐ نجم الماتش: ${record.mvp}", color = Color(0xFFFBBF24), fontSize = 14.sp)
                    }
                    if (record.paymentNote.isNotBlank()) {
                        Text(record.paymentNote, color = MutedText, fontSize = 13.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (vm.history.isNotEmpty()) {
            TextButton(onClick = { vm.clearHistory() }) {
                Text("مسح السجل كله", color = ErrorColor, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
