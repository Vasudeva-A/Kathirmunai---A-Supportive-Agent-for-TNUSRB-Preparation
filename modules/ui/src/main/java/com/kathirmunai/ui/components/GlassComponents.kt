package com.kathirmunai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kathirmunai.ui.navigation.KathirmunaiDestination
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalIsDarkTheme
import com.kathirmunai.ui.theme.LocalKathirmunaiPalette

/**
 * Full-bleed frosted sage-teal-navy atmospheric backdrop matching assets/design.jpg.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val gradient = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF071A2B),
                Color(0xFF0F2D3A),
                Color(0xFF173E47),
                Color(0xFF0B2231)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFF2B4B4E),
                Color(0xFF567473),
                Color(0xFF9EB4B2),
                Color(0xFFDDE7E6)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        // Subtle radial dawn glow top-right
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrandColors.DawnGold.copy(alpha = if (isDark) 0.14f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.85f, size.height * 0.12f)
            )
        }
        content()
    }
}

/**
 * Frosted glass card with crisp specular border matching assets/design.jpg.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val pal = LocalKathirmunaiPalette.current
    val bg = when {
        isDark -> pal.cardSurface
        strong -> BrandColors.GlassLightStrong
        else -> Color(0xEAF4F8F7)
    }
    val borderColor = if (isDark) pal.outline.copy(alpha = 0.65f) else BrandColors.GlassBorderLight

    val baseModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier

    Surface(
        modifier = baseModifier,
        shape = RoundedCornerShape(cornerRadius),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Box(content = content)
    }
}

/**
 * Animated circular progress ring matching the orange/gold stat rings in assets/design.jpg.
 */
@Composable
fun GlassCircularRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    strokeWidth: Dp = 6.dp,
    accentColor: Color = BrandColors.AmberRing,
    centerText: String? = null
) {
    val isDark = LocalIsDarkTheme.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )
    val trackColor = if (isDark) Color(0x33FFFFFF) else Color(0x280D2B45)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        if (centerText != null) {
            Text(
                text = centerText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isDark) BrandColors.OffWhite else BrandColors.DeepNavy
            )
        }
    }
}

/**
 * Animated rounded bar chart matching the Statistic screen in assets/design.jpg.
 */
@Composable
fun GlassBarChart(
    items: List<Pair<String, Float>>, // (label, 0f..1f)
    modifier: Modifier = Modifier,
    height: Dp = 150.dp
) {
    val isDark = LocalIsDarkTheme.current
    val maxIdx = items.indices.maxByOrNull { items[it].second } ?: -1
    val animatedHeights = items.mapIndexed { idx, pair ->
        val h by animateFloatAsState(
            targetValue = pair.second.coerceIn(0.05f, 1f),
            animationSpec = tween(durationMillis = 650 + idx * 55, easing = FastOutSlowInEasing),
            label = "bar_$idx"
        )
        h
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            if (items.isEmpty()) return@Canvas
            val count = items.size
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceAtMost(38.dp.toPx())
            val maxBarH = size.height - 8.dp.toPx()

            items.indices.forEach { idx ->
                val x = slotW * idx + (slotW - barW) / 2f
                val h = maxBarH * animatedHeights[idx]
                val y = size.height - h
                val isPeak = idx == maxIdx && items[idx].second > 0f
                val barColor = if (isPeak) {
                    if (isDark) BrandColors.DawnGold else BrandColors.DeepPine
                } else {
                    if (isDark) Color(0x4DFFFFFF) else Color(0x70FFFFFF)
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            items.forEach { (label, _) ->
                Text(
                    text = label.take(6),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDark) BrandColors.SlateLight else BrandColors.DeepPine,
                    fontSize = 10.sp
                )
            }
        }
    }
}

/**
 * Smooth wave sparkline chart matching the center phone card in assets/design.jpg.
 */
@Composable
fun GlassWaveSparkline(
    values: List<Float>, // normalized 0f..1f
    modifier: Modifier = Modifier,
    height: Dp = 74.dp
) {
    val isDark = LocalIsDarkTheme.current
    val animFactor by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "wave_anim"
    )
    val strokeColor = if (isDark) BrandColors.DawnGold else BrandColors.DeepPine
    val fillTop = strokeColor.copy(alpha = 0.28f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val pts = if (values.size >= 2) values else listOf(0.2f, 0.45f, 0.35f, 0.65f, 0.55f, 0.8f)
        val stepX = size.width / (pts.size - 1)
        val linePath = Path()
        val fillPath = Path()

        var peakX = 0f
        var peakY = size.height
        pts.forEachIndexed { i, v ->
            val x = stepX * i
            val y = size.height - (size.height * 0.78f * v.coerceIn(0.05f, 1f) * animFactor) - 6.dp.toPx()
            if (y < peakY) {
                peakY = y
                peakX = x
            }
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val prevX = stepX * (i - 1)
                val prevY = size.height - (size.height * 0.78f * pts[i - 1].coerceIn(0.05f, 1f) * animFactor) - 6.dp.toPx()
                val ctrlX = (prevX + x) / 2f
                linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
            }
            if (i == pts.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = strokeColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(color = BrandColors.PureWhite, radius = 5.dp.toPx(), center = Offset(peakX, peakY))
        drawCircle(color = strokeColor, radius = 3.dp.toPx(), center = Offset(peakX, peakY))
    }
}

/**
 * Floating white rounded pill bottom navigation bar matching assets/design.jpg.
 */
@Composable
fun FloatingPillBottomNav(
    currentRoute: String,
    destinations: List<KathirmunaiDestination>,
    labelFor: @Composable (KathirmunaiDestination) -> String,
    onSelect: (KathirmunaiDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalKathirmunaiPalette.current
    val pillBg = pal.navBarContainer
    val activeChipBg = pal.navActiveContainer
    val activeChipFg = pal.navActiveContent
    val inactiveFg = pal.navInactiveContent
    val inactiveBg = pal.navInactiveContainer

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = pillBg,
            border = BorderStroke(1.dp, pal.outline),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val label = labelFor(dest)
                    if (selected) {
                        Surface(
                            shape = CircleShape,
                            color = activeChipBg,
                            modifier = Modifier.clickable { onSelect(dest) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = label,
                                    tint = activeChipFg,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = activeChipFg,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = inactiveBg,
                            border = BorderStroke(1.dp, pal.outline.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .size(42.dp)
                                .clickable { onSelect(dest) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = label,
                                    tint = inactiveFg,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
