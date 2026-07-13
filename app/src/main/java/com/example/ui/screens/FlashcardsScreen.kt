package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.database.Flashcard
import com.example.ui.StudyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsScreen(
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val flashcards by viewModel.flashcards.collectAsState()

    var selectedTopic by remember { mutableStateOf<String?>(null) }
    var currentCardIndex by remember { mutableStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    // Group flashcards by topic
    val topicsMap = remember(flashcards) {
        flashcards.groupBy { it.topic }
    }

    val activeCards = selectedTopic?.let { topicsMap[it] ?: emptyList() } ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = if (selectedTopic != null) "Topic: $selectedTopic" else "Study Flashcards")
                },
                navigationIcon = {
                    if (selectedTopic != null) {
                        IconButton(onClick = {
                            selectedTopic = null
                            currentCardIndex = 0
                            isFlipped = false
                        }) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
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
                // --- Case 1: Studying Active Deck ---
                selectedTopic != null && activeCards.isNotEmpty() -> {
                    if (currentCardIndex < activeCards.size) {
                        val card = activeCards[currentCardIndex]

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                                .testTag("flashcard_study_layout"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Progress bar
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LinearProgressIndicator(
                                    progress = { (currentCardIndex + 1).toFloat() / activeCards.size },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Card ${currentCardIndex + 1} of ${activeCards.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Interactive Flipping Card
                            Card(
                                onClick = { isFlipped = !isFlipped },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(vertical = 12.dp)
                                    .testTag("flashcard_item"),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isFlipped) {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                    }
                                ),
                                border = CardDefaults.outlinedCardBorder(enabled = true)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFlipped) Icons.Default.CheckCircle else Icons.Default.Help,
                                        contentDescription = null,
                                        tint = if (isFlipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(48.dp)
                                    )

                                    Spacer(modifier = Modifier.height(24.dp))

                                    Text(
                                        text = if (isFlipped) "ANSWER" else "QUESTION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFlipped) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = if (isFlipped) card.answer else card.question,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(24.dp))

                                    Text(
                                        text = "Tap Card to Flip",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Feedback Action Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Still Learning Button (Red/Neutral)
                                OutlinedButton(
                                    onClick = {
                                        isFlipped = false
                                        if (currentCardIndex < activeCards.size - 1) {
                                            currentCardIndex++
                                        } else {
                                            currentCardIndex = activeCards.size // Complete deck
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Still Learning")
                                }

                                // Mastered Button (Green/Active)
                                Button(
                                    onClick = {
                                        viewModel.toggleFlashcardMastered(card)
                                        isFlipped = false
                                        if (currentCardIndex < activeCards.size - 1) {
                                            currentCardIndex++
                                        } else {
                                            currentCardIndex = activeCards.size // Complete deck
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(52.dp)
                                        .testTag("mastered_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Got It! Mastered")
                                }
                            }
                        }
                    } else {
                        // --- Deck Completion Screen ---
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SentimentVerySatisfied,
                                contentDescription = "Celebration",
                                modifier = Modifier.size(80.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Deck Completed!",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Fantastic job reviewing your study deck! Consistent active recall is key to forming long-term memories.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(32.dp))
                            Button(
                                onClick = {
                                    currentCardIndex = 0
                                    isFlipped = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Review Again")
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    selectedTopic = null
                                    currentCardIndex = 0
                                    isFlipped = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Back to Topics")
                            }
                        }
                    }
                }

                // --- Case 2: Empty State ---
                flashcards.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Style,
                            contentDescription = "No cards",
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No flashcards generated",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "To study flashcards, scan a study note or textbook in the 'Notes' tab first, then tap 'Create Flashcards'!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // --- Case 3: List Decks by Topic ---
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(topicsMap.keys.toList()) { topic ->
                            val cards = topicsMap[topic] ?: emptyList()
                            val masteredCount = cards.count { it.isMastered }

                            Card(
                                onClick = {
                                    selectedTopic = topic
                                    currentCardIndex = 0
                                    isFlipped = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("topic_deck_item_$topic"),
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
                                            text = topic,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${cards.size} flashcards • $masteredCount mastered",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        // Simple mastery indicator bar
                                        val percentage = if (cards.isNotEmpty()) masteredCount.toFloat() / cards.size else 0f
                                        LinearProgressIndicator(
                                            progress = { percentage },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = if (percentage == 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Start practice",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(20.dp))
                                            .padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
