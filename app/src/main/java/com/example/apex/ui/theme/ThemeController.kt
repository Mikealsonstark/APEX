package com.example.apex.ui.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Holds the selected [AppTheme] and persists it across launches. */
object ThemeController {

    private const val PREFS_NAME = "apex_settings"
    private const val KEY_THEME = "theme"

    private val _theme = MutableStateFlow(AppTheme.APEX_GREEN)
    val theme: StateFlow<AppTheme> = _theme

    private var prefs: SharedPreferences? = null

    /** Call once from [com.example.apex.ApexApp.onCreate]. */
    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs?.getString(KEY_THEME, null)
            ?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() }
        if (saved != null) _theme.value = saved
    }

    fun set(theme: AppTheme) {
        _theme.value = theme
        prefs?.edit()?.putString(KEY_THEME, theme.name)?.apply()
    }
}
