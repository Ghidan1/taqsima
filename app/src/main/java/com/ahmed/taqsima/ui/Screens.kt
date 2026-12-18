package com.ahmed.taqsima.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalClipboardManager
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
import com.ahmed.taqsima.data.teamStrength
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
            .background(PitchGreen),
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
private fun fieldColors(
    accent: Color,
    isDuplicate: Boolean,
    isFocused: Boolean,
) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = AppBackground,
    unfocusedContainerColor = AppBackground,
    focusedBorderColor = animateColorAsState(
        targetValue = if (isDuplicate) ErrorColor else accent,
        animationSpec = tween(220),
        label = "fieldBorder",
    ).value,
    unfocusedBorderColor = animateColorAsState(
        targetValue = when {
            isDuplicate -> ErrorColor
            isFocused -> accent
            else -> ElevatedSurface
        },
        animationSpec = tween(220),
        label = "fieldBorderIdle",
    ).value,
    cursorColor = accent,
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
    val totalSlots = vm.players.sumOf { it.size }
    val playerFocusRequesters = remember(totalSlots) { List(totalSlots) { FocusRequester() } }
    val levelOffsets = vm.players.runningFold(0) { acc, list -> acc + list.size }
    val clipboard = LocalClipboardManager.current
    val duplicateSlots = vm.duplicateSlots()
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = AppBackground,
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
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "قسّم فرق متوازنة في ثواني",
                        color = MutedText,
                        fontSize = 13.sp,
                    )
                }
            }

            if (vm.editingNames) {
                TextButton(
                    onClick = { vm.updateEditingNames(false) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(text = "رجوع للحضور", color = TealAccent, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "سجّل أسماء اللعيبة في المستويات",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "كل مستوى يقدر يشيل أي عدد لعيبة — زوّد وشيل من زرار + تحت كل مستوى",
                color = MutedText,
                fontSize = 13.sp,
            )
            if (vm.rosterWarning.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = vm.rosterWarning,
                    color = ErrorColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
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
                        var cardVisible by remember(levelIdx) { mutableStateOf(false) }
                        LaunchedEffect(levelIdx) { cardVisible = true }
                        AnimatedVisibility(
                            visible = cardVisible,
                            modifier = Modifier.weight(1f),
                            enter = fadeIn(
                                animationSpec = tween(380, delayMillis = levelIdx * 90),
                            ) + slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(420, delayMillis = levelIdx * 90),
                            ),
                        ) {
                        LevelCard(
                            modifier = Modifier.fillMaxWidth(),
                            levelIndex = levelIdx,
                            levelName = levelName,
                            players = vm.players[levelIdx],
                            duplicateSlots = duplicateSlots
                                .filter { it.first == levelIdx }
                                .map { it.second }
                                .toSet(),
                            saveTick = vm.saveTick,
                            levelFocusRequester = levelFocusRequesters[levelIdx],
                            playerFocusRequesters = playerFocusRequesters.subList(
                                levelOffsets[levelIdx],
                                levelOffsets[levelIdx + 1],
                            ),
                            onLevelNameChange = { vm.setLevelName(levelIdx, it) },
                            onLevelNext = {
                                playerFocusRequesters.getOrNull(levelOffsets[levelIdx])
                                    ?.requestFocus()
                            },
                            onPlayerSave = { slot, name ->
                                vm.setPlayerName(levelIdx, slot, name)
                            },
                            onPlayerDraft = { slot, name ->
                                vm.updatePlayerDraft(levelIdx, slot, name)
                            },
                            onPlayerNext = { slot ->
                                val next = levelOffsets[levelIdx] + slot + 1
                                playerFocusRequesters.getOrNull(next)?.requestFocus()
                            },
                            onAddPlayer = { vm.addPlayer(levelIdx) },
                            onRemovePlayer = { slot -> vm.removePlayer(levelIdx, slot) },
                        )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text.orEmpty()
                        val names = pasted
                            .split(Regex("[\\n\\r,،;؛]+"))
                            .map { raw ->
                                raw.trim()
                                    .replace(Regex("^[0-9٠-٩]+[\\).\\-]\\s*"), "")
                                    .replace(Regex("^[-•*]\\s*"), "")
                                    .trim()
                            }
                            .filter { it.isNotEmpty() }
                        val filled = vm.fillFromNames(names)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (filled > 0) {
                                    "اتحط $filled اسم — أول ١٢ تلاتة في كل مستوى والباقي اتوزع على المستويات"
                                } else {
                                    "الحافظة فاضية — انسخ قائمة أسماء الأول"
                                }
                            )
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(text = "لصق قائمة", color = TealAccent, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { vm.clearAll() },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = ErrorColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "مسح كل الأسماء", color = ErrorColor)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            BouncyRandomButton(
                enabled = true,
                ready = vm.allFilled(),
                onClick = {
                    if (vm.allFilled()) {
                        vm.startDraw()
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (vm.hasDuplicates()) {
                                    "فيه أسماء مكررة — غيّر واحد منهم"
                                } else {
                                    "لازم تسجّل أسماء كفاية لعدد الفرق الأول"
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

/**
 * The big random button — squashes with a spring when pressed, and gently
 * pulses with a green glow once all 12 names are ready.
 */
@Composable
private fun BouncyRandomButton(
    enabled: Boolean,
    ready: Boolean = false,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 500f),
        label = "press",
    )
    val infinite = rememberInfiniteTransition(label = "readyPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (ready) 1.025f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val glow by animateFloatAsState(
        targetValue = if (ready) 14f else 0f,
        animationSpec = tween(350),
        label = "glow",
    )
    val scale = pressScale * pulse
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .shadow(
                elevation = glow.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = PitchGreen,
                spotColor = PitchGreen,
            )
            .graphicsLayer(scaleX = scale, scaleY = scale),
        colors = ButtonDefaults.buttonColors(
            containerColor = PitchGreen,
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
    duplicateSlots: Set<Int>,
    saveTick: Int,
    levelFocusRequester: FocusRequester,
    playerFocusRequesters: List<FocusRequester>,
    onLevelNameChange: (String) -> Unit,
    onLevelNext: () -> Unit,
    onPlayerSave: (Int, String) -> Unit,
    onPlayerDraft: (Int, String) -> Unit,
    onPlayerNext: (Int) -> Unit,
    onAddPlayer: () -> Unit,
    onRemovePlayer: (Int) -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val tick = saveTick
    val accent = LevelAccents[levelIndex % LevelAccents.size]
    var levelText by remember { mutableStateOf(levelName) }
    var levelFocused by remember { mutableStateOf(false) }
    LaunchedEffect(levelName) {
        if (!levelFocused && levelText != levelName) levelText = levelName
    }
    val levelScale by animateFloatAsState(
        targetValue = if (levelFocused) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "levelFocusScale",
    )
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column {
            // Per-level accent strip across the top of the card.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accent),
            )
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(accent),
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    TextField(
                        value = levelText,
                        onValueChange = { levelText = it },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = accent,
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
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .focusRequester(levelFocusRequester)
                            .graphicsLayer(scaleX = levelScale, scaleY = levelScale)
                            .onFocusChanged {
                                levelFocused = it.isFocused
                                if (!it.isFocused) onLevelNameChange(levelText)
                            },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = accent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = accent,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                players.forEachIndexed { slot, name ->
                    PlayerSlot(
                        name = name,
                        accent = accent,
                        isDuplicate = slot in duplicateSlots,
                        staggerDelay = (levelIndex * 3 + slot) * 45,
                        focusRequester = playerFocusRequesters[slot],
                        isLast = levelIndex == 3 && slot == players.lastIndex,
                        onSave = { onPlayerSave(slot, it) },
                        onDraft = { onPlayerDraft(slot, it) },
                        onNext = { onPlayerNext(slot) },
                        onRemove = { onRemovePlayer(slot) },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                TextButton(
                    onClick = onAddPlayer,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = accent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "زوّد لاعب (${players.count { it.isNotBlank() }})",
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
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
    accent: Color,
    isDuplicate: Boolean,
    staggerDelay: Int,
    focusRequester: FocusRequester,
    isLast: Boolean,
    onSave: (String) -> Unit,
    onDraft: (String) -> Unit,
    onNext: () -> Unit,
    onRemove: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf(name) }
    var committed by remember { mutableStateOf(name) }
    var isFocused by remember { mutableStateOf(false) }
    // External changes (paste / clear) sync in when not typing here.
    LaunchedEffect(name) {
        if (!isFocused && text != name) {
            text = name
            committed = name
        }
    }
    var popped by remember { mutableStateOf(false) }
    val popScale by animateFloatAsState(
        targetValue = if (popped) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 500f),
        label = "pop",
    )
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "focusScale",
    )
    val scale = popScale * focusScale
    LaunchedEffect(popped) {
        if (popped) {
            delay(160)
            popped = false
        }
    }
    fun commit() {
        if (text != committed) {
            onSave(text)
            committed = text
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
        Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onDraft(it)
            },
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
                .weight(1f)
                .heightIn(min = 56.dp)
                .focusRequester(focusRequester)
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (!it.isFocused) commit()
                },
            colors = fieldColors(
                accent = accent,
                isDuplicate = isDuplicate,
                isFocused = isFocused,
            ),
            shape = RoundedCornerShape(12.dp),
        )
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, contentDescription = "شيل اللاعب", tint = ErrorColor)
        }
        }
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
        animate(0f, 1f, animationSpec = tween(1200, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { v, _ ->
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
            color = TextPrimary,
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
        if (preview.isNotEmpty()) {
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
                                .background(ElevatedSurface)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = n,
                                color = TextPrimary,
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
            color = PitchGreen,
            trackColor = ElevatedSurface,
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
    // Tap-to-swap selection: (suggestion, team, player).
    var selected by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    // Two tapped player names waiting for a together/apart choice.
    var constraintPick by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(vm.suggestions) { selected = null }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = TextPrimary)
            }
            BallLogo(40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "النتائج",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "اقتراحات متوازنة — اختار اللي يعجبك والعب بيه",
                    color = MutedText,
                    fontSize = 13.sp,
                )
            }
            IconButton(onClick = onRedraw) {
                Icon(Icons.Filled.Refresh, contentDescription = "قسّم تاني", tint = TealAccent)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "للتبديل: دوس على لاعب وبعدين لاعب من نفس المستوى في فرقة تانية",
            color = MutedText,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (constraintPick.isEmpty()) {
                "لقيود مع بعض / مش مع بعض: دوس مطوّل على لاعبين"
            } else {
                "اخترت: ${constraintPick.joinToString(" + ")} — دوس مع بعض أو مش مع بعض"
            },
            color = TealAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
        if (constraintPick.size == 2) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        vm.addConstraint(constraintPick[0], constraintPick[1], together = true)
                        constraintPick = emptyList()
                        vm.redrawWithConstraints()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF7C3AED),
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("مع بعض", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Button(
                    onClick = {
                        vm.addConstraint(constraintPick[0], constraintPick[1], together = false)
                        constraintPick = emptyList()
                        vm.redrawWithConstraints()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFBE185D),
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("مش مع بعض", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
        if (vm.togetherPairs.isNotEmpty() || vm.apartPairs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            vm.togetherPairs.forEach { pair ->
                ConstraintRow("مع بعض: ${pair.first} + ${pair.second}", Color(0xFF7C3AED)) {
                    vm.removeConstraint(pair, together = true)
                }
            }
            vm.apartPairs.forEach { pair ->
                ConstraintRow("مش مع بعض: ${pair.first} ✕ ${pair.second}", Color(0xFFBE185D)) {
                    vm.removeConstraint(pair, together = false)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { vm.redrawWithConstraints() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF59E0B),
                    contentColor = Color(0xFF451A03),
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text("إعادة قرعة الباقي", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        vm.suggestions.forEachIndexed { suggestionIdx, suggestion ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(
                    animationSpec = tween(350, delayMillis = suggestionIdx * 120),
                ) + slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = tween(420, delayMillis = suggestionIdx * 120),
                ) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(
                        dampingRatio = 0.45f,
                        stiffness = 420f,
                    ),
                ),
            ) {
                SuggestionCard(
                    suggestionIdx = suggestionIdx,
                    suggestion = suggestion,
                    levelNames = vm.levelNames,
                    selected = selected,
                    onPlayerTap = { teamIdx, playerIdx ->
                        val current = selected
                        if (current == null) {
                            selected = Triple(suggestionIdx, teamIdx, playerIdx)
                        } else if (
                            current.first == suggestionIdx &&
                            vm.swapPlayers(
                                suggestionIdx,
                                current.second,
                                current.third,
                                teamIdx,
                                playerIdx,
                            )
                        ) {
                            selected = null
                        } else {
                            selected = Triple(suggestionIdx, teamIdx, playerIdx)
                        }
                    },
                    onShare = { onShare(suggestionIdx) },
                    onPlayerLongPress = { name ->
                        constraintPick = when {
                            name in constraintPick -> constraintPick - name
                            constraintPick.size >= 2 -> listOf(name)
                            else -> constraintPick + name
                        }
                    },
                    constraintPick = constraintPick,
                    onChoose = { vm.chooseSuggestion(suggestionIdx) },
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
    selected: Triple<Int, Int, Int>?,
    onPlayerTap: (Int, Int) -> Unit,
    onShare: () -> Unit,
    onPlayerLongPress: (String) -> Unit = {},
    constraintPick: List<String> = emptyList(),
    onChoose: () -> Unit = {},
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
                    color = TextPrimary,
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
                    baseDelay = suggestionIdx * 120 + teamIdx * 110,
                    selectedPlayer = selected
                        ?.takeIf { it.first == suggestionIdx && it.second == teamIdx }
                        ?.third,
                    onPlayerTap = { playerIdx -> onPlayerTap(teamIdx, playerIdx) },
                    onPlayerLongPress = onPlayerLongPress,
                    constraintPick = constraintPick,
                )
                if (teamIdx < suggestion.size - 1) Spacer(modifier = Modifier.height(10.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onChoose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PitchGreen,
                    contentColor = TealDarkText,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("العب بالتقسيمة دي", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun ConstraintRow(label: String, color: Color, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.25f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRemove) {
            Text("شيل", color = ErrorColor, fontWeight = FontWeight.Bold)
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TeamSection(
    teamIdx: Int,
    team: List<TeamPlayer>,
    levelNames: List<String>,
    baseDelay: Int,
    selectedPlayer: Int?,
    onPlayerTap: (Int) -> Unit,
    onPlayerLongPress: (String) -> Unit = {},
    constraintPick: List<String> = emptyList(),
) {
    val color = TeamNameColors[teamIdx % TeamNameColors.size]
    val strength = teamStrength(team)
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
                    text = "فريق ${TeamNamesAr.getOrElse(teamIdx) { "" }}",
                    color = color,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "قوة $strength",
                    color = Color(0xFFFBBF24),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ElevatedSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(strength / 100f)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
            )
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
                val isSelected = selectedPlayer == playerIdx
                val inConstraintPick = player.name in constraintPick
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                inConstraintPick -> Color(0xFF7C3AED).copy(alpha = 0.35f)
                                isSelected -> color.copy(alpha = 0.22f)
                                else -> ElevatedSurface
                            }
                        )
                        .border(
                            width = if (isSelected || inConstraintPick) 1.5.dp else 0.dp,
                            color = when {
                                inConstraintPick -> Color(0xFFA78BFA)
                                isSelected -> color
                                else -> Color.Transparent
                            },
                            shape = RoundedCornerShape(10.dp),
                        )
                        .combinedClickable(
                            onClick = { onPlayerTap(playerIdx) },
                            onLongClick = { onPlayerLongPress(player.name) },
                        )
                        .heightIn(min = 48.dp)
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
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = levelNames.getOrElse(player.levelIndex) { "" },
                        color = LevelAccents[player.levelIndex % LevelAccents.size],
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (playerIdx < team.size - 1) Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
