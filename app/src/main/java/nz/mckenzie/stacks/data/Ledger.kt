package nz.mckenzie.stacks.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

/** Where you are in a book. Comics use page; EPUB uses spine and scroll. */
@Serializable
data class StoredPosition(
    val page: Int = 0,
    val pages: Int = 0,
    val percent: Float = 0f,
    val spine: Int = 0,
    val scroll: Float = 0f,
    val updatedAt: Long = 0L,
    val title: String = "",
    val author: String = "",
    val thumbPath: String? = null,
    val bookId: Int = 0,
    val format: String = "",
) {
    fun encode(): String = Json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun decode(text: String?): StoredPosition? {
            if (text.isNullOrBlank()) return null
            return runCatching { json.decodeFromString(serializer(), text) }.getOrNull()
        }
    }
}

@Serializable
data class DownloadRecord(
    val bookId: Int,
    val format: String,
    val fileName: String,
    val bytes: Long = 0,
    val savedAt: Long = 0,
    val saved: Boolean = false,
    val title: String = "",
    val author: String = "",
    val thumbPath: String? = null,
    val pages: Int = 0,
)

@Serializable
private data class LedgerFile(
    val positions: Map<String, StoredPosition> = emptyMap(),
    val downloads: Map<String, DownloadRecord> = emptyMap(),
)

data class LedgerState(
    val positions: Map<String, StoredPosition> = emptyMap(),
    val downloads: Map<String, DownloadRecord> = emptyMap(),
)

/**
 * Positions and downloaded files, in one small JSON file. A library can hold
 * thousands of books, but only the ones actually opened are written here, so
 * this stays in the tens of kilobytes.
 */
class Ledger(private val context: Context) {

    private val file = File(context.filesDir, "ledger.json")
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val mutex = Mutex()
    private val _state = MutableStateFlow(LedgerState())

    val state: StateFlow<LedgerState> = _state.asStateFlow()

    val booksDir: File get() = File(context.filesDir, "books")

    suspend fun load() = mutex.withLock {
        val loaded = withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext LedgerFile()
            runCatching { json.decodeFromString(LedgerFile.serializer(), file.readText()) }
                .getOrElse { LedgerFile() }
        }
        _state.value = LedgerState(loaded.positions, loaded.downloads)
    }

    private suspend fun write(positions: Map<String, StoredPosition>, downloads: Map<String, DownloadRecord>) {
        val payload = LedgerFile(positions, downloads)
        withContext(Dispatchers.IO) {
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(json.encodeToString(LedgerFile.serializer(), payload))
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText())
                temp.delete()
            }
        }
    }

    suspend fun position(key: String): StoredPosition? = mutex.withLock {
        _state.value.positions[key]
    }

    suspend fun setPosition(key: String, position: StoredPosition) = mutex.withLock {
        val positions = _state.value.positions + (key to position)
        _state.value = _state.value.copy(positions = positions)
        write(positions, _state.value.downloads)
    }

    suspend fun recordDownload(record: DownloadRecord) = mutex.withLock {
        val downloads = _state.value.downloads + (record.key to record)
        _state.value = _state.value.copy(downloads = downloads)
        write(_state.value.positions, downloads)
    }

    suspend fun forgetDownload(key: String, deleteFile: Boolean = true) = mutex.withLock {
        val record = _state.value.downloads[key]
        if (deleteFile && record != null) {
            withContext(Dispatchers.IO) {
                booksDir.resolve(record.fileName).delete()
            }
        }
        val downloads = _state.value.downloads - key
        _state.value = _state.value.copy(downloads = downloads)
        write(_state.value.positions, downloads)
    }

    suspend fun clearCache() = mutex.withLock {
        val cached = _state.value.downloads.filterValues { !it.saved }
        withContext(Dispatchers.IO) {
            cached.values.forEach { booksDir.resolve(it.fileName).delete() }
        }
        val downloads = _state.value.downloads - cached.keys
        _state.value = _state.value.copy(downloads = downloads)
        write(_state.value.positions, downloads)
    }

    fun fileFor(record: DownloadRecord): File = booksDir.resolve(record.fileName)

    fun fileFor(bookId: Int, format: String): File = booksDir.resolve("$bookId.$format")

    companion object {
        fun serverKey(baseUrl: String): String {
            val digest = MessageDigest.getInstance("SHA-1").digest(baseUrl.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }.take(12)
        }
    }
}

val DownloadRecord.key: String get() = "$bookId:$format"

fun positionKey(serverKey: String, bookId: Int, format: String): String =
    "$serverKey/$bookId/$format"
