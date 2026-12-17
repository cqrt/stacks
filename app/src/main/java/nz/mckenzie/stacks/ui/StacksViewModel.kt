package nz.mckenzie.stacks.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.Words
import nz.mckenzie.stacks.data.DownloadRecord
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.Ledger
import nz.mckenzie.stacks.data.LedgerState
import nz.mckenzie.stacks.data.ReadDirection
import nz.mckenzie.stacks.data.Settings
import nz.mckenzie.stacks.data.SettingsStore
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.data.calibre.CalibreClient
import nz.mckenzie.stacks.data.calibre.CalibreException
import nz.mckenzie.stacks.data.calibre.GroupEntry
import nz.mckenzie.stacks.data.positionKey
import java.io.File

enum class Tab { Shelf, Reading, Saved }

enum class ShelfMode(@StringRes val labelRes: Int, val categoryHex: String?, val bookSort: String) {
    Books(R.string.mode_books, null, "title"),
    Series(R.string.mode_series, "736572696573", "series_index"),
    Authors(R.string.mode_authors, "617574686f7273", "title"),
    Publishers(R.string.mode_publishers, "7075626c6973686572", "title"),
    Tags(R.string.mode_tags, "74616773", "title");

    val isGroup: Boolean get() = categoryHex != null
}

enum class NeighbourState { Idle, Loading, Ready, Unavailable }

data class GroupListState(
    val mode: ShelfMode = ShelfMode.Series,
    val items: List<GroupEntry> = emptyList(),
    val total: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
)

data class GroupSummary(
    val thumbPath: String? = null,
    val coverPath: String? = null,
    val total: Int = 0,
    val read: Int = 0,
    val progress: Float = 0f,
)

data class GroupBooksState(
    val mode: ShelfMode = ShelfMode.Series,
    val name: String = "",
    val books: List<Book> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

sealed interface ShelfSort {
    data object Title : ShelfSort
    data object Series : ShelfSort
    data object Author : ShelfSort
    data object DateAdded : ShelfSort
    data object DatePublished : ShelfSort

    val serverName: String
        get() = when (this) {
            Title -> "title"
            Series -> "series"
            Author -> "author_sort"
            DateAdded -> "timestamp"
            DatePublished -> "pubdate"
        }

    val ascending: Boolean
        get() = this == Title || this == Series || this == Author

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            Title -> R.string.sort_title
            Series -> R.string.sort_series
            Author -> R.string.sort_author
            DateAdded -> R.string.sort_added
            DatePublished -> R.string.sort_published
        }

    companion object {
        val all: List<ShelfSort> = listOf(Title, Series, Author, DateAdded, DatePublished)
    }
}

data class ShelfState(
    val query: String = "",
    val sort: ShelfSort = ShelfSort.Title,
    val books: List<Book> = emptyList(),
    val total: Int = 0,
    val serverOffset: Int = 0,
    val seenIds: Set<Int> = emptySet(),
    val exhausted: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
) {
    val finished: Boolean get() = exhausted || (total > 0 && serverOffset >= total)
}

sealed interface ReaderState {
    data class Preparing(val book: Book, val progress: Float) : ReaderState
    data class ComicReady(
        val book: Book,
        val format: String,
        val file: File,
        val position: StoredPosition,
    ) : ReaderState

    data class EpubReady(
        val book: Book,
        val format: String,
        val file: File,
        val position: StoredPosition,
    ) : ReaderState

    data class Failed(val book: Book, val message: String) : ReaderState
}

data class ConnectionError(val message: String)

sealed interface Screen {
    data object Connect : Screen
    data object Settings : Screen
    data class Detail(val book: Book) : Screen
    data class Group(val mode: ShelfMode, val entry: GroupEntry) : Screen
}

class StacksViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsStore = SettingsStore(app)
    private val ledger = Ledger(app)

    val settings: StateFlow<Settings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private val words = Words(app.applicationContext) { settings.value.language }

    val ledgerState: StateFlow<LedgerState> = ledger.state

    private var client: CalibreClient? = null
    private var deviceId: String = "stacks"
    private var serverKey: String = ""

    val images = Images(app.cacheDir, words) { client }

    // Connection -------------------------------------------------------------

    private val _connecting = MutableStateFlow(false)
    val connecting: StateFlow<Boolean> = _connecting.asStateFlow()

    private val _connectionError = MutableStateFlow<ConnectionError?>(null)
    val connectionError: StateFlow<ConnectionError?> = _connectionError.asStateFlow()

    var started by mutableStateOf(false)
        private set

    // Navigation -------------------------------------------------------------

    var tab by mutableStateOf(Tab.Shelf)
        private set

    private val screens = mutableStateListOf<Screen>()
    val screenStack: List<Screen> get() = screens

    val currentScreen: Screen? get() = screens.lastOrNull()

    var reader by mutableStateOf<ReaderState?>(null)
        private set

    var savingBookId by mutableStateOf<Int?>(null)
        private set

    // Shelf ------------------------------------------------------------------

    private val _shelf = MutableStateFlow(ShelfState())
    val shelf: StateFlow<ShelfState> = _shelf.asStateFlow()

    var shelfMode by mutableStateOf(ShelfMode.Books)
        private set

    var filters by mutableStateOf(ShelfFilters())
        private set

    private val _groupList = MutableStateFlow(GroupListState())
    val groupList: StateFlow<GroupListState> = _groupList.asStateFlow()

    private val _groupBooks = MutableStateFlow(GroupBooksState())
    val groupBooks: StateFlow<GroupBooksState> = _groupBooks.asStateFlow()

    /** The issue after the one being read, once the series has been looked up. */
    var nextIssue by mutableStateOf<Book?>(null)
        private set

    var neighbourState by mutableStateOf(NeighbourState.Idle)
        private set

    private val seriesCache = mutableMapOf<String, List<Book>>()
    private var neighbourJob: Job? = null

    private var searchJob: Job? = null
    private var fetchJob: Job? = null
    private var query: String = ""

    init {
        viewModelScope.launch {
            ledger.load()
            val saved = settingsStore.settings.first()
            deviceId = settingsStore.ensureDeviceId()
            if (saved.hasServer) {
                client = CalibreClient(saved.serverUrl, saved.username, saved.password)
                serverKey = Ledger.serverKey(saved.serverUrl)
                loadShelf(refresh = true)
            }
            started = true
        }
    }

    fun connect(url: String, username: String, password: String) {
        if (_connecting.value) return
        viewModelScope.launch {
            _connecting.value = true
            _connectionError.value = null
            try {
                val candidate = CalibreClient(url, username, password)
                val info = candidate.checkConnection()
                val normalized = candidate.base.toString().trimEnd('/')
                settingsStore.saveServer(normalized, username, password, info.id, info.name)
                client = candidate
                serverKey = Ledger.serverKey(normalized)
                images.clear()
                deviceId = settingsStore.ensureDeviceId()
                screens.clear()
                tab = Tab.Shelf
                loadShelf(refresh = true)
            } catch (e: CalibreException) {
                _connectionError.value = ConnectionError(e.localized(words))
            } finally {
                _connecting.value = false
            }
        }
    }

    fun dismissConnectionError() {
        _connectionError.value = null
    }

    fun disconnect() {
        viewModelScope.launch {
            settingsStore.disconnect()
            client = null
            serverKey = ""
            images.clear()
            screens.clear()
            reader = null
            _shelf.value = ShelfState()
            tab = Tab.Shelf
        }
    }

    // Shelf actions ----------------------------------------------------------

    fun selectTab(next: Tab) {
        tab = next
        screens.clear()
    }

    fun push(screen: Screen) {
        screens.add(screen)
    }

    fun closeTop() {
        if (screens.isNotEmpty()) screens.removeAt(screens.size - 1)
    }

    fun search(text: String) {
        query = text.trim()
        _shelf.value = _shelf.value.copy(query = text)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(320)
            loadShelf(reset = true)
        }
    }

    fun setSort(sort: ShelfSort) {
        if (_shelf.value.sort == sort) return
        _shelf.value = _shelf.value.copy(sort = sort)
        loadShelf(reset = true)
    }

    fun selectShelfMode(mode: ShelfMode) {
        if (shelfMode == mode) return
        shelfMode = mode
        if (mode.isGroup && (_groupList.value.mode != mode || _groupList.value.items.isEmpty())) {
            loadGroups(mode)
        }
    }

    fun refreshGroups() {
        loadGroups(shelfMode)
    }

    fun applyFilters(next: ShelfFilters) {
        filters = next
        loadShelf(reset = true)
    }

    fun clearFilters() {
        applyFilters(ShelfFilters())
    }

    private fun loadGroups(mode: ShelfMode) {
        val caller = client ?: return
        val category = mode.categoryHex ?: return
        val library = settings.value.libraryId.ifBlank { return }
        viewModelScope.launch {
            _groupList.value = GroupListState(mode = mode, loading = true)
            try {
                val page = withContext(Dispatchers.IO) { caller.groupPage(category, library, 0, 1000) }
                _groupList.value = GroupListState(
                    mode = mode,
                    items = page.items,
                    total = page.total,
                )
            } catch (e: CalibreException) {
                _groupList.value = GroupListState(
                    mode = mode,
                    loading = false,
                    error = e.localized(words),
                )
            }
        }
    }

    fun openGroup(entry: GroupEntry) {
        val mode = shelfMode
        if (!mode.isGroup) return
        push(Screen.Group(mode, entry))
        val caller = client ?: return
        val library = settings.value.libraryId
        viewModelScope.launch {
            _groupBooks.value = GroupBooksState(mode = mode, name = entry.name, loading = true)
            try {
                val books = withContext(Dispatchers.IO) {
                    val ids = caller.booksInGroup(entry.booksPath, mode.bookSort)
                    caller.books(library, ids)
                }
                _groupBooks.value = GroupBooksState(mode = mode, name = entry.name, books = books)
                if (mode == ShelfMode.Series && books.isNotEmpty()) seriesCache[entry.name] = books
            } catch (e: CalibreException) {
                _groupBooks.value = _groupBooks.value.copy(
                    loading = false,
                    error = e.localized(words),
                )
            }
        }
    }
    fun refresh() {
        loadShelf(refresh = true)
    }

    fun loadMore() {
        val state = _shelf.value
        if (state.loading || state.loadingMore || state.finished || state.error != null) return
        viewModelScope.launch { loadPage(reset = false) }
    }
    private fun loadShelf(reset: Boolean = false, refresh: Boolean = false) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch { loadPage(reset = true, refreshing = refresh) }
    }

    private suspend fun loadPage(reset: Boolean, refreshing: Boolean = false) {
        val caller = client ?: return
        val library = settings.value.libraryId.ifBlank { return }
        val state = _shelf.value
        val picked = filters
        val expression = state.query.trim()

        var books = if (reset) emptyList() else state.books
        var seen = if (reset) emptySet<Int>() else state.seenIds
        var offset = if (reset) 0 else state.serverOffset
        var serverTotal = if (reset) 0 else state.total
        var exhausted = false

        _shelf.value = state.copy(
            loading = reset && !refreshing,
            loadingMore = !reset,
            refreshing = refreshing,
            error = null,
        )

        try {
            // A read filter is applied here rather than on the server, so keep
            // asking for more until there is a screenful that survives it.
            while (books.size < PAGE_SIZE && !exhausted) {
                val page = caller.search(
                    libraryId = library,
                    query = expression,
                    offset = offset,
                    limit = SERVER_PAGE,
                    sort = state.sort.serverName,
                    ascending = state.sort.ascending,
                )
                serverTotal = page.total
                if (page.ids.isEmpty()) {
                    exhausted = true
                    break
                }
                val fetched = withContext(Dispatchers.IO) { caller.books(library, page.ids) }
                books = books + fetched.filter { readMatches(it, picked.read) && it.id !in seen }
                seen = seen + fetched.map { it.id }
                offset += page.ids.size
                if (offset >= page.total) exhausted = true
            }
            _shelf.value = _shelf.value.copy(
                books = books,
                total = serverTotal,
                serverOffset = offset,
                seenIds = seen,
                exhausted = exhausted,
                loading = false,
                loadingMore = false,
                refreshing = false,
            )
        } catch (e: CalibreException) {
            _shelf.value = _shelf.value.copy(
                loading = false,
                loadingMore = false,
                refreshing = false,
                error = e.localized(words),
            )
        }
    }

    private fun readMatches(book: Book, read: ReadFilter): Boolean {
        if (read == ReadFilter.All) return true
        val position = ledgerState.value.positions[
            positionKey(serverKey, book.id, book.primaryFormat.orEmpty())
        ]
        val finished = (position?.percent ?: 0f) >= 0.995f
        return if (read == ReadFilter.Finished) finished else !finished
    }
    fun openBook(book: Book) {
        val format = book.primaryFormat
        if (format == null) {
            reader = ReaderState.Failed(book, words(R.string.err_no_format))
            return
        }
        reader = ReaderState.Preparing(book, 0f)
        prefetchNeighbours(book)
        viewModelScope.launch {
            try {
                val file = ensureFile(book, format) { progress ->
                    val current = reader
                    if (current is ReaderState.Preparing) {
                        reader = current.copy(progress = progress)
                    }
                }
                val position = resolvePosition(book, format)
                reader = when (format) {
                    "epub" -> ReaderState.EpubReady(book, format, file, position)
                    "pdf" -> ReaderState.Failed(book, words(R.string.err_pdf))
                    else -> ReaderState.ComicReady(book, format, file, position)
                }
            } catch (e: Exception) {
                val text = if (e is CalibreException) e.localized(words) else e.message ?: words(R.string.err_open_failed)
                reader = ReaderState.Failed(book, text)
            }
        }
    }

    fun openStoredPosition(position: StoredPosition) {
        if (position.bookId <= 0) return
        openBook(bookFromRecord(position.bookId, position.format, position.title, position.author, position.thumbPath, position.pages))
    }

    fun openDownload(record: DownloadRecord) {
        openBook(bookFromRecord(record.bookId, record.format, record.title, record.author, record.thumbPath, record.pages))
    }

    // The issue after this one ------------------------------------------------

    fun openNextIssue() {
        val next = nextIssue ?: return
        nextIssue = null
        neighbourState = NeighbourState.Idle
        val top = screens.lastOrNull()
        if (top is Screen.Detail) {
            screens[screens.size - 1] = Screen.Detail(next)
        }
        openBook(next)
    }

    private fun openBookId(): Int? = when (val current = reader) {
        is ReaderState.ComicReady -> current.book.id
        is ReaderState.EpubReady -> current.book.id
        is ReaderState.Preparing -> current.book.id
        else -> null
    }

    private fun prefetchNeighbours(book: Book) {
        neighbourJob?.cancel()
        nextIssue = null
        neighbourState = NeighbourState.Idle

        val series = book.series?.takeIf { it.isNotBlank() }
        if (series == null) {
            neighbourState = NeighbourState.Unavailable
            return
        }
        seriesCache[series]?.let { cached ->
            neighbours(book, cached)
            return
        }
        val caller = client
        val library = settings.value.libraryId
        if (caller == null || library.isBlank()) {
            neighbourState = NeighbourState.Unavailable
            return
        }
        neighbourState = NeighbourState.Loading
        neighbourJob = viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { caller.seriesBooks(library, series) } }
                .onSuccess { list ->
                    if (list.isNotEmpty()) seriesCache[series] = list
                    if (openBookId() == book.id) neighbours(book, list)
                }
                .onFailure {
                    if (openBookId() == book.id) neighbourState = NeighbourState.Unavailable
                }
        }
    }

    private fun neighbours(book: Book, seriesBooks: List<Book>) {
        val at = seriesBooks.indexOfFirst { it.id == book.id }
        val next = if (at >= 0) {
            seriesBooks.getOrNull(at + 1)
        } else {
            val mine = book.seriesIndex ?: 0.0
            seriesBooks.firstOrNull { (it.seriesIndex ?: 0.0) > mine }
        }
        nextIssue = next
        neighbourState = if (next != null) NeighbourState.Ready else NeighbourState.Unavailable
    }

    fun bookFor(record: DownloadRecord): Book = bookFromRecord(record.bookId, record.format, record.title, record.author, record.thumbPath, record.pages)

    private fun bookFromRecord(
        id: Int,
        format: String,
        title: String,
        author: String,
        thumbPath: String?,
        pages: Int,
    ): Book = Book(
        id = id,
        title = title.ifBlank { words(R.string.untitled) },
        authors = if (author.isBlank()) emptyList() else author.split(", "),
        series = null,
        seriesIndex = null,
        formats = listOf(format),
        thumbnailPath = thumbPath,
        coverPath = thumbPath,
        addedAt = null,
        tags = emptyList(),
        summary = null,
        pageCount = pages.takeIf { it > 0 },
        sizeBytes = null,
    )

    fun closeReader() {
        val current = reader
        if (current is ReaderState.ComicReady) pushPosition(current.book, current.format)
        if (current is ReaderState.EpubReady) pushPosition(current.book, current.format)
        reader = null
    }

    private suspend fun resolvePosition(book: Book, format: String): StoredPosition {
        val key = positionKey(serverKey, book.id, format)
        val local = ledger.position(key)
        val caller = client
        val remote = if (caller != null) {
            runCatching { caller.getPosition(settings.value.libraryId, book.id, format) }.getOrNull()
        } else {
            null
        }
        val decoded = StoredPosition.decode(remote?.cfi)
        val fromServer = decoded?.copy(bookId = book.id, format = format)
        return when {
            fromServer != null && (local == null || fromServer.updatedAt > local.updatedAt) -> fromServer
            local != null -> local
            else -> StoredPosition(bookId = book.id, format = format, page = 0, pages = book.pageCount ?: 0)
        }
    }

    private suspend fun ensureFile(book: Book, format: String, onProgress: (Float) -> Unit): File {
        val target = ledger.fileFor(book.id, format)
        if (target.exists() && target.length() > 0) return target
        val caller = client ?: throw CalibreException(
            "You're not connected to a server.",
            resId = R.string.err_not_connected,
        )
        val response = caller.open("/get/$format/${book.id}/${settings.value.libraryId}")
        response.use { r ->
            val total = r.body?.contentLength() ?: -1L
            withContext(Dispatchers.IO) {
                target.parentFile?.mkdirs()
                val temp = File(target.parentFile, "${target.name}.part")
                (r.body?.byteStream() ?: throw CalibreException(
                    "The server sent no file.",
                    resId = R.string.err_no_file,
                )).use { input ->
                    temp.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        var lastReport = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            written += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 120) {
                                lastReport = now
                                val fraction = if (total > 0) (written.toFloat() / total) else 0f
                                onProgress(fraction.coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            }
        }
        onProgress(1f)
        val existing = ledgerState.value.downloads["${book.id}:$format"]
        ledger.recordDownload(
            DownloadRecord(
                bookId = book.id,
                format = format,
                fileName = target.name,
                bytes = target.length(),
                savedAt = System.currentTimeMillis(),
                saved = existing?.saved == true,
                title = book.title,
                author = book.authorLine,
                thumbPath = book.thumbnailPath,
                pages = book.pageCount ?: 0,
            ),
        )
        return target
    }

    fun saveOffline(book: Book) {
        val format = book.primaryFormat ?: return
        if (savingBookId == book.id) return
        viewModelScope.launch {
            savingBookId = book.id
            runCatching {
                val file = ensureFile(book, format) {}
                val record = ledgerState.value.downloads["${book.id}:$format"]
                if (record != null) {
                    ledger.recordDownload(record.copy(saved = true, bytes = file.length()))
                }
            }
            savingBookId = null
        }
    }

    fun removeDownload(book: Book) {
        val format = book.primaryFormat ?: return
        viewModelScope.launch { ledger.forgetDownload("${book.id}:$format") }
    }

    fun clearCache() {
        viewModelScope.launch { ledger.clearCache() }
    }

    // Positions --------------------------------------------------------------

    private val pendingPushes = mutableMapOf<String, Job>()
    private val lastPushed = mutableMapOf<String, StoredPosition>()

    fun recordPosition(book: Book, format: String, position: StoredPosition) {
        val key = positionKey(serverKey, book.id, format)
        val stamped = position.copy(
            updatedAt = System.currentTimeMillis(),
            title = book.title,
            author = book.authorLine,
            thumbPath = book.thumbnailPath,
            bookId = book.id,
            format = format,
        )
        viewModelScope.launch { ledger.setPosition(key, stamped) }
        ledgerStamp++
        lastPushed[key] = stamped
        pendingPushes[key]?.cancel()
        pendingPushes[key] = viewModelScope.launch {
            delay(4000)
            pushToServer(book, format, stamped)
        }
    }

    fun pushPosition(book: Book, format: String) {
        val key = positionKey(serverKey, book.id, format)
        val position = lastPushed[key] ?: ledgerState.value.positions[key] ?: return
        pendingPushes[key]?.cancel()
        pendingPushes.remove(key)
        viewModelScope.launch { pushToServer(book, format, position) }
    }

    private suspend fun pushToServer(book: Book, format: String, position: StoredPosition) {
        val caller = client ?: return
        val library = settings.value.libraryId
        runCatching {
            caller.putPosition(
                libraryId = library,
                bookId = book.id,
                format = format,
                device = "stacks-$deviceId",
                cfi = position.encode(),
                fraction = position.percent.coerceIn(0f, 1f),
            )
        }
    }

    // Preferences ------------------------------------------------------------

    fun setTheme(theme: String) {
        viewModelScope.launch { settingsStore.updateTheme(theme) }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch { settingsStore.updateLanguage(language) }
    }

    fun setReadDirection(direction: ReadDirection) {
        viewModelScope.launch { settingsStore.updateDirection(direction) }
    }

    fun setFontSize(size: Float) {
        viewModelScope.launch { settingsStore.updateFontSize(size) }
    }

    fun setCoversPerShelf(count: String) {
        viewModelScope.launch { settingsStore.updateCoversPerShelf(count) }
    }

    fun setCoverQuality(quality: String) {
        viewModelScope.launch { settingsStore.updateCoverQuality(quality) }
    }

    fun setWoodTone(tone: String) {
        viewModelScope.launch { settingsStore.updateWoodTone(tone) }
    }

    fun setShelfTitles(show: Boolean) {
        viewModelScope.launch { settingsStore.updateShelfTitles(show) }
    }

    fun setShelfLayout(layout: String) {
        viewModelScope.launch { settingsStore.updateShelfLayout(layout) }
    }

    fun setListCoverSize(size: String) {
        viewModelScope.launch { settingsStore.updateListCoverSize(size) }
    }

    fun setTapAction(action: String) {
        viewModelScope.launch { settingsStore.updateTapAction(action) }
    }

    fun setLongPressAction(action: String) {
        viewModelScope.launch { settingsStore.updateLongPressAction(action) }
    }

    fun setReadMarks(show: Boolean) {
        viewModelScope.launch { settingsStore.updateReadMarks(show) }
    }

    private val groupCoverCache = mutableMapOf<String, Pair<String?, String?>?>()
    private val groupSummaryCache = mutableMapOf<String, Pair<Int, GroupSummary>>()

    /** Bumped whenever a reading position lands, so a row can count it again. */
    private var ledgerStamp = 0

    /** The first issue's cover, and how much of the group has been read. */
    suspend fun groupSummary(entry: GroupEntry, mode: ShelfMode): GroupSummary {
        val key = "${mode.name}/${entry.name}"
        groupSummaryCache[key]?.let { (stamp, cached) ->
            if (stamp == ledgerStamp) return cached
        }
        val caller = client ?: return GroupSummary(total = entry.count)
        val library = settings.value.libraryId
        if (library.isBlank()) return GroupSummary(total = entry.count)
        val stamp = ledgerStamp
        val percents = percentsByBook()
        val knownCover = groupCoverCache.containsKey(entry.name)
        val cachedCover = groupCoverCache[entry.name]
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val ids = caller.booksInGroup(entry.booksPath, mode.bookSort, limit = 500)
                val paths = if (knownCover) {
                    cachedCover
                } else {
                    ids.firstOrNull()?.let { first ->
                        caller.books(library, listOf(first)).firstOrNull()
                    }?.let { it.thumbnailPath to it.coverPath }
                }
                val known = ids.mapNotNull { percents[it] }
                paths to GroupSummary(
                    thumbPath = paths?.first,
                    coverPath = paths?.second,
                    total = entry.count,
                    read = known.count { it >= 0.995f },
                    progress = if (ids.isEmpty()) 0f else known.sum() / ids.size,
                )
            }.getOrNull()
        } ?: return GroupSummary(total = entry.count)

        // The caches are touched on the caller's thread only; Compose runs
        // these loads in parallel and a plain map under that is not safe.
        if (!knownCover) groupCoverCache[entry.name] = result.first
        groupSummaryCache[key] = stamp to result.second
        return result.second
    }

    /** The furthest Stacks has been in each book, whatever its format. */
    private fun percentsByBook(): Map<Int, Float> {
        val prefix = "$serverKey/"
        return ledgerState.value.positions.entries.asSequence()
            .filter { it.key.startsWith(prefix) }
            .mapNotNull { (key, position) ->
                key.removePrefix(prefix).substringBefore('/').toIntOrNull()
                    ?.let { it to position.percent }
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.max() }
    }

    fun serverKey(): String = serverKey

    fun currentClient(): CalibreClient? = client

    companion object {
        const val PAGE_SIZE = 48
        const val SERVER_PAGE = 96
    }
}

















