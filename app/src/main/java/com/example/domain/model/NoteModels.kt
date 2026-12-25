package com.example.domain.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NoteCategory(val label: String) {
    GENERAL("General"),
    IDEAS("Ideas"),
    MEETING("Meeting"),
    STUDY("Study"),
    JOURNAL("Journal"),
    CHECKLIST("List")
}

data class Note(
    val id: String,
    val title: String,
    val content: String,
    val category: NoteCategory = NoteCategory.GENERAL,
    val isPinned: Boolean = false,
    val userId: String = "local_user",
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun wordCount(): Int {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).size
    }

    fun displayTitle(): String {
        val cleanTitle = title.trim()
        if (cleanTitle.isNotEmpty()) return cleanTitle
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        return firstLine?.take(48) ?: "Untitled Note"
    }
}

object NoteFormatUtil {
    fun formatUpdatedTimestamp(millis: Long): String {
        return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
    }
}
