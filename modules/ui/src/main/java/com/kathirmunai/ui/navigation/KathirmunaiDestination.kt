package com.kathirmunai.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.KathirmunaiIcons

enum class KathirmunaiDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HOME(
        route = "home",
        labelRes = R.string.nav_home,
        icon = KathirmunaiIcons.Home
    ),
    STUDY(
        route = "study",
        labelRes = R.string.nav_study,
        icon = KathirmunaiIcons.Practice
    ),
    STATS(
        route = "stats",
        labelRes = R.string.nav_stats,
        icon = KathirmunaiIcons.Stats
    ),
    AI_TUTOR(
        route = "ai_tutor",
        labelRes = R.string.nav_ai_tutor,
        icon = KathirmunaiIcons.AiTutor
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        icon = KathirmunaiIcons.Settings
    )
}
