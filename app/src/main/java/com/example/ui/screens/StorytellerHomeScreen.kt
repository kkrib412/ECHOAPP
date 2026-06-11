package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Prompt
import com.example.data.local.Story
import com.example.data.local.FamilyTreeRelative
import com.example.ui.MainViewModel
import com.example.ui.Screen
import com.example.ui.theme.*
import java.util.*

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun StorytellerHomeScreen(viewModel: MainViewModel, onNavigateToRecord: (promptId: String?, questionText: String?) -> Unit) {
    val context = LocalContext.current
    val currentVault by viewModel.currentVault.collectAsState()
    val storytellerName by viewModel.currentUserName.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val allPrompts by viewModel.unansweredPrompts.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val filteredStories by viewModel.filteredStories.collectAsState()
    val filteredRelatives by viewModel.filteredRelatives.collectAsState()
    var selectedRelative by remember { mutableStateOf<FamilyTreeRelative?>(null) }

    // Setup TTS Engine
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var isTtsReady by remember { mutableStateOf(false) }
    var spokenPromptId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(context) {
        val speech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true
            }
        }
        speech.language = Locale.US
        // Slow down slightly for clear elderly comprehension
        speech.setSpeechRate(0.82f)
        speech.setPitch(0.95f)
        tts = speech

        onDispose {
            speech.stop()
            speech.shutdown()
        }
    }

    // Capture the primary prompt
    val featuredPrompt = allPrompts.firstOrNull() ?: Prompt(
        id = "p_default",
        category = "Lessons & Wisdom",
        questionText = "What is the single most important piece of wisdom you wish to pass to your grandchildren?"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = WarmOffWhite
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Welcome Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GOOD MORNING,",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            fontSize = 11.sp,
                            color = MediumWarmBrown
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = storytellerName ?: "Storyteller",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Bold,
                            fontSize = 38.sp,
                            lineHeight = 44.sp,
                            color = NearBlackWarm
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Preserving memories for ${currentVault?.name ?: "Family Vault"}",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 13.sp,
                            color = MediumWarmBrown
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("exit_vault_button")
                            .clickable { viewModel.leaveVault() }
                            .border(BorderStroke(2.dp, WalnutBrown), CircleShape)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(AgedParchment),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ExitToApp,
                            contentDescription = "Leave Vault",
                            tint = WalnutBrown,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // UNIVERSAL ARCHIVE SEARCH BAR
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text("Search by name, year, keyword...", fontSize = 16.sp, color = MediumWarmBrown.copy(0.6f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = WalnutBrown) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear Search", tint = WalnutBrown)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WalnutBrown,
                        unfocusedBorderColor = WalnutBrown.copy(0.3f),
                        focusedContainerColor = AgedParchment.copy(0.3f),
                        unfocusedContainerColor = AgedParchment.copy(0.3f),
                        focusedLabelColor = WalnutBrown,
                        cursorColor = WalnutBrown
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("universal_search_input")
                )
            }

            if (searchQuery.isNotBlank()) {
                // SECTION: UNIFIED SEARCH RESULTS
                item {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Text(
                            text = "SEARCH RESULTS FOR",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            color = MediumWarmBrown
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "\"$searchQuery\"",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = NearBlackWarm
                        )
                    }
                }

                // MATCHING RELATIVES
                if (filteredRelatives.isNotEmpty()) {
                    item {
                        Text(
                            text = "Matching Relatives (${filteredRelatives.size})",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = WalnutBrown,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    item {
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            items(filteredRelatives) { relative ->
                                RelativeNodeView(relative = relative, onClick = { selectedRelative = relative })
                            }
                        }
                    }
                }

                // MATCHING STORIES
                if (filteredStories.isNotEmpty()) {
                    item {
                        Text(
                            text = "Matching Saved Memories (${filteredStories.size})",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = WalnutBrown,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    items(filteredStories) { story ->
                        StorytellerVoiceCard(
                            story = story,
                            viewModel = viewModel,
                            onClick = { viewModel.selectStory(story) }
                        )
                    }
                }

                // EMPTY RESULT STATE
                if (filteredRelatives.isEmpty() && filteredStories.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No matches found.",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 18.sp,
                                    color = MediumWarmBrown
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Try searching for a different name, a decade (e.g. 1970s), or words like 'Lessons' or 'Wisdom'.",
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                    color = MediumWarmBrown.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            } else {
                // SECTION: FAMILY TREE QUICK LINK
                item {
                    var showTreeDialog by remember { mutableStateOf(false) }
                    val relatives by viewModel.relatives.collectAsState()
                    val stories by viewModel.stories.collectAsState()
                    
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTreeDialog = true }
                            .testTag("storyteller_family_tree_card"),
                        colors = CardDefaults.cardColors(containerColor = AgedParchment),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(WalnutBrown),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountTree,
                                        contentDescription = "Family Tree",
                                        tint = WarmOffWhite,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = "Your Family Tree",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = NearBlackWarm
                                    )
                                    Text(
                                        text = "Explore relatives & recorded memories",
                                        fontSize = 12.sp,
                                        color = MediumWarmBrown
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Expand",
                                tint = WalnutBrown
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (showTreeDialog) {
                        AlertDialog(
                            onDismissRequest = { showTreeDialog = false },
                            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WarmOffWhite)
                                .padding(WindowInsets.statusBars.asPaddingValues()),
                            content = {
                                Scaffold(
                                    containerColor = WarmOffWhite,
                                    topBar = {
                                        @OptIn(ExperimentalMaterial3Api::class)
                                        CenterAlignedTopAppBar(
                                            title = { Text("Family Tree Connection", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
                                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = WarmOffWhite),
                                            navigationIcon = {
                                                IconButton(onClick = { showTreeDialog = false }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = NearBlackWarm)
                                                }
                                            }
                                        )
                                    }
                                ) { pad ->
                                    Box(modifier = Modifier
                                        .fillMaxSize()
                                        .padding(pad)) {
                                        FamilyTreeTab(relatives = relatives, stories = stories, viewModel = viewModel)
                                    }
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    var showRecipesDialog by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRecipesDialog = true }
                            .testTag("storyteller_recipes_card"),
                        colors = CardDefaults.cardColors(containerColor = AgedParchment),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(WalnutBrown),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestaurantMenu,
                                        contentDescription = "Recipes Station",
                                        tint = WarmOffWhite,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = "The Family Cookery",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = NearBlackWarm
                                    )
                                    Text(
                                        text = "Share recipes & record cooking secrets",
                                        fontSize = 12.sp,
                                        color = MediumWarmBrown
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Expand",
                                tint = WalnutBrown
                            )
                        }
                    }

                    if (showRecipesDialog) {
                        AlertDialog(
                            onDismissRequest = { showRecipesDialog = false },
                            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                            modifier = Modifier
                                        .fillMaxSize()
                                        .background(WarmOffWhite)
                                        .padding(WindowInsets.statusBars.asPaddingValues()),
                            content = {
                                Scaffold(
                                    containerColor = WarmOffWhite,
                                    topBar = {
                                        @OptIn(ExperimentalMaterial3Api::class)
                                        CenterAlignedTopAppBar(
                                            title = { Text("Family Heirloom Recipes", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
                                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = WarmOffWhite),
                                            navigationIcon = {
                                                IconButton(onClick = { showRecipesDialog = false }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = NearBlackWarm)
                                                }
                                            }
                                        )
                                    }
                                ) { pad ->
                                    Box(modifier = Modifier
                                        .fillMaxSize()
                                        .padding(pad)) {
                                        RecipesTab(viewModel = viewModel)
                                    }
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    var showHeirloomDialog by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showHeirloomDialog = true }
                            .testTag("storyteller_heirloom_card"),
                        colors = CardDefaults.cardColors(containerColor = AgedParchment),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(WalnutBrown),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Preserve Heirlooms",
                                        tint = WarmOffWhite,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = "Preserve Family Heirlooms",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = NearBlackWarm
                                    )
                                    Text(
                                        text = "Capture Photos & Record Memory Stories",
                                        fontSize = 12.sp,
                                        color = MediumWarmBrown
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Expand",
                                tint = WalnutBrown
                            )
                        }
                    }

                    if (showHeirloomDialog) {
                        HeirloomPreservationDialog(
                            viewModel = viewModel,
                            onDismiss = { showHeirloomDialog = false }
                        )
                    }
                }

                // SECTION 1: PROMPT OF THE WEEK (Editorial Style card matching HTML exactly)
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("featured_prompt_card"),
                        colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(alpha = 0.40f)),
                        shape = RoundedCornerShape(32.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.20f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            // Category Label with Pulsing Red Dot matching HTML
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(DeepRecordingRed)
                                    )
                                    Text(
                                        text = featuredPrompt.category.uppercase(Locale.getDefault()),
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.5.sp,
                                        fontSize = 11.sp,
                                        color = MediumWarmBrown
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Prompt Question Text in large elegant serif display font matching HTML
                            Text(
                                text = "\"${featuredPrompt.questionText}\"",
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                lineHeight = 32.sp,
                                color = NearBlackWarm
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // TTS READ ALOUD BUTTON Matching HTML styled button
                                Button(
                                    onClick = {
                                        if (isTtsReady && tts != null) {
                                            spokenPromptId = if (spokenPromptId == featuredPrompt.id) {
                                                tts?.stop()
                                                null
                                            } else {
                                                tts?.speak(
                                                    featuredPrompt.questionText,
                                                    TextToSpeech.QUEUE_FLUSH,
                                                    null,
                                                    null
                                                )
                                                featuredPrompt.id
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.6f)),
                                    border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.10f)),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.testTag("prompt_speakers_tts"),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val isSpeaking = spokenPromptId == featuredPrompt.id
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "Read prompt aloud",
                                            tint = if (isSpeaking) DeepRecordingRed else WalnutBrown,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isSpeaking) "Stop" else "Listen",
                                            fontFamily = FontFamily.SansSerif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = WalnutBrown
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                // Action button to record
                                Button(
                                    onClick = {
                                        onNavigateToRecord(featuredPrompt.id, featuredPrompt.questionText)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.testTag("answer_prompt_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = null,
                                            tint = WarmOffWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Answer",
                                            fontFamily = FontFamily.SansSerif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = WarmOffWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Storyteller custom Gemini AI Spark card
                item {
                    var storytellerTopic by remember { mutableStateOf("") }
                    var hasGenerated by remember { mutableStateOf(false) }
                    var generatedResult by remember { mutableStateOf("") }
                    val isGeneratingPrompt by viewModel.isGeneratingInterviewPrompt.collectAsState()

                    Card(
                        colors = CardDefaults.cardColors(containerColor = AgedParchment),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth().testTag("storyteller_gemini_card")
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Gemini AI",
                                    tint = WalnutBrown,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "GEMINI STORY SPARK",
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = WalnutBrown,
                                    letterSpacing = 1.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "What would you like to speak about?",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = NearBlackWarm
                            )
                            Text(
                                text = "Give Gemini a simple topic (e.g. 'the snowstorm of 1978' or 'my first job'), and we will write a personal prompt to guide your memory recording.",
                                fontSize = 12.sp,
                                color = MediumWarmBrown,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = storytellerTopic,
                                onValueChange = { 
                                    storytellerTopic = it 
                                    hasGenerated = false
                                },
                                modifier = Modifier.fillMaxWidth().testTag("storyteller_gemini_topic_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = WalnutBrown,
                                    cursorColor = WalnutBrown
                                ),
                                placeholder = { Text("e.g. Learning to drive, dating your grandfather, favorite childhood home...", fontSize = 13.sp) },
                                shape = RoundedCornerShape(12.dp)
                            )
                            
                            if (hasGenerated && generatedResult.isNotBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Column(
                                    modifier = Modifier
                                        .background(WarmOffWhite.copy(0.7f), RoundedCornerShape(12.dp))
                                        .border(BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.15f)), RoundedCornerShape(12.dp))
                                        .padding(16.dp)
                                        .fillMaxWidth()
                                ) {
                                    Text(
                                        text = "YOUR SPOKEN AI PROMPT",
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = WalnutBrown,
                                        letterSpacing = 1.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "\"$generatedResult\"",
                                        fontFamily = FontFamily.Serif,
                                        fontStyle = FontStyle.Italic,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = NearBlackWarm,
                                        lineHeight = 20.sp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            onNavigateToRecord(null, generatedResult)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.align(Alignment.End).testTag("record_sparked_prompt_btn")
                                    ) {
                                        Icon(Icons.Default.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Record Story Now", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    if (storytellerTopic.isNotBlank()) {
                                        viewModel.generateInterviewPrompt(storytellerTopic, "Personal Memoir") { result ->
                                            generatedResult = result
                                            hasGenerated = true
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                enabled = storytellerTopic.isNotBlank() && !isGeneratingPrompt,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("storyteller_gemini_generate_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isGeneratingPrompt) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Writing prompt...", color = Color.White)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generate Custom Prompt Cue", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // SECTION 2: VOICE-FIRST CENTRAL RECORDING BUTTON (Pulsing halo aesthetic)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            // Outer halo ring backdrops
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .border(BorderStroke(1.dp, DeepRecordingRed.copy(alpha = 0.08f)), CircleShape)
                                    .border(BorderStroke(6.dp, DeepRecordingRed.copy(alpha = 0.04f)), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(150.dp)
                                    .border(BorderStroke(1.dp, DeepRecordingRed.copy(alpha = 0.15f)), CircleShape)
                            )

                            // Core active red record button
                            Button(
                                onClick = { onNavigateToRecord(null, null) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepRecordingRed),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(120.dp)
                                    .testTag("big_record_button_home")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    // Red/White Square Indicator representing a physical recording toggle
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "RECORD",
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Tap the red button to start telling your story.",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 14.sp,
                            color = MediumWarmBrown,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 240.dp)
                        )
                    }
                }

                // STATS GRID MODULE FROM THE EDITORIAL HTML
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // LEFT CARD: LAST SHARED
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(96.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.10f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "LAST SHARED",
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontSize = 10.sp,
                                    color = MediumWarmBrown
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stories.firstOrNull()?.title ?: "No stories yet",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = NearBlackWarm,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // RIGHT CARD: TOTAL STORIES SAVED
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(96.dp),
                            colors = CardDefaults.cardColors(containerColor = WalnutBrown),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${stories.size}",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = WarmOffWhite
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Stories Saved",
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        letterSpacing = 0.5.sp,
                                        color = WarmOffWhite.copy(alpha = 0.8f)
                                    )
                                }
                                Text(
                                    text = "📜",
                                    fontSize = 24.sp,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                        }
                    }
                }

                // SECTION 3: RECENT RECORDINGS
                item {
                    Text(
                        text = "My Saved Memories",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        color = NearBlackWarm,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }

                if (stories.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Your archive is ready.",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 18.sp,
                                    color = MediumWarmBrown
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Start by pressing the red recording ball above.",
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                    color = MediumWarmBrown.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                } else {
                    items(stories) { story ->
                        StorytellerVoiceCard(
                            story = story,
                            viewModel = viewModel,
                            onClick = { viewModel.selectStory(story) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StorytellerVoiceCard(story: Story, viewModel: MainViewModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("story_card_${story.id}"),
        colors = CardDefaults.cardColors(containerColor = AgedParchment),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(WalnutBrown),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = WarmOffWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp, // Large size
                        color = NearBlackWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (story.estimatedYear != null) {
                            Text(
                                text = story.estimatedYear.toString(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = WalnutBrown
                            )
                            Text(text = "•", color = MediumWarmBrown, fontSize = 14.sp)
                        }
                        val sec = story.duration / 1000
                        val minStr = "${sec / 60}m ${sec % 60}s"
                        Text(
                            text = minStr,
                            fontSize = 15.sp,
                            color = MediumWarmBrown
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Reaction bar for the storyteller to also express their feelings
            MemoryReactionsBar(storyId = story.id, viewModel = viewModel)
        }
    }
}
