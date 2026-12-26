package com.example.daymark

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.daymark.ui.theme.ThemeMode

/** Remembers whether the user picked Light, Dark or System. */
class ThemeSettings(context: Context) {
    private val prefs = context.getSharedPreferences("daymark_theme", Context.MODE_PRIVATE)

    var mode by mutableStateOf(load())
        private set

    private fun load(): ThemeMode {
        val saved = prefs.getString("mode", null)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
    }

    fun set(newMode: ThemeMode) {
        mode = newMode
        prefs.edit().putString("mode", newMode.name).apply()
    }
}