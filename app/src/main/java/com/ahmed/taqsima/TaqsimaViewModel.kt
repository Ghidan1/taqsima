package com.ahmed.taqsima

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmed.taqsima.data.LocalStore
import com.ahmed.taqsima.data.MatchRecord
import com.ahmed.taqsima.data.PayerState
import com.ahmed.taqsima.data.Rotation
import com.ahmed.taqsima.data.Suggestion
import com.ahmed.taqsima.data.TeamPlayer
import com.ahmed.taqsima.data.decodeMatchRecord
import com.ahmed.taqsima.data.decodeRoster
import com.ahmed.taqsima.data.distributePastedNames
import com.ahmed.taqsima.data.duplicatePlayerSlots
import com.ahmed.taqsima.data.encodeRoster
import com.ahmed.taqsima.data.encodeMatchRecord
import com.ahmed.taqsima.data.formatEgp
import com.ahmed.taqsima.data.generateBalanced
import com.ahmed.taqsima.data.decodeManualTeams
import com.ahmed.taqsima.data.encodeManualTeams
import com.ahmed.taqsima.data.isThreeNil
import com.ahmed.taqsima.data.manualAssign
import com.ahmed.taqsima.data.manualMove
import com.ahmed.taqsima.data.manualRemove
import com.ahmed.taqsima.data.manualResize
import com.ahmed.taqsima.data.manualTeamOf
import com.ahmed.taqsima.data.manualUnassigned
import com.ahmed.taqsima.data.nextRotation
import com.ahmed.taqsima.data.parseDecimal
import com.ahmed.taqsima.data.summarizePayments
import com.ahmed.taqsima.data.totalPiasters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { SETUP, DRAWING, RESULTS }

enum class Tab { ATTENDANCE, TEAMS, MATCH, PAYMENTS, HISTORY }

/** One roster entry for attendance: saved player or guest. */
data class RosterEntry(val name: String, val levelIndex: Int, val isGuest: Boolean = false)

class TaqsimaViewModel(app: Application) : AndroidViewModel(app) {
    private val store = LocalStore(app)

    val defaultLevelNames = listOf("مستوى 1", "مستوى 2", "مستوى 3", "مستوى 4")

    var levelNames by mutableStateOf(loadLevelNames())
        private set
    var players by mutableStateOf(loadPlayers())
        private set

    var screen by mutableStateOf(Screen.SETUP)
        private set
    var suggestions by mutableStateOf<List<Suggestion>>(emptyList())
        private set

    /** Names cycling rapidly during the draw (lottery effect). */
    var drawPreview by mutableStateOf<List<String>>(emptyList())
        private set

    /** The running lottery draw, so it can be cancelled (back / clear). */
    private var drawJob: Job? = null

    /** Bumps every time a name is saved — drives the slot pop animation. */
    var saveTick by mutableStateOf(0)
        private set

    private fun loadLevelNames(): List<String> =
        (0..3).map { i ->
            val saved = store.levelName(i)
            if (saved.isBlank()) defaultLevelNames[i] else saved
        }

    private fun loadPlayers(): List<List<String>> {
        // v2.0.1 variable roster; falls back to the legacy 4x3 keys so the
        // saved 12 names from older versions migrate exactly as they were.
        decodeRoster(store.getString("roster_v2"))?.let { return it }
        return (0..3).map { l -> (0..2).map { s -> store.playerName(l, s) } }
    }

    /** Persist the whole variable roster + mirror first 3/level to legacy keys. */
    private fun persistRoster() {
        store.putString("roster_v2", encodeRoster(players))
        players.forEachIndexed { level, names ->
            (0..2).forEach { slot ->
                store.setPlayerName(level, slot, names.getOrElse(slot) { "" }.trim())
            }
        }
    }

    /** Visible warning (duplicate name etc.), shown in the UI instead of silent rejection. */
    var rosterWarning by mutableStateOf("")
        private set

    fun clearRosterWarning() { rosterWarning = "" }

    /** Append an empty player slot to a level (any number per level). */
    fun addPlayer(level: Int) {
        if (level !in players.indices) return
        players = players.mapIndexed { l, list -> if (l == level) list + "" else list }
        persistRoster()
        saveTick++
    }

