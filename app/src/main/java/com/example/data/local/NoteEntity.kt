package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Note
import com.example.domain.model.NoteCategory
import com.example.domain.model.SyncState

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val category: String,
    val isPinned: Boolean,
    val userId: String,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): Note = Note(
        id = id,
        title = title,
        content = content,
        category = runCatching { NoteCategory.valueOf(category) }.getOrDefault(NoteCategory.GENERAL),
        isPinned = isPinned,
        userId = userId,
        syncState = runCatching { SyncState.valueOf(syncState) }.getOrDefault(SyncState.LOCAL_ONLY),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(note: Note): NoteEntity = NoteEntity(
            id = note.id,
            title = note.title,
            content = note.content,
            category = note.category.name,
            isPinned = note.isPinned,
            userId = note.userId,
            syncState = note.syncState.name,
            createdAtMillis = note.createdAtMillis,
            updatedAtMillis = note.updatedAtMillis
        )
    }
}
