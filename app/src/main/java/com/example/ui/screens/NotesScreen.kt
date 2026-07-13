package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.Note
import com.example.ui.ApiState
import com.example.ui.StudyViewModel

// Educational Presets for Quick Testing
val TextbookPresets = listOf(
    TextbookPreset(
        title = "Photosynthesis & Cell Energy",
        topic = "Biology",
        text = """
            Photosynthesis is the biological process by which autotrophic organisms, such as green plants, algae, and cyanobacteria, convert light energy into chemical energy. This chemical energy is stored in the form of organic compounds like glucose.
            
            The general chemical equation for photosynthesis is:
            6CO2 + 6H2O + Light Energy -> C6H12O6 + 6O2
            
            The reaction occurs in the chloroplasts, specialized organelles containing green pigments called chlorophyll. Photosynthesis is split into two primary phases:
            1. Light-Dependent Reactions: Occur in the thylakoid membranes, where solar energy is absorbed to split water (photolysis), generating ATP, NADPH, and releasing oxygen gas as a byproduct.
            2. Light-Independent Reactions (Calvin Cycle): Occur in the stroma of the chloroplast. Here, ATP and NADPH generated in the light phase are utilized to fix carbon dioxide into three-carbon sugars (G3P), which are later synthesized into glucose.
            
            Key limiting factors of photosynthesis include light intensity, carbon dioxide concentration, and ambient temperature.
        """.trimIndent()
    ),
    TextbookPreset(
        title = "Newton's Laws of Motion",
        topic = "Physics",
        text = """
            Sir Isaac Newton formulated three fundamental laws of motion that describe the relationship between a physical body and the forces acting upon it, forming the foundation of classical mechanics.
            
            1. First Law of Motion (Law of Inertia): An object at rest remains at rest, and an object in motion continues in motion with a constant velocity in a straight line, unless acted upon by a net external force. Inertia is a measure of an object's resistance to change in its state of motion.
            
            2. Second Law of Motion (Force and Acceleration): The acceleration of an object is directly proportional to the net force acting on it and inversely proportional to its mass.
            Mathematically expressed as: F = ma (Force = Mass x Acceleration). The SI unit of force is the Newton (N).
            
            3. Third Law of Motion (Action and Reaction): For every action, there is an equal and opposite reaction. This means that forces always occur in matched pairs; when object A exerts a force on object B, object B simultaneously exerts an equal and opposite force on object A.
        """.trimIndent()
    ),
    TextbookPreset(
        title = "The Fall of the Roman Empire",
        topic = "History",
        text = """
            The collapse of the Western Roman Empire in 476 AD was not a single isolated event, but a complex process resulting from centuries of internal decline and external pressures.
            
            Major contributing factors included:
            1. Barbarian Invasions: Heavy migrations and military incursions by Germanic tribes (such as Goths, Vandals, and Huns) repeatedly breached Roman borders, culminating in the sacking of Rome and the deposition of Emperor Romulus Augustulus.
            2. Economic Instability: High inflation, heavy taxation, trade deficits, and a reliance on slave labor weakened the empire's financial core.
            3. Military Weakness: Rome struggled to recruit enough soldiers, relying heavily on foreign mercenaries who lacked loyalty to the state.
            4. Political Corruption and Instability: Frequent civil wars for imperial succession, corrupt provincial leadership, and administrative division (into Western and Eastern Empires) crippled government cohesion.
            
            While the Western Empire fell, the Eastern Roman Empire survived as the Byzantine Empire for another thousand years, preserving Roman legal and cultural traditions.
        """.trimIndent()
    ),
    TextbookPreset(
        title = "The Rise of Artificial Intelligence",
        topic = "Computer Science",
        text = """
            Artificial Intelligence (AI) refers to the simulation of human intelligence in machines that are programmed to think, reason, and learn like humans. The field of AI has undergone major transformations since its inception in the 1950s.
            
            Core branches of modern AI include:
            1. Machine Learning (ML): A subset of AI focused on building systems that learn and improve from experience without being explicitly programmed. It relies heavily on algorithms and statistics.
            2. Deep Learning: A specialized subfield of ML inspired by the structure and function of the human brain's neural networks. Deep neural networks use multiple layers to progressively extract higher-level features from raw input data.
            3. Natural Language Processing (NLP): The ability of computers to understand, interpret, and manipulate human language. It powers applications like translation, sentiment analysis, and conversational assistants.
            
            The rise of Large Language Models (LLMs) trained on vast datasets has catalyzed a paradigm shift, enabling AI to perform complex text generation, reasoning, and programming tasks.
        """.trimIndent()
    )
)

