package io.github.dhritishkalita.digit.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object CalcIcons {
    val History: ImageVector by lazy {
        v("History") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 12f); arcToRelative(9f, 9f, 0f, true, true, 3f, 6.7f)
                moveTo(3f, 12f); lineTo(3f, 7f)
                moveTo(3f, 12f); lineTo(8f, 12f)
                moveTo(12f, 7.5f); lineTo(12f, 12.2f); lineTo(15.2f, 14f)
            }
        }
    }
    val Sliders: ImageVector by lazy {
        v("Sliders") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 6f); lineTo(20f, 6f); moveTo(4f, 12f); lineTo(20f, 12f); moveTo(4f, 18f); lineTo(20f, 18f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(8f, 3.8f); arcToRelative(2.2f, 2.2f, 0f, true, true, -0.01f, 0f)
                moveTo(16f, 9.8f); arcToRelative(2.2f, 2.2f, 0f, true, true, -0.01f, 0f)
                moveTo(10f, 15.8f); arcToRelative(2.2f, 2.2f, 0f, true, true, -0.01f, 0f)
            }
        }
    }
    val Backspace: ImageVector by lazy {
        v("Backspace") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 6f); lineTo(9f, 6f); lineTo(3f, 12f); lineTo(9f, 18f); lineTo(21f, 18f); close()
                moveTo(12.5f, 9.5f); lineTo(17.5f, 14.5f); moveTo(17.5f, 9.5f); lineTo(12.5f, 14.5f)
            }
        }
    }
    val Copy: ImageVector by lazy {
        v("Copy") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 9f); lineTo(19f, 9f); lineTo(19f, 20f); lineTo(9f, 20f); close()
            }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 15f); lineTo(5f, 15f); lineTo(5f, 4f); lineTo(15f, 4f); lineTo(15f, 6f)
            }
        }
    }
    val Close: ImageVector by lazy {
        v("Close") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }
    val Pin: ImageVector by lazy {
        v("Pin") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineJoin = StrokeJoin.Round, strokeLineCap = StrokeCap.Round) {
                moveTo(9f, 4f); lineTo(15f, 4f); lineTo(14f, 10f); lineTo(17f, 13f); lineTo(7f, 13f); lineTo(10f, 10f); close()
                moveTo(12f, 13f); lineTo(12f, 20f)
            }
        }
    }
    val PinFilled: ImageVector by lazy {
        v("PinFilled") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 4f); lineTo(15f, 4f); lineTo(14f, 10f); lineTo(17f, 13f); lineTo(7f, 13f); lineTo(10f, 10f); close()
            }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 13f); lineTo(12f, 20f)
            }
        }
    }
    val Trash: ImageVector by lazy {
        v("Trash") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f); moveTo(9f, 4f); lineTo(15f, 4f)
                moveTo(7f, 7f); lineTo(8f, 20f); lineTo(16f, 20f); lineTo(17f, 7f)
            }
        }
    }
    val Check: ImageVector by lazy {
        v("Check") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 6.5f)
            }
        }
    }
    val VolumeUp: ImageVector by lazy {
        v("VolumeUp") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineJoin = StrokeJoin.Round, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 9f); lineTo(8f, 9f); lineTo(13f, 5f); lineTo(13f, 19f); lineTo(8f, 15f); lineTo(4f, 15f); close()
                moveTo(16.5f, 8.5f); curveTo(18f, 10.2f, 18f, 13.8f, 16.5f, 15.5f)
                moveTo(19f, 6f); curveTo(21.6f, 9f, 21.6f, 15f, 19f, 18f)
            }
        }
    }
    val Sparkle: ImageVector by lazy {
        v("Sparkle") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); lineTo(14.5f, 9.5f); lineTo(22f, 12f); lineTo(14.5f, 14.5f); lineTo(12f, 22f); lineTo(9.5f, 14.5f); lineTo(2f, 12f); lineTo(9.5f, 9.5f); close()
            }
        }
    }
    val ChevronUp: ImageVector by lazy {
        v("ChevronUp") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }
    val ChevronDown: ImageVector by lazy {
        v("ChevronDown") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }
    val Search: ImageVector by lazy {
        v("Search") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 4f); arcToRelative(7f, 7f, 0f, true, true, -0.01f, 0f)
                moveTo(16.2f, 16.2f); lineTo(20.5f, 20.5f)
            }
        }
    }

    private fun v(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()
}
