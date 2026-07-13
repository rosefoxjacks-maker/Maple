package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.StudyViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.RevisionScreen
import com.example.ui.theme.MyApplicationTheme

enum class StudyScreen {
    Dashboard, Notes, Flashcards, Quizzes, Revision
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: StudyViewModel = viewModel()
                var currentScreen by remember { mutableStateOf(StudyScreen.Dashboard) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // Only show bottom navigation on main tabs
                        if (currentScreen != StudyScreen.Revision) {
                            NavigationBar(modifier = Modifier.testTag("bottom_nav")) {
                                NavigationBarItem(
                                    selected = currentScreen == StudyScreen.Dashboard,
                                    onClick = { currentScreen = StudyScreen.Dashboard },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentScreen == StudyScreen.Dashboard) Icons.Default.Dashboard else Icons.Outlined.Dashboard,
                                            contentDescription = "Dashboard"
                                        )
                                    },
                                    label = { Text("Dashboard") },
                                    modifier = Modifier.testTag("nav_dashboard")
                                )

                                NavigationBarItem(
                                    selected = currentScreen == StudyScreen.Notes,
                                    onClick = { currentScreen = StudyScreen.Notes },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentScreen == StudyScreen.Notes) Icons.Default.MenuBook else Icons.Outlined.MenuBook,
                                            contentDescription = "Notes"
                                        )
                                    },
                                    label = { Text("Notes") },
                                    modifier = Modifier.testTag("nav_notes")
                                )

                                NavigationBarItem(
                                    selected = currentScreen == StudyScreen.Flashcards,
                                    onClick = { currentScreen = StudyScreen.Flashcards },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentScreen == StudyScreen.Flashcards) Icons.Default.Style else Icons.Outlined.Style,
                                            contentDescription = "Cards"
                                        )
                                    },
                                    label = { Text("Cards") },
                                    modifier = Modifier.testTag("nav_flashcards")
                                )

                                NavigationBarItem(
                                    selected = currentScreen == StudyScreen.Quizzes,
                                    onClick = { currentScreen = StudyScreen.Quizzes },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentScreen == StudyScreen.Quizzes) Icons.Default.Quiz else Icons.Outlined.Quiz,
                                            contentDescription = "Quizzes"
                                        )
                                    },
                                    label = { Text("Quizzes") },
                                    modifier = Modifier.testTag("nav_quizzes")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (currentScreen) {
                            StudyScreen.Dashboard -> {
                                DashboardScreen(
                                    viewModel = viewModel,
                                    onNavigateToTab = { tabIndex ->
                                        currentScreen = when (tabIndex) {
                                            1 -> StudyScreen.Notes
                                            2 -> StudyScreen.Flashcards
                                            3 -> StudyScreen.Quizzes
                                            else -> StudyScreen.Dashboard
                                        }
                                    },
                                    onNavigateToRevision = {
                                        currentScreen = StudyScreen.Revision
                                    }
                                )
                            }
                            StudyScreen.Notes -> {
                                NotesScreen(
                                    viewModel = viewModel,
                                    onNavigateToTab = { tabIndex ->
                                        currentScreen = when (tabIndex) {
                                            2 -> StudyScreen.Flashcards
                                            3 -> StudyScreen.Quizzes
                                            else -> StudyScreen.Notes
                                        }
                                    }
                                )
                            }
                            StudyScreen.Flashcards -> {
                                FlashcardsScreen(viewModel = viewModel)
                            }
                            StudyScreen.Quizzes -> {
                                QuizScreen(viewModel = viewModel)
                            }
                            StudyScreen.Revision -> {
                                RevisionScreen(
                                    viewModel = viewModel,
                                    onBackToDashboard = {
                                        viewModel.resetRevisionState()
                                        currentScreen = StudyScreen.Dashboard
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
