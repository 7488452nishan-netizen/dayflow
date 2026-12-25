package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Note
import com.example.domain.model.NoteCategory
import com.example.domain.model.NoteFormatUtil
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoteCard
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.viewmodel.DayFlowUiState

@Composable
fun NotepadScreen(
    uiState: DayFlowUiState,
    onBack: (() -> Unit)? = null,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategoryFilter: (NoteCategory?) -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (Note) -> Unit,
    onTogglePin: (Note) -> Unit,
    onDeleteNote: (Note) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isGridView by rememberSaveable { mutableStateOf(false) }

    val pinnedNotes = remember(uiState.filteredNotes) {
        uiState.filteredNotes.filter { it.isPinned }
    }
    val otherNotes = remember(uiState.filteredNotes) {
        uiState.filteredNotes.filterNot { it.isPinned }
    }

    fun copyNote(note: Note) {
        val text = listOf(note.title.trim(), note.content.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
        if (text.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("DayFlow Note", text))
        Toast.makeText(context, "Note copied", Toast.LENGTH_SHORT).show()
    }

    fun shareNote(note: Note) {
        val text = listOf(note.title.trim(), note.content.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
        if (text.isBlank()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, note.displayTitle())
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share note"))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("notepad_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (uiState.allNotes.isEmpty()) {
                                "Your personal offline notepad"
                            } else {
                                "${uiState.allNotes.size} note${if (uiState.allNotes.size == 1) "" else "s"} saved on device"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.testTag("notepad_layout_toggle")
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                            contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddNote,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("notepad_new_note_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }
        }

        // Search Box
        item {
            OutlinedTextField(
                value = uiState.noteSearchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search your notes...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = if (uiState.noteSearchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notepad_search_input")
            )
        }

        // Category Filter Row (calm editorial borders)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.noteCategoryFilter == null,
                    onClick = { onSelectCategoryFilter(null) },
                    label = { Text("All (${uiState.allNotes.size})") },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = uiState.noteCategoryFilter == null,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("notepad_filter_all")
                )
                NoteCategory.entries.forEach { cat ->
                    val selected = uiState.noteCategoryFilter == cat
                    val count = uiState.allNotes.count { it.category == cat }
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategoryFilter(if (selected) null else cat) },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon(),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(if (count > 0) "${cat.label} ($count)" else cat.label) },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("notepad_filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

        if (uiState.filteredNotes.isEmpty()) {
            item {
                val hasActiveFilter = uiState.noteSearchQuery.isNotBlank() || uiState.noteCategoryFilter != null
                EmptyStateCard(
                    title = if (hasActiveFilter) "No matching notes" else "Your notepad is ready",
                    subtitle = if (hasActiveFilter) {
                        "Try clearing your search or category filter to see all notes."
                    } else {
                        "Jot down ideas, meeting notes, checklists, or journal entries — everything stays private on your device."
                    },
                    actionLabel = if (hasActiveFilter) "Clear Filters" else "Write a Note",
                    onActionClick = if (hasActiveFilter) {
                        {
                            onSearchQueryChange("")
                            onSelectCategoryFilter(null)
                        }
                    } else {
                        onAddNote
                    }
                )
            }
        } else {
            if (pinnedNotes.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Pinned (${pinnedNotes.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (isGridView) {
                    items(pinnedNotes.chunked(2), key = { row -> "pin_${row.joinToString { it.id }}" }) { rowNotes ->
                        NoteGridRow(
                            notes = rowNotes,
                            onEdit = onEditNote,
                            onTogglePin = onTogglePin,
                            onCopy = ::copyNote,
                            onShare = ::shareNote,
                            onDelete = onDeleteNote
                        )
                    }
                } else {
                    items(pinnedNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onEdit = { onEditNote(note) },
                            onTogglePin = { onTogglePin(note) },
                            onDelete = { onDeleteNote(note) }
                        )
                    }
                }
            }

            if (otherNotes.isNotEmpty()) {
                if (pinnedNotes.isNotEmpty()) {
                    item {
                        Text(
                            text = "All Notes (${otherNotes.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                if (isGridView) {
                    items(otherNotes.chunked(2), key = { row -> "note_${row.joinToString { it.id }}" }) { rowNotes ->
                        NoteGridRow(
                            notes = rowNotes,
                            onEdit = onEditNote,
                            onTogglePin = onTogglePin,
                            onCopy = ::copyNote,
                            onShare = ::shareNote,
                            onDelete = onDeleteNote
                        )
                    }
                } else {
                    items(otherNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onEdit = { onEditNote(note) },
                            onTogglePin = { onTogglePin(note) },
                            onDelete = { onDeleteNote(note) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}

@Composable
private fun NoteGridRow(
    notes: List<Note>,
    onEdit: (Note) -> Unit,
    onTogglePin: (Note) -> Unit,
    onCopy: (Note) -> Unit,
    onShare: (Note) -> Unit,
    onDelete: (Note) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        notes.forEach { note ->
            NoteGridCard(
                note = note,
                onEdit = { onEdit(note) },
                onTogglePin = { onTogglePin(note) },
                onCopy = { onCopy(note) },
                onShare = { onShare(note) },
                onDelete = { onDelete(note) },
                modifier = Modifier.weight(1f)
            )
        }
        if (notes.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NoteGridCard(
    note: Note,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = note.category.accentColor()
    Card(
        modifier = modifier
            .clickable(onClick = onEdit)
            .testTag("note_grid_card_${note.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (note.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = catColor,
                    maxLines = 1
                )
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("note_grid_pin_${note.id}")
                ) {
                    Icon(
                        imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                        tint = if (note.isPinned) catColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = note.displayTitle(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )

            if (note.content.isNotBlank()) {
                Text(
                    text = note.content.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = NoteFormatUtil.formatUpdatedTimestamp(note.updatedAtMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
