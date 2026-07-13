package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.QuizSession
import com.example.data.database.MoshiSerializer
import com.example.ui.ApiState
import com.example.ui.StudyViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val activeSession by viewModel.activeQuizSession.collectAsState()
    val activeQuestions by viewModel.activeQuizQuestions.collectAsState()
    val currentIndex by viewModel.currentQuestionIndex.collectAsState()
    val quizComplete by viewModel.quizComplete.collectAsState()
    val quizSessions by viewModel.quizSessions.collectAsState()
    val quizGenState by viewModel.quizGenState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (activeSession != null) activeSession!!.title else "AI Practice Quizzes",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (activeSession != null) {
                        IconButton(onClick = { viewModel.exitQuiz() }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Exit Quiz")
                        }
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                // --- Case 1: Active Quiz taking or Completion Mode ---
                activeSession != null -> {
                    if (quizComplete) {
                        // --- Quiz Finished Summary Screen ---
                        val session = activeSession!!
                        val scorePercentage = if (session.totalQuestions > 0) {
                            (session.score.toFloat() / session.totalQuestions * 100).toInt()
                        } else 0

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                                .testTag("quiz_summary_screen"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (scorePercentage >= 75) Icons.Default.EmojiEvents else Icons.Default.Assessment,
                                contentDescription = "Score Icon",
                                modifier = Modifier.size(80.dp),
                                tint = if (scorePercentage >= 75) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Quiz Completed!",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Topic: ${session.topic}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            Card(
                                modifier = Modifier.fillMaxWidth(0.8f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (scorePercentage >= 75) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)
                                    }
                                ),
                                border = CardDefaults.outlinedCardBorder(enabled = true)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${session.score} / ${session.totalQuestions}",
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (scorePercentage >= 75) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "Correct Answers ($scorePercentage%)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Custom study buddy feedback
                            Text(
                                text = when {
                                    scorePercentage == 100 -> "Perfect Score! You've completely mastered this study material. Brilliant work!"
                                    scorePercentage >= 75 -> "Great job! You have a solid grasp of this topic. Review flashcards to lock in that last bit!"
                                    else -> "Keep studying! We've saved your wrong answers to customize a personalized revision list on the Dashboard."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(32.dp))

                            Button(
                                onClick = { viewModel.exitQuiz() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("exit_quiz_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Back to Quizzes")
                            }
                        }
                    } else if (currentIndex in activeQuestions.indices) {
                        // --- Active Question Screen ---
                        val questionData = activeQuestions[currentIndex]
                        val isAnswered = questionData.selectedIndex != null

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                                .testTag("quiz_question_layout"),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Progress & Score tracker
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Question ${currentIndex + 1} of ${activeQuestions.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Topic: ${activeSession!!.topic}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (currentIndex + 1).toFloat() / activeQuestions.size },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Question box
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = questionData.question,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(20.dp),
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Options List
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                            ) {
                                questionData.options.forEachIndexed { index, option ->
                                    val isSelected = questionData.selectedIndex == index
                                    val isCorrectAnswer = questionData.correctIndex == index

                                    // Determine the styling based on whether the question has been answered
                                    val containerColor = when {
                                        isAnswered && isCorrectAnswer -> Color(0xFFE8F5E9) // Green for correct answer
                                        isAnswered && isSelected && !isCorrectAnswer -> Color(0xFFFFEBEE) // Red for selected wrong answer
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer // Blue highlight during selection (if we had state before locking, but here we answer instantly)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    }

                                    val borderStrokeColor = when {
                                        isAnswered && isCorrectAnswer -> Color(0xFF2E7D32)
                                        isAnswered && isSelected && !isCorrectAnswer -> Color(0xFFC62828)
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> Color.Transparent
                                    }

                                    Card(
                                        onClick = {
                                            if (!isAnswered) {
                                                viewModel.answerQuizQuestion(index)
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_option_$index"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = containerColor),
                                        border = if (borderStrokeColor != Color.Transparent) {
                                            androidx.compose.foundation.BorderStroke(2.dp, borderStrokeColor)
                                        } else null
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = option,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )

                                            // Show validation checkmarks
                                            if (isAnswered) {
                                                if (isCorrectAnswer) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "Correct",
                                                        tint = Color(0xFF2E7D32)
                                                    )
                                                } else if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Cancel,
                                                        contentDescription = "Incorrect",
                                                        tint = Color(0xFFC62828)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Next Action button
                            Button(
                                onClick = { viewModel.nextQuizQuestion() },
                                enabled = isAnswered,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("quiz_next_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (currentIndex < activeQuestions.size - 1) "Next Question" else "Finish & Submit"
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(imageVector = Icons.Default.ArrowForward, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                // --- Case 2: Empty State ---
                quizSessions.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Quiz,
                            contentDescription = "No quizzes",
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No practice quizzes yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "To test your knowledge, scan a study note or textbook in the 'Notes' tab first, then tap 'Generate Quiz' to let Gemini build customized questions!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // --- Case 3: List Past Quizzes ---
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Take quizzes to measure understanding. Any score under 75% triggers a Weak Topic warning on the Dashboard!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        items(quizSessions) { session ->
                            val scorePercentage = if (session.totalQuestions > 0) {
                                (session.score.toFloat() / session.totalQuestions * 100).toInt()
                            } else 0

                            val formattedDate = remember(session.timestamp) {
                                SimpleDateFormat("MMM dd, yyyy • h:mm a", Locale.getDefault()).format(Date(session.timestamp))
                            }

                            Card(
                                onClick = { viewModel.startQuiz(session) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_history_item"),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E2E6))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.topic,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = formattedDate,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    // Score bubble
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (scorePercentage >= 75) {
                                                Color(0xFFE8F5E9)
                                            } else {
                                                Color(0xFFFFEBEE)
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = "${session.score}/${session.totalQuestions}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (scorePercentage >= 75) Color(0xFF2E7D32) else Color(0xFFC62828),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Global Quiz Generating Loader
            if (quizGenState is ApiState.Loading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Gemini is building your practice quiz...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "This dynamically extracts central concepts and designs active multiple-choice practice questions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
