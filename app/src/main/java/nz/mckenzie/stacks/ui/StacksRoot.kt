package nz.mckenzie.stacks.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.data.LedgerState
import nz.mckenzie.stacks.data.Settings
import nz.mckenzie.stacks.data.positionKey
import nz.mckenzie.stacks.ui.components.BookCover
import nz.mckenzie.stacks.ui.components.ReadingGlyph
import nz.mckenzie.stacks.ui.components.SavedGlyph
import nz.mckenzie.stacks.ui.components.ShelfGlyph
import nz.mckenzie.stacks.ui.components.WoodTone
import nz.mckenzie.stacks.ui.reader.ComicReaderScreen
import nz.mckenzie.stacks.ui.reader.EpubReaderScreen
import nz.mckenzie.stacks.ui.reader.ReaderMessage
import nz.mckenzie.stacks.ui.theme.ThemeChoice
import nz.mckenzie.stacks.ui.theme.StacksTheme

@Composable
fun StacksRoot(vm: StacksViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val shelf by vm.shelf.collectAsStateWithLifecycle()
    val groupList by vm.groupList.collectAsStateWithLifecycle()
    val groupBooks by vm.groupBooks.collectAsStateWithLifecycle()
    val ledger by vm.ledgerState.collectAsStateWithLifecycle()
    val connecting by vm.connecting.collectAsStateWithLifecycle()
    val error by vm.connectionError.collectAsStateWithLifecycle()

    val themeChoice = when (settings.theme) {
        "light" -> ThemeChoice.Light
        "system" -> ThemeChoice.System
        else -> ThemeChoice.Dark
    }

    val hasReader = vm.reader != null
    BackHandler(enabled = hasReader || vm.currentScreen != null || vm.tab != Tab.Shelf) {
        when {
            hasReader -> vm.closeReader()
            vm.currentScreen != null -> vm.closeTop()
            else -> vm.selectTab(Tab.Shelf)
        }
    }

    LocalizedContent(settings.language) {
        StacksTheme(choice = themeChoice) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(Modifier.fillMaxSize()) {
                    when {
                        !vm.started -> Splash()
                        !settings.hasServer -> ConnectScreen(
                            busy = connecting,
                            error = error?.message,
                            onConnect = vm::connect,
                        )
                        else -> Main(vm, settings, shelf, groupList, groupBooks, ledger)
                    }
                    vm.reader?.let { ReaderOverlay(vm, it) }
                }
            }
        }
    }
}

