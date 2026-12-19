package com.kathirmunai.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight inline vector icons (zero external icon library dependency).
 */
object KathirmunaiIcons {

    val Home: ImageVector by lazy {
        icon("Home") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                moveTo(5.5f, 9.5f)
                verticalLineTo(20f)
                horizontalLineTo(18.5f)
                verticalLineTo(9.5f)
                moveTo(9.5f, 20f)
                verticalLineTo(14f)
                horizontalLineTo(14.5f)
                verticalLineTo(20f)
            }
        }
    }

    val Practice: ImageVector by lazy {
        icon("Practice") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                curveTo(7f, 4.5f, 10f, 4.5f, 12f, 6.5f)
                curveTo(14f, 4.5f, 17f, 4.5f, 20f, 6f)
                verticalLineTo(19f)
                curveTo(17f, 17.5f, 14f, 17.5f, 12f, 19.5f)
                curveTo(10f, 17.5f, 7f, 17.5f, 4f, 19f)
                close()
                moveTo(12f, 6.5f)
                verticalLineTo(19.5f)
            }
        }
    }

    val MockTests: ImageVector by lazy {
        icon("MockTests") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 3f)
                horizontalLineTo(15f)
                moveTo(12f, 3f)
                verticalLineTo(6f)
                moveTo(19f, 13f)
                arcTo(7f, 7f, 0f, true, true, 5f, 13f)
                arcTo(7f, 7f, 0f, true, true, 19f, 13f)
                moveTo(12f, 9.5f)
                verticalLineTo(13.2f)
                lineTo(14.8f, 14.8f)
            }
        }
    }

    val AiTutor: ImageVector by lazy {
        icon("AiTutor") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Sparkle star symbolizing AI guidance
                moveTo(12f, 3f)
                lineTo(14.1f, 9.2f)
                lineTo(20.5f, 11.5f)
                lineTo(14.1f, 13.8f)
                lineTo(12f, 20f)
                lineTo(9.9f, 13.8f)
                lineTo(3.5f, 11.5f)
                lineTo(9.9f, 9.2f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, true, true, 9f, 12f)
                arcTo(3f, 3f, 0f, true, true, 15f, 12f)
                moveTo(12f, 3f)
                verticalLineTo(5.5f)
                moveTo(12f, 18.5f)
                verticalLineTo(21f)
                moveTo(3f, 12f)
                horizontalLineTo(5.5f)
                moveTo(18.5f, 12f)
                horizontalLineTo(21f)
                moveTo(5.6f, 5.6f)
                lineTo(7.4f, 7.4f)
                moveTo(16.6f, 16.6f)
                lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f)
                lineTo(16.6f, 7.4f)
                moveTo(7.4f, 16.6f)
                lineTo(5.6f, 18.4f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        icon("Globe") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(3f, 12f)
                horizontalLineTo(21f)
                moveTo(12f, 3f)
                curveTo(15f, 6.5f, 15f, 17.5f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(9f, 6.5f, 9f, 17.5f, 12f, 21f)
            }
        }
    }

    val Replay: ImageVector by lazy {
        icon("Replay") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 12f)
                arcTo(8f, 8f, 0f, true, true, 6.5f, 17.8f)
                moveTo(4f, 6.5f)
                verticalLineTo(12f)
                horizontalLineTo(9.5f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19.5f, 6f)
                verticalLineTo(11.5f)
                curveTo(19.5f, 16.2f, 16.2f, 19.6f, 12f, 21f)
                curveTo(7.8f, 19.6f, 4.5f, 16.2f, 4.5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9f, 12f)
                lineTo(11.2f, 14.2f)
                lineTo(15.2f, 10f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7.5f)
            }
        }
    }

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
}
