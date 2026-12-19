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
        strokeIcon("Home") {
            moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
            moveTo(5.5f, 9.5f); verticalLineTo(20f); horizontalLineTo(18.5f); verticalLineTo(9.5f)
            moveTo(9.5f, 20f); verticalLineTo(14f); horizontalLineTo(14.5f); verticalLineTo(20f)
        }
    }

    val Practice: ImageVector by lazy {
        strokeIcon("Practice") {
            moveTo(4f, 6f)
            curveTo(7f, 4.5f, 10f, 4.5f, 12f, 6.5f)
            curveTo(14f, 4.5f, 17f, 4.5f, 20f, 6f)
            verticalLineTo(19f)
            curveTo(17f, 17.5f, 14f, 17.5f, 12f, 19.5f)
            curveTo(10f, 17.5f, 7f, 17.5f, 4f, 19f)
            close()
            moveTo(12f, 6.5f); verticalLineTo(19.5f)
        }
    }

    val Stats: ImageVector by lazy {
        strokeIcon("Stats") {
            moveTo(5f, 20f); verticalLineTo(13f)
            moveTo(12f, 20f); verticalLineTo(5f)
            moveTo(19f, 20f); verticalLineTo(10f)
        }
    }

    val MockTests: ImageVector by lazy {
        strokeIcon("MockTests") {
            moveTo(9f, 3f); horizontalLineTo(15f)
            moveTo(12f, 3f); verticalLineTo(6f)
            moveTo(19f, 13f)
            arcTo(7f, 7f, 0f, true, true, 5f, 13f)
            arcTo(7f, 7f, 0f, true, true, 19f, 13f)
            moveTo(12f, 9.5f); verticalLineTo(13.2f); lineTo(14.8f, 14.8f)
        }
    }

    val AiTutor: ImageVector by lazy {
        strokeIcon("AiTutor") {
            moveTo(12f, 3f)
            lineTo(14.1f, 9.2f); lineTo(20.5f, 11.5f)
            lineTo(14.1f, 13.8f); lineTo(12f, 20f)
            lineTo(9.9f, 13.8f); lineTo(3.5f, 11.5f)
            lineTo(9.9f, 9.2f); close()
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            moveTo(15f, 12f)
            arcTo(3f, 3f, 0f, true, true, 9f, 12f)
            arcTo(3f, 3f, 0f, true, true, 15f, 12f)
            moveTo(12f, 3f); verticalLineTo(5.5f)
            moveTo(12f, 18.5f); verticalLineTo(21f)
            moveTo(3f, 12f); horizontalLineTo(5.5f)
            moveTo(18.5f, 12f); horizontalLineTo(21f)
            moveTo(5.6f, 5.6f); lineTo(7.4f, 7.4f)
            moveTo(16.6f, 16.6f); lineTo(18.4f, 18.4f)
            moveTo(18.4f, 5.6f); lineTo(16.6f, 7.4f)
            moveTo(7.4f, 16.6f); lineTo(5.6f, 18.4f)
        }
    }

    val Globe: ImageVector by lazy {
        strokeIcon("Globe") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, true, true, 3f, 12f)
            arcTo(9f, 9f, 0f, true, true, 21f, 12f)
            moveTo(3f, 12f); horizontalLineTo(21f)
            moveTo(12f, 3f); curveTo(15f, 6.5f, 15f, 17.5f, 12f, 21f)
            moveTo(12f, 3f); curveTo(9f, 6.5f, 9f, 17.5f, 12f, 21f)
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            moveTo(17f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, true, true, 4f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, true, true, 17f, 10.5f)
            moveTo(15.5f, 15.5f); lineTo(20.5f, 20.5f)
        }
    }

    val Mic: ImageVector by lazy {
        strokeIcon("Mic") {
            moveTo(12f, 3f)
            curveTo(13.6f, 3f, 15f, 4.4f, 15f, 6f)
            verticalLineTo(11f)
            curveTo(15f, 12.6f, 13.6f, 14f, 12f, 14f)
            curveTo(10.4f, 14f, 9f, 12.6f, 9f, 11f)
            verticalLineTo(6f)
            curveTo(9f, 4.4f, 10.4f, 3f, 12f, 3f)
            close()
            moveTo(5.5f, 11f)
            curveTo(5.5f, 14.6f, 8.4f, 17.5f, 12f, 17.5f)
            curveTo(15.6f, 17.5f, 18.5f, 14.6f, 18.5f, 11f)
            moveTo(12f, 17.5f); verticalLineTo(21f)
            moveTo(8.5f, 21f); horizontalLineTo(15.5f)
        }
    }

    val Speaker: ImageVector by lazy {
        strokeIcon("Speaker") {
            moveTo(4f, 9.5f); horizontalLineTo(7.5f); lineTo(12f, 5.5f); verticalLineTo(18.5f)
            lineTo(7.5f, 14.5f); horizontalLineTo(4f); close()
            moveTo(15.5f, 9f); curveTo(17f, 10.5f, 17f, 13.5f, 15.5f, 15f)
            moveTo(18.5f, 6.5f); curveTo(21.2f, 9.2f, 21.2f, 14.8f, 18.5f, 17.5f)
        }
    }

    val Bookmark: ImageVector by lazy {
        strokeIcon("Bookmark") {
            moveTo(6f, 4f); horizontalLineTo(18f); verticalLineTo(20f)
            lineTo(12f, 15.5f); lineTo(6f, 20f); close()
        }
    }

    val Replay: ImageVector by lazy {
        strokeIcon("Replay") {
            moveTo(4f, 12f); arcTo(8f, 8f, 0f, true, true, 6.5f, 17.8f)
            moveTo(4f, 6.5f); verticalLineTo(12f); horizontalLineTo(9.5f)
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            moveTo(12f, 3f); lineTo(19.5f, 6f); verticalLineTo(11.5f)
            curveTo(19.5f, 16.2f, 16.2f, 19.6f, 12f, 21f)
            curveTo(7.8f, 19.6f, 4.5f, 16.2f, 4.5f, 11.5f); verticalLineTo(6f); close()
            moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.2f, 10f)
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("Lock") {
            moveTo(6f, 11f); horizontalLineTo(18f); verticalLineTo(20f); horizontalLineTo(6f); close()
            moveTo(8.5f, 11f); verticalLineTo(7.5f)
            curveTo(8.5f, 5.5f, 10f, 4f, 12f, 4f)
            curveTo(14f, 4f, 15.5f, 5.5f, 15.5f, 7.5f); verticalLineTo(11f)
        }
    }

    val Poster: ImageVector by lazy {
        strokeIcon("Poster") {
            moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(19f); horizontalLineTo(4f); close()
            moveTo(4f, 15f); lineTo(9f, 10f); lineTo(13.5f, 14.5f); lineTo(16.5f, 12f); lineTo(20f, 15.5f)
        }
    }

    val Document: ImageVector by lazy {
        strokeIcon("Document") {
            moveTo(6f, 3f); horizontalLineTo(14f); lineTo(18f, 7f); verticalLineTo(21f); horizontalLineTo(6f); close()
            moveTo(14f, 3f); verticalLineTo(7f); horizontalLineTo(18f)
            moveTo(9f, 12f); horizontalLineTo(15f)
            moveTo(9f, 16f); horizontalLineTo(15f)
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check", strokeWidth = 2.4f) {
            moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7.5f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f)
        }
    }

    val Play: ImageVector by lazy {
        ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                moveTo(7f, 5f); lineTo(19f, 12f); lineTo(7f, 19f); close()
            }
        }.build()
    }

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 2f,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }.build()
}
