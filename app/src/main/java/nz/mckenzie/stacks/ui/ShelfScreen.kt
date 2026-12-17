package nz.mckenzie.stacks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.data.calibre.GroupEntry
import nz.mckenzie.stacks.data.positionKey
import nz.mckenzie.stacks.ui.components.BookCell
import nz.mckenzie.stacks.ui.components.BookCover
import nz.mckenzie.stacks.ui.components.BookRow
import nz.mckenzie.stacks.ui.components.ChevronGlyph
import nz.mckenzie.stacks.ui.components.CloseGlyph
import nz.mckenzie.stacks.ui.components.FilterButton
import nz.mckenzie.stacks.ui.components.GearGlyph
import nz.mckenzie.stacks.ui.components.SearchGlyph
import nz.mckenzie.stacks.ui.components.SettingsButton
import nz.mckenzie.stacks.ui.components.ShelfGlyph
import nz.mckenzie.stacks.ui.components.SortGlyph
import nz.mckenzie.stacks.ui.components.formatCount

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfScreen(
    state: ShelfState,
    mode: ShelfMode,
    groupState: GroupListState,
    images: Images,
    libraryName: String,
    positions: Map<String, StoredPosition>,
    serverKey: String,
    onSearch: (String) -> Unit,
    onSort: (ShelfSort) -> Unit,
    onMode: (ShelfMode) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRefreshGroups: () -> Unit,
    onOpenBook: (Book) -> Unit,
    onOpenDetails: (Book) -> Unit,
    onOpenGroup: (GroupEntry) -> Unit,
    onSettings: () -> Unit,
    filters: ShelfFilters,
    cover: CoverPreference,
    layout: ShelfLayout,
    tapReads: Boolean,
    longReads: Boolean,
    readMarks: Boolean,
    listThumb: ListThumb,
    onFilter: (ShelfFilters) -> Unit,
    loadSummary: suspend (GroupEntry, ShelfMode) -> GroupSummary,
) {
    var queryText by remember { mutableStateOf(state.query) }
    var sortOpen by remember { mutableStateOf(false) }
    var filterOpen by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(state.query) {
        if (state.query != queryText) queryText = state.query
    }
    LaunchedEffect(gridState, state.books.size) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { last ->
                if (last >= state.books.size - 9 && state.books.isNotEmpty()) onLoadMore()
            }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.shelf_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle(mode, libraryName, state.total, groupState.total, filters.read),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SettingsButton(onClick = onSettings)
        }

        SearchField(
            value = queryText,
            onValueChange = {
                queryText = it
                onSearch(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 0.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ShelfMode.entries) { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { onMode(option) },
                        label = { Text(option.label()) },
                        leadingIcon = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = chipColours(mode == option),
                        border = null,
                    )
                }
            }
            FilterButton(active = filters.activeCount > 0) { filterOpen = true }
            if (mode == ShelfMode.Books) {
                Box {
                    FilterChip(
                        selected = false,
                        onClick = { sortOpen = true },
                        label = { Text(state.sort.label()) },
                        leadingIcon = { SortGlyph(MaterialTheme.colorScheme.onSurfaceVariant) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        border = null,
                    )
                    DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                        SortMenuItem(ShelfSort.Title, onSort) { sortOpen = false }
                        SortMenuItem(ShelfSort.Series, onSort) { sortOpen = false }
                        SortMenuItem(ShelfSort.Author, onSort) { sortOpen = false }
                        SortMenuItem(ShelfSort.DateAdded, onSort) { sortOpen = false }
                        SortMenuItem(ShelfSort.DatePublished, onSort) { sortOpen = false }
                    }
                }
            }
        }

        Box(Modifier.weight(1f)) {
            if (mode.isGroup) {
                GroupList(
                    mode = mode,
                    state = groupState,
                    query = state.query,
                    images = images,
                    listThumb = listThumb,
                    fullCovers = !cover.thumbnail,
                    onRefresh = onRefreshGroups,
                    onOpen = onOpenGroup,
                    loadSummary = loadSummary,
                )
            } else {
                BooksGrid(
                    state = state,
                    images = images,
                    positions = positions,
                    serverKey = serverKey,
                    gridState = gridState,
                    read = filters.read,
                    cover = cover,
                    listThumb = listThumb,
                    layout = layout,
                    tapReads = tapReads,
                    longReads = longReads,
                    readMarks = readMarks,
                    onRefresh = onRefresh,
                    onOpenBook = onOpenBook,
                    onOpenDetails = onOpenDetails,
                )
            }
        }
    }

    if (filterOpen) {
        FilterSheet(
            initial = filters,
            onDismiss = { filterOpen = false },
            onApply = { picked ->
                filterOpen = false
                onFilter(picked)
            },
        )
    }
}

