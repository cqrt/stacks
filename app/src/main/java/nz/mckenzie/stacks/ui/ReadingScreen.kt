package nz.mckenzie.stacks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.data.DownloadRecord
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.key
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.ui.components.BookCover
import nz.mckenzie.stacks.ui.components.SettingsButton
import nz.mckenzie.stacks.ui.components.TrashGlyph
import nz.mckenzie.stacks.ui.components.formatBytes
import nz.mckenzie.stacks.ui.components.formatPercent

@Composable
fun ReadingScreen(
    positions: List<StoredPosition>,
    images: Images,
    onContinue: (StoredPosition) -> Unit,
    onSettings: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Reading",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            SettingsButton(onClick = onSettings)
        }
        Text(
            text = if (positions.isEmpty()) "Books you start show up here." else "Pick up where you left off.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 12.dp),
        )
        if (positions.isEmpty()) {
            EmptyShelf(
                title = "Nothing open yet.",
                body = "Open a comic from the shelf and it will wait for you here.",
            )
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(positions, key = { "${it.bookId}:${it.format}" }) { position ->
                    ReadingRow(position, images) { onContinue(position) }
                }
            }
        }
    }
}

@Composable
private fun ReadingRow(position: StoredPosition, images: Images, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(
            path = position.thumbPath,
            title = position.title,
            images = images,
            corner = 8.dp,
            modifier = Modifier
                .width(52.dp)
                .aspectRatio(2f / 3f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = position.title.ifBlank { "Untitled" },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (position.author.isNotBlank()) {
                Text(
                    text = position.author,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(position.percent.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (position.pages > 0) {
                    "Page ${position.page + 1} of ${position.pages} · ${formatPercent(position.percent)}"
                } else {
                    formatPercent(position.percent)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SavedScreen(
    downloads: List<DownloadRecord>,
    images: Images,
    onOpen: (Int) -> Unit,
    onRemove: (DownloadRecord) -> Unit,
    onSettings: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Saved",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            SettingsButton(onClick = onSettings)
        }
        Text(
            text = if (downloads.isEmpty()) "Keep books on the phone for reading with no signal." else
                "${downloads.size} kept for offline reading.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 12.dp),
        )
        if (downloads.isEmpty()) {
            EmptyShelf(
                title = "Nothing kept yet.",
                body = "Open a book and tap Keep offline. It stays put until you remove it.",
            )
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(downloads, key = { it.key }) { record ->
                    SavedRow(record, images, onOpen = { onOpen(record.bookId) }, onRemove = { onRemove(record) })
                }
            }
        }
    }
}

@Composable
private fun SavedRow(
    record: DownloadRecord,
    images: Images,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(
            path = record.thumbPath,
            title = record.title,
            images = images,
            corner = 8.dp,
            modifier = Modifier
                .width(52.dp)
                .aspectRatio(2f / 3f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = record.title.ifBlank { "Untitled" },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${record.format.uppercase()} · ${formatBytes(record.bytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onRemove)
                .padding(10.dp),
        ) {
            TrashGlyph(MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}




