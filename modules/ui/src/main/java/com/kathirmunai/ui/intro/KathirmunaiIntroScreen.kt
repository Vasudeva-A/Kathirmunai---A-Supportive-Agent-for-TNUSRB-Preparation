package com.kathirmunai.ui.intro

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.KathirmunaiLogo
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.NotoSansTamilFamily
import kotlinx.coroutines.delay

private const val INTRO_TOTAL_MS = 5500
private const val SKIP_ENABLE_MS = 1000L
private const val REDUCED_MOTION_MS = 1200L

/**
 * 5.5-second choreographed brand intro rendered purely with Jetpack Compose Canvas.
 *
 * Timeline (5.5s total):
 *  - 0.00s - 1.10s: Dark navy dawn horizon warms with golden radial glow
 *  - 1.10s - 2.50s: Sun half-disc rises & 6 rays emerge and sweep outward
 *  - 2.40s - 3.50s: Central pen nib and open-book horizon form Variant A emblem
 *  - 3.50s - 4.30s: Wordmark "கதிர்முனை" reveals cleanly
 *  - 4.30s - 5.00s: Tagline "வெற்றிக்கான முதல் கதிர்." fades in
 *  - 5.00s - 5.50s: Smooth fade transition into the home shell
 *
 * Respects system "Remove animations" (ANIMATOR_DURATION_SCALE == 0f) with a short static display.
 * Tap-to-skip becomes active after 1.0 second.
 */
@Composable
fun KathirmunaiIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val animationsDisabled = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    val timeline = remember { Animatable(if (animationsDisabled) 1f else 0f) }
    val skipEnabled = remember { androidx.compose.runtime.mutableStateOf(animationsDisabled) }

    LaunchedEffect(animationsDisabled) {
        if (animationsDisabled) {
            delay(REDUCED_MOTION_MS)
            onFinished()
        } else {
            // Enable tap-to-skip cleanly at 1.0s
            timeline.animateTo(
                targetValue = SKIP_ENABLE_MS / INTRO_TOTAL_MS.toFloat(),
                animationSpec = tween(durationMillis = SKIP_ENABLE_MS.toInt(), easing = LinearEasing)
            )
            skipEnabled.value = true
            timeline.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = INTRO_TOTAL_MS - SKIP_ENABLE_MS.toInt(),
                    easing = LinearEasing
                )
            )
            onFinished()
        }
    }

    val t = timeline.value
    val dawnProgress = if (animationsDisabled) 1f else easeOut((t / 0.22f).coerceIn(0f, 1f))
    val sunProgress = if (animationsDisabled) 1f else easeOut(((t - 0.16f) / 0.22f).coerceIn(0f, 1f))
    val rayProgress = if (animationsDisabled) 1f else easeOut(((t - 0.20f) / 0.28f).coerceIn(0f, 1f))
    val nibProgress = if (animationsDisabled) 1f else easeOut(((t - 0.42f) / 0.18f).coerceIn(0f, 1f))
    val bookProgress = if (animationsDisabled) 1f else easeOut(((t - 0.48f) / 0.18f).coerceIn(0f, 1f))
    val wordmarkProgress = if (animationsDisabled) 1f else easeOut(((t - 0.63f) / 0.15f).coerceIn(0f, 1f))
    val taglineProgress = if (animationsDisabled) 1f else easeOut(((t - 0.78f) / 0.13f).coerceIn(0f, 1f))
    val exitAlpha = if (animationsDisabled) 1f else (1f - ((t - 0.91f) / 0.09f).coerceIn(0f, 1f))
    val skipHintAlpha = if (animationsDisabled) 0.7f else easeOut(((t - 0.18f) / 0.10f).coerceIn(0f, 1f)) * 0.7f * exitAlpha

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BrandColors.DeepNavyDark)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = skipEnabled.value,
                onClick = onFinished
            )
    ) {
        // Dawn background glow rendered on Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exitAlpha }
        ) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF061523),
                        BrandColors.DeepNavy,
                        Color(0xFF123759)
                    )
                )
            )
            if (dawnProgress > 0f) {
                val glowRadius = (w * 0.78f) * (0.4f + 0.6f * dawnProgress)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BrandColors.DawnGold.copy(alpha = 0.24f * dawnProgress),
                            BrandColors.DawnGold.copy(alpha = 0.07f * dawnProgress),
                            Color.Transparent
                        ),
                        center = Offset(w / 2f, h * 0.44f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(w / 2f, h * 0.44f)
                )
            }
        }

        // Centered Emblem + Wordmark + Tagline
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    alpha = exitAlpha
                    val s = if (animationsDisabled) 1f else (0.98f + 0.04f * (1f - exitAlpha))
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KathirmunaiLogo(
                size = 180.dp,
                contentDescriptionText = stringResource(id = R.string.intro_logo_desc),
                rayProgress = rayProgress,
                sunProgress = sunProgress,
                nibProgress = nibProgress,
                bookProgress = bookProgress,
                raySweepDegrees = 18f,
                sunColor = BrandColors.DawnGold,
                foregroundColor = BrandColors.OffWhite,
                cutoutColor = BrandColors.DeepNavy
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(id = R.string.brand_name),
                color = BrandColors.OffWhite,
                fontFamily = NotoSansTamilFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkProgress
                    translationY = (1f - wordmarkProgress) * 24f
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(id = R.string.brand_tagline),
                color = BrandColors.DawnGoldBright,
                fontFamily = NotoSansTamilFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineProgress
                    translationY = (1f - taglineProgress) * 14f
                }
            )
        }

        // Subtle tap-to-skip hint (fades in after 1.0s)
        Text(
            text = stringResource(id = R.string.intro_skip_hint),
            color = BrandColors.SlateLight,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .graphicsLayer { alpha = skipHintAlpha }
        )
    }
}

private fun easeOut(fraction: Float): Float =
    FastOutSlowInEasing.transform(fraction.coerceIn(0f, 1f))
