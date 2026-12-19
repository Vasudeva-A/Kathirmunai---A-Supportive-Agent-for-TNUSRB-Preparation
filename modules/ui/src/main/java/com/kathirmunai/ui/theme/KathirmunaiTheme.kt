package com.kathirmunai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

object KathirmunaiSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

val KathirmunaiShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val LightColorScheme = lightColorScheme(
    primary = BrandColors.DeepNavy,
    onPrimary = BrandColors.PureWhite,
    primaryContainer = BrandColors.LightSurfaceVariant,
    onPrimaryContainer = BrandColors.DeepNavy,
    secondary = BrandColors.DawnGoldDark,
    onSecondary = BrandColors.PureWhite,
    secondaryContainer = BrandColors.DawnGoldContainerLight,
    onSecondaryContainer = BrandColors.DeepNavy,
    tertiary = BrandColors.DawnGold,
    onTertiary = BrandColors.DeepNavy,
    background = BrandColors.OffWhite,
    onBackground = BrandColors.DeepNavy,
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
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = kathirmunaiTypography(isTamil = isTamil),
        shapes = KathirmunaiShapes,
        content = content
    )
}
