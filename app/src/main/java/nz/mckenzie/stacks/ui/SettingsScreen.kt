package nz.mckenzie.stacks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.BuildConfig
import nz.mckenzie.stacks.LANGUAGES
import nz.mckenzie.stacks.LANGUAGE_SYSTEM
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.data.ReadDirection
import nz.mckenzie.stacks.data.Settings
import nz.mckenzie.stacks.ui.components.BackGlyph
import nz.mckenzie.stacks.ui.components.ChevronGlyph
import nz.mckenzie.stacks.ui.components.WoodTone
import nz.mckenzie.stacks.ui.components.formatBytes
import nz.mckenzie.stacks.ui.components.formatCount
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    cachedCount: Int,
    cachedBytes: Long,
    onBack: () -> Unit,
    onTheme: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onDirection: (ReadDirection) -> Unit,
    onFontSize: (Float) -> Unit,
    onCoversPerShelf: (String) -> Unit,
    onCoverQuality: (String) -> Unit,
    onWoodTone: (String) -> Unit,
    onShelfTitles: (Boolean) -> Unit,
    onShelfLayout: (String) -> Unit,
    onListCoverSize: (String) -> Unit,
    onTapAction: (String) -> Unit,
    onLongPressAction: (String) -> Unit,
    onReadMarks: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onDisconnect: () -> Unit,
) {
    var confirmDisconnect by remember { mutableStateOf(false) }
    var languageOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { BackGlyph(MaterialTheme.colorScheme.onBackground) }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        SettingsCard(stringResource(R.string.settings_server)) {
            Text(
                text = settings.libraryName.ifBlank { settings.libraryId },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = settings.serverUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (settings.username.isNotBlank()) {
                Text(
                    text = stringResource(R.string.settings_signed_in_as, settings.username),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            TextButton(
                onClick = { confirmDisconnect = true },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.action_sign_out))
            }
        }

        SettingsCard(stringResource(R.string.settings_reading)) {
            Text(
                text = stringResource(R.string.settings_page_turn),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = settings.readDirection == ReadDirection.LeftToRight,
                    onClick = { onDirection(ReadDirection.LeftToRight) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text(stringResource(R.string.settings_left_to_right)) }
                SegmentedButton(
                    selected = settings.readDirection == ReadDirection.RightToLeft,
                    onClick = { onDirection(ReadDirection.RightToLeft) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text(stringResource(R.string.settings_right_to_left)) }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.settings_text_size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = settings.fontSize.roundToInt().toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = settings.fontSize,
                onValueChange = { onFontSize(it) },
                valueRange = 14f..26f,
                steps = 11,
            )
        }

        SettingsCard(stringResource(R.string.settings_appearance)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(
                    "dark" to stringResource(R.string.theme_dark),
                    "light" to stringResource(R.string.theme_light),
                    "system" to stringResource(R.string.theme_system),
                ).forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.theme == key,
                        onClick = { onTheme(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            LanguageRow(settings.language) { languageOpen = true }
        }

        SettingsCard(stringResource(R.string.settings_shelf)) {
            Text(
                text = stringResource(R.string.settings_layout),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(
                    "grid" to stringResource(R.string.layout_grid),
                    "list" to stringResource(R.string.layout_list),
                ).forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.shelfLayout == key,
                        onClick = { onShelfLayout(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.settings_list_thumbnails),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(
                    "small" to stringResource(R.string.size_small),
                    "medium" to stringResource(R.string.size_medium),
                    "large" to stringResource(R.string.size_large),
                ).forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.listCoverSize == key,
                        onClick = { onListCoverSize(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.settings_tap_cover),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(
                    "details" to stringResource(R.string.action_details),
                    "read" to stringResource(R.string.action_read),
                ).forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.tapAction == key,
                        onClick = { onTapAction(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.settings_long_press_cover),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(
                    "details" to stringResource(R.string.action_details),
                    "read" to stringResource(R.string.action_read),
                ).forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.longPressAction == key,
                        onClick = { onLongPressAction(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.settings_read_marks),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.Switch(
                    checked = settings.readMarks,
                    onCheckedChange = onReadMarks,
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.settings_covers_per_shelf),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("2", "3", "4", "5").forEachIndexed { index, key ->
                    SegmentedButton(
                        selected = settings.coversPerShelf == key,
                        onClick = { onCoversPerShelf(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 4),
                    ) { Text(key) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.settings_cover_quality),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(
                    "thumb" to stringResource(R.string.quality_thumbnail),
                    "full" to stringResource(R.string.quality_full),
                ).forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.coverQuality == key,
                        onClick = { onCoverQuality(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    ) { Text(label) }
                }
            }
            Text(
                text = stringResource(R.string.settings_quality_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.settings_wood_tone),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                WoodTone.entries.forEachIndexed { index, tone ->
                    SegmentedButton(
                        selected = settings.woodTone == tone.key,
                        onClick = { onWoodTone(tone.key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = WoodTone.entries.size),
                    ) { Text(stringResource(tone.labelRes)) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.settings_shelf_titles),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.Switch(
                    checked = settings.shelfTitles,
                    onCheckedChange = onShelfTitles,
                )
            }
        }

        SettingsCard(stringResource(R.string.settings_storage)) {
            Text(
                text = if (cachedCount == 0) {
                    stringResource(R.string.storage_none)
                } else {
                    pluralStringResource(
                        R.plurals.storage_cached,
                        cachedCount,
                        formatCount(cachedCount),
                        formatBytes(cachedBytes),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.storage_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onClearCache,
                enabled = cachedCount > 0,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(stringResource(R.string.storage_clear))
            }
        }

        SettingsCard(stringResource(R.string.settings_about)) {
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.about_line),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (languageOpen) {
        LanguageDialog(
            selected = settings.language,
            onDismiss = { languageOpen = false },
            onPick = { tag ->
                languageOpen = false
                onLanguage(tag)
            },
        )
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text(stringResource(R.string.sign_out_title)) },
            text = { Text(stringResource(R.string.sign_out_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDisconnect = false
                        onDisconnect()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.action_sign_out)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) {
                    Text(stringResource(R.string.sign_out_keep))
                }
            },
        )
    }
}

@Composable
private fun LanguageRow(language: String, onClick: () -> Unit) {
    val current = LANGUAGES.firstOrNull { it.tag == language }?.endonym
        ?: stringResource(R.string.language_system)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_language),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = current,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(4.dp))
        ChevronGlyph(MaterialTheme.colorScheme.onSurfaceVariant, pointsLeft = false, size = 18.dp)
    }
}

@Composable
private fun LanguageDialog(
    selected: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp)) {
                item(key = LANGUAGE_SYSTEM) {
                    LanguageChoice(
                        title = stringResource(R.string.language_system),
                        subtitle = null,
                        selected = selected == LANGUAGE_SYSTEM,
                        onClick = { onPick(LANGUAGE_SYSTEM) },
                    )
                }
                items(LANGUAGES, key = { it.tag }) { option ->
                    LanguageChoice(
                        title = option.endonym,
                        subtitle = option.english,
                        selected = selected == option.tag,
                        onClick = { onPick(option.tag) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun LanguageChoice(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.padding(start = 4.dp, top = 6.dp, bottom = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        content()
    }
}
