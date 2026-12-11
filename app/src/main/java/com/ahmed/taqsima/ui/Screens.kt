package com.ahmed.taqsima.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ahmed.taqsima.TaqsimaViewModel
import com.ahmed.taqsima.data.TeamPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Logo: a little soccer ball drawn on a teal tile.
// ---------------------------------------------------------------------------

@Composable
fun BallLogo(logoSize: Dp = 48.dp) {
    Box(
        modifier = Modifier
            .size(logoSize)
            .clip(RoundedCornerShape(14.dp))
            .background(TealAccent),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.8f)) {
            val r = size.minDimension / 2
            drawCircle(color = Color.White, radius = r, center = center)
            // Centre pentagon.
            val pr = r * 0.36f
            val path = Path()
            for (i in 0 until 5) {
                val angle = -PI / 2 + i * 2 * PI / 5
                val x = center.x + (pr * cos(angle)).toFloat()
                val y = center.y + (pr * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, Color(0xFF0F172A))
            // Five patches around the ball.
            for (i in 0 until 5) {
                val angle = -PI / 2 + i * 2 * PI / 5 + PI / 5
                val x = center.x + (r * 0.72f * cos(angle)).toFloat()
                val y = center.y + (r * 0.72f * sin(angle)).toFloat()
                drawCircle(Color(0xFF0F172A), radius = r * 0.15f, center = androidx.compose.ui.geometry.Offset(x, y))
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color(0xFFE2E8F0),
    focusedContainerColor = DpadSurface,
    unfocusedContainerColor = DpadSurface,
    focusedBorderColor = TealAccent,
    unfocusedBorderColor = ButtonBorder,
    cursorColor = TealAccent,
    focusedPlaceholderColor = MutedText,
    unfocusedPlaceholderColor = MutedText,
)

// ---------------------------------------------------------------------------
// Setup screen: 4 levels x 3 names, then the big random button.
// ---------------------------------------------------------------------------

@Composable
fun SetupScreen(vm: TaqsimaViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val levelFocusRequesters = remember { List(4) { FocusRequester() } }
    val playerFocusRequesters = remember { List(12) { FocusRequester() } }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFF0F1420),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BallLogo()
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تقسيمة",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "قسّم فرق متوازنة في ثواني",
                        color = MutedText,
                        fontSize = 13.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "سجّل أسماء اللعيبة في المستويات",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "كل مستوى فيه ٣ لعيبة — الفرق هتتكون من لاعب من كل مستوى",
                color = MutedText,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))

            // 2x2 grid (RTL reading order): level 1 top-right, level 2
            // top-left, level 3 bottom-right, level 4 bottom-left.
            vm.levelNames.chunked(2).forEachIndexed { rowIdx, rowLevels ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowLevels.forEachIndexed { colIdx, levelName ->
                        val levelIdx = rowIdx * 2 + colIdx
                        LevelCard(
                            modifier = Modifier.weight(1f),
                            levelIndex = levelIdx,
                            levelName = levelName,
                            players = vm.players[levelIdx],
                            saveTick = vm.saveTick,
                            levelFocusRequester = levelFocusRequesters[levelIdx],
                            playerFocusRequesters = playerFocusRequesters.subList(
                                levelIdx * 3,
                                levelIdx * 3 + 3,
                            ),
                            onLevelNameChange = { vm.setLevelName(levelIdx, it) },
                            onLevelNext = {
                                playerFocusRequesters[levelIdx * 3].requestFocus()
                            },
                            onPlayerSave = { slot, name ->
                                vm.setPlayerName(levelIdx, slot, name)
                            },
                            onPlayerNext = { slot ->
                                when {
                                    slot < 2 -> playerFocusRequesters[levelIdx * 3 + slot + 1]
                                        .requestFocus()
                                    levelIdx < 3 -> levelFocusRequesters[levelIdx + 1]
                                        .requestFocus()
                                }
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            TextButton(
                onClick = { vm.clearAll() },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFF87171))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "مسح كل الأسماء", color = Color(0xFFF87171))
            }

            Spacer(modifier = Modifier.height(8.dp))
            BouncyRandomButton(
                enabled = true,
                onClick = {
                    if (vm.allFilled()) {
                        vm.startDraw()
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (vm.hasDuplicates()) {
                                    "فيه أسماء مكررة في نفس المستوى — غيّر واحد منهم"
                                } else {
                                    "لازم تملا الـ 12 اسم الأول"
                                }
                            )
                        }
                    }
                },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** The big random button — squashes with a spring when pressed. */
