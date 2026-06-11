package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FamilyTreeRelative
import com.example.data.local.Story
import com.example.data.local.LifeEvent
import com.example.ui.MainViewModel
import com.example.ui.Screen
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

@Composable
fun FamilyTreeTab(
    relatives: List<FamilyTreeRelative>,
    stories: List<Story>,
    viewModel: MainViewModel
) {
    var selectedRelative by remember { mutableStateOf<FamilyTreeRelative?>(null) }
    var showAddRelativeDialog by remember { mutableStateOf(false) }
    val lifeEvents by viewModel.lifeEvents.collectAsState()


    // Grouping relatives statically into Generations to render the tree-structure
    val ancestors = remember(relatives) {
        relatives.filter { it.relationship.contains("Great", ignoreCase = true) }
    }
    val grandparents = remember(relatives) {
        relatives.filter { it.relationship.contains("Grandparent", ignoreCase = true) || it.relationship.contains("Grandmother", ignoreCase = true) || it.relationship.contains("Grandfather", ignoreCase = true) }
    }
    val parents = remember(relatives) {
        relatives.filter { it.relationship.equals("Father", ignoreCase = true) || it.relationship.equals("Mother", ignoreCase = true) }
    }
    val children = remember(relatives) {
        relatives.filter { it.relationship.contains("Child", ignoreCase = true) || it.relationship.contains("Grandchild", ignoreCase = true) || it.relationship.contains("Self", ignoreCase = true) }
    }
    val others = remember(relatives) {
        relatives.filter { 
            it !in ancestors && it !in grandparents && it !in parents && it !in children 
        }
    }

    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Info & Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FAMILY HEIRLOOM TREE",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        color = MediumWarmBrown
                    )
                    Text(
                        text = "Lineage & Ancestors",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = NearBlackWarm
                    )
                }

                Button(
                    onClick = { showAddRelativeDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_relative_tree_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = WarmOffWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Link", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmOffWhite)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // GENERATION 1: GREAT-GRANDPARENTS (Ancestors)
            GenerationNodeShelf(
                title = "GREAT-GRANDPARENTS (ERA 1910 - 1990)",
                relativesList = ancestors,
                onNodeClick = { selectedRelative = it }
            )

            if (ancestors.isNotEmpty()) {
                VerticalConnectorSymbol()
            }

            // GENERATION 2: GRANDPARENTS
            GenerationNodeShelf(
                title = "GRANDPARENTS (ERA 1930 - 2010)",
                relativesList = grandparents,
                onNodeClick = { selectedRelative = it }
            )

            if (grandparents.isNotEmpty()) {
                VerticalConnectorSymbol()
            }

            // GENERATION 3: PARENTS
            GenerationNodeShelf(
                title = "PARENTS (ERA 1960 - PRESENT)",
                relativesList = parents,
                onNodeClick = { selectedRelative = it }
            )

            if (parents.isNotEmpty()) {
                VerticalConnectorSymbol()
            }

            // GENERATION 4: CHILDREN & KEEPERS
            GenerationNodeShelf(
                title = "DESCENDANTS & DEAR CIRCLE",
                relativesList = children,
                onNodeClick = { selectedRelative = it }
            )

            if (others.isNotEmpty()) {
                VerticalConnectorSymbol()
                GenerationNodeShelf(
                    title = "EXTENDED RELATIVES & KIN",
                    relativesList = others,
                    onNodeClick = { selectedRelative = it }
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }

        // Relative Detail Sheet Dialog
        selectedRelative?.let { relative ->
            RelativeDetailDialog(
                relative = relative,
                stories = stories,
                lifeEvents = lifeEvents,
                viewModel = viewModel,
                onDismiss = { selectedRelative = null },
                onDelete = {
                    viewModel.deleteRelative(relative.id)
                    selectedRelative = null
                },
                onEditBio = { newBio ->
                    viewModel.updateRelative(relative.copy(biography = newBio))
                    selectedRelative = relative.copy(biography = newBio)
                },
                onRecordDedicated = {
                    // Navigate to recording screen with prefilled context!
                    viewModel.navigateTo(Screen.Recording)
                }
            )
        }

        // Add Relative Form Dialog
        if (showAddRelativeDialog) {
            AddRelativeDialog(
                onDismiss = { showAddRelativeDialog = false },
                onAdd = { first, last, relation, birth, death, bio ->
                    val newRelative = FamilyTreeRelative(
                        id = "rel_${System.currentTimeMillis()}",
                        firstName = first,
                        lastName = last,
                        relationship = relation,
                        birthYear = birth,
                        deathYear = death,
                        photoUrl = "photo_default",
                        fatherId = null,
                        motherId = null,
                        spouseId = null,
                        biography = bio
                    )
                    viewModel.saveRelative(newRelative)
                    showAddRelativeDialog = false
                }
            )
        }
    }
}

@Composable
fun GenerationNodeShelf(
    title: String,
    relativesList: List<FamilyTreeRelative>,
    onNodeClick: (FamilyTreeRelative) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .border(BorderStroke(1.dp, WalnutBrown.copy(0.1f)), RoundedCornerShape(16.dp))
            .background(AgedParchment.copy(0.2f))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = MediumWarmBrown,
            letterSpacing = 1.6.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (relativesList.isEmpty()) {
            Text(
                text = "No relatives tagged in this era yet.",
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                color = MediumWarmBrown.copy(0.6f)
            )
        } else {
            // Horizontally centered nodes list
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                relativesList.forEachIndexed { index, relative ->
                    RelativeNodeView(relative = relative, onClick = { onNodeClick(relative) })
                    if (index < relativesList.lastIndex) {
                        // Drawing horizontal linkage line between couple or siblings
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(2.dp)
                                .background(WalnutBrown.copy(0.5f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RelativeNodeView(
    relative: FamilyTreeRelative,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(100.dp)
            .clickable { onClick() }
            .testTag("tree_node_${relative.firstName}_${relative.lastName}"),
        colors = CardDefaults.cardColors(containerColor = WarmOffWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.2.dp, WalnutBrown.copy(0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Elegant Vintage Badge avatar outline
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(WalnutBrown.copy(alpha = 0.15f))
                    .border(1.dp, WalnutBrown.copy(0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Vector initial
                Text(
                    text = relative.firstName.take(1).uppercase(),
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = WalnutBrown
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = relative.firstName,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = NearBlackWarm,
                textAlign = TextAlign.Center
            )
            
            Text(
                text = relative.relationship,
                fontFamily = FontFamily.SansSerif,
                fontSize = 10.sp,
                color = MediumWarmBrown,
                textAlign = TextAlign.Center
            )

            Text(
                text = relative.birthYear?.let { birth ->
                    relative.deathYear?.let { death -> "$birth - $death" } ?: "$birth - Pres"
                } ?: "Unknown",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun VerticalConnectorSymbol() {
    Column(
        modifier = Modifier.height(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(WalnutBrown.copy(0.4f))
        )
    }
}

// Sealed class to structure Timeline events chronologically
sealed class TimelineEventByYear {
    abstract val year: Int

    data class Birth(val relative: FamilyTreeRelative) : TimelineEventByYear() {
        override val year: Int = relative.birthYear ?: 0
    }

    data class Death(val relative: FamilyTreeRelative) : TimelineEventByYear() {
        override val year: Int = relative.deathYear ?: 0
    }

    data class StoryMemory(val story: Story) : TimelineEventByYear() {
        override val year: Int = story.estimatedYear ?: story.timelineYear ?: 0
    }

    data class CustomLifeEvent(val lifeEvent: LifeEvent) : TimelineEventByYear() {
        override val year: Int = lifeEvent.eventYear
    }
}

@Composable
fun RelativeDetailDialog(
    relative: FamilyTreeRelative,
    stories: List<Story>,
    lifeEvents: List<LifeEvent>,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onEditBio: (String) -> Unit,
    onRecordDedicated: () -> Unit
) {
    // Filter stories linked to this relative
    val linkedStories = remember(stories, relative) {
        stories.filter { story ->
            story.title.contains(relative.firstName, ignoreCase = true) ||
                    story.description.contains(relative.firstName, ignoreCase = true) ||
                    story.transcriptText?.contains(relative.firstName, ignoreCase = true) == true ||
                    story.peopleMentioned?.contains(relative.firstName, ignoreCase = true) == true
        }
    }

    // Sort together Birth, Death, custom Life Events, and Story Memories chronologically
    val timelineEvents = remember(relative, lifeEvents, linkedStories) {
        val items = mutableListOf<TimelineEventByYear>()
        
        relative.birthYear?.let {
            items.add(TimelineEventByYear.Birth(relative))
        }
        
        lifeEvents.filter { it.relativeId == relative.id }.forEach {
            items.add(TimelineEventByYear.CustomLifeEvent(it))
        }
        
        linkedStories.forEach {
            items.add(TimelineEventByYear.StoryMemory(it))
        }
        
        relative.deathYear?.let {
            items.add(TimelineEventByYear.Death(relative))
        }
        
        items.sortedBy { it.year }
    }

    var isEditingBio by remember { mutableStateOf(false) }
    var currentBioValue by remember { mutableStateOf(relative.biography ?: "") }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showContributeDialog by remember { mutableStateOf(false) }
    var isCompilingPdf by remember { mutableStateOf(false) }
    var compilePdfName by remember { mutableStateOf<String?>(null) }

    // Tab-like state to split general overview vs interactive timeline
    var activeSection by remember { mutableStateOf("bio") } // "bio" or "timeline"
    val coroutineScope = rememberCoroutineScope()

    // Listen to active voice playback states from MainViewModel
    val context = androidx.compose.ui.platform.LocalContext.current
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playProgress by viewModel.playbackProgress.collectAsState()
    val selectedStory by viewModel.selectedStory.collectAsState()
    val members by viewModel.members.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${relative.firstName} ${relative.lastName}",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = NearBlackWarm
                    )
                    Text(
                        text = relative.relationship.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MediumWarmBrown,
                        letterSpacing = 1.sp
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_relative_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete relative", tint = DeepRecordingRed)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { activeSection = "bio" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeSection == "bio") WalnutBrown else WalnutBrown.copy(0.1f),
                            contentColor = if (activeSection == "bio") WarmOffWhite else WalnutBrown
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("bio_tab_btn")
                    ) {
                        Icon(Icons.Default.Book, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Biography", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { activeSection = "timeline" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeSection == "timeline") WalnutBrown else WalnutBrown.copy(0.1f),
                            contentColor = if (activeSection == "timeline") WarmOffWhite else WalnutBrown
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("timeline_tab_btn")
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Timeline", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Divider(color = WalnutBrown.copy(0.15f))

                if (activeSection == "bio") {
                    // --- BIOGRAPHY TAB ---
                    // Lifespan display
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = WarmOffWhite),
                            border = BorderStroke(1.dp, WalnutBrown.copy(0.15f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("BORN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Text(relative.birthYear?.toString() ?: "N/A", fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NearBlackWarm)
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = WarmOffWhite),
                            border = BorderStroke(1.dp, WalnutBrown.copy(0.15f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("DIED / STATUS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Text(relative.deathYear?.toString() ?: "Living", fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (relative.deathYear != null) NearBlackWarm else WalnutBrown)
                            }
                        }
                    }

                    // Biography Details Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WarmOffWhite),
                        border = BorderStroke(1.dp, WalnutBrown.copy(0.1f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BIO SKETCH",
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = MediumWarmBrown
                                )
                                TextButton(onClick = {
                                    if (isEditingBio) {
                                        onEditBio(currentBioValue)
                                    }
                                    isEditingBio = !isEditingBio
                                }) {
                                    Text(if (isEditingBio) "Save" else "Edit Bio", color = WalnutBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (isEditingBio) {
                                OutlinedTextField(
                                    value = currentBioValue,
                                    onValueChange = { currentBioValue = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Serif, fontSize = 14.sp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = WalnutBrown,
                                        unfocusedBorderColor = WalnutBrown.copy(0.4f),
                                        cursorColor = WalnutBrown
                                    )
                                )
                            } else {
                                Text(
                                    text = relative.biography ?: "No biographical notes preserved yet. Press edit to add custom character details.",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = NearBlackWarm
                                )
                            }
                        }
                    }

                    // Predefined details summary
                    Button(
                        onClick = onRecordDedicated,
                        colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Record Dedicated Memory", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            isCompilingPdf = true
                            coroutineScope.launch(Dispatchers.IO) {
                                val savedName = PdfExporter.compileKeepsakeBookPdf(
                                    context = context,
                                    relative = relative,
                                    stories = stories,
                                    lifeEvents = lifeEvents,
                                    members = members
                                )
                                launch(Dispatchers.Main) {
                                    isCompilingPdf = false
                                    compilePdfName = savedName
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E6F40)), // Classic Forest Green Keepsake style
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compile_keepsake_book_btn")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp), tint = WarmOffWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compile Keepsake Family Book", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                } else {
                    // --- JOURNEY TIMELINE TAB (CHRONOLOGICAL MAP) ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CHRONOLOGY OF LIFE & ARTIFACTS",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MediumWarmBrown,
                            letterSpacing = 1.sp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { showAddEventDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown.copy(0.12f), contentColor = WalnutBrown),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("add_milestone_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Milestone", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { showContributeDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("contribute_memory_btn")
                            ) {
                                Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(14.dp), tint = WarmOffWhite)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Contribute", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WarmOffWhite)
                            }
                        }
                    }

                    // --- AI TIMELINE SUMMARY CHRONICLE ---
                    val generatingMap by viewModel.isGeneratingSummary.collectAsState()
                    val isGenerating = generatingMap[relative.id] == true
                    
                    val totalMemoriesCount = remember(linkedStories, lifeEvents) {
                        linkedStories.size + lifeEvents.filter { it.relativeId == relative.id }.size
                    }

                    if (totalMemoriesCount >= 2 || !relative.aiTimelineSummary.isNullOrEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_life_digest_card"),
                            colors = CardDefaults.cardColors(containerColor = WalnutBrown.copy(0.04f)),
                            border = BorderStroke(1.dp, WalnutBrown.copy(0.15f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = WalnutBrown,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "GEMINI AI LIFE SUMMARY",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = WalnutBrown,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                    
                                    if (!isGenerating && !relative.aiTimelineSummary.isNullOrEmpty()) {
                                        TextButton(
                                            onClick = { 
                                                viewModel.generateTimelineSummary(
                                                    relative, 
                                                    linkedStories, 
                                                    lifeEvents.filter { it.relativeId == relative.id }
                                                ) 
                                            },
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.height(24.dp).testTag("regenerate_digest_btn")
                                        ) {
                                            Text("Regenerate", fontSize = 11.sp, color = WalnutBrown, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                if (isGenerating) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = WalnutBrown,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            "Distilling long archives into life sketch...",
                                            fontSize = 12.sp,
                                            color = MediumWarmBrown,
                                            fontStyle = FontStyle.Italic
                                        )
                                    }
                                } else if (!relative.aiTimelineSummary.isNullOrEmpty()) {
                                    Text(
                                        text = relative.aiTimelineSummary ?: "",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                        color = NearBlackWarm,
                                        fontStyle = FontStyle.Italic
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "This relative has $totalMemoriesCount archived memories.",
                                            fontSize = 12.sp,
                                            color = Color.Gray,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { 
                                                viewModel.generateTimelineSummary(
                                                    relative, 
                                                    linkedStories, 
                                                    lifeEvents.filter { it.relativeId == relative.id }
                                                ) 
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(32.dp).testTag("generate_digest_btn")
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Generate Poignant Summary", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (timelineEvents.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.EventNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = WalnutBrown.copy(0.3f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Timeline is currently empty.",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = MediumWarmBrown.copy(0.7f)
                                )
                                Text(
                                    text = "Record a story or tap +Milestone to build the chronological journey.",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    } else {
                        // Drawing child elements in sequences directly to avoid nested lazy screens
                        timelineEvents.forEachIndexed { index, event ->
                            val isFirst = (index == 0)
                            val isLast = (index == timelineEvents.lastIndex)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 1. Vertical timeline line and circle anchor
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(28.dp)
                                ) {
                                    // Top line connector
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(14.dp)
                                            .background(if (isFirst) Color.Transparent else WalnutBrown.copy(0.35f))
                                    )

                                    // Timeline dot
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (event) {
                                                    is TimelineEventByYear.Birth -> WalnutBrown
                                                    is TimelineEventByYear.Death -> DeepRecordingRed
                                                    is TimelineEventByYear.StoryMemory -> AgedParchment
                                                    is TimelineEventByYear.CustomLifeEvent -> MediumWarmBrown
                                                }
                                            )
                                            .border(1.5.dp, WarmOffWhite, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (event) {
                                                is TimelineEventByYear.Birth -> Icons.Default.Cake
                                                is TimelineEventByYear.Death -> Icons.Default.Favorite
                                                is TimelineEventByYear.StoryMemory -> Icons.Default.Audiotrack
                                                is TimelineEventByYear.CustomLifeEvent -> Icons.Default.Star
                                            },
                                            contentDescription = null,
                                            tint = if (event is TimelineEventByYear.StoryMemory) WalnutBrown else WarmOffWhite,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }

                                    // Bottom line connector
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(48.dp)
                                            .background(if (isLast) Color.Transparent else WalnutBrown.copy(0.35f))
                                    )
                                }

                                // 2. Right timeline card containing dynamic event metadata
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = 12.dp)
                                ) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = when (event) {
                                                is TimelineEventByYear.Birth -> AgedParchment.copy(0.2f)
                                                is TimelineEventByYear.Death -> DeepRecordingRed.copy(0.04f)
                                                else -> WarmOffWhite
                                            }
                                        ),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = when (event) {
                                                is TimelineEventByYear.Birth -> WalnutBrown.copy(0.3f)
                                                is TimelineEventByYear.Death -> DeepRecordingRed.copy(0.2f)
                                                is TimelineEventByYear.StoryMemory -> WalnutBrown.copy(0.15f)
                                                is TimelineEventByYear.CustomLifeEvent -> MediumWarmBrown.copy(0.2f)
                                            }
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            // Header Title & Year
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = event.year.toString(),
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = when (event) {
                                                        is TimelineEventByYear.Death -> DeepRecordingRed
                                                        else -> WalnutBrown
                                                    }
                                                )

                                                // Category identifier label or Delete control for manual events
                                                when (event) {
                                                    is TimelineEventByYear.CustomLifeEvent -> {
                                                        IconButton(
                                                            onClick = { viewModel.deleteLifeEvent(event.lifeEvent.id) },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(Icons.Default.Close, contentDescription = "Remove event", tint = Color.Gray.copy(0.6f), modifier = Modifier.size(14.dp))
                                                        }
                                                    }
                                                    is TimelineEventByYear.StoryMemory -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(AgedParchment)
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text("VOICE CLIP", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = WalnutBrown)
                                                        }
                                                    }
                                                    is TimelineEventByYear.Birth -> {
                                                        Text("BIRTH", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = WalnutBrown.copy(0.6f))
                                                    }
                                                    is TimelineEventByYear.Death -> {
                                                        Text("PASSING", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = DeepRecordingRed.copy(0.7f))
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            // Description content mapping
                                            when (event) {
                                                is TimelineEventByYear.Birth -> {
                                                    Text(
                                                        text = "Welcomed Into The Family Line",
                                                        fontFamily = FontFamily.Serif,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = NearBlackWarm
                                                    )
                                                    Text(
                                                        text = "${relative.firstName} was born, initiating this unique family branch history.",
                                                        fontSize = 12.sp,
                                                        color = Color.DarkGray
                                                    )
                                                }
                                                is TimelineEventByYear.Death -> {
                                                    Text(
                                                        text = "Departed & Fondly Remembered",
                                                        fontFamily = FontFamily.Serif,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = NearBlackWarm
                                                    )
                                                    Text(
                                                        text = "${relative.firstName} joined the ancestors, leaving behind a cherished footprint of love.",
                                                        fontSize = 12.sp,
                                                        color = Color.DarkGray
                                                    )
                                                }
                                                is TimelineEventByYear.CustomLifeEvent -> {
                                                    val le = event.lifeEvent
                                                    val contributor = members.find { it.userId == le.contributorId }
                                                    Text(
                                                        text = le.title,
                                                        fontFamily = FontFamily.Serif,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = NearBlackWarm
                                                    )
                                                    le.place?.let { place ->
                                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                                            Icon(Icons.Default.Place, contentDescription = null, tint = WalnutBrown, modifier = Modifier.size(12.dp))
                                                            Spacer(modifier = Modifier.width(2.dp))
                                                            Text(place, fontSize = 10.sp, fontStyle = FontStyle.Italic, color = MediumWarmBrown)
                                                        }
                                                    }
                                                    le.description?.let { desc ->
                                                        Text(
                                                            text = desc,
                                                            fontSize = 12.sp,
                                                            color = Color.DarkGray
                                                        )
                                                    }
                                                    if (!le.photoUrl.isNullOrEmpty()) {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Card(
                                                            modifier = Modifier
                                                                .width(160.dp)
                                                                .padding(vertical = 4.dp),
                                                            colors = CardDefaults.cardColors(containerColor = WarmOffWhite),
                                                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                                            border = BorderStroke(1.dp, WalnutBrown.copy(0.2f)),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(90.dp)
                                                                        .background(WalnutBrown.copy(0.08f)),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = WalnutBrown.copy(0.4f), modifier = Modifier.size(24.dp))
                                                                        Text("Shared Heirloom Photo", fontSize = 8.sp, color = MediumWarmBrown.copy(0.8f))
                                                                    }
                                                                }
                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                Text(
                                                                    text = contributor?.displayName ?: "Family Preservationist",
                                                                    fontFamily = FontFamily.SansSerif,
                                                                    fontSize = 8.sp,
                                                                    color = MediumWarmBrown
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (contributor != null) {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Default.CardMembership, contentDescription = "Contributor Logo", tint = WalnutBrown, modifier = Modifier.size(12.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "Contributed by: ${contributor.displayName} (${contributor.role.uppercase()})",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                color = WalnutBrown
                                                            )
                                                        }
                                                    }
                                                }
                                                is TimelineEventByYear.StoryMemory -> {
                                                    val story = event.story
                                                    Text(
                                                        text = story.title,
                                                        fontFamily = FontFamily.Serif,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = NearBlackWarm
                                                    )
                                                    Text(
                                                        text = story.description,
                                                        fontSize = 11.sp,
                                                        color = Color.DarkGray,
                                                        lineHeight = 15.sp
                                                    )

                                                    // Photo-loaded representation inside timeline
                                                    // Standard seeds feature thumbnailUrls (e.g., photo_backyard, photo_parlor) representing uploaded photos
                                                    if (!story.thumbnailUrl.isNullOrEmpty() || story.type == "PHOTO_VOICE") {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        // Render a Polaroid visual container for this photo!
                                                        Card(
                                                            modifier = Modifier
                                                                .width(160.dp)
                                                                .padding(vertical = 4.dp),
                                                            colors = CardDefaults.cardColors(containerColor = WarmOffWhite),
                                                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                                            border = BorderStroke(1.dp, WalnutBrown.copy(0.2f)),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(90.dp)
                                                                        .background(WalnutBrown.copy(0.08f)),
                                                                    contentAlignment = Alignment.Center
                                                                    ) {
                                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = WalnutBrown.copy(0.4f), modifier = Modifier.size(24.dp))
                                                                        Text("Preserved Photo", fontSize = 8.sp, color = MediumWarmBrown.copy(0.8f))
                                                                    }
                                                                }
                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                Text(
                                                                    text = "Backyard Archives",
                                                                    fontFamily = FontFamily.SansSerif,
                                                                    fontSize = 8.sp,
                                                                    color = MediumWarmBrown
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(6.dp))

                                                    // Interactive direct media voice playback inside story timeline
                                                    val isThisActive = (selectedStory?.id == story.id)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(WalnutBrown.copy(alpha = 0.08f))
                                                            .padding(8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(
                                                                onClick = {
                                                                    if (isThisActive && isPlaying) {
                                                                        viewModel.pauseStory()
                                                                    } else {
                                                                        viewModel.selectStory(story)
                                                                        viewModel.playStory(story, context)
                                                                    }
                                                                },
                                                                modifier = Modifier.size(28.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (isThisActive && isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                                                    contentDescription = "Control story",
                                                                    tint = WalnutBrown,
                                                                    modifier = Modifier.size(24.dp)
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = if (isThisActive && isPlaying) "Playing oral memory..." else "Listen spoken memory",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                color = WalnutBrown
                                                            )
                                                        }

                                                        // If active, show visual audio seek bar
                                                        if (isThisActive) {
                                                            LinearProgressIndicator(
                                                                progress = playProgress,
                                                                color = WalnutBrown,
                                                                trackColor = WalnutBrown.copy(0.2f),
                                                                modifier = Modifier
                                                                    .width(60.dp)
                                                                    .height(4.dp) .clip(RoundedCornerShape(2.dp))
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
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Close Box", color = WalnutBrown, fontWeight = FontWeight.Bold)
            }
        }
    )

    // Modal forms to record new milestone events manually
    if (showAddEventDialog) {
        AddLifeEventDialog(
            onDismiss = { showAddEventDialog = false },
            onAdd = { title, year, place, desc ->
                viewModel.saveLifeEvent(
                    relativeId = relative.id,
                    title = title,
                    description = desc,
                    eventYear = year,
                    place = place
                )
                showAddEventDialog = false
            }
        )
    }

    if (showContributeDialog) {
        ContributeMemoryDialog(
            relative = relative,
            viewModel = viewModel,
            onDismiss = { showContributeDialog = false }
        )
    }

    if (isCompilingPdf) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "Crafting Heirloom Book...",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = NearBlackWarm
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = WalnutBrown,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Stitching oral spoken logs, chronologies, personal sketch narratives, and vintage ornaments under leather seal bindings...",
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = MediumWarmBrown
                    )
                }
            },
            confirmButton = {}
        )
    }

    if (compilePdfName != null) {
        val fileNameSaved = compilePdfName!!
        AlertDialog(
            onDismissRequest = { compilePdfName = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E6F40), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Keepsake Book Ready!",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = NearBlackWarm
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "The physical keepsake ledger has been successfully compiled and saved:",
                        fontSize = 13.sp,
                        color = NearBlackWarm
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WalnutBrown.copy(alpha = 0.05f)),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.15f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "File Name:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MediumWarmBrown
                            )
                            Text(
                                text = fileNameSaved,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NearBlackWarm
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Storage Location:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MediumWarmBrown
                            )
                            Text(
                                text = "Downloads/FamilyArchives/",
                                fontSize = 11.sp,
                                color = NearBlackWarm
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "You can view, print, or share the compiled keepsake book PDF via your device's file manager at any time.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { compilePdfName = null },
                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown)
                ) {
                    Text("Perfect", color = WarmOffWhite, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun AddLifeEventDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Int, String?, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var yearStr by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Preserve Journey Landmark",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Tag a major milestone in their lifetime timeline.", fontSize = 12.sp, color = Color.Gray)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Milestone Title (e.g. Graduation)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_event_title"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )

                OutlinedTextField(
                    value = yearStr,
                    onValueChange = { yearStr = it },
                    label = { Text("Event Landmark Year (number)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_event_year"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )

                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = { Text("Event Venue / Location (optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_event_place"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Preserved memories & description Note (optional)") },
                    modifier = Modifier.fillMaxWidth().height(80.dp).testTag("add_event_desc"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val year = yearStr.toIntOrNull()
                    if (title.isNotBlank() && year != null) {
                        onAdd(title, year, place.ifBlank { null }, description.ifBlank { null })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                modifier = Modifier.testTag("submit_event_btn")
            ) {
                Text("Pin Landmark", color = WarmOffWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = WalnutBrown)
            }
        }
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRelativeDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Int?, Int?, String) -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("Grandparent") }
    var birthYearStr by remember { mutableStateOf("") }
    var deathYearStr by remember { mutableStateOf("") }
    var biographyField by remember { mutableStateOf("") }

    val relationshipsList = listOf("Grandparent", "Great-Grandparent", "Mother", "Father", "Child", "Uncle", "Aunt")

    var expandedDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Preserve Relative Connection",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("Given First Name") },
                    modifier = Modifier.fillMaxWidth().testTag("add_relative_firstname"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown)
                )

                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("Family Last Name") },
                    modifier = Modifier.fillMaxWidth().testTag("add_relative_lastname"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown)
                )

                // Dropdown selector for relationship
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = relationship,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Relationship Tag") },
                        modifier = Modifier.fillMaxWidth().clickable { expandedDropdown = true },
                        trailingIcon = {
                            IconButton(onClick = { expandedDropdown = !expandedDropdown }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown)
                    )
                    
                    DropdownMenu(
                        expanded = expandedDropdown,
                        onDismissRequest = { expandedDropdown = false }
                    ) {
                        relationshipsList.forEach { rel ->
                            DropdownMenuItem(
                                text = { Text(rel) },
                                onClick = {
                                    relationship = rel
                                    expandedDropdown = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = birthYearStr,
                        onValueChange = { birthYearStr = it },
                        label = { Text("Birth Year") },
                        modifier = Modifier.weight(1f).testTag("add_relative_birth"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown)
                    )

                    OutlinedTextField(
                        value = deathYearStr,
                        onValueChange = { deathYearStr = it },
                        label = { Text("Death Year (blank if living)") },
                        modifier = Modifier.weight(1f).testTag("add_relative_death"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown)
                    )
                }

                OutlinedTextField(
                    value = biographyField,
                    onValueChange = { biographyField = it },
                    label = { Text("Historical Biography & Character Details") },
                    modifier = Modifier.fillMaxWidth().height(100.dp).testTag("add_relative_bio"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (firstName.isNotBlank() && lastName.isNotBlank()) {
                        onAdd(
                            firstName,
                            lastName,
                            relationship,
                            birthYearStr.toIntOrNull(),
                            deathYearStr.toIntOrNull(),
                            biographyField
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                modifier = Modifier.testTag("submit_relative_tree_btn")
            ) {
                Text("Pin Link", color = WarmOffWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = WalnutBrown)
            }
        }
    )
}

@Composable
fun ContributeMemoryDialog(
    relative: FamilyTreeRelative,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val members by viewModel.members.collectAsState()
    val permissions by viewModel.permissions.collectAsState()

    var selectedMember by remember { mutableStateOf<com.example.data.local.VaultMember?>(null) }
    var title by remember { mutableStateOf("") }
    var yearStr by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var includePhoto by remember { mutableStateOf(false) }

    var expandedMemberDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Archive Photo & Memory Contribution",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = NearBlackWarm
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Add historical snapshots or private memory files directly under ${relative.firstName}'s family ledger. Subject to secure archive keys.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                // Member verification selector
                Text("Preservationist Contributing:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WalnutBrown)
                
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedMember?.displayName ?: "Choose Active Broadcaster...",
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedMemberDropdown = true }
                            .testTag("contributor_member_spinner"),
                        trailingIcon = {
                            IconButton(onClick = { expandedMemberDropdown = !expandedMemberDropdown }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = WalnutBrown)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                    )

                    DropdownMenu(
                        expanded = expandedMemberDropdown,
                        onDismissRequest = { expandedMemberDropdown = false }
                    ) {
                        members.forEach { member ->
                            DropdownMenuItem(
                                text = { Text("${member.displayName} (${member.role})") },
                                onClick = {
                                    selectedMember = member
                                    expandedMemberDropdown = false
                                }
                            )
                        }
                    }
                }

                // Check and enforce local permissions
                selectedMember?.let { member ->
                    val hasPerm = permissions.any { it.userId == member.userId && it.relativeId == relative.id && it.permissionLevel == "CONTRIBUTOR" }
                    val allowed = member.role == "KEEPER" || member.role == "STORYTELLER" || hasPerm

                    if (allowed) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            border = BorderStroke(1.dp, Color(0xFF81C784)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Authorized: Member is registered with Contributor or Admin permissions for this relative.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }

                        // Form input block
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Memory Title (e.g., Peach Orchard)") },
                                modifier = Modifier.fillMaxWidth().testTag("contrib_title_input"),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = yearStr,
                                    onValueChange = { yearStr = it },
                                    label = { Text("Year") },
                                    modifier = Modifier.weight(1f).testTag("contrib_year_input"),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                                )

                                OutlinedTextField(
                                    value = place,
                                    onValueChange = { place = it },
                                    label = { Text("Location") },
                                    modifier = Modifier.weight(1.5f).testTag("contrib_place_input"),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                                )
                            }

                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Narrative description details...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp)
                                    .testTag("contrib_desc_input"),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                            )

                            // Simulated photo upload checkbox
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = includePhoto,
                                    onCheckedChange = { includePhoto = it },
                                    colors = CheckboxDefaults.colors(checkedColor = WalnutBrown),
                                    modifier = Modifier.testTag("contrib_photo_checkbox")
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = WalnutBrown, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Attach Historic Photo heirloom", fontSize = 12.sp, color = NearBlackWarm, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        // Access locked card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            border = BorderStroke(1.dp, Color(0xFFEF5350)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Locked: This member has read-only VIEWER profile level permissions. To contribute memories, elevate their role to Contributor in the Vault Circle tab.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            selectedMember?.let { member ->
                val hasPerm = permissions.any { it.userId == member.userId && it.relativeId == relative.id && it.permissionLevel == "CONTRIBUTOR" }
                val allowed = member.role == "KEEPER" || member.role == "STORYTELLER" || hasPerm

                if (allowed) {
                    Button(
                        onClick = {
                            val year = yearStr.toIntOrNull()
                            if (title.isNotBlank() && year != null) {
                                viewModel.saveLifeEvent(
                                    com.example.data.local.LifeEvent(
                                        id = "evt_${System.currentTimeMillis()}",
                                        relativeId = relative.id,
                                        title = title,
                                        description = description.ifBlank { null },
                                        eventYear = year,
                                        place = place.ifBlank { null },
                                        photoUrl = if (includePhoto) "photo_heirloom" else null,
                                        contributorId = member.userId
                                    )
                                )
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                        modifier = Modifier.testTag("submit_contrib_memory_btn")
                    ) {
                        Text("Save Contribution", color = WarmOffWhite)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = WalnutBrown)
            }
        }
    )
}
