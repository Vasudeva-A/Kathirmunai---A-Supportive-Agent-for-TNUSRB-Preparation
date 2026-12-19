package com.kathirmunai.ui.state

/**
 * Supported languages for Kathirmunai. Pure Kotlin so unit tests run with zero Android dependencies.
 */
enum class AppLanguage(val tag: String, val nativeLabel: String) {
    TAMIL(tag = "ta", nativeLabel = "தமிழ்"),
    ENGLISH(tag = "en", nativeLabel = "English");

    companion object {
        val DEFAULT: AppLanguage = TAMIL

        /**
         * Resolves a BCP-47 tag (e.g. "ta", "ta-IN", "en-US") to a supported [AppLanguage].
         * Defaults to [DEFAULT] when null, blank, or unsupported.
         */
        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return DEFAULT
            val primary = tag.trim().lowercase().substringBefore('-').substringBefore('_')
            return entries.firstOrNull { it.tag == primary } ?: DEFAULT
        }
    }
}

/**
 * Pure state contract for language switching and intro visibility.
 */
data class UiSessionState(
    val language: AppLanguage = AppLanguage.DEFAULT,
    val introSeen: Boolean = false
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
}
