package nz.mckenzie.stacks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.BuildConfig
import nz.mckenzie.stacks.data.ReadDirection
import nz.mckenzie.stacks.data.Settings
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.ui.components.BackGlyph
import nz.mckenzie.stacks.ui.components.formatBytes
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    cachedCount: Int,
    cachedBytes: Long,
    onBack: () -> Unit,
    onTheme: (String) -> Unit,
    onDirection: (ReadDirection) -> Unit,
    onFontSize: (Float) -> Unit,
    onCoverSize: (String) -> Unit,
    onCoverQuality: (String) -> Unit,
    onShelfLayout: (String) -> Unit,
    onListCoverSize: (String) -> Unit,
    onTapAction: (String) -> Unit,
    onLongPressAction: (String) -> Unit,
    onReadMarks: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onDisconnect: () -> Unit,
) {
    var confirmDisconnect by remember { mutableStateOf(false) }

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
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        SettingsCard("Server") {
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
                    text = "Signed in as ${settings.username}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            TextButton(
                onClick = { confirmDisconnect = true },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Sign out")
            }
        }

        SettingsCard("Reading") {
            Text(
                text = "Page turn",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = settings.readDirection == ReadDirection.LeftToRight,
                    onClick = { onDirection(ReadDirection.LeftToRight) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("Left to right") }
                SegmentedButton(
                    selected = settings.readDirection == ReadDirection.RightToLeft,
                    onClick = { onDirection(ReadDirection.RightToLeft) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("Right to left") }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Text size for books",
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

        SettingsCard("Appearance") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("dark" to "Dark", "light" to "Light", "system" to "System").forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.theme == key,
                        onClick = { onTheme(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    ) { Text(label) }
                }
            }
        }

        SettingsCard("Shelf") {
            Text(
                text = "Layout",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("grid" to "Grid", "list" to "List").forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.shelfLayout == key,
                        onClick = { onShelfLayout(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "List thumbnails",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("small" to "Small", "medium" to "Medium", "large" to "Large").forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.listCoverSize == key,
                        onClick = { onListCoverSize(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Tap a cover",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("details" to "Details", "read" to "Read").forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.tapAction == key,
                        onClick = { onTapAction(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Long press a cover",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("details" to "Details", "read" to "Read").forEachIndexed { index, (key, label) ->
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
                    text = "Read marks on covers",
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
                text = "Cover size",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("small" to "Small", "medium" to "Medium", "large" to "Large").forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.coverSize == key,
                        onClick = { onCoverSize(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Cover quality",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("thumb" to "Thumbnail", "full" to "Full").forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = settings.coverQuality == key,
                        onClick = { onCoverQuality(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    ) { Text(label) }
                }
            }
            Text(
                text = "Thumbnail loads a small image. Full loads the cover Calibre shows for the book.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        SettingsCard("Storage") {
            Text(
                text = if (cachedCount == 0) {
                    "No cached books."
                } else {
                    "$cachedCount cached ${if (cachedCount == 1) "book" else "books"} · ${formatBytes(cachedBytes)}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Books you've read but not kept are cleared from the phone here. Keeping a book is up to you.",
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
                Text("Clear cache")
            }
        }

        SettingsCard("About") {
            Text(
                text = "Stacks ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Reads from the Calibre Content server.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text("Sign out?") },
            text = { Text("Your downloads stay on the phone. You'll need the address and password again to sign back in.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDisconnect = false
                        onDisconnect()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Sign out") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) { Text("Keep me signed in") }
            },
        )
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

/** Kept so a position can seed the settings preview in a later version. */
internal fun StoredPosition.summary(): String =
    if (pages > 0) "Page ${page + 1} of $pages" else "${(percent * 100).toInt()}%"


