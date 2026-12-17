package nz.mckenzie.stacks.ui

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import nz.mckenzie.stacks.localizedContext

/**
 * Gives everything inside it the resources of the chosen language, and flips
 * the layout for right-to-left languages. "system" leaves Android to decide.
 */
@Composable
fun LocalizedContent(language: String, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val localized = remember(base, baseConfig, language) {
        localizedContext(base, baseConfig, language)
    }
    if (localized == null) {
        content()
        return
    }
    val config = localized.resources.configuration
    val direction = if (config.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides config,
        LocalResources provides localized.resources,
        LocalLayoutDirection provides direction,
        content = content,
    )
}
