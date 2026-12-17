package nz.mckenzie.stacks.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.data.DownloadRecord
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.ui.components.BackGlyph
import nz.mckenzie.stacks.ui.components.GearGlyph
import nz.mckenzie.stacks.ui.components.BookCover
import nz.mckenzie.stacks.ui.components.formatBytes
import nz.mckenzie.stacks.ui.components.formatPercent
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

@Composable
fun DetailScreen(
    book: Book,
    images: Images,
    position: StoredPosition?,
    download: DownloadRecord?,
    saving: Boolean,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onRead: () -> Unit,
    onKeep: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                ),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopStart),
            ) {
                BackGlyph(MaterialTheme.colorScheme.onBackground)
            }
            IconButton(
                onClick = onSettings,
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopEnd),
            ) {
                GearGlyph(MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BookCover(
                    path = book.coverPath ?: book.thumbnailPath,
                    title = book.title,
                    images = images,
                    corner = 10.dp,
                    targetWidth = 640,
                    modifier = Modifier
                        .width(148.dp)
                        .aspectRatio(2f / 3f)
                        .shadow(18.dp, RoundedCornerShape(10.dp), clip = false),
                )
            }
        }

        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = book.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (book.authors.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = book.authorLine,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            book.seriesLine?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (book.tags.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    book.tags.take(3).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRead,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        stringResource(
                            if (position != null && position.percent > 0.004f) {
                                R.string.detail_continue
                            } else {
                                R.string.action_read
                            },
                        ),
                    )
                }
                if (download?.saved == true) {
                    OutlinedButton(
                        onClick = onRemove,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(stringResource(R.string.detail_remove_download))
                    }
                } else {
                    OutlinedButton(
                        onClick = onKeep,
                        enabled = !saving,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            stringResource(if (saving) R.string.detail_saving else R.string.detail_keep_offline),
                        )
                    }
                }
            }

            if (position != null && position.percent > 0.004f) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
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
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (position.pages > 0) {
                            stringResource(R.string.page_of, position.page + 1, position.pages)
                        } else {
                            formatPercent(position.percent)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
            DetailRow(stringResource(R.string.detail_format), book.formats.joinToString(", ") { it.uppercase() })
            book.pageCount?.let { DetailRow(stringResource(R.string.detail_pages), it.toString()) }
            book.sizeBytes?.let { DetailRow(stringResource(R.string.detail_size), formatBytes(it)) }
            book.addedAt?.let { raw -> shortDate(raw, currentLocale())?.let { DetailRow(stringResource(R.string.detail_added), it) } }

            book.summary?.takeIf { it.isNotBlank() }?.let { html ->
                Spacer(Modifier.height(26.dp))
                Text(
                    text = stringResource(R.string.detail_about),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = plainText(html),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(90.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun shortDate(iso: String, locale: java.util.Locale): String? = runCatching {
    val parsed = OffsetDateTime.parse(iso)
    parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
}.getOrNull()

private fun plainText(html: String): String =
    android.text.Html.fromHtml(html, android.text.Html.FROM_HTML_MODE_LEGACY)
        .toString()
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()