data class TextbookPreset(
    val title: String,
    val topic: String,
    val text: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    viewModel: StudyViewModel,
    onNavigateToTab: (Int) -> Unit, // 2 for Flashcards, 3 for Quiz
    modifier: Modifier = Modifier
) {
    val notes by viewModel.notes.collectAsState()
    val scanState by viewModel.scanState.collectAsState()
    val flashcardGenState by viewModel.flashcardGenState.collectAsState()
    val quizGenState by viewModel.quizGenState.collectAsState()

    var selectedNote by remember { mutableStateOf<Note?>(null) }
    var isScanningActive by remember { mutableStateOf(false) }
    var rawTextToScan by remember { mutableStateOf("") }
    var selectedPresetIndex by remember { mutableStateOf<Int?>(null) }

    // If scanning is successful, reset states and show the new note
    LaunchedEffect(scanState) {
        if (scanState is ApiState.Success) {
            val newNote = (scanState as ApiState.Success<Note>).data
            selectedNote = newNote
            isScanningActive = false
            rawTextToScan = ""
            selectedPresetIndex = null
            viewModel.resetScanState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedNote != null) selectedNote!!.title else "Scanned Notes",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (selectedNote != null) {
                        IconButton(onClick = { selectedNote = null }) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    if (selectedNote != null) {
                        IconButton(
                            onClick = {
                                viewModel.deleteNote(selectedNote!!)
                                selectedNote = null
                            }
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Note")
                        }
                    } else if (!isScanningActive) {
                        Button(
                            onClick = { isScanningActive = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Scan/Add")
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
                // --- Case 1: Scanning Overlay Mode ---
                isScanningActive -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .testTag("scan_overlay_screen")
                    ) {
                        Text(
                            text = "Scan or Input Study Material",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pasted text or select a textbook preset to simulate scanning textbooks in real-time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Horizontally scrollable Textbook Presets
                        Text(
                            text = "Try a Textbook Preset:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ScrollablePresetRow(
                            presets = TextbookPresets,
                            selectedIndex = selectedPresetIndex,
                            onSelectPreset = { index ->
                                selectedPresetIndex = index
                                rawTextToScan = TextbookPresets[index].text
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Raw Text Input Box
                        OutlinedTextField(
                            value = rawTextToScan,
                            onValueChange = {
                                rawTextToScan = it
                                selectedPresetIndex = null
                            },
                            label = { Text("Study notes or textbook content") },
                            placeholder = { Text("Paste textbook paragraphs, lecture notes, or study guidelines here...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("raw_text_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isScanningActive = false
                                    rawTextToScan = ""
                                    selectedPresetIndex = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = {
                                    if (rawTextToScan.isNotBlank()) {
                                        viewModel.scanNotes(imageUriBase64 = null, rawText = rawTextToScan)
                                    }
                                },
                                enabled = rawTextToScan.isNotBlank() && scanState !is ApiState.Loading,
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(48.dp)
                                    .testTag("scan_submit_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (scanState is ApiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI Scan Material")
                                }
                            }
                        }
                    }
                }

                // --- Case 2: Selected Note Details Screen ---
                selectedNote != null -> {
                    val note = selectedNote!!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .testTag("note_details_screen"),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        // Topic Chip
                        item {
                            AssistChip(
                                onClick = {},
                                label = { Text(note.topic) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }

                        // Concise Summary Card
                        if (!note.summary.isNullOrBlank()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "AI Summary",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = note.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Action Panel (Generate Quiz / Flashcards)
                        item {
                            Text(
                                text = "AI Study Tools",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Create Flashcards Button
                                Card(
                                    onClick = {
                                        viewModel.generateFlashcardsForNote(note)
                                        onNavigateToTab(2) // Flashcards tab
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(100.dp)
                                        .testTag("generate_flashcards_card"),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Style,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "Create Flashcards",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Create Quiz Button
                                Card(
                                    onClick = {
                                        viewModel.generateQuizForNote(note)
                                        onNavigateToTab(3) // Quiz tab
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(100.dp)
                                        .testTag("generate_quiz_card"),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Quiz,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                        Text(
                                            text = "Generate Quiz",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Full Scanned Study Material Content
                        item {
                            Text(
                                text = "Scanned Study Content",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.2f
                                )
                            }
                        }
                    }
                }

                // --- Case 3: Display List of Notes ---
                notes.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryBooks,
                            contentDescription = "No Notes",
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No study notes found",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Scan or type textbook passages to generate notes, active summaries, flashcards, and quizzes dynamically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { isScanningActive = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("scan_first_note_button")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scan Your First textbook")
                        }
                    }
                }

                else -> {
                    // List of existing notes
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(notes) { note ->
                            NoteCardItem(
                                note = note,
                                onClick = { selectedNote = note }
                            )
                        }
                    }
                }
            }

            // Global Scanning/Generating Loader (Floating over screen)
            if (scanState is ApiState.Loading) {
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
                                text = "Gemini is analyzing your study materials...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "This scans your textbooks, parses concepts, creates summaries, and pre-categorizes topics.",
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

@Composable
fun NoteCardItem(
    note: Note,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E2E6))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.topic,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Scanned",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = note.summary ?: note.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ScrollablePresetRow(
    presets: List<TextbookPreset>,
    selectedIndex: Int?,
    onSelectPreset: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEachIndexed { index, preset ->
            val isSelected = selectedIndex == index
            FilterChip(
                selected = isSelected,
                onClick = { onSelectPreset(index) },
                label = { Text(preset.title) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    }
}
