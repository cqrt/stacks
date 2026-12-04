package nz.mckenzie.stacks.data.calibre

import okhttp3.Authenticator
import okhttp3.Credentials
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Digest auth, because that is what the Calibre Content server uses when it
 * runs over plain HTTP (its "auto" mode picks digest unless TLS is set up).
 * Basic is answered as well, for servers behind a TLS proxy.
 */
internal class ServerAuthenticator(
    private val username: String?,
    private val password: String?,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        val user = username?.takeIf { it.isNotBlank() } ?: return null
        val secret = password ?: ""
        if (priorAttempts(response) >= 3) return null

        val challenges = response.headers("WWW-Authenticate")
        val digest = challenges.firstOrNull { it.trimStart().startsWith("Digest", ignoreCase = true) }
        if (digest != null) {
            val header = Digest.authorization(
                challenge = digest,
                method = response.request.method,
                uri = response.request.url.encodedPath +
                    (response.request.url.encodedQuery?.let { "?$it" } ?: ""),
                username = user,
                password = secret,
            ) ?: return null
            return response.request.newBuilder()
                .header("Authorization", header)
                .build()
        }
        val basicOffered = challenges.any { it.trimStart().startsWith("Basic", ignoreCase = true) }
        if (basicOffered) {
            return response.request.newBuilder()
                .header("Authorization", Credentials.basic(user, secret))
                .build()
        }
        return null
    }

    private fun priorAttempts(response: Response): Int {
        var count = 1
        var r: Response? = response
        while (true) {
            r = r?.priorResponse ?: return count
            count++
        }
    }
}

/**
 * The digest maths, kept apart from OkHttp so it can be tested with the
 * vectors from RFC 2617.
 */
internal object Digest {

    fun authorization(
        challenge: String,
        method: String,
        uri: String,
        username: String,
        password: String,
        cnonce: String = newCnonce(),
    ): String? {
        val params = parse(challenge)
        val realm = params["realm"] ?: return null
        val nonce = params["nonce"] ?: return null
        val algorithm = params["algorithm"] ?: "MD5"
        val qop = params["qop"]
            ?.split(',')
            ?.map { it.trim() }
            ?.firstOrNull { it.equals("auth", ignoreCase = true) }

        var ha1 = md5("$username:$realm:$password")
        if (algorithm.equals("MD5-sess", ignoreCase = true)) {
            ha1 = md5("$ha1:$nonce:$cnonce")
        }
        val ha2 = md5("$method:$uri")
        val nonceCount = counter(nonce)
        val digestResponse = if (qop != null) {
            md5("$ha1:$nonce:$nonceCount:$cnonce:$qop:$ha2")
        } else {
            md5("$ha1:$nonce:$ha2")
        }

        return buildString {
            append("Digest ")
            append("username=\"").append(username.escapeQuoted()).append("\", ")
            append("realm=\"").append(realm.escapeQuoted()).append("\", ")
            append("nonce=\"").append(nonce.escapeQuoted()).append("\", ")
            append("uri=\"").append(uri.escapeQuoted()).append("\", ")
            append("response=\"").append(digestResponse).append("\", ")
            if (algorithm.isNotBlank()) append("algorithm=").append(algorithm).append(", ")
            if (qop != null) {
                append("qop=").append(qop).append(", ")
                append("nc=").append(nonceCount).append(", ")
                append("cnonce=\"").append(cnonce).append("\", ")
            }
            params["opaque"]?.let { append("opaque=\"").append(it.escapeQuoted()).append("\", ") }
            if (params["userhash"].equals("true", ignoreCase = true)) {
                append("userhash=true, ")
            }
        }.removeSuffix(", ")
    }

    private val counts = ConcurrentHashMap<String, AtomicInteger>()

    private fun counter(nonce: String): String =
        String.format("%08x", counts.getOrPut(nonce) { AtomicInteger() }.incrementAndGet())

    private fun newCnonce(): String {
        val bytes = ByteArray(8)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun String.escapeQuoted(): String = replace("\\", "\\\\").replace("\"", "\\\"")

    internal fun md5(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** `key=value, key="quoted, value"` into a map. A leading scheme word is skipped. */
    internal fun parse(header: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        var i = 0
        while (i < header.length) {
            while (i < header.length && (header[i] == ',' || header[i].isWhitespace())) i++
            val keyStart = i
            while (i < header.length && header[i] != '=') i++
            if (i >= header.length) break
            // "Digest realm" carries the scheme; the key is the last word.
            val key = header.substring(keyStart, i).trim().substringAfterLast(' ')
            i++ // '='
            while (i < header.length && header[i] == ' ') i++
            val value: String
            if (i < header.length && header[i] == '"') {
                i++
                val sb = StringBuilder()
                while (i < header.length && header[i] != '"') {
                    if (header[i] == '\\' && i + 1 < header.length) i++
                    sb.append(header[i])
                    i++
                }
                if (i < header.length) i++ // closing quote
                value = sb.toString()
            } else {
                val start = i
                while (i < header.length && header[i] != ',') i++
                value = header.substring(start, i).trim()
            }
            if (key.isNotEmpty()) out[key.lowercase()] = value
        }
        return out
    }
}
