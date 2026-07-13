package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiApiManager
import com.example.data.database.AppDatabase
import com.example.data.database.Flashcard
import com.example.data.database.MoshiSerializer
import com.example.data.database.Note
import com.example.data.database.QuizQuestionData
import com.example.data.database.QuizSession
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeakTopicData(
    val weakTopics: List<String> = emptyList(),
    val missedQuestionsSample: List<String> = emptyList(),
    val topicScores: Map<String, Int> = emptyMap()
)

sealed interface ApiState<out T> {
    object Idle : ApiState<Nothing>
    object Loading : ApiState<Nothing>
    data class Success<out T>(val data: T) : ApiState<T>
    data class Error(val message: String) : ApiState<Nothing>
}

class StudyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: StudyRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = StudyRepository(database.studyDao())
    }

    // --- State Observables ---
    val notes: StateFlow<List<Note>> = repository.allNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val flashcards: StateFlow<List<Flashcard>> = repository.allFlashcards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizSessions: StateFlow<List<QuizSession>> = repository.allQuizSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dynamic Tracking of Weak Topics based on historical performance
    val weakTopicsState: StateFlow<WeakTopicData> = repository.allQuizSessions
        .map { sessions ->
            val topicStats = mutableMapOf<String, Pair<Int, Int>>() // Topic -> Pair(CorrectAnswers, TotalAnswers)
            val missedQuestions = mutableListOf<String>()

            for (session in sessions) {
                val questions = MoshiSerializer.fromJson(session.questionsJson)
                val currentStats = topicStats.getOrDefault(session.topic, Pair(0, 0))
                var correct = currentStats.first
                var total = currentStats.second

                for (q in questions) {
                    total++
                    if (q.selectedIndex == q.correctIndex) {
                        correct++
                    } else {
                        val correctAns = q.options.getOrNull(q.correctIndex) ?: ""
                        missedQuestions.add("Topic '${session.topic}': Q: ${q.question} (Correct: $correctAns, Selected: ${q.options.getOrNull(q.selectedIndex ?: -1) ?: "None"})")
                    }
                }
                topicStats[session.topic] = Pair(correct, total)
            }

            // Identify Weak Topics: Topics with average scores < 75%
            val weak = topicStats.filter { (_, stats) ->
                val total = stats.second
                if (total > 0) {
                    val score = (stats.first.toFloat() / total) * 100
                    score < 75
                } else {
                    false
                }
            }.keys.toList()

            WeakTopicData(
                weakTopics = weak,
                missedQuestionsSample = missedQuestions.take(15),
                topicScores = topicStats.mapValues { (_, stats) ->
                    if (stats.second > 0) (stats.first.toFloat() / stats.second * 100).toInt() else 100
                }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeakTopicData())

    // --- Action/Operation States ---
    private val _scanState = MutableStateFlow<ApiState<Note>>(ApiState.Idle)
    val scanState: StateFlow<ApiState<Note>> = _scanState.asStateFlow()

    private val _flashcardGenState = MutableStateFlow<ApiState<List<Flashcard>>>(ApiState.Idle)
    val flashcardGenState: StateFlow<ApiState<List<Flashcard>>> = _flashcardGenState.asStateFlow()

    private val _quizGenState = MutableStateFlow<ApiState<QuizSession>>(ApiState.Idle)
    val quizGenState: StateFlow<ApiState<QuizSession>> = _quizGenState.asStateFlow()

    private val _revisionState = MutableStateFlow<ApiState<List<Flashcard>>>(ApiState.Idle)
    val revisionState: StateFlow<ApiState<List<Flashcard>>> = _revisionState.asStateFlow()

    // --- Active Practice States ---
    private val _activeQuizSession = MutableStateFlow<QuizSession?>(null)
    val activeQuizSession: StateFlow<QuizSession?> = _activeQuizSession.asStateFlow()

    private val _activeQuizQuestions = MutableStateFlow<List<QuizQuestionData>>(emptyList())
    val activeQuizQuestions: StateFlow<List<QuizQuestionData>> = _activeQuizQuestions.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _quizComplete = MutableStateFlow(false)
    val quizComplete: StateFlow<Boolean> = _quizComplete.asStateFlow()

    // --- Operations ---

    fun resetScanState() {
        _scanState.value = ApiState.Idle
    }

    fun resetQuizGenState() {
        _quizGenState.value = ApiState.Idle
    }

    fun resetFlashcardGenState() {
        _flashcardGenState.value = ApiState.Idle
    }

    fun resetRevisionState() {
        _revisionState.value = ApiState.Idle
    }

    // 1. Scan textbook page or notes using Gemini Vision / Text
    fun scanNotes(imageUriBase64: String?, rawText: String?) {
        viewModelScope.launch {
            _scanState.value = ApiState.Loading
            val result = GeminiApiManager.scanNote(imageUriBase64, rawText)
            if (result != null) {
                val newNote = Note(
                    title = result.title,
                    topic = result.topic,
                    content = result.content,
                    summary = result.summary,
                    hasImage = imageUriBase64 != null
                )
                val insertedId = repository.insertNote(newNote)
                val finalNote = newNote.copy(id = insertedId.toInt())
                _scanState.value = ApiState.Success(finalNote)
            } else {
                _scanState.value = ApiState.Error("Failed to analyze study material. Please check your network or try again.")
            }
        }
    }

    // 2. Generate flashcards for a specific note using Gemini
    fun generateFlashcardsForNote(note: Note) {
        viewModelScope.launch {
            _flashcardGenState.value = ApiState.Loading
            val cardsParsed = GeminiApiManager.generateFlashcards(note.content, note.topic)
            if (cardsParsed.isNotEmpty()) {
                val dbCards = cardsParsed.map {
                    Flashcard(
                        noteId = note.id,
                        topic = note.topic,
                        question = it.question,
                        answer = it.answer
                    )
                }
                repository.insertFlashcards(dbCards)
                _flashcardGenState.value = ApiState.Success(dbCards)
            } else {
                _flashcardGenState.value = ApiState.Error("Failed to generate flashcards. Please try again.")
            }
        }
    }

    // 3. Generate a dynamic quiz for a specific note using Gemini
    fun generateQuizForNote(note: Note) {
        viewModelScope.launch {
            _quizGenState.value = ApiState.Loading
            val questionsParsed = GeminiApiManager.generateQuiz(note.content, note.topic)
            if (questionsParsed.isNotEmpty()) {
                val quizQuestions = questionsParsed.map {
                    QuizQuestionData(
                        question = it.question,
                        options = it.options,
                        correctIndex = it.correctIndex
                    )
                }
                val questionsJson = MoshiSerializer.toJson(quizQuestions)
                val newSession = QuizSession(
                    noteId = note.id,
                    title = "Quiz: ${note.title}",
                    topic = note.topic,
                    totalQuestions = quizQuestions.size,
                    score = 0,
                    questionsJson = questionsJson
                )
                val insertedId = repository.insertQuizSession(newSession)
                val finalSession = newSession.copy(id = insertedId.toInt())
                
                // Set up active quiz
                startQuiz(finalSession)
                _quizGenState.value = ApiState.Success(finalSession)
            } else {
                _quizGenState.value = ApiState.Error("Failed to generate quiz questions. Please try again.")
            }
        }
    }

    // 4. Generate personalized revision based on weak performance
    fun generatePersonalizedRevisionDeck() {
        val weakData = weakTopicsState.value
        if (weakData.weakTopics.isEmpty()) {
            _revisionState.value = ApiState.Error("Great job! You don't have any weak topics right now. Take quizzes first to discover weaknesses.")
            return
        }

        viewModelScope.launch {
            _revisionState.value = ApiState.Loading
            val cardsParsed = GeminiApiManager.generatePersonalizedRevision(
                weakTopicsList = weakData.weakTopics,
                sampleQuestions = weakData.missedQuestionsSample
            )
            if (cardsParsed.isNotEmpty()) {
                val dbCards = cardsParsed.map {
                    Flashcard(
                        noteId = null,
                        topic = "Personalized Revision: ${weakData.weakTopics.firstOrNull() ?: "General"}",
                        question = it.question,
                        answer = it.answer
                    )
                }
                // Save these review cards so student can practice them!
                repository.insertFlashcards(dbCards)
                _revisionState.value = ApiState.Success(dbCards)
            } else {
                _revisionState.value = ApiState.Error("Failed to generate revision material. Please try again.")
            }
        }
    }

    // --- Quiz Practice Flow Methods ---

    fun startQuiz(session: QuizSession) {
        _activeQuizSession.value = session
        _activeQuizQuestions.value = MoshiSerializer.fromJson(session.questionsJson)
        _currentQuestionIndex.value = 0
        _quizComplete.value = false
    }

    fun answerQuizQuestion(selectedOptionIndex: Int) {
        val questions = _activeQuizQuestions.value.toMutableList()
        val currentIndex = _currentQuestionIndex.value
        if (currentIndex in questions.indices) {
            questions[currentIndex] = questions[currentIndex].copy(selectedIndex = selectedOptionIndex)
            _activeQuizQuestions.value = questions
        }
    }

    fun nextQuizQuestion() {
        val currentIndex = _currentQuestionIndex.value
        if (currentIndex < _activeQuizQuestions.value.size - 1) {
            _currentQuestionIndex.value = currentIndex + 1
        } else {
            // End of quiz, submit and calculate final score!
            submitQuizResults()
        }
    }

    private fun submitQuizResults() {
        val session = _activeQuizSession.value ?: return
        val questions = _activeQuizQuestions.value
        var score = 0
        for (q in questions) {
            if (q.selectedIndex == q.correctIndex) {
                score++
            }
        }

        val updatedSession = session.copy(
            score = score,
            questionsJson = MoshiSerializer.toJson(questions)
        )

        viewModelScope.launch {
            repository.insertQuizSession(updatedSession)
            _activeQuizSession.value = updatedSession
            _quizComplete.value = true
        }
    }

    fun exitQuiz() {
        _activeQuizSession.value = null
        _activeQuizQuestions.value = emptyList()
        _currentQuestionIndex.value = 0
        _quizComplete.value = false
    }

    // --- Database Operations ---

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun toggleFlashcardMastered(flashcard: Flashcard) {
        viewModelScope.launch {
            repository.updateFlashcard(flashcard.copy(isMastered = !flashcard.isMastered))
        }
    }

    fun deleteFlashcard(flashcard: Flashcard) {
        viewModelScope.launch {
            repository.deleteFlashcard(flashcard)
        }
    }
}
