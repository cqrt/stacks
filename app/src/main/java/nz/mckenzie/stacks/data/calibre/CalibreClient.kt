package nz.mckenzie.stacks.data.calibre

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.Words
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * A problem with the server. The message is the English fallback; [resId]
 * and [args] let the screen show it in the app's language instead.
 */
class CalibreException(
    message: String,
    cause: Throwable? = null,
    val resId: Int? = null,
    val args: List<Any> = emptyList(),
) : Exception(message, cause) {
    fun localized(words: Words): String =
        resId?.let { id -> words(id, *args.toTypedArray()) } ?: message.orEmpty()
}

/**
 * The Content server's own JSON API, the one its web reader uses. It gives
 * covers, search and the reading position without going through OPDS, which
 * has trouble with large libraries.
 */
class CalibreClient(
    serverUrl: String,
    private val username: String? = null,
    private val password: String? = null,
) {
    val base: HttpUrl = normalize(serverUrl)
        ?: throw CalibreException(
            "That address doesn't look right. Try something like 192.168.1.20:8080",
            resId = R.string.err_bad_address,
        )

    private val http = OkHttpClient.Builder()
        .authenticator(ServerAuthenticator(username, password))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun libraryInfo(): LibraryInfo = withContext(Dispatchers.IO) {
        val obj = getJson("/ajax/library-info").jsonObject
        val default = obj["default_library"]?.jsonPrimitive?.content
            ?: throw CalibreException("The server didn't name a library.", resId = R.string.err_no_library)
        val name = obj["library_map"]?.jsonObject?.get(default)?.jsonPrimitive?.content ?: default
        LibraryInfo(id = default, name = name)
    }

    suspend fun search(
        libraryId: String,
        query: String,
        offset: Int,
        limit: Int,
        sort: String = "title",
        ascending: Boolean = true,
    ): SearchPage = withContext(Dispatchers.IO) {
        val url = url(
            "/ajax/search/$libraryId",
            mapOf(
                "query" to query,
                "offset" to offset.toString(),
                "num" to limit.toString(),
                "sort" to sort,
                "sort_order" to if (ascending) "asc" else "desc",
            ),
        )
        val obj = callJson(url).jsonObject
        SearchPage(
            ids = obj["book_ids"]?.jsonArray?.mapNotNull { it.jsonPrimitive.content.toIntOrNull() }.orEmpty(),
            total = obj["total_num"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
        )
    }

    suspend fun books(libraryId: String, ids: List<Int>): List<Book> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val url = url(
            "/ajax/books/$libraryId",
            mapOf("ids" to ids.joinToString(","), "category_urls" to "false"),
        )
        val obj = callJson(url).jsonObject
        ids.mapNotNull { id -> obj[id.toString()]?.let { Book.from(id, it.jsonObject) } }
    }

    // Groups ------------------------------------------------------------------

    /** A category such as series or authors, named by its hex-encoded name. */
    suspend fun groupPage(
        categoryHex: String,
        libraryId: String,
        offset: Int,
        limit: Int,
    ): GroupPage = withContext(Dispatchers.IO) {
        val url = url(
            "/ajax/category/$categoryHex/$libraryId",
            mapOf(
                "num" to limit.toString(),
                "offset" to offset.toString(),
                "sort" to "name",
                "sort_order" to "asc",
            ),
        )
        val obj = callJson(url).jsonObject
        val items = obj["items"]?.jsonArray.orEmpty().mapNotNull { item ->
            val o = item as? JsonObject ?: return@mapNotNull null
            val name = o["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val path = o["url"]?.jsonPrimitive?.content ?: return@mapNotNull null
            GroupEntry(
                name = name,
                count = o["count"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0,
                booksPath = path,
            )
        }
        GroupPage(
            items = items,
            total = obj["total_num"]?.jsonPrimitive?.content?.toIntOrNull() ?: items.size,
        )
    }

    suspend fun booksInGroup(path: String, sort: String, limit: Int = 500): List<Int> = withContext(Dispatchers.IO) {
        val url = url(path, mapOf("num" to limit.toString(), "offset" to "0", "sort" to sort, "sort_order" to "asc"))
        val obj = callJson(url).jsonObject
        obj["book_ids"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.content.toIntOrNull() }
    }

    /** Every issue of a series, in reading order. */
    suspend fun seriesBooks(libraryId: String, seriesName: String): List<Book> =
        withContext(Dispatchers.IO) {
            val clean = seriesName.replace("\"", "")
            val ids = search(
                libraryId = libraryId,
                query = "series:\"$clean\"",
                offset = 0,
                limit = 500,
                sort = "series_index",
                ascending = true,
            ).ids
            books(libraryId, ids)
        }

    /** A relative cover path from the book metadata, as a full address. */
    fun absolute(path: String?): HttpUrl? = path?.let { url(it) }

    suspend fun open(path: String): Response = withContext(Dispatchers.IO) {
        val response = http.newCall(Request.Builder().url(url(path)).build()).await()
        if (!response.isSuccessful) {
            response.close()
            throw httpError(response.code, response.message)
        }
        response
    }

    suspend fun checkConnection(): LibraryInfo = try {
        libraryInfo()
    } catch (e: CalibreException) {
        throw e
    } catch (e: IOException) {
        throw CalibreException(
            "Can't reach the server at ${base.host}:${base.port}.",
            e,
            resId = R.string.err_unreachable,
            args = listOf(base.host, base.port),
        )
    }

    // Reading position -------------------------------------------------------

    suspend fun getPosition(libraryId: String, bookId: Int, format: String): ServerPosition? =
        withContext(Dispatchers.IO) {
            val url = url("/book-get-last-read-position/$libraryId/$bookId-$format")
            val response = http.newCall(Request.Builder().url(url).build()).await()
            response.use {
                if (!it.isSuccessful) return@withContext null
                val obj = runCatching { json.parseToJsonElement(it.body?.string().orEmpty()).jsonObject }.getOrNull()
                    ?: return@withContext null
                val entry = obj["$bookId:$format"]?.jsonArray?.firstOrNull() as? JsonObject ?: return@withContext null
                ServerPosition(
                    device = entry["device"]?.jsonPrimitive?.content,
                    cfi = entry["cfi"]?.jsonPrimitive?.content,
                    fraction = entry["pos_frac"]?.jsonPrimitive?.content?.toFloatOrNull() ?: 0f,
                )
            }
        }

    suspend fun putPosition(
        libraryId: String,
        bookId: Int,
        format: String,
        device: String,
        cfi: String,
        fraction: Float,
    ): Boolean = withContext(Dispatchers.IO) {
        val url = url("/book-set-last-read-position/$libraryId/$bookId/$format")
        val body = json.encodeToString(
            kotlinx.serialization.json.JsonObject.serializer(),
            kotlinx.serialization.json.buildJsonObject {
                put("device", kotlinx.serialization.json.JsonPrimitive(device))
                put("cfi", kotlinx.serialization.json.JsonPrimitive(cfi))
                put("pos_frac", kotlinx.serialization.json.JsonPrimitive(fraction))
            },
        ).toRequestBody("application/json".toMediaType())
        val response = http.newCall(Request.Builder().url(url).post(body).build()).await()
        response.use { it.isSuccessful }
    }

    // Plumbing ---------------------------------------------------------------

    private suspend fun getJson(path: String): kotlinx.serialization.json.JsonElement =
        callJson(url(path))

    private suspend fun callJson(url: HttpUrl): kotlinx.serialization.json.JsonElement {
        val response = http.newCall(Request.Builder().url(url).build()).await()
        response.use {
            val text = it.body?.string().orEmpty()
            if (!it.isSuccessful) {
                throw httpError(it.code, it.message)
            }
            return try {
                json.parseToJsonElement(text)
            } catch (e: Exception) {
                throw CalibreException(
                    "The server sent something Stacks couldn't read.",
                    e,
                    resId = R.string.err_unreadable,
                )
            }
        }
    }

    private fun url(path: String, query: Map<String, String> = emptyMap()): HttpUrl {
        val prefix = base.encodedPath.trim('/')
        var clean = path.trimStart('/')
        if (prefix.isNotEmpty() && clean.startsWith("$prefix/")) {
            clean = clean.removePrefix("$prefix/")
        }
        val builder = base.newBuilder()
        if (clean.isNotEmpty()) {
            clean.split('/').forEach { builder.addPathSegment(it) }
        }
        query.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build()
    }

    private fun httpError(code: Int, message: String): CalibreException = when (code) {
        401, 403 -> CalibreException(
            "The server turned that down. Check the username and password.",
            resId = R.string.err_denied,
        )
        404 -> CalibreException("The server doesn't have that book.", resId = R.string.err_no_book)
        in 500..599 -> CalibreException(
            "The server had a problem: $message",
            resId = R.string.err_server_problem,
            args = listOf(message),
        )
        else -> CalibreException(
            "The server answered $code: $message",
            resId = R.string.err_server_answered,
            args = listOf(code, message),
        )
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isCancelled) return
                cont.resumeWithException(
                    if (e is java.net.UnknownHostException) {
                        CalibreException(
                            "Can't find ${call.request().url.host}.",
                            e,
                            resId = R.string.err_unknown_host,
                            args = listOf(call.request().url.host),
                        )
                    } else {
                        CalibreException(
                            "The connection dropped. Check the server is on, and the phone is on the same network.",
                            e,
                            resId = R.string.err_connection_dropped,
                        )
                    },
                )
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response)
            }
        })
        cont.invokeOnCancellation { runCatching { cancel() } }
    }

    companion object {
        fun normalize(raw: String): HttpUrl? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            return withScheme.trimEnd('/').toHttpUrlOrNull()?.let { url ->
                if (url.host.isBlank()) null else url
            }
        }
    }
}

data class ServerPosition(val device: String?, val cfi: String?, val fraction: Float)





