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

    /** Clears only the saved names (button label: مسح كل الأسماء). */
    fun clearAll() {
        val editor = prefs.edit()
        editor.remove("roster_v2")
        for (i in 0..3) {
            editor.remove("level_name_$i")
            for (slot in 0..2) editor.remove("player_${i}_$slot")
        }
        editor.apply()
    }

    // --- v2.0 generic key/value for attendance, payments, history, session ---
    fun getString(key: String, default: String = ""): String =
        prefs.getString(key, default) ?: default

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getInt(key: String, default: Int = 0): Int = prefs.getInt(key, default)

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }
}