@Composable
private fun Splash() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = FontFamily.Serif,
                fontSize = 34.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(
                modifier = Modifier.width(22.dp).height(22.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun Main(
    vm: StacksViewModel,
    settings: Settings,
    shelf: ShelfState,
    groupList: GroupListState,
    groupBooks: GroupBooksState,
    ledger: LedgerState,
) {
    val screen = vm.currentScreen

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (screen == null) {
                BottomBar(vm.tab) { vm.selectTab(it) }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (screen) {
                Screen.Connect -> Splash()

                Screen.Settings -> SettingsScreen(
                    settings = settings,
                    cachedCount = ledger.downloads.values.count { !it.saved },
                    cachedBytes = ledger.downloads.values.filter { !it.saved }.sumOf { it.bytes },
                    onBack = vm::closeTop,
                    onTheme = vm::setTheme,
                    onLanguage = vm::setLanguage,
                    onDirection = vm::setReadDirection,
                    onFontSize = vm::setFontSize,
                    onCoversPerShelf = vm::setCoversPerShelf,
                    onCoverQuality = vm::setCoverQuality,
                    onWoodTone = vm::setWoodTone,
                    onShelfTitles = vm::setShelfTitles,
                    onShelfLayout = vm::setShelfLayout,
                    onListCoverSize = vm::setListCoverSize,
                    onTapAction = vm::setTapAction,
                    onLongPressAction = vm::setLongPressAction,
                    onReadMarks = vm::setReadMarks,
                    onClearCache = vm::clearCache,
                    onDisconnect = vm::disconnect,
                )

                is Screen.Detail -> {
                    val book = screen.book
                    val format = book.primaryFormat.orEmpty()
                    DetailScreen(
                        book = book,
                        images = vm.images,
                        position = ledger.positions[positionKey(vm.serverKey(), book.id, format)],
                        download = ledger.downloads["${book.id}:$format"],
                        saving = vm.savingBookId == book.id,
                        onBack = vm::closeTop,
                        onSettings = { vm.push(Screen.Settings) },
                        onRead = { vm.openBook(book) },
                        onKeep = { vm.saveOffline(book) },
                        onRemove = { vm.removeDownload(book) },
                    )
                }

                is Screen.Group -> GroupScreen(
                    mode = screen.mode,
                    entry = screen.entry,
                    state = groupBooks,
                    images = vm.images,
                    positions = ledger.positions,
                    serverKey = vm.serverKey(),
                    cover = CoverPreference.from(settings),
                    listThumb = ListThumb.from(settings),
                    woodTone = WoodTone.from(settings.woodTone),
                    coversPerShelf = coversPerShelf(settings),
                    shelfTitles = settings.shelfTitles,
                    layout = if (settings.shelfLayout == "list") ShelfLayout.List else ShelfLayout.Grid,
                    tapReads = settings.tapAction == "read",
                    longReads = settings.longPressAction == "read",
                    readMarks = settings.readMarks,
                    onBack = vm::closeTop,
                    onOpenBook = vm::openBook,
                    onOpenDetails = { vm.push(Screen.Detail(it)) },
                    filters = vm.filters,
                    onFilter = vm::applyFilters,
                    onSettings = { vm.push(Screen.Settings) },
                )

                null -> when (vm.tab) {
                    Tab.Shelf -> ShelfScreen(
                        state = shelf,
                        mode = vm.shelfMode,
                        groupState = groupList,
                        images = vm.images,
                        libraryName = settings.libraryName,
                        positions = ledger.positions,
                        serverKey = vm.serverKey(),
                        onSearch = vm::search,
                        onSort = vm::setSort,
                        onMode = vm::selectShelfMode,
                        onRefresh = vm::refresh,
                        onLoadMore = vm::loadMore,
                        onRefreshGroups = vm::refreshGroups,
                        onOpenBook = vm::openBook,
                        onOpenDetails = { vm.push(Screen.Detail(it)) },
                        onOpenGroup = vm::openGroup,
                        onSettings = { vm.push(Screen.Settings) },
                        filters = vm.filters,
                        cover = CoverPreference.from(settings),
                        listThumb = ListThumb.from(settings),
                        woodTone = WoodTone.from(settings.woodTone),
                        coversPerShelf = coversPerShelf(settings),
                        shelfTitles = settings.shelfTitles,
                        layout = if (settings.shelfLayout == "list") ShelfLayout.List else ShelfLayout.Grid,
                        tapReads = settings.tapAction == "read",
                        longReads = settings.longPressAction == "read",
                        readMarks = settings.readMarks,
                        onFilter = vm::applyFilters,
                        loadSummary = vm::groupSummary,
                    )

                    Tab.Reading -> ReadingScreen(
                        positions = ledger.positions.values
                            .filter { it.percent > 0.004f }
                            .sortedByDescending { it.updatedAt },
                        images = vm.images,
                        onContinue = vm::openStoredPosition,
                        onSettings = { vm.push(Screen.Settings) },
                    )

                    Tab.Saved -> SavedScreen(
                        downloads = ledger.downloads.values
                            .filter { it.saved }
                            .sortedByDescending { it.savedAt },
                        images = vm.images,
                        onOpen = { id ->
                            ledger.downloads.values
                                .firstOrNull { it.bookId == id && it.saved }
                                ?.let(vm::openDownload)
                        },
                        onRemove = { record -> vm.removeDownload(vm.bookFor(record)) },
                        onSettings = { vm.push(Screen.Settings) },
                    )
                }
            }
        }
    }
}

@Composable
private fun navTint(selected: Boolean) = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = tab == Tab.Shelf,
            onClick = { onTab(Tab.Shelf) },
            icon = { ShelfGlyph(navTint(tab == Tab.Shelf)) },
            label = { Text(stringResource(R.string.tab_shelf)) },
            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
        )
        NavigationBarItem(
            selected = tab == Tab.Reading,
            onClick = { onTab(Tab.Reading) },
            icon = { ReadingGlyph(navTint(tab == Tab.Reading)) },
            label = { Text(stringResource(R.string.tab_reading)) },
            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
        )
        NavigationBarItem(
            selected = tab == Tab.Saved,
            onClick = { onTab(Tab.Saved) },
            icon = { SavedGlyph(navTint(tab == Tab.Saved)) },
            label = { Text(stringResource(R.string.tab_saved)) },
            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
        )
    }
}

@Composable
private fun ReaderOverlay(vm: StacksViewModel, state: ReaderState) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when (state) {
            is ReaderState.Preparing -> PreparingReader(vm, state)
            is ReaderState.ComicReady -> key(state.book.id) { ComicReaderScreen(vm, state) }
            is ReaderState.EpubReady -> key(state.book.id) { EpubReaderScreen(vm, state) }
            is ReaderState.Failed -> ReaderMessage(state.book.title, state.message) { vm.closeReader() }
        }
    }
}

@Composable
private fun PreparingReader(vm: StacksViewModel, state: ReaderState.Preparing) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BookCover(
            path = state.book.thumbnailPath,
            title = state.book.title,
            images = vm.images,
            corner = 10.dp,
            modifier = Modifier
                .width(118.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = state.book.title,
            color = Color.White,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (state.progress > 0f) {
                stringResource(R.string.fetching_book_progress, (state.progress * 100).toInt())
            } else {
                stringResource(R.string.fetching_book)
            },
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(
            progress = { state.progress },
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth(0.6f),
        )
        Spacer(Modifier.height(20.dp))
        TextButton(onClick = vm::closeReader) {
            Text(stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.7f))
        }
    }
}














