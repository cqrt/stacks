package nz.mckenzie.stacks.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.data.calibre.GroupEntry
import nz.mckenzie.stacks.data.positionKey
import nz.mckenzie.stacks.ui.components.BackGlyph
import nz.mckenzie.stacks.ui.components.BookCell
import nz.mckenzie.stacks.ui.components.BookRow
import nz.mckenzie.stacks.ui.components.BookRow
import nz.mckenzie.stacks.ui.components.formatCount

/** One group — a series, an author, a publisher or a tag — and the books in it. */
@Composable
fun GroupScreen(
    mode: ShelfMode,
    entry: GroupEntry,
    state: GroupBooksState,
    images: Images,
    positions: Map<String, StoredPosition>,
    serverKey: String,
    cover: CoverPreference,
    layout: ShelfLayout,
    tapReads: Boolean,
    longReads: Boolean,
    readMarks: Boolean,
    onBack: () -> Unit,
    onOpenBook: (Book) -> Unit,
    onOpenDetails: (Book) -> Unit,
) {
    val books = if (state.name == entry.name && state.mode == mode) state.books else emptyList()
    val noun = if (mode == ShelfMode.Series) "issue" else "book"

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 20.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                BackGlyph(MaterialTheme.colorScheme.onBackground)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (entry.count == 1) "1 $noun" else "${formatCount(entry.count)} ${noun}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        when {
            state.loading && books.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            state.error != null && books.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = state.error!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = onBack) { Text("Back") }
            }

            books.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Nothing in here.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Calibre listed this ${mode.label.lowercase()} but no books point at it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            else -> {
                val longAction: ((Book) -> Unit)? = if (longReads == tapReads) null else {
                    { book -> if (longReads) onOpenBook(book) else onOpenDetails(book) }
                }
                val tap: (Book) -> Unit = { book -> if (tapReads) onOpenBook(book) else onOpenDetails(book) }
                val label: (Book) -> String? = { book ->
                    when (mode) {
                        ShelfMode.Series -> book.seriesIndex?.let { index ->
                            if (index % 1.0 == 0.0) "Book ${index.toInt()}" else "Book $index"
                        }

                        else -> book.seriesLine
                    }
                }
                if (layout == ShelfLayout.List) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(books, key = { it.id }) { book ->
                            BookRow(
                                book = book,
                                images = images,
                                progress = positions[positionKey(serverKey, book.id, book.primaryFormat.orEmpty())],
                                label = label(book),
                                coverPath = if (cover.thumbnail) book.thumbnailPath else book.coverPath ?: book.thumbnailPath,
                                decodeWidth = cover.decodeWidth,
                                showReadMark = readMarks,
                                onClick = { tap(book) },
                                onLongClick = longAction?.let { action -> { action(book) } },
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = cover.minWidthDp.dp),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(books, key = { it.id }) { book ->
                            BookCell(
                                book = book,
                                images = images,
                                progress = positions[positionKey(serverKey, book.id, book.primaryFormat.orEmpty())],
                                label = label(book),
                                coverPath = if (cover.thumbnail) book.thumbnailPath else book.coverPath ?: book.thumbnailPath,
                                decodeWidth = cover.decodeWidth,
                                showReadMark = readMarks,
                                onClick = { tap(book) },
                                onLongClick = longAction?.let { action -> { action(book) } },
                            )
                        }
                    }
                }
        }
    }
}



}
