package com.kathirmunai.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Enforces WCAG 2.1 contrast ratios across BOTH Light and Dark theme tokens:
 *  - Normal text vs background >= 4.5:1
 *  - Interactive button container vs surrounding card surface (OR outline vs card surface) >= 3.0:1
 *
 * Fails the build automatically if any token pair drops below threshold.
 */
class ContrastAuditTest {

    private fun linearChannel(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun relativeLuminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * linearChannel(r) + 0.7152 * linearChannel(g) + 0.0722 * linearChannel(b)
    }

    private fun contrastRatio(fg: Long, bg: Long): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun checkText(palette: KathirmunaiPaletteHex, label: String, fg: Long, bg: Long) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "[${palette.name}] Text contrast too low for $label: %.2f:1 (min 4.50:1) fg=#%08X bg=#%08X"
                .format(ratio, fg, bg),
            ratio >= 4.5
        )
    }

    private fun checkUiBoundary(
        palette: KathirmunaiPaletteHex,
        label: String,
        container: Long,
        outline: Long,
        surface: Long
    ) {
        val cRatio = contrastRatio(container, surface)
        val oRatio = contrastRatio(outline, surface)
        val best = max(cRatio, oRatio)
        assertTrue(
            "[${palette.name}] UI boundary contrast too low for $label: container=%.2f:1 outline=%.2f:1 (min 3.00:1)"
                .format(cRatio, oRatio),
            best >= 3.0
        )
    }

    private fun verifyPalette(p: KathirmunaiPaletteHex) {
        // Text on cards, headers, buttons, chips, nav items, badges, keypad
        checkText(p, "cardText / cardSurface", p.cardText, p.cardSurface)
        checkText(p, "cardSubText / cardSurface", p.cardSubText, p.cardSurface)
        checkText(p, "headerText / backdropTop", p.headerText, p.backdropTop)
        checkText(p, "headerSubText / backdropTop", p.headerSubText, p.backdropTop)
        checkText(p, "primaryBtnContent / primaryBtnContainer", p.primaryBtnContent, p.primaryBtnContainer)
        checkText(p, "secondaryBtnContent / secondaryBtnContainer", p.secondaryBtnContent, p.secondaryBtnContainer)
        checkText(p, "disabledBtnContent / disabledBtnContainer", p.disabledBtnContent, p.disabledBtnContainer)
        checkText(p, "chipSelectedContent / chipSelectedContainer", p.chipSelectedContent, p.chipSelectedContainer)
        checkText(p, "chipUnselectedContent / chipUnselectedContainer", p.chipUnselectedContent, p.chipUnselectedContainer)
        checkText(p, "navActiveContent / navActiveContainer", p.navActiveContent, p.navActiveContainer)
        checkText(p, "navInactiveContent / navInactiveContainer", p.navInactiveContent, p.navInactiveContainer)
        checkText(p, "badgeWarningFg / badgeWarningBg", p.badgeWarningFg, p.badgeWarningBg)
        checkText(p, "badgeVerifiedFg / badgeVerifiedBg", p.badgeVerifiedFg, p.badgeVerifiedBg)
        checkText(p, "keypadContent / keypadContainer", p.keypadContent, p.keypadContainer)

        // Button / chip / control visibility against surrounding card surface (container OR 1dp outline >= 3:1)
        checkUiBoundary(p, "primaryBtn vs cardSurface", p.primaryBtnContainer, p.outline, p.cardSurface)
        checkUiBoundary(p, "secondaryBtn vs cardSurface", p.secondaryBtnContainer, p.outline, p.cardSurface)
        checkUiBoundary(p, "chipSelected vs cardSurface", p.chipSelectedContainer, p.outline, p.cardSurface)
        checkUiBoundary(p, "chipUnselected vs cardSurface", p.chipUnselectedContainer, p.outline, p.cardSurface)
        checkUiBoundary(p, "outline vs cardSurface", p.outline, p.outline, p.cardSurface)
        checkUiBoundary(p, "navActive vs navBar", p.navActiveContainer, p.outline, p.navBarContainer)
        checkUiBoundary(p, "keypad vs cardSurface", p.keypadContainer, p.outline, p.cardSurface)
    }

    @Test
    fun lightTheme_meetsWcagContrastThresholds() {
        verifyPalette(KathirmunaiPaletteTokens.Light)
    }

    @Test
    fun darkTheme_meetsWcagContrastThresholds() {
        verifyPalette(KathirmunaiPaletteTokens.Dark)
    }
}