    /** Remove one player slot from a level (keeps at least one empty slot). */
    fun removePlayer(level: Int, slot: Int) {
        if (level !in players.indices || slot !in players[level].indices) return
        val removed = players[level][slot].trim()
        players = players.mapIndexed { l, list ->
            if (l != level) list
            else list.filterIndexed { i, _ -> i != slot }.ifEmpty { listOf("") }
        }
        if (removed.isNotEmpty()) {
            absentNames = absentNames - removed
            saveAbsent()
        }
        persistRoster()
        saveTick++
    }

    // Raw text stays in UI state (so a trailing space survives while typing
    // a two-word name); trim() is applied only when persisting/validating.
    fun setLevelName(index: Int, name: String) {
        levelNames = levelNames.toMutableList().also { it[index] = name }
        val clean = name.trim().ifBlank { defaultLevelNames[index] }
        store.setLevelName(index, clean)
    }

    fun setPlayerName(level: Int, slot: Int, name: String) {
        if (level !in players.indices || slot !in players[level].indices) return
        players = players.mapIndexed { l, list ->
            if (l == level) list.toMutableList().also { it[slot] = name } else list
        }
        persistRoster()
        val clean = name.trim()
        rosterWarning = if (clean.isNotEmpty() &&
            players.flatten().count { it.trim() == clean } > 1
        ) "الاسم «$clean» مكرر — غيّر واحد منهم عشان القرعة والحساب يبقوا صح" else ""
        saveTick++
    }

    /** Live draft update while typing: raw state only, no persist/pop yet. */
    fun updatePlayerDraft(level: Int, slot: Int, name: String) {
        if (level !in players.indices || slot !in players[level].indices) return
        if (players[level][slot] == name) return
        players = players.mapIndexed { l, list ->
            if (l == level) list.toMutableList().also { it[slot] = name } else list
        }
    }

