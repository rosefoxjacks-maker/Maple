package com.example.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // --- Note Queries ---
    @Query("SELECT * FROM notes ORDER BY timestamp DESC")
    fun getAllNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteById(id: Int): Flow<Note?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note): Long

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    // --- Flashcard Queries ---
    @Query("SELECT * FROM flashcards ORDER BY createdAt DESC")
    fun getAllFlashcards(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE noteId = :noteId ORDER BY createdAt DESC")
    fun getFlashcardsForNote(noteId: Int): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE topic = :topic ORDER BY createdAt DESC")
    fun getFlashcardsByTopic(topic: String): Flow<List<Flashcard>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(flashcard: Flashcard): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(flashcards: List<Flashcard>)

    @Update
    suspend fun updateFlashcard(flashcard: Flashcard)

    @Delete
    suspend fun deleteFlashcard(flashcard: Flashcard)

    // --- Quiz Session Queries ---
    @Query("SELECT * FROM quiz_sessions ORDER BY timestamp DESC")
    fun getAllQuizSessions(): Flow<List<QuizSession>>

    @Query("SELECT * FROM quiz_sessions WHERE noteId = :noteId ORDER BY timestamp DESC")
    fun getQuizSessionsForNote(noteId: Int): Flow<List<QuizSession>>

    @Query("SELECT * FROM quiz_sessions WHERE topic = :topic ORDER BY timestamp DESC")
    fun getQuizSessionsByTopic(topic: String): Flow<List<QuizSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizSession(session: QuizSession): Long
}