@Composable
private fun chipColours(selected: Boolean) = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    labelColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun SortMenuItem(option: ShelfSort, onSort: (ShelfSort) -> Unit, close: () -> Unit) {
    DropdownMenuItem(
        text = { Text(option.label()) },
        onClick = {
            close()
            onSort(option)
        },
    )
}

@Composable
private fun BooksGrid(
    state: ShelfState,
    images: Images,
    positions: Map<String, StoredPosition>,
    serverKey: String,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    read: ReadFilter,
    cover: CoverPreference,
    listThumb: ListThumb,
    layout: ShelfLayout,
    tapReads: Boolean,
    longReads: Boolean,
    readMarks: Boolean,
    onRefresh: () -> Unit,
    onOpenBook: (Book) -> Unit,
    onOpenDetails: (Book) -> Unit,
) {
    val longAction: ((Book) -> Unit)? = if (longReads == tapReads) null else {
        { book -> if (longReads) onOpenBook(book) else onOpenDetails(book) }
    }
    val tap: (Book) -> Unit = { book -> if (tapReads) onOpenBook(book) else onOpenDetails(book) }

    when {
        state.books.isEmpty() && (state.loading || state.refreshing) -> LoadingShelf()
        state.books.isEmpty() && state.error != null -> ShelfError(state.error, onRefresh)
        state.books.isEmpty() && state.exhausted && read != ReadFilter.All -> EmptyShelf(
            title = stringResource(
                if (read == ReadFilter.Unread) R.string.empty_unread_title else R.string.empty_finished_title,
            ),
            body = stringResource(
                if (read == ReadFilter.Unread) R.string.empty_unread_body else R.string.empty_finished_body,
            ),
        )

        state.books.isEmpty() && state.total == 0 && state.query.isNotBlank() -> EmptyShelf(
            title = stringResource(R.string.empty_no_match_title),
            body = stringResource(R.string.empty_no_match_body),
        )

        state.books.isEmpty() -> EmptyShelf(
            title = stringResource(R.string.empty_shelf_title),
            body = stringResource(R.string.empty_shelf_body),
        )

        else -> PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (layout == ShelfLayout.List) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.books, key = { it.id }) { book ->
                        BookRow(
                            book = book,
                            images = images,
                            progress = positions[positionKey(serverKey, book.id, book.primaryFormat.orEmpty())],
                            coverPath = if (cover.thumbnail) book.thumbnailPath else book.coverPath ?: book.thumbnailPath,
                            decodeWidth = listThumb.decodeWidth,
                            coverWidth = listThumb.widthDp,
                            showReadMark = readMarks,
                            onClick = { tap(book) },
                            onLongClick = longAction?.let { action -> { action(book) } },
                        )
                    }
                    if (state.loadingMore) {
                        item {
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
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cover.columns),
                    state = gridState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.books, key = { it.id }) { book ->
                        BookCell(
                            book = book,
                            images = images,
                            progress = positions[positionKey(serverKey, book.id, book.primaryFormat.orEmpty())],
                            coverPath = if (cover.thumbnail) book.thumbnailPath else book.coverPath ?: book.thumbnailPath,
                            decodeWidth = cover.decodeWidth,
                            showReadMark = readMarks,
                            onClick = { tap(book) },
                            onLongClick = longAction?.let { action -> { action(book) } },
                        )
                    }
                    if (state.loadingMore) {
                        item {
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

            if (state.error != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
    }
}
@Composable
private fun GroupList(
    mode: ShelfMode,
    state: GroupListState,
    query: String,
    images: Images,
    listThumb: ListThumb,
    fullCovers: Boolean,
    onRefresh: () -> Unit,
    onOpen: (GroupEntry) -> Unit,
    loadSummary: suspend (GroupEntry, ShelfMode) -> GroupSummary,
) {
    val fresh = state.mode == mode
    val items = if (fresh) state.items else emptyList()
    val shown = items.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }

    when {
        fresh && state.loading && items.isEmpty() -> LoadingShelf()
        fresh && state.error != null && items.isEmpty() -> ShelfError(state.error, onRefresh)
        shown.isEmpty() && query.isNotBlank() -> EmptyShelf(
            title = stringResource(R.string.empty_no_match_title),
            body = stringResource(R.string.empty_no_group_match_body),
        )

        shown.isEmpty() -> EmptyShelf(
            title = emptyGroupTitle(mode),
            body = emptyGroupBody(mode),
        )

        else -> LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(shown, key = { it.name }) { entry ->
                GroupRow(entry, mode, images, listThumb, fullCovers, loadSummary) { onOpen(entry) }
            }
        }
    }
}

