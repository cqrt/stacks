package nz.mckenzie.stacks.ui.components

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.R

/** The three timbers the bookcase can be cut from. Warm oak is the default. */
enum class WoodTone(
    val key: String,
    @StringRes val labelRes: Int,
    @DrawableRes val backRes: Int,
    @DrawableRes val boardRes: Int,
) {
    Oak("oak", R.string.wood_oak, R.drawable.wood_back_oak, R.drawable.wood_board_oak),
    Walnut("walnut", R.string.wood_walnut, R.drawable.wood_back_walnut, R.drawable.wood_board_walnut),
    Ash("ash", R.string.wood_ash, R.drawable.wood_back_ash, R.drawable.wood_board_ash);

    companion object {
        fun from(key: String): WoodTone = entries.firstOrNull { it.key == key } ?: Oak
    }
}

/** Decoded once, then shared by every cell and row of the shelf. */
object WoodBitmaps {
    private val cache = mutableMapOf<Int, ImageBitmap?>()

    fun bitmap(resources: Resources, @DrawableRes id: Int): ImageBitmap? {
        if (cache.containsKey(id)) return cache[id]
        val decoded = runCatching {
            BitmapFactory.decodeResource(resources, id)?.asImageBitmap()
        }.getOrNull()
        cache[id] = decoded
        return decoded
    }
}

@Composable
fun rememberWoodBitmap(@DrawableRes id: Int): ImageBitmap? {
    val resources = androidx.compose.ui.platform.LocalContext.current.resources
    return remember(id) { WoodBitmaps.bitmap(resources, id) }
}

/**
 * The grain panel that fills the shelf area behind the books. [scrollPx] is
 * how far the shelves have scrolled, so the knots move with the books while
 * the panel still fills the whole viewport.
 */
@Composable
fun BookcaseBack(tone: WoodTone, scrollPx: Float = 0f, modifier: Modifier = Modifier) {
    val back = rememberWoodBitmap(tone.backRes)
    Canvas(modifier.clipToBounds()) {
        val bitmap = back ?: return@Canvas
        // Draw the grain larger than the tile so a knot turns up rarely, not in rows.
        withTransform({ translate(0f, -scrollPx) }) {
            scale(scaleX = 1.6f, scaleY = 1.6f, pivot = Offset.Zero) {
                drawRect(
                    brush = ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated)),
                    topLeft = Offset.Zero,
                    size = Size(size.width / 1.6f, (size.height + scrollPx) / 1.6f + 1f),
                )
            }
        }
        // Shade where the top of the case and its sides fall out of the light.
        val top = 26.dp.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.58f), Color.Black.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = top,
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, top),
        )
        val side = 22.dp.toPx().coerceAtMost(size.width / 2)
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent),
                startX = 0f,
                endX = side,
            ),
            topLeft = Offset.Zero,
            size = Size(side, size.height),
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
                startX = size.width - side,
                endX = size.width,
            ),
            topLeft = Offset(size.width - side, 0f),
            size = Size(side, size.height),
        )
    }
}
