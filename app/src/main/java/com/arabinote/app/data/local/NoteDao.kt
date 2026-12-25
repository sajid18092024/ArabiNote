package com.arabinote.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.arabinote.app.data.model.ClassNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM class_notes ORDER BY createdAt DESC")
    fun observeAllNotes(): Flow<List<ClassNoteEntity>>

    @Query("SELECT * FROM class_notes WHERE title LIKE '%' || :query || '%' OR topic LIKE '%' || :query || '%' OR noteContentJson LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchNotes(query: String): Flow<List<ClassNoteEntity>>

    @Query("SELECT * FROM class_notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Long): ClassNoteEntity?

    @Query("SELECT * FROM class_notes WHERE id = :id LIMIT 1")
    fun observeNoteById(id: Long): Flow<ClassNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: ClassNoteEntity): Long

    @Update
    suspend fun updateNote(note: ClassNoteEntity)

    @Delete
    suspend fun deleteNote(note: ClassNoteEntity)

    @Query("DELETE FROM class_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
