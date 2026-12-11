package com.usxs.mote.android.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists the in-app appearance choice. System is the default and follows
 * the OS; Light/Dark are explicit overrides for users whose phone theme is
 * not what they want for a writing tool.
 */
object MoteAppearance {
    private const val PREFS = "mote.settings"
    private const val KEY_THEME = "theme_mode"

    private lateinit var appContext: Context
    private val _mode = MutableStateFlow(ThemeMode.System)
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        _mode.value = ThemeMode.fromKey(
            appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_THEME, ThemeMode.System.key)
        )
    }

    fun set(mode: ThemeMode) {
        _mode.value = mode
        if (::appContext.isInitialized) {
            appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME, mode.key)
                .apply()
        }
    }
}
