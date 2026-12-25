package com.example.data.repository

import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.domain.model.Note
import com.example.domain.model.NoteCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class NoteRepository(
    private val noteDao: NoteDao
) {
    val allNotes: Flow<List<Note>> = noteDao.observeAllNotes().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun getAllNotesOneShot(): List<Note> =
        noteDao.getAllNotesOneShot().map { it.toDomain() }

    suspend fun upsertNote(note: Note) {
        val now = System.currentTimeMillis()
        val finalNote = note.copy(
            title = note.title.trim(),
            content = note.content.trimEnd(),
            updatedAtMillis = now
        )
        noteDao.insertNote(NoteEntity.fromDomain(finalNote))
    }

    suspend fun createNote(
        title: String,
        content: String,
        category: NoteCategory = NoteCategory.GENERAL,
        isPinned: Boolean = false
    ): Note {
        val now = System.currentTimeMillis()
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            content = content.trimEnd(),
            category = category,
            isPinned = isPinned,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        noteDao.insertNote(NoteEntity.fromDomain(note))
        return note
    }

    suspend fun togglePin(note: Note) {
        val updated = note.copy(
            isPinned = !note.isPinned,
            updatedAtMillis = System.currentTimeMillis()
        )
        noteDao.updateNote(NoteEntity.fromDomain(updated))
    }

    suspend fun deleteNote(noteId: String) {
        noteDao.deleteNoteById(noteId)
    }

    suspend fun replaceAllNotes(notes: List<Note>) {
        noteDao.replaceAllNotes(notes.map { NoteEntity.fromDomain(it) })
    }

    suspend fun mergeNotes(notes: List<Note>): Int {
        if (notes.isEmpty()) return 0
        val existingIds = noteDao.getAllNotesOneShot().map { it.id }.toSet()
        val toInsert = notes.filter { it.id !in existingIds }
        if (toInsert.isNotEmpty()) {
            noteDao.insertNotes(toInsert.map { NoteEntity.fromDomain(it) })
        }
        return toInsert.size
    }

    fun filterNotes(
        notes: List<Note>,
        query: String,
        categoryFilter: NoteCategory?
    ): List<Note> {
        val cleanQuery = query.trim()
        return notes.filter { note ->
            val matchesCategory = categoryFilter == null || note.category == categoryFilter
            val matchesQuery = cleanQuery.isEmpty() ||
                note.title.contains(cleanQuery, ignoreCase = true) ||
                note.content.contains(cleanQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAtMillis })
    }
}
