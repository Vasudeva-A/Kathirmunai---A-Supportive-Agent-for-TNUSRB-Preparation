package com.kathirmunai.ui.state

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Minimal app-private SharedPreferences wrapper for Phase 1.
 * Stores ONLY the selected language tag and whether the intro animation has been seen.
 * Real encryption for study/user data arrives in the security/data phases.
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

    fun loadSessionState(): UiSessionState = UiSessionState(
        language = getLanguage(),
        introSeen = isIntroSeen()
    )

    companion object {
        const val PREFS_NAME = "kathirmunai_prefs"
        const val KEY_LANGUAGE = "selected_language"
        const val KEY_INTRO_SEEN = "intro_seen"
    }
}
