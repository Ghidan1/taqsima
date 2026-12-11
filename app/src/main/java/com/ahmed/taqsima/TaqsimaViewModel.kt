package com.ahmed.taqsima

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmed.taqsima.data.LocalStore
import com.ahmed.taqsima.data.Suggestion
import com.ahmed.taqsima.data.generateSuggestions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { SETUP, DRAWING, RESULTS }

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

    private fun loadPlayers(): List<List<String>> =
        (0..3).map { l -> (0..2).map { s -> store.playerName(l, s) } }

    // Raw text stays in UI state (so a trailing space survives while typing
    // a two-word name); trim() is applied only when persisting/validating.
    fun setLevelName(index: Int, name: String) {
        levelNames = levelNames.toMutableList().also { it[index] = name }
        val clean = name.trim().ifBlank { defaultLevelNames[index] }
        store.setLevelName(index, clean)
    }

    fun setPlayerName(level: Int, slot: Int, name: String) {
        players = players.mapIndexed { l, list ->
            if (l == level) list.toMutableList().also { it[slot] = name } else list
        }
        store.setPlayerName(level, slot, name.trim())
        saveTick++
    }

    /** Live draft update while typing: raw state only, no persist/pop yet. */
    fun updatePlayerDraft(level: Int, slot: Int, name: String) {
        if (players[level][slot] == name) return
        players = players.mapIndexed { l, list ->
            if (l == level) list.toMutableList().also { it[slot] = name } else list
        }
    }

    /**
     * Fill up to 12 names in order (level 1 slots, then level 2, ...).
     * Returns how many names were placed. Persists trimmed values.
     */
    fun fillFromNames(names: List<String>): Int {
        val clean = names.map { it.trim() }.filter { it.isNotEmpty() }.take(12)
        if (clean.isEmpty()) return 0
        val updated = players.map { it.toMutableList() }
        clean.forEachIndexed { index, name ->
            val level = index / 3
            val slot = index % 3
            updated[level][slot] = name
            store.setPlayerName(level, slot, name)
        }
        players = updated.map { it.toList() }
        saveTick++
        return clean.size
    }

    fun clearAll() {
        drawJob?.cancel()
        drawJob = null
        store.clearAll()
        levelNames = defaultLevelNames
        players = List(4) { List(3) { "" } }
        suggestions = emptyList()
        screen = Screen.SETUP
    }

    /** True when a level contains the same (trimmed) name twice. */
    fun hasDuplicates(): Boolean = duplicateSlots().isNotEmpty()

    /** (level, slot) pairs whose trimmed name repeats inside their level. */
    fun duplicateSlots(): Set<Pair<Int, Int>> {
        val result = mutableSetOf<Pair<Int, Int>>()
        players.forEachIndexed { level, names ->
            val trimmed = names.map { it.trim() }
            trimmed.forEachIndexed { slot, name ->
                if (name.isNotEmpty() && trimmed.count { it == name } > 1) {
                    result += level to slot
                }
            }
        }
        return result
    }

    fun allFilled(): Boolean =
        players.all { level -> level.all { it.isNotBlank() } } && !hasDuplicates()

    /** The fun part: ~1 second of lottery shuffling, then the results appear. */
    fun startDraw() {
        if (screen == Screen.DRAWING || !allFilled()) return
        // Snapshot (trimmed) so edits/clears during the draw can't leak in.
        val snapshot = players.map { level -> level.map { it.trim() } }
        screen = Screen.DRAWING
        drawJob = viewModelScope.launch {
            val pool = snapshot.flatten()
            val durationMs = 1200L
            val start = System.currentTimeMillis()
            while (true) {
                val elapsed = System.currentTimeMillis() - start
                if (elapsed >= durationMs) break
                drawPreview = List(12) { pool.random() }
                // Ease-out lottery: cycle fast, then decelerate to a stop.
                val progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                val interval = (70f + 180f * progress * progress).toLong()
                delay(interval)
            }
            suggestions = generateSuggestions(snapshot)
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
}
