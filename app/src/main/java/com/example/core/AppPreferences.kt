package com.example.core

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppPreferences {
    private const val PREFS_NAME = "manobotar_seba_ui_prefs"
    private const val KEY_DARK_MODE = "dark_mode_enabled"
    private const val KEY_LANGUAGE = "app_language"

    const val LANG_BN = "bn"
    const val LANG_EN = "en"

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _language = MutableStateFlow(LANG_BN)
    val language: StateFlow<String> = _language.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _isDarkMode.value = prefs.getBoolean(KEY_DARK_MODE, false)
        val savedLang = prefs.getString(KEY_LANGUAGE, LANG_BN)
        _language.value = if (savedLang == LANG_EN) LANG_EN else LANG_BN
        initialized = true
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        _isDarkMode.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, enabled)
            .apply()
    }

    fun setLanguage(context: Context, lang: String) {
        val normalized = if (lang == LANG_EN) LANG_EN else LANG_BN
        _language.value = normalized
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, normalized)
            .apply()
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppPreferences.LANG_BN }

@Composable
fun tr(bn: String, en: String): String =
    if (LocalAppLanguage.current == AppPreferences.LANG_EN) en else bn

fun trStatic(lang: String, bn: String, en: String): String =
    if (lang == AppPreferences.LANG_EN) en else bn
