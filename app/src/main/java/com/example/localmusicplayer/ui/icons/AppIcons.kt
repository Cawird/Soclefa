package com.example.localmusicplayer.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {

    val Search: ImageVector by lazy {
        vector("Search") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, false, true, 18f, 11f)
                arcTo(7f, 7f, 0f, false, true, 11f, 18f)
                arcTo(7f, 7f, 0f, false, true, 4f, 11f)
                arcTo(7f, 7f, 0f, false, true, 11f, 4f)
                moveTo(16.2f, 16.2f)
                lineTo(20.5f, 20.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vector("Close") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        vector("Refresh") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19f, 12f)
                arcTo(7f, 7f, 0f, true, true, 16.9f, 7f)
                moveTo(16.9f, 4f); lineTo(17.5f, 7.6f); lineTo(14f, 7.3f)
            }
        }
    }

    val Play: ImageVector by lazy {
        vector("Play") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8f, 5.5f); lineTo(19f, 12f); lineTo(8f, 18.5f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        vector("Pause") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.5f, 5.5f); lineTo(10.5f, 5.5f); lineTo(10.5f, 18.5f); lineTo(6.5f, 18.5f); close()
                moveTo(13.5f, 5.5f); lineTo(17.5f, 5.5f); lineTo(17.5f, 18.5f); lineTo(13.5f, 18.5f); close()
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        vector("SkipNext") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 6f); lineTo(15f, 12f); lineTo(6f, 18f); close()
                moveTo(16.2f, 6f); lineTo(18.5f, 6f); lineTo(18.5f, 18f); lineTo(16.2f, 18f); close()
            }
        }
    }

    val SkipPrevious: ImageVector by lazy {
        vector("SkipPrevious") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 6f); lineTo(9f, 12f); lineTo(18f, 18f); close()
                moveTo(5.5f, 6f); lineTo(7.8f, 6f); lineTo(7.8f, 18f); lineTo(5.5f, 18f); close()
            }
        }
    }

    val Check: ImageVector by lazy {
        vector("Check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 12.5f); lineTo(9.8f, 17.2f); lineTo(19f, 7.5f)
            }
        }
    }

    val QueueOnce: ImageVector by lazy {
        vector("QueueOnce") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 6f); lineTo(14f, 6f)
                moveTo(4f, 11f); lineTo(11f, 11f)
                moveTo(4f, 16f); lineTo(10f, 16f)
                moveTo(17f, 12f); lineTo(20f, 14f); lineTo(17f, 16f)
                moveTo(20f, 14f); lineTo(14f, 14f)
            }
        }
    }

    val Import: ImageVector by lazy {
        vector("Import") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.5f); lineTo(12f, 14f)
                moveTo(8f, 10.5f); lineTo(12f, 14.5f); lineTo(16f, 10.5f)
                moveTo(5f, 17f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 17f)
            }
        }
    }

    val Expand: ImageVector by lazy {
        vector("Expand") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 4f); lineTo(4f, 4f); lineTo(4f, 9f)
                moveTo(4.5f, 4.5f); lineTo(10f, 10f)
                moveTo(15f, 4f); lineTo(20f, 4f); lineTo(20f, 9f)
                moveTo(19.5f, 4.5f); lineTo(14f, 10f)
                moveTo(4f, 15f); lineTo(4f, 20f); lineTo(9f, 20f)
                moveTo(4.5f, 19.5f); lineTo(10f, 14f)
                moveTo(20f, 15f); lineTo(20f, 20f); lineTo(15f, 20f)
                moveTo(19.5f, 19.5f); lineTo(14f, 14f)
            }
        }
    }

    private fun vector(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()
}