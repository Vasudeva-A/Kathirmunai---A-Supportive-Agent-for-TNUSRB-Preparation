package com.kathirmunai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kathirmunai.ui.theme.BrandColors

/**
 * Reusable pure Jetpack Compose Canvas emblem for Kathirmunai.
 * Renders Variant A ("Nib of Dawn") full-detail 6-ray edition (512x512 coordinate space).
 *
 * Progress parameters [0f..1f] enable smooth choreographed animation inside the 5.5s intro
 * while defaulting to 1f for static display.
 */
@Composable
fun KathirmunaiLogo(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    contentDescriptionText: String? = null,
    rayProgress: Float = 1f,
    sunProgress: Float = 1f,
    nibProgress: Float = 1f,
    bookProgress: Float = 1f,
    raySweepDegrees: Float = 0f,
    sunColor: Color = BrandColors.DawnGold,
    foregroundColor: Color = BrandColors.OffWhite,
    cutoutColor: Color = BrandColors.DeepNavy
) {
    val semanticsModifier = if (contentDescriptionText != null) {
        modifier.semantics { contentDescription = contentDescriptionText }
    } else {
        modifier
    }

    Canvas(modifier = semanticsModifier.size(size)) {
        val scale = minOf(this.size.width, this.size.height) / 512f
        val offsetX = (this.size.width - 512f * scale) / 2f
        val offsetY = (this.size.height - 512f * scale) / 2f

        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            // 1. Six full-detail rising sun rays
            val rays = listOf(
                floatArrayOf(104f, 296f, 122f, 262f, 182f, 300f, 170f, 316f),
                floatArrayOf(148f, 200f, 180f, 176f, 220f, 256f, 202f, 266f),
                floatArrayOf(200f, 128f, 228f, 116f, 244f, 232f, 226f, 236f),
                floatArrayOf(312f, 128f, 284f, 116f, 268f, 232f, 286f, 236f),
                floatArrayOf(364f, 200f, 332f, 176f, 292f, 256f, 310f, 266f),
                floatArrayOf(408f, 296f, 390f, 262f, 330f, 300f, 342f, 316f)
            )
            val rayPivot = Offset(256f, 332f)
            rays.forEachIndexed { idx, pts ->
                // Stagger rays symmetrically from inside out for natural sunrise bloom
                val pairIndex = when (idx) {
                    2, 3 -> 0
                    1, 4 -> 1
                    else -> 2
                }
                val startAt = pairIndex * 0.18f
                val localProgress = ((rayProgress - startAt) / (1f - startAt)).coerceIn(0f, 1f)
                if (localProgress > 0f) {
                    val sweep = if (idx < 3) -raySweepDegrees * (1f - localProgress) else raySweepDegrees * (1f - localProgress)
                    withTransform({
                        rotate(degrees = sweep, pivot = rayPivot)
                        scale(scaleX = 0.2f + 0.8f * localProgress, scaleY = 0.2f + 0.8f * localProgress, pivot = rayPivot)
                    }) {
                        val rayPath = Path().apply {
                            moveTo(pts[0], pts[1])
                            lineTo(pts[2], pts[3])
                            lineTo(pts[4], pts[5])
                            lineTo(pts[6], pts[7])
                            close()
                        }
                        drawPath(path = rayPath, color = sunColor, alpha = localProgress)
                    }
                }
            }

            // 2. Rising sun semicircle
            if (sunProgress > 0f) {
                val lift = (1f - sunProgress) * 44f
                withTransform({ translate(top = lift) }) {
                    drawArc(
                        color = sunColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(168f, 244f),
                        size = Size(176f, 176f),
                        alpha = sunProgress
                    )
                }
            }

            // 3. Central fountain pen nib rising into zenith ray
            if (nibProgress > 0f) {
                val nibDrop = (1f - nibProgress) * 40f
                val nibScale = 0.72f + 0.28f * nibProgress
                withTransform({
                    translate(top = nibDrop)
                    scale(scaleX = nibScale, scaleY = nibScale, pivot = Offset(256f, 214f))
                }) {
                    val nibPath = Path().apply {
                        moveTo(256f, 82f)
                        lineTo(308f, 214f)
                        lineTo(284f, 316f)
                        lineTo(228f, 316f)
                        lineTo(204f, 214f)
                        close()
                    }
                    drawPath(path = nibPath, color = foregroundColor, alpha = nibProgress)
                    drawLine(
                        color = cutoutColor,
                        start = Offset(256f, 82f),
                        end = Offset(256f, 226f),
                        strokeWidth = 11f,
                        cap = StrokeCap.Round,
                        alpha = nibProgress
                    )
                    drawCircle(
                        color = cutoutColor,
                        radius = 18f,
                        center = Offset(256f, 238f),
                        alpha = nibProgress
                    )
                    val tipAccent = Path().apply {
                        moveTo(256f, 82f)
                        lineTo(276f, 136f)
                        lineTo(256f, 128f)
                        lineTo(236f, 136f)
                        close()
                    }
                    drawPath(path = tipAccent, color = sunColor, alpha = nibProgress)
                }
            }

            // 4. Open book horizon base
            if (bookProgress > 0f) {
                val spreadX = (1f - bookProgress) * 28f
                val leftPage = Path().apply {
                    moveTo(96f + spreadX, 356f)
                    quadraticTo(178f + spreadX * 0.4f, 330f, 250f, 368f)
                    lineTo(250f, 408f)
                    quadraticTo(178f + spreadX * 0.4f, 370f, 96f + spreadX, 396f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(416f - spreadX, 356f)
                    quadraticTo(334f - spreadX * 0.4f, 330f, 262f, 368f)
                    lineTo(262f, 408f)
                    quadraticTo(334f - spreadX * 0.4f, 370f, 416f - spreadX, 396f)
                    close()
                }
                drawPath(path = leftPage, color = foregroundColor, alpha = bookProgress)
                drawPath(path = rightPage, color = foregroundColor, alpha = bookProgress)

                val arcPath = Path().apply {
                    moveTo(116f + spreadX, 422f)
                    quadraticTo(256f, 394f, 396f - spreadX, 422f)
                }
                drawPath(
                    path = arcPath,
                    color = sunColor,
                    alpha = bookProgress,
                    style = Stroke(width = 12f, cap = StrokeCap.Round)
                )
            }
        }
    }
}
