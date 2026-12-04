package nz.mckenzie.stacks.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nz.mckenzie.stacks.data.calibre.CategoryItem
import nz.mckenzie.stacks.data.calibre.CategoryKind
import nz.mckenzie.stacks.ui.components.BackGlyph
import nz.mckenzie.stacks.ui.components.ChevronGlyph

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    initial: ShelfFilters,
    onDismiss: () -> Unit,
    onApply: (ShelfFilters) -> Unit,
    loadCategory: suspend (CategoryKind) -> List<CategoryItem>,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initial) { mutableStateOf(initial) }
    var picker by remember { mutableStateOf<CategoryKind?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        if (picker == null) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
                Text(
                    text = "Filters",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Read",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReadFilter.entries.forEach { option ->
                        FilterChip(
                            selected = draft.read == option,
                            onClick = { draft = draft.copy(read = option) },
                            label = { Text(option.label) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            border = null,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilterRow("Author", draft.author) { picker = CategoryKind.Authors }
                FilterRow("Tag", draft.tag) { picker = CategoryKind.Tags }
                FilterRow("Publisher", draft.publisher) { picker = CategoryKind.Publishers }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { draft = ShelfFilters() },
                        enabled = !draft.isEmpty,
                    ) { Text("Clear all") }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { onApply(draft) },
                        shape = RoundedCornerShape(999.dp),
                    ) { Text("Show books") }
                }
            }
        } else {
            val kind = picker!!
            CategoryPicker(
                kind = kind,
                selected = when (kind) {
                    CategoryKind.Authors -> draft.author
                    CategoryKind.Tags -> draft.tag
                    CategoryKind.Publishers -> draft.publisher
                },
                load = loadCategory,
                onBack = { picker = null },
                onPick = { name ->
                    draft = when (kind) {
                        CategoryKind.Authors -> draft.copy(author = name)
                        CategoryKind.Tags -> draft.copy(tag = name)
                        CategoryKind.Publishers -> draft.copy(publisher = name)
                    }
                    picker = null
                },
            )
        }
    }
}

@Composable
private fun FilterRow(label: String, value: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(96.dp),
        )
        Text(
            text = value ?: "Any",
            style = MaterialTheme.typography.bodyMedium,
            color = if (value == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ChevronGlyph(MaterialTheme.colorScheme.onSurfaceVariant, pointsLeft = false, size = 20.dp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPicker(
    kind: CategoryKind,
    selected: String?,
    load: suspend (CategoryKind) -> List<CategoryItem>,
    onBack: () -> Unit,
    onPick: (String?) -> Unit,
) {
    var items by remember(kind) { mutableStateOf<List<CategoryItem>?>(null) }
    var query by remember(kind) { mutableStateOf("") }

    LaunchedEffect(kind) {
        items = load(kind)
    }

    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                BackGlyph(MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = kind.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Search") },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        val loaded = items
        if (loaded == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            val shown = loaded.filter { it.name.searchable().contains(query.trim().searchable()) }
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                item {
                    PickRow(
                        name = "Any",
                        count = 0,
                        selected = selected == null,
                        onClick = { onPick(null) },
                    )
                }
                items(shown, key = { it.name }) { item ->
                    PickRow(
                        name = item.name,
                        count = item.count,
                        selected = item.name == selected,
                        onClick = { onPick(item.name) },
                    )
                }
                if (shown.isEmpty()) {
                    item {
                        Text(
                            text = "Nothing matched that.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickRow(name: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Case and accent folding, so "neil" finds "Neil Gaiman". */
private fun String.searchable(): String = lowercase().trim()