    /**
     * Replace the roster from a pasted list. Nobody is dropped: the first 12
     * fill 3 per level, extras are appended round-robin across the levels.
     * Returns how many names were placed.
     */
    fun fillFromNames(names: List<String>): Int {
        val clean = names.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) return 0
        players = distributePastedNames(clean)
        persistRoster()
        val dupes = clean.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        rosterWarning = if (dupes.isNotEmpty()) {
            "فيه أسماء مكررة في القائمة: ${dupes.joinToString("، ")}"
        } else ""
        saveTick++
        return clean.size
    }

    fun clearAll() {
        drawJob?.cancel()
        drawJob = null
        store.clearAll()
        levelNames = defaultLevelNames
        players = List(4) { List(3) { "" } }
        rosterWarning = ""
        persistRoster()
        suggestions = emptyList()
        manualTeams = List(manualTeamCount) { emptyList() }
        manualWarning = ""
        manualMode = false
        payerSourceManual = false
        saveManualTeams()
        screen = Screen.SETUP
    }

    /** True when a level contains the same (trimmed) name twice. */
    fun hasDuplicates(): Boolean = duplicateSlots().isNotEmpty()

    /** (level, slot) pairs whose trimmed name repeats anywhere in the roster. */
    fun duplicateSlots(): Set<Pair<Int, Int>> = duplicatePlayerSlots(players)

    /** Ready to draw: enough named players for the teams, no duplicates. Empty slots are ignored. */
    fun allFilled(): Boolean =
        players.flatten().count { it.isNotBlank() } >= teamCount && !hasDuplicates()

    /** The fun part: ~1 second of lottery shuffling, then the results appear. */
    fun startDraw() {
        if (screen == Screen.DRAWING || !allFilled()) return
        // Snapshot (trimmed) so edits/clears during the draw can't leak in.
        val snapshot = players.flatMapIndexed { level, names ->
            names.map { it.trim() }.filter { it.isNotEmpty() }
                .map { TeamPlayer(it, level) }
        }
        editingNames = false
        tab = Tab.TEAMS
        screen = Screen.DRAWING
        drawJob = viewModelScope.launch {
            val pool = snapshot.map { it.name }
            val durationMs = 1200L
            val start = System.currentTimeMillis()
            while (true) {
                val elapsed = System.currentTimeMillis() - start
                if (elapsed >= durationMs) break
                drawPreview = List(pool.size.coerceAtMost(12)) { pool.random() }
                // Ease-out lottery: cycle fast, then decelerate to a stop.
                val progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                val interval = (70f + 180f * progress * progress).toLong()
                delay(interval)
            }
            suggestions = generateBalanced(snapshot, teamCount = teamCount, count = 3)
            screen = Screen.RESULTS
        }
    }

    /**
     * Swap two players inside one suggestion. Only same-level players may
     * swap (across teams), so every team keeps one player per level.
     * Returns true when the swap happened.
     */
    fun swapPlayers(
        suggestionIdx: Int,
        teamA: Int,
        playerA: Int,
        teamB: Int,
        playerB: Int,
    ): Boolean {
        val suggestion = suggestions.getOrNull(suggestionIdx) ?: return false
        val a = suggestion.getOrNull(teamA)?.getOrNull(playerA) ?: return false
        val b = suggestion.getOrNull(teamB)?.getOrNull(playerB) ?: return false
        if (teamA == teamB || a.levelIndex != b.levelIndex) return false
        val updatedSuggestion = suggestion.mapIndexed { teamIdx, team ->
            team.mapIndexed { playerIdx, player ->
                when {
                    teamIdx == teamA && playerIdx == playerA ->
                        player.copy(name = b.name)
                    teamIdx == teamB && playerIdx == playerB ->
                        player.copy(name = a.name)
                    else -> player
                }
            }
        }
        suggestions = suggestions.mapIndexed { idx, item ->
            if (idx == suggestionIdx) updatedSuggestion else item
        }
        return true
    }

    fun backToSetup() {
        drawJob?.cancel()
        drawJob = null
        screen = Screen.SETUP
    }

    // ------------------------------------------------------------------
    // v2.0: tabs, attendance, constraints, match day, payments, history
    // ------------------------------------------------------------------

    var tab by mutableStateOf(Tab.ATTENDANCE)
        private set

    fun selectTab(newTab: Tab) { tab = newTab }

    /** Names currently being edited (setup) vs attendance list. */
    var editingNames by mutableStateOf(false)
        private set

    fun updateEditingNames(value: Boolean) { editingNames = value }

    var teamCount by mutableStateOf(store.getInt("team_count", 3).coerceIn(2, 4))
        private set

    fun updateTeamCount(count: Int) {
        teamCount = count.coerceIn(2, 4)
        store.putInt("team_count", teamCount)
    }

    private fun loadGuests(): List<RosterEntry> =
        store.getString("guests").split("\n").filter { it.isNotBlank() }.mapNotNull { line ->
            val parts = line.split("\u001F")
            if (parts.size < 2) null
            else RosterEntry(parts[0], parts[1].toIntOrNull()?.coerceIn(0, 3) ?: 2, isGuest = true)
        }

    var guests by mutableStateOf(loadGuests())
        private set

    private fun saveGuests() {
        store.putString(
            "guests",
            guests.joinToString("\n") { "${it.name}\u001F${it.levelIndex}" },
        )
    }

    /** Returns false (with a visible warning) instead of silently rejecting. */
    fun addGuest(name: String, levelIndex: Int): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) {
            rosterWarning = "اكتب اسم الضيف الأول"
            return false
        }
        if (roster().any { it.name == clean }) {
            rosterWarning = "«$clean» موجود أصلًا في القائمة — الاسم مكرر ومش هيتضاف تاني"
            return false
        }
        rosterWarning = ""
        guests = guests + RosterEntry(clean, levelIndex.coerceIn(0, 3), isGuest = true)
        saveGuests()
        absentNames = absentNames - clean
        saveAbsent()
        return true
    }

    fun removeGuest(name: String) {
        guests = guests.filter { it.name != name }
        saveGuests()
    }

    /** Full roster: saved 12 (non-blank) + guests, in level order. */
    fun roster(): List<RosterEntry> {
        val saved = players.flatMapIndexed { level, names ->
            names.map { it.trim() }.filter { it.isNotEmpty() }
                .map { RosterEntry(it, level) }
        }
        return saved + guests
    }

    private fun loadAbsent(): Set<String> =
        store.getString("absent").split("\n").filter { it.isNotBlank() }.toSet()

    var absentNames by mutableStateOf(loadAbsent())
        private set

    private fun saveAbsent() = store.putString("absent", absentNames.joinToString("\n"))

    fun togglePresent(name: String) {
        absentNames = if (name in absentNames) absentNames - name else absentNames + name
        saveAbsent()
    }

    fun presentPlayers(): List<TeamPlayer> =
        roster().filter { it.name !in absentNames }
            .map { TeamPlayer(it.name, it.levelIndex) }

    var togetherPairs by mutableStateOf<Set<Pair<String, String>>>(emptySet())
        private set
    var apartPairs by mutableStateOf<Set<Pair<String, String>>>(emptySet())
        private set

    fun addConstraint(a: String, b: String, together: Boolean) {
        if (a == b) return
        val pair = if (a < b) a to b else b to a
        if (together) {
            togetherPairs = togetherPairs + pair
            apartPairs = apartPairs - pair
        } else {
            apartPairs = apartPairs + pair
            togetherPairs = togetherPairs - pair
        }
    }

    fun removeConstraint(pair: Pair<String, String>, together: Boolean) {
        if (together) togetherPairs = togetherPairs - pair
        else apartPairs = apartPairs - pair
    }

    fun clearConstraints() {
        togetherPairs = emptySet()
        apartPairs = emptySet()
    }

    /** Draw from present players with variable count + constraints. */
    fun drawFromAttendance() {
        val present = presentPlayers()
        if (present.size < teamCount || screen == Screen.DRAWING) return
        screen = Screen.DRAWING
        tab = Tab.TEAMS
        drawJob = viewModelScope.launch {
            val pool = present.map { it.name }
            val durationMs = 1000L
            val start = System.currentTimeMillis()
            while (true) {
                val elapsed = System.currentTimeMillis() - start
                if (elapsed >= durationMs) break
                drawPreview = List(pool.size.coerceAtMost(12)) { pool.random() }
                val progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                delay((70f + 180f * progress * progress).toLong())
            }
            suggestions = generateBalanced(
                players = present,
                teamCount = teamCount,
                count = 3,
                together = togetherPairs,
                apart = apartPairs,
            )
            screen = Screen.RESULTS
        }
    }

    /** Re-draw keeping the together/apart constraints. */
    fun redrawWithConstraints() {
        val present = presentPlayers()
        if (present.size < teamCount) return
        suggestions = generateBalanced(
            players = present,
            teamCount = teamCount,
            count = 3,
            together = togetherPairs,
            apart = apartPairs,
        )
        screen = Screen.RESULTS
    }

    // ---------------- Manual teams (أدخل الفرق بنفسي) ----------------

    /** True while the Teams tab shows the manual builder instead of the draw. */
    var manualMode by mutableStateOf(false)
        private set

    fun openManualTeams() {
        manualMode = true
        tab = Tab.TEAMS
    }

    fun closeManualTeams() {
        manualMode = false
        tab = Tab.ATTENDANCE
    }

    var manualTeamCount by mutableStateOf(
        store.getInt("manual_team_count", teamCount).coerceIn(2, 4)
    )
        private set

    /** Manual teams as name lists, persisted so reopening keeps them. */
    var manualTeams by mutableStateOf(
        decodeManualTeams(store.getString("manual_teams"), manualTeamCount)
    )
        private set

    /** Visible warning for manual entry (duplicate across teams etc.). */
    var manualWarning by mutableStateOf("")
        private set

    private fun saveManualTeams() {
        store.putString("manual_teams", encodeManualTeams(manualTeams))
        store.putInt("manual_team_count", manualTeamCount)
    }

    fun updateManualTeamCount(count: Int) {
        manualTeamCount = count.coerceIn(2, 4)
        manualTeams = manualResize(manualTeams, manualTeamCount)
        manualWarning = ""
        saveManualTeams()
    }

    /** Add a player (picked or typed) to a manual team; warns on duplicate. */
    fun addToManualTeam(name: String, teamIndex: Int): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) {
            manualWarning = "اكتب اسم اللاعب الأول"
            return false
        }
        val existing = manualTeamOf(manualTeams, clean)
        if (existing >= 0) {
            manualWarning = "«$clean» موجود أصلًا في فريق ${existing + 1} — شيله من هناك الأول أو انقله"
            return false
        }
        val updated = manualAssign(manualTeams, clean, teamIndex) ?: return false
        manualTeams = updated
        manualWarning = ""
        saveManualTeams()
        return true
    }

    fun removeFromManualTeam(name: String) {
        manualTeams = manualRemove(manualTeams, name)
        manualWarning = ""
        saveManualTeams()
    }

    /** Move a player to another manual team (or assign an unassigned one). */
    fun moveManualPlayer(name: String, toTeamIndex: Int) {
        val updated = manualMove(manualTeams, name, toTeamIndex) ?: return
        manualTeams = updated
        manualWarning = ""
        saveManualTeams()
    }

    fun clearManualTeams() {
        manualTeams = List(manualTeamCount) { emptyList() }
        manualWarning = ""
        saveManualTeams()
    }

    /** Present players not in any manual team yet — so nobody is forgotten. */
    fun unassignedPresent(): List<String> =
        manualUnassigned(presentPlayers().map { it.name }, manualTeams)

    /** Non-empty manual teams, ready for the match screen. */
    fun playableManualTeams(): List<List<String>> = manualTeams.filter { it.isNotEmpty() }

    /**
     * Play with the manual teams: same match screen (timer/score/winner
     * stays/3-0), history/MVP as usual, and payments default to the manual
     * team players. Returns false if fewer than two teams have players.
     */
    fun playManualTeams(): Boolean {
        val teams = playableManualTeams()
        if (teams.size < 2) {
            manualWarning = "محتاج فريقين على الأقل فيهم لعيبة عشان تلعب"
            return false
        }
        manualWarning = ""
        matchTeams = teams
        saveMatchTeams()
        resetMatchSession()
        payerSourceManual = true
        store.putString("payer_source", "manual")
        refreshPayersFromNames(teams.flatten())
        manualMode = false
        tab = Tab.MATCH
        return true
    }

    // ---------------- Match day ----------------

    var chosenSuggestion by mutableStateOf(0)
        private set

    /** Teams of the chosen split (names only), empty until a split is picked. */
    var matchTeams by mutableStateOf<List<List<String>>>(loadMatchTeams())
        private set

    private fun loadMatchTeams(): List<List<String>> =
        store.getString("match_teams").split("\n").filter { it.isNotBlank() }
            .map { line -> line.split("\u001E").filter { it.isNotBlank() } }

    private fun saveMatchTeams() {
        store.putString(
            "match_teams",
            matchTeams.joinToString("\n") { it.joinToString("\u001E") },
        )
    }

    var rotation by mutableStateOf(Rotation(0, 1, 2))
        private set
    var waitingQueue by mutableStateOf<List<Int>>(emptyList())
        private set
    var scoreA by mutableStateOf(0)
        private set
    var scoreB by mutableStateOf(0)
        private set
    var wins by mutableStateOf<List<Int>>(emptyList())
        private set
    var selectedMvp by mutableStateOf("")
        private set

    fun chooseSuggestion(index: Int) {
        val suggestion = suggestions.getOrNull(index) ?: return
        chosenSuggestion = index
        matchTeams = suggestion.map { team -> team.map { it.name } }
        saveMatchTeams()
        resetMatchSession()
        payerSourceManual = false
        store.putString("payer_source", "present")
        tab = Tab.MATCH
    }

    fun resetMatchSession() {
        val n = matchTeams.size
        rotation = Rotation(0, if (n > 1) 1 else 0, if (n > 2) 2 else 0)
        waitingQueue = if (n > 3) (3 until n).toList() else emptyList()
        scoreA = 0
        scoreB = 0
        wins = List(n) { 0 }
        selectedMvp = ""
        matchEndedThreeNil = false
        stopTimer()
        timerFinished = false
    }

    /** True when the match auto-ended on a 3-0 lead (timer stopped). */
    var matchEndedThreeNil by mutableStateOf(false)
        private set

    fun addGoal(isTeamA: Boolean, delta: Int) {
        if (isTeamA) scoreA = (scoreA + delta).coerceAtLeast(0)
        else scoreB = (scoreB + delta).coerceAtLeast(0)
        if (isThreeNil(scoreA, scoreB)) {
            // 3-0: match over right now, don't wait for the timer.
            matchEndedThreeNil = true
            stopTimer()
        } else {
            matchEndedThreeNil = false
        }
    }

    fun selectMvp(name: String) {
        selectedMvp = if (selectedMvp == name) "" else name
    }

    /**
     * Record the current match: save to history, winner stays, loser rotates
     * out, waiting team comes in. On a draw, [drawWinner] (team index) decides
     * who stays; returns false if a draw winner is needed but not given.
     */
    fun recordMatch(drawWinner: Int? = null): Boolean {
        if (matchTeams.size < 2) return false
        val a = rotation.playingA
        val b = rotation.playingB
        val winner = when {
            scoreA > scoreB -> a
            scoreB > scoreA -> b
            else -> drawWinner ?: return false
        }
        val paymentNote = if (paymentTotalPiasters() > 0) {
            "حساب الملعب: الإجمالي ${formatEgp(paymentTotalPiasters())} جنيه"
        } else ""
        val record = MatchRecord(
            timestampMs = System.currentTimeMillis(),
            teamA = matchTeams.getOrElse(a) { emptyList() },
            teamB = matchTeams.getOrElse(b) { emptyList() },
            scoreA = scoreA,
            scoreB = scoreB,
            winnerTeamNames = matchTeams.getOrElse(winner) { emptyList() },
            mvp = selectedMvp,
            paymentNote = paymentNote,
        )
        history = listOf(record) + history
        saveHistory()
        wins = wins.mapIndexed { i, w -> if (i == winner) w + 1 else w }
        if (matchTeams.size == 3) {
            rotation = nextRotation(rotation, winner)
            waitingQueue = listOf(rotation.waiting)
        } else if (matchTeams.size > 3) {
            val loser = if (winner == a) b else a
            val queue = (waitingQueue + rotation.waiting).distinct()
                .filter { it != winner && it != loser }
            val nextIn = queue.firstOrNull() ?: loser
            waitingQueue = queue.drop(1) + loser
            rotation = Rotation(
                playingA = winner,
                playingB = nextIn,
                waiting = waitingQueue.firstOrNull() ?: loser,
            )
        }
        scoreA = 0
        scoreB = 0
        selectedMvp = ""
        matchEndedThreeNil = false
        stopTimer()
        timerFinished = false
        return true
    }

    // Timer
    var timerMinutes by mutableStateOf(store.getInt("timer_minutes", 10).coerceIn(1, 90))
        private set
    var remainingSeconds by mutableStateOf(timerMinutes * 60)
        private set
    var timerRunning by mutableStateOf(false)
        private set
    var timerFinished by mutableStateOf(false)
        private set
    private var timerJob: Job? = null

    fun updateTimerMinutes(minutes: Int) {
        timerMinutes = minutes.coerceIn(1, 90)
        store.putInt("timer_minutes", timerMinutes)
        if (!timerRunning) remainingSeconds = timerMinutes * 60
        timerFinished = false
    }

    fun startPauseTimer() {
        if (timerRunning) {
            stopTimer()
            return
        }
        if (remainingSeconds <= 0) remainingSeconds = timerMinutes * 60
        timerFinished = false
        timerRunning = true
        timerJob = viewModelScope.launch {
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }
            timerRunning = false
            timerFinished = true
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        timerRunning = false
    }

    fun resetTimer() {
        stopTimer()
        remainingSeconds = timerMinutes * 60
        timerFinished = false
    }

    // ---------------- Payments ----------------

    var rateText by mutableStateOf(store.getString("pay_rate"))
        private set
    var hoursText by mutableStateOf(store.getString("pay_hours", "1"))
        private set
    var minutesText by mutableStateOf(store.getString("pay_minutes"))
        private set

    fun updateRateText(value: String) {
        rateText = value
        store.putString("pay_rate", value)
    }

    fun updateHoursText(value: String) {
        hoursText = value
        store.putString("pay_hours", value)
    }

    fun updateMinutesText(value: String) {
        minutesText = value
        store.putString("pay_minutes", value)
    }

    fun paymentTotalPiasters(): Long = totalPiasters(
        rateEgpPerHour = parseDecimal(rateText),
        hours = parseDecimal(hoursText),
        extraMinutes = parseDecimal(minutesText),
    )

    fun hoursLabel(): String {
        val h = parseDecimal(hoursText)
        val m = parseDecimal(minutesText)
        val totalMinutes = (h * 60 + m).toInt()
        val hh = totalMinutes / 60
        val mm = totalMinutes % 60
        return when {
            hh > 0 && mm > 0 -> "$hh ساعة و$mm دقيقة"
            hh > 0 -> "$hh ساعة"
            else -> "$mm دقيقة"
        }
    }

    private fun loadPayers(): List<PayerState> =
        store.getString("payers").split("\n").filter { it.isNotBlank() }.mapNotNull { line ->
            val parts = line.split("\u001F")
            if (parts.isEmpty() || parts[0].isBlank()) null
            else PayerState(
                name = parts[0],
                excluded = parts.getOrElse(1) { "0" } == "1",
                paidPiasters = parts.getOrElse(2) { "0" }.toLongOrNull() ?: 0L,
            )
        }

    var payers by mutableStateOf<List<PayerState>>(emptyList())
        private set

    private fun savePayers() {
        store.putString(
            "payers",
            payers.joinToString("\n") {
                "${it.name}\u001F${if (it.excluded) 1 else 0}\u001F${it.paidPiasters}"
            },
        )
    }

    /**
     * Where the payer list comes from: present players (default / random
     * split) or the manual team players after «العب بالفرق دي».
     */
    var payerSourceManual by mutableStateOf(store.getString("payer_source") == "manual")
        private set

    /** Rebuild payers from [names], keeping saved paid/excluded per name. */
    fun refreshPayersFromNames(names: List<String>) {
        val saved = (if (payers.isEmpty()) loadPayers() else payers).associateBy { it.name }
        payers = names.distinct().map { name -> saved[name] ?: PayerState(name) }
        savePayers()
    }

    /** Payers default to present players; keep saved paid/excluded per name. */
    fun refreshPayersFromPresent() {
        payerSourceManual = false
        store.putString("payer_source", "present")
        val present = presentPlayers().map { it.name }
        val names = if (present.isNotEmpty()) present else roster().map { it.name }
        refreshPayersFromNames(names)
    }

    fun ensurePayers() {
        val expected = if (payerSourceManual && playableManualTeams().isNotEmpty()) {
            playableManualTeams().flatten().distinct()
        } else {
            val present = presentPlayers().map { it.name }.distinct()
            if (present.isNotEmpty()) present else roster().map { it.name }.distinct()
        }
        if (payers.map { it.name } != expected) refreshPayersFromNames(expected)
    }

    fun togglePayerExcluded(name: String) {
        payers = payers.map {
            if (it.name == name) it.copy(excluded = !it.excluded, paidPiasters = 0L) else it
        }
        savePayers()
    }

    /** Toggle full payment for a payer based on their current share. */
    fun togglePayerPaid(name: String) {
        val summary = summarizePayments(paymentTotalPiasters(), payers)
        val share = summary.results.firstOrNull { it.name == name }?.sharePiasters ?: 0L
        payers = payers.map {
            if (it.name == name) {
                it.copy(paidPiasters = if (it.paidPiasters >= share && share > 0) 0L else share)
            } else it
        }
        savePayers()
    }

    fun setPayerPaidAmount(name: String, piasters: Long) {
        payers = payers.map {
            if (it.name == name) it.copy(paidPiasters = piasters.coerceAtLeast(0L)) else it
        }
        savePayers()
    }

    fun resetPayments() {
        payers = payers.map { it.copy(paidPiasters = 0L) }
        savePayers()
    }

    // ---------------- History ----------------

    private fun loadHistory(): List<MatchRecord> =
        store.getString("history").split("\n").filter { it.isNotBlank() }
            .mapNotNull { decodeMatchRecord(it) }

    var history by mutableStateOf(loadHistory())
        private set

    private fun saveHistory() {
        store.putString("history", history.joinToString("\n") { encodeMatchRecord(it) })
    }

    fun clearHistory() {
        history = emptyList()
        saveHistory()
    }
}

