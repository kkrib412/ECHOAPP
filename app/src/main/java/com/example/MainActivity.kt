package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.Screen
import com.example.ui.screens.KeeperDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RecordingScreen
import com.example.ui.screens.StorytellerHomeScreen
import com.example.ui.screens.StoryDetailScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    
    // Core MVVM View Model
    private val viewModel: MainViewModel by viewModels {
        val app = application as FamilyArchiveApplication
        MainViewModelFactory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Edge-to-Edge full bleed layout support
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                // Read central reactive states
                val activeScreen by viewModel.activeScreen.collectAsState()
                val selectedStory by viewModel.selectedStory.collectAsState()
                val userRole by viewModel.currentUserRole.collectAsState()

                // State holders for guided question parameters during recording session
                var activePromptId by remember { mutableStateOf<String?>(null) }
                var activePromptText by remember { mutableStateOf<String?>(null) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Main Screen Router
                    when (activeScreen) {
                        is Screen.Onboarding -> {
                            OnboardingScreen(viewModel = viewModel)
                        }
                        is Screen.StorytellerHome -> {
                            StorytellerHomeScreen(
                                viewModel = viewModel,
                                onNavigateToRecord = { promptId, questionText ->
                                    activePromptId = promptId
                                    activePromptText = questionText
                                    viewModel.navigateTo(Screen.Recording)
                                }
                            )
                        }
                        is Screen.KeeperDashboard -> {
                            KeeperDashboardScreen(viewModel = viewModel)
                        }
                        is Screen.Recording -> {
                            RecordingScreen(
                                viewModel = viewModel,
                                promptId = activePromptId,
                                questionText = activePromptText,
                                onBack = {
                                    activePromptId = null
                                    activePromptText = null
                                    
                                    // Navigate back to correct home dashboard based on user role
                                    if (userRole == "STORYTELLER") {
                                        viewModel.navigateTo(Screen.StorytellerHome)
                                    } else {
                                        viewModel.navigateTo(Screen.KeeperDashboard)
                                    }
                                }
                            )
                        }
                    }

                    // AUDIO PLAYBACK OVERLAY (Accessible from any Feed or Card click)
                    selectedStory?.let { story ->
                        StoryDetailScreen(
                            story = story,
                            viewModel = viewModel,
                            onClose = {
                                viewModel.selectStory(null)
                            }
                        )
                    }
                }
            }
        }
    }
}
