package nz.mckenzie.stacks.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.data.positionKey
import nz.mckenzie.stacks.ui.components.BookCell
import nz.mckenzie.stacks.ui.components.BookcaseBack
import nz.mckenzie.stacks.ui.components.ShelfFiller
import nz.mckenzie.stacks.ui.components.WoodTone

/**
 * The bookcase: covers standing on wooden shelves against a grain back panel.
 * A phone holds three books to a shelf so the titles stay readable; a wider
 * screen follows the cover size setting.
 */
@Composable
fun Bookcase(
    books: List<Book>,
    woodTone: WoodTone,
    images: Images,
    positions: Map<String, StoredPosition>,
    serverKey: String,
    cover: CoverPreference,
    readMarks: Boolean,
    onClick: (Book) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: ((Book) -> Unit)? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    loadingMore: Boolean = false,
    topPadding: Dp = 12.dp,
) {
    val columns = if (LocalConfiguration.current.screenWidthDp < 600) 3 else cover.columns
    Box(modifier.fillMaxSize()) {
        BookcaseBack(woodTone, Modifier.matchParentSize())
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            contentPadding = PaddingValues(top = topPadding, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(books, key = { _, book -> book.id }) { index, book ->
                BookCell(
                    book = book,
                    images = images,
                    progress = positions[positionKey(serverKey, book.id, book.primaryFormat.orEmpty())],
                    coverPath = if (cover.thumbnail) book.thumbnailPath else book.coverPath ?: book.thumbnailPath,
                    decodeWidth = cover.decodeWidth,
                    showReadMark = readMarks,
                    woodTone = woodTone,
                    column = index % columns,
                    columns = columns,
                    row = index / columns,
                    onClick = { onClick(book) },
                    onLongClick = onLongClick?.let { action -> { action(book) } },
                )
            }
            val remainder = books.size % columns
            if (remainder != 0) {
                val fillers = columns - remainder
                val lastRow = books.size / columns
                items(count = fillers) { slot ->
                    ShelfFiller(
                        woodTone = woodTone,
                        column = remainder + slot,
                        row = lastRow,
                    )
                }
            }
            if (loadingMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
