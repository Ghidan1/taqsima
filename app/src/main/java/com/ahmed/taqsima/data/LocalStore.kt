package com.ahmed.taqsima.data

import android.content.Context
import android.content.SharedPreferences

/**
 * On-device persistence for level names + player names (SharedPreferences).
 * Names stay saved so next week's game starts filled in. No server, no network.
 */
class LocalStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("taqsima", Context.MODE_PRIVATE)

    fun levelName(index: Int): String =
        prefs.getString("level_name_$index", "") ?: ""

    fun setLevelName(index: Int, name: String) {
        prefs.edit().putString("level_name_$index", name).apply()
    }

    fun playerName(level: Int, slot: Int): String =
        prefs.getString("player_${level}_$slot", "") ?: ""

    fun setPlayerName(level: Int, slot: Int, name: String) {
        prefs.edit().putString("player_${level}_$slot", name).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
