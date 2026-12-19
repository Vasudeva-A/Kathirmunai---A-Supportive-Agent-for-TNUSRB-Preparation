package com.kathirmunai.ui.theme

/**
 * Pure-Kotlin ARGB color token definitions for both Light and Dark themes.
 * Kept free of Android framework dependencies so ContrastAuditTest verifies
 * WCAG 2.1 contrast ratios on the JVM and fails the build if any pair regresses.
 */
data class KathirmunaiPaletteHex(
    val name: String,
    val backdropTop: Long,
    val backdropBottom: Long,
    val cardSurface: Long,
    val cardText: Long,
    val cardSubText: Long,
    val outline: Long,
    val primaryBtnContainer: Long,
    val primaryBtnContent: Long,
    val secondaryBtnContainer: Long,
    val secondaryBtnContent: Long,
    val disabledBtnContainer: Long,
    val disabledBtnContent: Long,
    val chipSelectedContainer: Long,
    val chipSelectedContent: Long,
    val chipUnselectedContainer: Long,
    val chipUnselectedContent: Long,
    val navBarContainer: Long,
    val navActiveContainer: Long,
    val navActiveContent: Long,
    val navInactiveContainer: Long,
    val navInactiveContent: Long,
    val badgeWarningBg: Long,
    val badgeWarningFg: Long,
    val badgeVerifiedBg: Long,
    val badgeVerifiedFg: Long,
    val keypadContainer: Long,
    val keypadContent: Long,
    val headerText: Long,
    val headerSubText: Long
)

object KathirmunaiPaletteTokens {

    val Light = KathirmunaiPaletteHex(
        name = "Light",
        backdropTop = 0xFF2B4B4E,
        backdropBottom = 0xFFC5D7D5,
        cardSurface = 0xFFFFFFFF,
        cardText = 0xFF0D2B45,
        cardSubText = 0xFF334155,
        outline = 0xFF4D6B6D,
        primaryBtnContainer = 0xFF0D2B45,
        primaryBtnContent = 0xFFFFFFFF,
        secondaryBtnContainer = 0xFFE2ECEB,
        secondaryBtnContent = 0xFF0D2B45,
        disabledBtnContainer = 0xFFE2E8F0,
        disabledBtnContent = 0xFF475569,
        chipSelectedContainer = 0xFF0D2B45,
        chipSelectedContent = 0xFFF4B942,
        chipUnselectedContainer = 0xFFE6EFEE,
        chipUnselectedContent = 0xFF0D2B45,
        navBarContainer = 0xFF0E2B36,
        navActiveContainer = 0xFFF4B942,
        navActiveContent = 0xFF0D2B45,
        navInactiveContainer = 0xFF1F4554,
        navInactiveContent = 0xFFF1F5F9,
        badgeWarningBg = 0xFFFFF3CD,
        badgeWarningFg = 0xFF664100,
        badgeVerifiedBg = 0xFFD1FAE5,
        badgeVerifiedFg = 0xFF065F46,
        keypadContainer = 0xFFE6EEF2,
        keypadContent = 0xFF0D2B45,
        headerText = 0xFFFFFFFF,
        headerSubText = 0xFFF1F5F9
    )

    val Dark = KathirmunaiPaletteHex(
        name = "Dark",
        backdropTop = 0xFF071A2B,
        backdropBottom = 0xFF0F2D3A,
        cardSurface = 0xFF132A38,
        cardText = 0xFFF1F5F9,
        cardSubText = 0xFFCBD5E1,
        outline = 0xFF7DA7BC,
        primaryBtnContainer = 0xFFF4B942,
        primaryBtnContent = 0xFF0D2B45,
        secondaryBtnContainer = 0xFF224254,
        secondaryBtnContent = 0xFFF1F5F9,
        disabledBtnContainer = 0xFF263B49,
        disabledBtnContent = 0xFFAAB8C5,
        chipSelectedContainer = 0xFFF4B942,
        chipSelectedContent = 0xFF0D2B45,
        chipUnselectedContainer = 0xFF203D4E,
        chipUnselectedContent = 0xFFF1F5F9,
        navBarContainer = 0xFF0A1D29,
        navActiveContainer = 0xFFF4B942,
        navActiveContent = 0xFF0D2B45,
        navInactiveContainer = 0xFF214457,
        navInactiveContent = 0xFFF1F5F9,
        badgeWarningBg = 0xFF4A3308,
        badgeWarningFg = 0xFFFFD97D,
        badgeVerifiedBg = 0xFF0D3D2A,
        badgeVerifiedFg = 0xFF86EFAC,
        keypadContainer = 0xFF214052,
        keypadContent = 0xFFF8FAFC,
        headerText = 0xFFFFFFFF,
        headerSubText = 0xFFE2E8F0
    )
}
