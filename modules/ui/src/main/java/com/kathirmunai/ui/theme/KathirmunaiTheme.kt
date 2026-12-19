package com.kathirmunai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.kathirmunai.ui.state.ThemeMode

object KathirmunaiSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 22.dp
    val xxl = 30.dp
}

val KathirmunaiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = BrandColors.DeepNavy,
    onPrimary = BrandColors.PureWhite,
    primaryContainer = BrandColors.SageSoft,
    onPrimaryContainer = BrandColors.DeepPine,
    secondary = BrandColors.DawnGoldDark,
    onSecondary = BrandColors.PureWhite,
    secondaryContainer = BrandColors.DawnGoldContainerLight,
    onSecondaryContainer = BrandColors.DeepNavy,
    tertiary = BrandColors.DawnGold,
    onTertiary = BrandColors.DeepNavy,
    background = BrandColors.SageMist,
    onBackground = BrandColors.DeepPine,
    surface = BrandColors.PureWhite,
    onSurface = BrandColors.DeepNavy,
    surfaceVariant = BrandColors.LightSurfaceVariant,
    onSurfaceVariant = BrandColors.Slate,
    outline = BrandColors.LightOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandColors.DawnGold,
    onPrimary = BrandColors.DeepNavy,
    primaryContainer = BrandColors.NavyContainer,
    onPrimaryContainer = BrandColors.OffWhite,
    secondary = BrandColors.DawnGoldBright,
    onSecondary = BrandColors.DeepNavy,
    secondaryContainer = BrandColors.DawnGoldContainerDark,
    onSecondaryContainer = BrandColors.DawnGoldBright,
    tertiary = BrandColors.DawnGold,
    onTertiary = BrandColors.DeepNavy,
    background = BrandColors.DeepNavyDark,
    onBackground = BrandColors.OffWhite,
    surface = BrandColors.NavySurface,
    onSurface = BrandColors.OffWhite,
    surfaceVariant = BrandColors.NavySurfaceHigh,
    onSurfaceVariant = BrandColors.SlateLight,
    outline = BrandColors.DarkOutline
)

@Composable
fun KathirmunaiTheme(
    isTamil: Boolean = true,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = kathirmunaiTypography(isTamil = isTamil),
            shapes = KathirmunaiShapes,
            content = content
        )
    }
}