@Composable
private fun BouncyRandomButton(enabled: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 500f),
        label = "press",
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale),
        colors = ButtonDefaults.buttonColors(
            containerColor = TealAccent,
            contentColor = TealDarkText,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Icon(Icons.Filled.Refresh, contentDescription = null)
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = "قسّم عشوائي", fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LevelCard(
    modifier: Modifier = Modifier,
    levelIndex: Int,
    levelName: String,
    players: List<String>,
    saveTick: Int,
    levelFocusRequester: FocusRequester,
    playerFocusRequesters: List<FocusRequester>,
    onLevelNameChange: (String) -> Unit,
    onLevelNext: () -> Unit,
    onPlayerSave: (Int, String) -> Unit,
    onPlayerNext: (Int) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val tick = saveTick
    var levelText by remember(levelName) { mutableStateOf(levelName) }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            TextField(
                value = levelText,
                onValueChange = { levelText = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = {
                        onLevelNameChange(levelText)
                        onLevelNext()
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(levelFocusRequester)
                    .onFocusChanged { if (!it.isFocused) onLevelNameChange(levelText) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = TealAccent,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            players.forEachIndexed { slot, name ->
                PlayerSlot(
                    name = name,
                    staggerDelay = (levelIndex * 3 + slot) * 45,
                    focusRequester = playerFocusRequesters[slot],
                    isLast = levelIndex == 3 && slot == 2,
                    onSave = { onPlayerSave(slot, it) },
                    onNext = { onPlayerNext(slot) },
                )
                if (slot < 2) Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * One editable name slot.
 * Slides/fades in with a spring on first appearance (staggered), and pops
 * with a little bounce every time a name is saved.
 */
@Composable
private fun PlayerSlot(
    name: String,
    staggerDelay: Int,
    focusRequester: FocusRequester,
    isLast: Boolean,
    onSave: (String) -> Unit,
    onNext: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var text by remember(name) { mutableStateOf(name) }
    var popped by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (popped) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 500f),
        label = "pop",
    )
    LaunchedEffect(popped) {
        if (popped) {
            delay(160)
            popped = false
        }
    }
    fun commit() {
        if (text != name) {
            onSave(text)
            popped = true
        }
    }
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(animationSpec = tween(300, delayMillis = staggerDelay)) +
            scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = 0.6f,
                    stiffness = 400f,
                ),
            ),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("اسم اللاعب", color = MutedText, fontSize = 13.sp) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
            keyboardOptions = KeyboardOptions(
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    commit()
                    onNext()
                },
                onDone = {
                    commit()
                    focusManager.clearFocus()
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .onFocusChanged { if (!it.isFocused) commit() },
            colors = fieldColors(),
            shape = RoundedCornerShape(12.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Drawing screen: the lottery moment (~1 second of cycling names).
// ---------------------------------------------------------------------------

@Composable
fun DrawingScreen(vm: TaqsimaViewModel) {
    val infinite = rememberInfiniteTransition(label = "spin")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rot",
    )
    var progress by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        animate(0f, 1f, animationSpec = tween(1000, easing = LinearEasing)) { v, _ ->
            progress = v
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.graphicsLayer(rotationZ = rotation)) {
            BallLogo(84.dp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "جارِ السحب…",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "القرعة شغالة — مين هيلعب مع مين؟",
            color = MutedText,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(modifier = Modifier.height(28.dp))
        // Cycling names, like a lottery draw.
        val preview = vm.drawPreview
        if (preview.size == 12) {
            preview.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { n ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DpadSurface)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = n,
                                color = Color(0xFFE2E8F0),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(0.7f),
            color = TealAccent,
            trackColor = DpadSurface,
        )
    }
}

// ---------------------------------------------------------------------------
// Results screen: 3 suggestion cards, staggered entrance, share per card.
// ---------------------------------------------------------------------------

@Composable
fun ResultsScreen(
    vm: TaqsimaViewModel,
    onShare: (Int) -> Unit,
    onRedraw: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            BallLogo(40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "النتائج",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "٣ اقتراحات — اختار اللي يعجبك وشاركها",
                    color = MutedText,
                    fontSize = 13.sp,
                )
            }
            IconButton(onClick = onRedraw) {
                Icon(Icons.Filled.Refresh, contentDescription = "قسّم تاني", tint = TealAccent)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        vm.suggestions.forEachIndexed { suggestionIdx, suggestion ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(
                    animationSpec = tween(350, delayMillis = suggestionIdx * 200),
                ) + slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(400, delayMillis = suggestionIdx * 200),
                ),
            ) {
                SuggestionCard(
                    suggestionIdx = suggestionIdx,
                    suggestion = suggestion,
                    levelNames = vm.levelNames,
                    onShare = { onShare(suggestionIdx) },
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        BouncyRandomButton(enabled = true, onClick = onRedraw)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SuggestionCard(
    suggestionIdx: Int,
    suggestion: List<List<TeamPlayer>>,
    levelNames: List<String>,
    onShare: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "الاقتراح ${suggestionIdx + 1}",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "شارك", tint = TealAccent)
                }
            }
            suggestion.forEachIndexed { teamIdx, team ->
                TeamSection(
                    teamIdx = teamIdx,
                    team = team,
                    levelNames = levelNames,
                    baseDelay = suggestionIdx * 200 + teamIdx * 130,
                )
                if (teamIdx < 2) Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun TeamSection(
    teamIdx: Int,
    team: List<TeamPlayer>,
    levelNames: List<String>,
    baseDelay: Int,
) {
    val color = TeamColors[teamIdx % TeamColors.size]
    Column {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(300, delayMillis = baseDelay)) +
                scaleIn(
                    initialScale = 0.8f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(color),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "فرقة ${teamIdx + 1}",
                    color = color,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        team.forEachIndexed { playerIdx, player ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(
                    animationSpec = tween(250, delayMillis = baseDelay + 60 + playerIdx * 80),
                ) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = 450f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(DpadSurface)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = player.name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = levelNames.getOrElse(player.levelIndex) { "" },
                        color = MutedText,
                        fontSize = 12.sp,
                    )
                }
            }
            if (playerIdx < team.size - 1) Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
