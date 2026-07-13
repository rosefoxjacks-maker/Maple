package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val topic: String, // e.g., "Biology", "History"
    val summary: String? = null,
    val hasImage: Boolean = false,
    val imagePath: String? = null, // Store local URI if scanned from gallery/camera
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val noteId: Int? = null,
    val topic: String,
    val question: String,
    val answer: String,
    val isMastered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_sessions")
data class QuizSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val noteId: Int? = null,
    val title: String,
    val topic: String,
    val totalQuestions: Int,
    val score: Int,
    val questionsJson: String, // Moshi-serialized list of QuizQuestionData
    val timestamp: Long = System.currentTimeMillis()
)

// Simple data class for the serialized list in QuizSession
data class QuizQuestionData(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val selectedIndex: Int? = null
)
