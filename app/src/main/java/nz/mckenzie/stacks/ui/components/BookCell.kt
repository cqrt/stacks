package nz.mckenzie.stacks.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.ui.theme.ReadGreen

/**
 * One book in a grid: cover, title, and either the author or something more
 * useful where it sits in a series.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookCell(
    book: Book,
    images: Images,
    progress: StoredPosition?,
    onClick: () -> Unit,
    label: String? = null,
    coverPath: String? = book.coverPath ?: book.thumbnailPath,
    decodeWidth: Int = 420,
    onLongClick: (() -> Unit)? = null,
    showReadMark: Boolean = false,
) {
    val finished = (progress?.percent ?: 0f) >= 0.995f
    Box {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(2.dp),
        ) {
            Box {
                BookCover(
                    path = coverPath,
                    title = book.title,
                    images = images,
                    targetWidth = decodeWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f),
                )
                val fraction = progress?.percent ?: 0f
                if (fraction > 0.004f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val line = label ?: book.authorLine.takeIf { book.authors.isNotEmpty() }
            if (!line.isNullOrBlank()) {
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // Hangs over the cover's top right corner, so a finished book stands
        // out while the shelf is being scanned.
        if (finished && showReadMark) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 9.dp, y = (-9).dp)
                    .size(26.dp)
                    .shadow(2.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.background, CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(ReadGreen),
                contentAlignment = Alignment.Center,
            ) {
                TickGlyph(Color.White, size = 15.dp)
            }
        }
    }
}

