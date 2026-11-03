package com.danimorph.emptyfoldereraser

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/// App-wide settings, persisted with SharedPreferences.
///
/// Color theming is not user-configurable: the app follows Material You
/// (Monet) dynamic color and the OS light/dark setting automatically.
class AppState private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var includeHidden: Boolean by mutableStateOf(prefs.getBoolean(KEY_HIDDEN, false))
        private set

    var customExclusions: Set<String>
        by mutableStateOf(prefs.getStringSet(KEY_EXCLUSIONS, emptySet()).orEmpty())
        private set

    /// Folder names never scanned or deleted, protecting system data.
    val builtInExclusions: Set<String> =
        setOf("Android", "LOST.DIR", "\$RECYCLE.BIN", "System Volume Information")

    val allExclusions: Set<String> get() = builtInExclusions + customExclusions

    fun updateIncludeHidden(value: Boolean) {
        includeHidden = value
        prefs.edit().putBoolean(KEY_HIDDEN, value).apply()
    }

    fun addExclusion(rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty() || '/' in name || name.startsWith(".") ||
            name in builtInExclusions || name in customExclusions
        ) {
            return false
        }
        customExclusions = customExclusions + name
        prefs.edit().putStringSet(KEY_EXCLUSIONS, customExclusions).apply()
        return true
    }

    fun removeExclusion(name: String) {
        if (name !in customExclusions) return
        customExclusions = customExclusions - name
        prefs.edit().putStringSet(KEY_EXCLUSIONS, customExclusions).apply()
    }

    companion object {
        private const val KEY_HIDDEN = "include_hidden"
        private const val KEY_EXCLUSIONS = "custom_exclusions"

        @Volatile
        private var instance: AppState? = null

        fun get(context: Context): AppState =
            instance ?: synchronized(this) {
                instance ?: AppState(context.applicationContext).also { instance = it }
            }
    }
}
