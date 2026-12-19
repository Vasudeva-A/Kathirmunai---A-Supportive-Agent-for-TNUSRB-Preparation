package com.kathirmunai.ui.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {

    @Test
    fun fromTag_resolvesExactAndRegionalTamilTags() {
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromTag("ta"))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromTag("TA-IN"))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromTag("ta_LK"))
    }

    @Test
    fun fromTag_resolvesExactAndRegionalEnglishTags() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(" EN_GB "))
    }

    @Test
    fun fromTag_fallsBackToDefaultTamilForUnknownOrEmpty() {
        assertEquals(AppLanguage.DEFAULT, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.DEFAULT, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.DEFAULT, AppLanguage.fromTag("   "))
        assertEquals(AppLanguage.DEFAULT, AppLanguage.fromTag("fr-FR"))
    }

    @Test
    fun reducer_toggleLanguageSwitchesBetweenTamilAndEnglish() {
        val initial = UiSessionState(language = AppLanguage.TAMIL, introSeen = true)
        val afterFirst = UiSessionReducer.toggleLanguage(initial)
        assertEquals(AppLanguage.ENGLISH, afterFirst.language)
        assertTrue(afterFirst.introSeen)

        val afterSecond = UiSessionReducer.toggleLanguage(afterFirst)
        assertEquals(AppLanguage.TAMIL, afterSecond.language)
        assertTrue(afterSecond.introSeen)
    }

    @Test
    fun reducer_selectLanguagePreservesIntroState() {
        val initial = UiSessionState(language = AppLanguage.TAMIL, introSeen = false)
        val updated = UiSessionReducer.selectLanguage(initial, AppLanguage.ENGLISH)
        assertEquals(AppLanguage.ENGLISH, updated.language)
        assertFalse(updated.introSeen)
    }

    @Test
    fun reducer_markIntroSeenAndReplayToggleFlagOnly() {
        val start = UiSessionState(language = AppLanguage.ENGLISH, introSeen = false)
        val seen = UiSessionReducer.markIntroSeen(start)
        assertTrue(seen.introSeen)
        assertEquals(AppLanguage.ENGLISH, seen.language)

        val replay = UiSessionReducer.requestIntroReplay(seen)
        assertFalse(replay.introSeen)
        assertEquals(AppLanguage.ENGLISH, replay.language)
    }

    @Test
    fun themeMode_fromKeyAndReducerUpdateCleanly() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))

        val initial = UiSessionState(themeMode = ThemeMode.SYSTEM)
        val updated = UiSessionReducer.selectTheme(initial, ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertEquals(AppLanguage.DEFAULT, updated.language)
    }

    @Test
    fun includeUnverified_reducerTogglesCleanly() {
        val initial = UiSessionState(includeUnverified = false)
        val enabled = UiSessionReducer.setIncludeUnverified(initial, true)
        assertTrue(enabled.includeUnverified)
        val disabled = UiSessionReducer.setIncludeUnverified(enabled, false)
        assertFalse(disabled.includeUnverified)
    }
}
