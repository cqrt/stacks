package nz.mckenzie.stacks

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import java.util.Locale

/** Follow the phone's language. */
const val LANGUAGE_SYSTEM = "system"

/**
 * A context whose resources come from the chosen language. "system" hands
 * back the context unchanged, so Android picks from the phone's language.
 */
fun localizedContext(base: Context, language: String): Context {
    if (language.isBlank() || language == LANGUAGE_SYSTEM) return base
    return localizedContext(base, base.resources.configuration, language) ?: base
}

/** Built from [baseConfig] so dark mode and screen size keep following the phone. */
fun localizedContext(base: Context, baseConfig: Configuration, language: String): Context? {
    if (language.isBlank() || language == LANGUAGE_SYSTEM) return null
    val locale = Locale.forLanguageTag(language)
    val config = Configuration(baseConfig)
    config.setLocale(locale)
    config.setLocales(LocaleList(locale))
    return base.createConfigurationContext(config)
}

/**
 * Strings for the app's language, outside Compose: the view model's error
 * messages, the image loader and the HTTP client.
 */
class Words(
    private val base: Context,
    private val language: () -> String,
) {
    operator fun invoke(@StringRes id: Int, vararg args: Any): String {
        val context = localizedContext(base, language())
        return if (args.isEmpty()) context.getString(id) else context.getString(id, *args)
    }

    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
        localizedContext(base, language()).resources.getQuantityString(id, count, *args)
}

/**
 * Every language the app can be switched to. Listed alphabetically by the
 * English name; rows show the language's own name with the English name
 * underneath.
 */
data class LanguageOption(val tag: String, val english: String, val endonym: String)

val LANGUAGES: List<LanguageOption> = listOf(
    LanguageOption("am", "Amharic", "አማርኛ"),
    LanguageOption("ar", "Arabic", "العربية"),
    LanguageOption("bn", "Bengali", "বাংলা"),
    LanguageOption("zh-HK", "Cantonese (Traditional)", "廣東話"),
    LanguageOption("fil", "Filipino (Tagalog)", "Filipino"),
    LanguageOption("fr", "French", "Français"),
    LanguageOption("de", "German", "Deutsch"),
    LanguageOption("gu", "Gujarati", "ગુજરાતી"),
    LanguageOption("ha", "Hausa", "Hausa"),
    LanguageOption("hi", "Hindi", "हिन्दी"),
    LanguageOption("id", "Indonesian", "Bahasa Indonesia"),
    LanguageOption("it", "Italian", "Italiano"),
    LanguageOption("ja", "Japanese", "日本語"),
    LanguageOption("jv", "Javanese", "Basa Jawa"),
    LanguageOption("kn", "Kannada", "ಕನ್ನಡ"),
    LanguageOption("ko", "Korean", "한국어"),
    LanguageOption("zh-CN", "Mandarin Chinese (Simplified)", "简体中文"),
    LanguageOption("mr", "Marathi", "मराठी"),
    LanguageOption("fa", "Persian", "فارسی"),
    LanguageOption("pt-BR", "Portuguese (Brazil)", "Português (Brasil)"),
    LanguageOption("pa", "Punjabi", "ਪੰਜਾਬੀ"),
    LanguageOption("ru", "Russian", "Русский"),
    LanguageOption("es", "Spanish", "Español"),
    LanguageOption("sw", "Swahili", "Kiswahili"),
    LanguageOption("ta", "Tamil", "தமிழ்"),
    LanguageOption("te", "Telugu", "తెలుగు"),
    LanguageOption("th", "Thai", "ไทย"),
    LanguageOption("tr", "Turkish", "Türkçe"),
    LanguageOption("ur", "Urdu", "اردو"),
    LanguageOption("vi", "Vietnamese", "Tiếng Việt"),
)
