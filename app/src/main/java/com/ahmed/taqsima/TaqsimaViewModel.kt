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
    fun hasDuplicates(): Boolean = players.any { level ->
        val names = level.map { it.trim() }.filter { it.isNotEmpty() }
        names.size != names.distinct().size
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
            val start = System.currentTimeMillis()
            while (System.currentTimeMillis() - start < 1000) {
                drawPreview = List(12) { pool.random() }
                delay(70)
            }
            suggestions = generateSuggestions(snapshot)
            screen = Screen.RESULTS
        }
    }

    fun backToSetup() {
        drawJob?.cancel()
        drawJob = null
        screen = Screen.SETUP
    }
}
