package nz.mckenzie.stacks.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.settingsData: DataStore<Preferences> by preferencesDataStore("settings")

enum class ReadDirection { LeftToRight, RightToLeft }

data class Settings(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val libraryId: String = "",
    val libraryName: String = "",
    val theme: String = "dark",
    val language: String = "system",
    val readDirection: ReadDirection = ReadDirection.LeftToRight,
    val fontSize: Float = 18f,
    val deviceId: String = "",
    val coversPerShelf: String = "3",
    val coverQuality: String = "full",
    val woodTone: String = "oak",
    val shelfTitles: Boolean = true,
    val shelfLayout: String = "grid",
    val listCoverSize: String = "medium",
    val tapAction: String = "details",
    val longPressAction: String = "read",
    val readMarks: Boolean = true,
) {
    val hasServer: Boolean get() = serverUrl.isNotBlank()
}

/**
 * Settings live in DataStore. The password does not: it goes through the
 * Android keystore, so a copy of the app's files is not a copy of the login.
 */
class SettingsStore(private val context: Context) {

    private object Keys {
        val serverUrl = stringPreferencesKey("server_url")
        val username = stringPreferencesKey("username")
        val password = stringPreferencesKey("password_cipher")
        val libraryId = stringPreferencesKey("library_id")
        val libraryName = stringPreferencesKey("library_name")
        val theme = stringPreferencesKey("theme")
        val language = stringPreferencesKey("language")
        val direction = stringPreferencesKey("read_direction")
        val fontSize = stringPreferencesKey("font_size")
        val deviceId = stringPreferencesKey("device_id")
        val coversPerShelf = stringPreferencesKey("covers_per_shelf")
        val coverQuality = stringPreferencesKey("cover_quality")
        val woodTone = stringPreferencesKey("wood_tone")
        val shelfTitles = booleanPreferencesKey("shelf_titles")
        val shelfLayout = stringPreferencesKey("shelf_layout")
        val listCoverSize = stringPreferencesKey("list_cover_size")
        val tapAction = stringPreferencesKey("tap_action")
        val longPressAction = stringPreferencesKey("long_press_action")
        val readMarks = booleanPreferencesKey("read_marks")
    }

    val settings: Flow<Settings> = context.settingsData.data.map { prefs ->
        Settings(
            serverUrl = prefs[Keys.serverUrl].orEmpty(),
            username = prefs[Keys.username].orEmpty(),
            password = prefs[Keys.password]?.let { SecretBox.decrypt(it) }.orEmpty(),
            libraryId = prefs[Keys.libraryId].orEmpty(),
            libraryName = prefs[Keys.libraryName].orEmpty(),
            theme = prefs[Keys.theme] ?: "dark",
            language = prefs[Keys.language] ?: "system",
            readDirection = when (prefs[Keys.direction]) {
                "rtl" -> ReadDirection.RightToLeft
                else -> ReadDirection.LeftToRight
            },
            fontSize = prefs[Keys.fontSize]?.toFloatOrNull() ?: 18f,
            deviceId = prefs[Keys.deviceId].orEmpty(),
            coversPerShelf = prefs[Keys.coversPerShelf] ?: "3",
            coverQuality = prefs[Keys.coverQuality] ?: "full",
            woodTone = prefs[Keys.woodTone] ?: "oak",
            shelfTitles = prefs[Keys.shelfTitles] ?: true,
            shelfLayout = prefs[Keys.shelfLayout] ?: "grid",
            listCoverSize = prefs[Keys.listCoverSize] ?: "medium",
            tapAction = prefs[Keys.tapAction] ?: "details",
            longPressAction = prefs[Keys.longPressAction] ?: "read",
            readMarks = prefs[Keys.readMarks] ?: true,
        )
    }

    suspend fun saveServer(
        url: String,
        username: String,
        password: String,
        libraryId: String,
        libraryName: String,
    ) {
        context.settingsData.edit { prefs ->
            prefs[Keys.serverUrl] = url.trim()
            prefs[Keys.username] = username.trim()
            prefs[Keys.password] = SecretBox.encrypt(password)
            prefs[Keys.libraryId] = libraryId
            prefs[Keys.libraryName] = libraryName
            if (prefs[Keys.deviceId].isNullOrBlank()) {
                prefs[Keys.deviceId] = UUID.randomUUID().toString().take(8)
            }
        }
    }

    suspend fun ensureDeviceId(): String {
        var id = ""
        context.settingsData.edit { prefs ->
            id = prefs[Keys.deviceId]?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString().take(8)
            prefs[Keys.deviceId] = id
        }
        return id
    }

    suspend fun updateTheme(theme: String) {
        context.settingsData.edit { it[Keys.theme] = theme }
    }

    suspend fun updateLanguage(language: String) {
        context.settingsData.edit { it[Keys.language] = language }
    }

    suspend fun updateDirection(direction: ReadDirection) {
        context.settingsData.edit {
            it[Keys.direction] = if (direction == ReadDirection.RightToLeft) "rtl" else "ltr"
        }
    }

    suspend fun updateFontSize(size: Float) {
        context.settingsData.edit { it[Keys.fontSize] = size.toString() }
    }

    suspend fun updateCoversPerShelf(count: String) {
        context.settingsData.edit { it[Keys.coversPerShelf] = count }
    }

    suspend fun updateCoverQuality(quality: String) {
        context.settingsData.edit { it[Keys.coverQuality] = quality }
    }

    suspend fun updateWoodTone(tone: String) {
        context.settingsData.edit { it[Keys.woodTone] = tone }
    }

    suspend fun updateShelfTitles(show: Boolean) {
        context.settingsData.edit { it[Keys.shelfTitles] = show }
    }

    suspend fun updateShelfLayout(layout: String) {
        context.settingsData.edit { it[Keys.shelfLayout] = layout }
    }

    suspend fun updateListCoverSize(size: String) {
        context.settingsData.edit { it[Keys.listCoverSize] = size }
    }

    suspend fun updateTapAction(action: String) {
        context.settingsData.edit { it[Keys.tapAction] = action }
    }

    suspend fun updateLongPressAction(action: String) {
        context.settingsData.edit { it[Keys.longPressAction] = action }
    }

    suspend fun updateReadMarks(show: Boolean) {
        context.settingsData.edit { it[Keys.readMarks] = show }
    }

    suspend fun disconnect() {
        context.settingsData.edit { prefs ->
            prefs.remove(Keys.serverUrl)
            prefs.remove(Keys.username)
            prefs.remove(Keys.password)
            prefs.remove(Keys.libraryId)
            prefs.remove(Keys.libraryName)
        }
    }
}

internal object SecretBox {
    private const val ALIAS = "stacks-secrets"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }

    fun decrypt(packed: String): String? {
        if (packed.isEmpty()) return ""
        return try {
            val bytes = Base64.decode(packed, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12))
            String(cipher.doFinal(bytes, 12, bytes.size - 12), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }
}



