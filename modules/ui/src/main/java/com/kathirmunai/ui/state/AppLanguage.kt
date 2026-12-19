package com.kathirmunai.ui.state

/**
 * Supported languages, theme modes, and session state for Kathirmunai.
 * Pure Kotlin so unit tests run with zero Android dependencies.
 */
enum class AppLanguage(val tag: String, val nativeLabel: String) {
    TAMIL(tag = "ta", nativeLabel = "தமிழ்"),
    ENGLISH(tag = "en", nativeLabel = "English");

    companion object {
        val DEFAULT: AppLanguage = TAMIL

        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return DEFAULT
            val primary = tag.trim().lowercase().substringBefore('-').substringBefore('_')
            return entries.firstOrNull { it.tag == primary } ?: DEFAULT
        }
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class UiSessionState(
    val language: AppLanguage = AppLanguage.DEFAULT,
    val introSeen: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val voiceEnabled: Boolean = true,
    val includeUnverified: Boolean = false
)

object UiSessionReducer {
    fun selectLanguage(state: UiSessionState, language: AppLanguage): UiSessionState =
        state.copy(language = language)

    fun toggleLanguage(state: UiSessionState): UiSessionState =
        state.copy(language = if (state.language == AppLanguage.TAMIL) AppLanguage.ENGLISH else AppLanguage.TAMIL)

    fun markIntroSeen(state: UiSessionState): UiSessionState =
        state.copy(introSeen = true)

    fun requestIntroReplay(state: UiSessionState): UiSessionState =
        state.copy(introSeen = false)

    fun selectTheme(state: UiSessionState, mode: ThemeMode): UiSessionState =
        state.copy(themeMode = mode)

    fun setIncludeUnverified(state: UiSessionState, include: Boolean): UiSessionState =
        state.copy(includeUnverified = include)
}
