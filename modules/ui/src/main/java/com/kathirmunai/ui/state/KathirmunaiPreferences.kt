package com.kathirmunai.ui.state

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * App-private SharedPreferences wrapper storing ONLY UI preferences:
 * language, intro seen, theme mode, voice toggle, and bundled seed flag.
 */
class KathirmunaiPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage {
        val stored = prefs.getString(KEY_LANGUAGE, null)
        if (stored != null) return AppLanguage.fromTag(stored)
        val appLocales = AppCompatDelegate.getApplicationLocales()
        return if (!appLocales.isEmpty) AppLanguage.fromTag(appLocales.toLanguageTags()) else AppLanguage.DEFAULT
    }

    fun setLanguage(language: AppLanguage, applySystemLocale: Boolean = true) {
        prefs.edit().putString(KEY_LANGUAGE, language.tag).apply()
        if (applySystemLocale) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }

    fun isIntroSeen(): Boolean = prefs.getBoolean(KEY_INTRO_SEEN, false)

    fun setIntroSeen(seen: Boolean) {
        prefs.edit().putBoolean(KEY_INTRO_SEEN, seen).apply()
    }

    fun getThemeMode(): ThemeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME, null))

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.key).apply()
    }

    fun isVoiceEnabled(): Boolean = prefs.getBoolean(KEY_VOICE_ENABLED, true)

    fun setVoiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_ENABLED, enabled).apply()
    }

    fun loadSessionState(): UiSessionState = UiSessionState(
        language = getLanguage(),
        introSeen = isIntroSeen(),
        themeMode = getThemeMode(),
        voiceEnabled = isVoiceEnabled()
    )

    companion object {
        const val PREFS_NAME = "kathirmunai_prefs"
        const val KEY_LANGUAGE = "selected_language"
        const val KEY_INTRO_SEEN = "intro_seen"
        const val KEY_THEME = "theme_mode"
        const val KEY_VOICE_ENABLED = "voice_enabled"
    }
}
