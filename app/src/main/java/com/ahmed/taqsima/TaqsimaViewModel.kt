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

    fun setLevelName(index: Int, name: String) {
        val clean = name.trim().ifBlank { defaultLevelNames[index] }
        levelNames = levelNames.toMutableList().also { it[index] = clean }
        store.setLevelName(index, clean)
    }

    fun setPlayerName(level: Int, slot: Int, name: String) {
        val trimmed = name.trim()
        players = players.mapIndexed { l, list ->
            if (l == level) list.toMutableList().also { it[slot] = trimmed } else list
        }
        store.setPlayerName(level, slot, trimmed)
        saveTick++
    }

    fun clearAll() {
        store.clearAll()
        levelNames = defaultLevelNames
        players = List(4) { List(3) { "" } }
        suggestions = emptyList()
        screen = Screen.SETUP
    }

    fun allFilled(): Boolean = players.all { level -> level.all { it.isNotBlank() } }

    /** The fun part: ~1 second of lottery shuffling, then the results appear. */
    fun startDraw() {
        if (!allFilled()) return
        screen = Screen.DRAWING
        viewModelScope.launch {
            val pool = players.flatten()
            val start = System.currentTimeMillis()
            while (System.currentTimeMillis() - start < 1000) {
                drawPreview = List(12) { pool.random() }
                delay(70)
            }
            suggestions = generateSuggestions(players)
            screen = Screen.RESULTS
        }
    }

    fun backToSetup() {
        screen = Screen.SETUP
    }
}
