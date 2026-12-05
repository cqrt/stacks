package nz.mckenzie.stacks.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The handful of icons this app needs, drawn rather than shipped: Material's
 * core set has no shelf, no tray and no books, and the extended set would add
 * ten megabytes for four shapes.
 */

@Composable
fun ShelfGlyph(tint: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawRoundRect(tint, Offset(3.5f * u, 4f * u), Size(7f * u, 16f * u), CornerRadius(1.6f * u))
        drawRoundRect(tint, Offset(13.5f * u, 4f * u), Size(7f * u, 16f * u), CornerRadius(1.6f * u))
    }
}

@Composable
fun ReadingGlyph(tint: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val path = Path().apply {
            moveTo(4f * u, 5f * u)
            lineTo(11f * u, 6f * u)
            lineTo(11f * u, 19f * u)
            lineTo(4f * u, 18f * u)
            close()
            moveTo(13f * u, 6f * u)
            lineTo(20f * u, 5f * u)
            lineTo(20f * u, 18f * u)
            lineTo(13f * u, 19f * u)
            close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun SavedGlyph(tint: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawRect(tint, Offset(11f * u, 3.5f * u), Size(2f * u, 9f * u))
        val arrow = Path().apply {
            moveTo(7.5f * u, 9.5f * u)
            lineTo(12f * u, 14f * u)
            lineTo(16.5f * u, 9.5f * u)
        }
        drawPath(arrow, tint, style = Stroke(width = 2f * u, cap = StrokeCap.Square))
        drawRect(tint, Offset(4.5f * u, 17.5f * u), Size(15f * u, 2f * u))
    }
}

@Composable
fun TrashGlyph(tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawRect(tint, Offset(9f * u, 3f * u), Size(6f * u, 2f * u))
        drawRect(tint, Offset(4.5f * u, 6f * u), Size(15f * u, 2f * u))
        drawRect(tint, Offset(6f * u, 9f * u), Size(12f * u, 11f * u))
        drawRect(Color.Black.copy(alpha = 0.35f), Offset(9.5f * u, 11f * u), Size(1.6f * u, 7f * u))
        drawRect(Color.Black.copy(alpha = 0.35f), Offset(12.9f * u, 11f * u), Size(1.6f * u, 7f * u))
    }
}

@Composable
fun ChevronGlyph(tint: Color, pointsLeft: Boolean, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val path = Path().apply {
            if (pointsLeft) {
                moveTo(15f * u, 4.5f * u); lineTo(7.5f * u, 12f * u); lineTo(15f * u, 19.5f * u)
            } else {
                moveTo(9f * u, 4.5f * u); lineTo(16.5f * u, 12f * u); lineTo(9f * u, 19.5f * u)
            }
        }
        drawPath(path, tint, style = Stroke(width = 2f * u, cap = StrokeCap.Round))
    }
}

@Composable
fun SortGlyph(tint: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawRect(tint, Offset(3f * u, 6f * u), Size(18f * u, 2f * u))
        drawRect(tint, Offset(3f * u, 11f * u), Size(12f * u, 2f * u))
        drawRect(tint, Offset(3f * u, 16f * u), Size(7f * u, 2f * u))
    }
}

@Composable
fun CloseGlyph(tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawLine(tint, Offset(5f * u, 5f * u), Offset(19f * u, 19f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(19f * u, 5f * u), Offset(5f * u, 19f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun BackGlyph(tint: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawLine(tint, Offset(20f * u, 12f * u), Offset(5f * u, 12f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(5f * u, 12f * u), Offset(11f * u, 6f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(5f * u, 12f * u), Offset(11f * u, 18f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun SearchGlyph(tint: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawCircle(tint, radius = 6.5f * u, center = Offset(10.5f * u, 10.5f * u), style = Stroke(width = 2f * u))
        drawLine(tint, Offset(15.5f * u, 15.5f * u), Offset(20.5f * u, 20.5f * u), strokeWidth = 2f * u, cap = StrokeCap.Round)
    }
}

@Composable
fun GearGlyph(tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val middle = center
        repeat(8) { tooth ->
            rotate(tooth * 45f, middle) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(middle.x - 1.6f * u, middle.y - 11f * u),
                    size = Size(3.2f * u, 4.2f * u),
                    cornerRadius = CornerRadius(1.1f * u),
                )
            }
        }
        drawCircle(tint, radius = 8.1f * u, center = middle, style = Stroke(width = 2.8f * u))
        drawCircle(tint, radius = 2.5f * u, center = middle)
    }
}

@Composable
fun MoreGlyph(tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        drawCircle(tint, 1.7f * u, Offset(12f * u, 5.5f * u))
        drawCircle(tint, 1.7f * u, Offset(12f * u, 12f * u))
        drawCircle(tint, 1.7f * u, Offset(12f * u, 18.5f * u))
    }
}

@Composable
fun FunnelGlyph(tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val path = Path().apply {
            moveTo(3f * u, 5f * u)
            lineTo(21f * u, 5f * u)
            lineTo(13.5f * u, 13.5f * u)
            lineTo(13.5f * u, 20f * u)
            lineTo(10.5f * u, 18f * u)
            lineTo(10.5f * u, 13.5f * u)
            close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun TickGlyph(tint: Color, size: Dp = 14.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val path = Path().apply {
            moveTo(4f * u, 12.5f * u)
            lineTo(9.5f * u, 18f * u)
            lineTo(20f * u, 6.5f * u)
        }
        drawPath(path, tint, style = Stroke(width = 3f * u, cap = StrokeCap.Round))
    }
}