@Composable
private fun GroupRow(
    entry: GroupEntry,
    mode: ShelfMode,
    images: Images,
    listThumb: ListThumb,
    fullCovers: Boolean,
    loadSummary: suspend (GroupEntry, ShelfMode) -> GroupSummary,
    onClick: () -> Unit,
) {
    val summary by produceState(
        initialValue = GroupSummary(total = entry.count),
        entry.name,
        mode,
    ) {
        value = if (mode == ShelfMode.Series) {
            loadSummary(entry, mode)
        } else {
            GroupSummary(total = entry.count)
        }
    }
    val total = if (entry.count > 0) entry.count else summary.total
    val fraction = summary.progress.coerceIn(0f, 1f)
    val readText = when {
        mode != ShelfMode.Series || summary.read <= 0 -> null
        summary.read >= total -> stringResource(R.string.group_all_read)
        else -> stringResource(R.string.group_read_count, formatCount(summary.read))
    }
    val line = listOfNotNull(groupCount(mode, total), readText).joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(
            path = if (fullCovers) summary.coverPath ?: summary.thumbPath else summary.thumbPath,
            title = entry.name,
            images = images,
            corner = 8.dp,
            targetWidth = listThumb.decodeWidth,
            modifier = Modifier
                .width(listThumb.widthDp.dp)
                .aspectRatio(2f / 3f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = line,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (fraction > 0.004f) {
                Spacer(Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
        ChevronGlyph(MaterialTheme.colorScheme.onSurfaceVariant, pointsLeft = false, size = 20.dp)
    }
}
@Composable
private fun subtitle(
    mode: ShelfMode,
    libraryName: String,
    books: Int,
    groups: Int,
    read: ReadFilter,
): String {
    val tail = when {
        mode.isGroup -> when {
            groups <= 0 -> null
            else -> modeCount(mode, groups)
        }

        read != ReadFilter.All -> read.label()

        books <= 0 -> null
        else -> pluralStringResource(R.plurals.count_comics, books, formatCount(books))
    }
    return listOfNotNull(libraryName.takeIf { it.isNotBlank() }, tail).joinToString(" · ")
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchGlyph(MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = stringResource(R.string.shelf_search),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(24.dp)) {
                CloseGlyph(MaterialTheme.colorScheme.onSurfaceVariant, size = 16.dp)
            }
        }
    }
}

@Composable
private fun LoadingShelf() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ShelfError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShelfGlyph(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), size = 40.dp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.action_try_again)) }
    }
}

@Composable
fun EmptyShelf(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShelfGlyph(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f), size = 40.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}








