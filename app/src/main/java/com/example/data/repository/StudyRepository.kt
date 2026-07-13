package com.example.data.repository

import com.example.data.database.Flashcard
import com.example.data.database.Note
import com.example.data.database.QuizSession
import com.example.data.database.StudyDao
import kotlinx.coroutines.flow.Flow

class StudyRepository(private val studyDao: StudyDao) {
    // Notes
    val allNotes: Flow<List<Note>> = studyDao.getAllNotes()

    fun getNoteById(id: Int): Flow<Note?> = studyDao.getNoteById(id)

    suspend fun insertNote(note: Note): Long = studyDao.insertNote(note)

    suspend fun updateNote(note: Note) = studyDao.updateNote(note)

    suspend fun deleteNote(note: Note) = studyDao.deleteNote(note)

    // Flashcards
    val allFlashcards: Flow<List<Flashcard>> = studyDao.getAllFlashcards()

    fun getFlashcardsForNote(noteId: Int): Flow<List<Flashcard>> = studyDao.getFlashcardsForNote(noteId)

    fun getFlashcardsByTopic(topic: String): Flow<List<Flashcard>> = studyDao.getFlashcardsByTopic(topic)

    suspend fun insertFlashcard(flashcard: Flashcard): Long = studyDao.insertFlashcard(flashcard)

    suspend fun insertFlashcards(flashcards: List<Flashcard>) = studyDao.insertFlashcards(flashcards)

    suspend fun updateFlashcard(flashcard: Flashcard) = studyDao.updateFlashcard(flashcard)

    suspend fun deleteFlashcard(flashcard: Flashcard) = studyDao.deleteFlashcard(flashcard)

    // Quiz Sessions
    val allQuizSessions: Flow<List<QuizSession>> = studyDao.getAllQuizSessions()

    fun getQuizSessionsForNote(noteId: Int): Flow<List<QuizSession>> = studyDao.getQuizSessionsForNote(noteId)

    fun getQuizSessionsByTopic(topic: String): Flow<List<QuizSession>> = studyDao.getQuizSessionsByTopic(topic)

    suspend fun insertQuizSession(session: QuizSession): Long = studyDao.insertQuizSession(session)
}
