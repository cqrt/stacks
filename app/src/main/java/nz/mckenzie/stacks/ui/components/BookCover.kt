package nz.mckenzie.stacks.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nz.mckenzie.stacks.data.Images
import kotlin.math.abs

/**
 * A cover from the server, with a coloured stand-in while it loads or when the
 * server has none. The stand-in is deterministic, so a book keeps the same
 * colour every time it is seen.
 */
@Composable
fun BookCover(
    path: String?,
    title: String,
    images: Images,
    modifier: Modifier = Modifier,
    corner: Dp = 10.dp,
    targetWidth: Int = 420,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path, title) {
        value = if (path.isNullOrBlank()) null else images.cover(path, targetWidth)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(placeholderBrush(title)),
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = initials(title),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 18.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(8.dp),
            )
        }
    }
}

private fun placeholderBrush(title: String): Brush {
    val hue = (abs(title.hashCode()) % 360).toFloat()
    val dark = Color.hsv(hue, 0.34f, 0.26f)
    val light = Color.hsv((hue + 24f) % 360f, 0.42f, 0.44f)
    return Brush.linearGradient(listOf(light, dark))
}

private fun initials(title: String): String {
    val words = title.split(' ', '-', ':', ',').filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words.first().take(2).uppercase()
        else -> (words[0].first().toString() + words[1].first()).uppercase()
    }
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
