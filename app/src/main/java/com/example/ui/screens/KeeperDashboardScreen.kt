package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Story
import com.example.ui.MainViewModel
import com.example.ui.theme.*

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.Canvas
import kotlinx.coroutines.launch
import java.util.*

@Composable
fun KeeperDashboardScreen(viewModel: MainViewModel) {
    val currentVault by viewModel.currentVault.collectAsState()
    val members by viewModel.members.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val relatives by viewModel.relatives.collectAsState()
    val userName by viewModel.currentUserName.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0 = Home Feed, 1 = Prompts Station, 2 = Heritage Map, 3 = Recipes, 4 = Family Tree, 5 = Vault Circle

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = WarmOffWhite,
        bottomBar = {
            NavigationBar(
                containerColor = AgedParchment,
                contentColor = NearBlackWarm,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.Timeline, contentDescription = "Vault Timeline") },
                    label = { Text("Timeline") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarmOffWhite,
                        selectedTextColor = WalnutBrown,
                        indicatorColor = WalnutBrown,
                        unselectedIconColor = MediumWarmBrown,
                        unselectedTextColor = MediumWarmBrown
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.Psychology, contentDescription = "Ask Prompts") },
                    label = { Text("Ask Spark") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarmOffWhite,
                        selectedTextColor = WalnutBrown,
                        indicatorColor = WalnutBrown,
                        unselectedIconColor = MediumWarmBrown,
                        unselectedTextColor = MediumWarmBrown
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.Map, contentDescription = "Heritage Map") },
                    label = { Text("Map") },
                    modifier = Modifier.testTag("nav_heritage_map_tab"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarmOffWhite,
                        selectedTextColor = WalnutBrown,
                        indicatorColor = WalnutBrown,
                        unselectedIconColor = MediumWarmBrown,
                        unselectedTextColor = MediumWarmBrown
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Default.RestaurantMenu, contentDescription = "Heritage Recipes") },
                    label = { Text("Recipes") },
                    modifier = Modifier.testTag("nav_recipes_tab"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarmOffWhite,
                        selectedTextColor = WalnutBrown,
                        indicatorColor = WalnutBrown,
                        unselectedIconColor = MediumWarmBrown,
                        unselectedTextColor = MediumWarmBrown
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 4,
                    onClick = { activeTab = 4 },
                    icon = { Icon(Icons.Default.AccountTree, contentDescription = "Family Tree") },
                    label = { Text("Tree") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarmOffWhite,
                        selectedTextColor = WalnutBrown,
                        indicatorColor = WalnutBrown,
                        unselectedIconColor = MediumWarmBrown,
                        unselectedTextColor = MediumWarmBrown
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 5,
                    onClick = { activeTab = 5 },
                    icon = { Icon(Icons.Default.Group, contentDescription = "Vault Circle") },
                    label = { Text("Circle") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WarmOffWhite,
                        selectedTextColor = WalnutBrown,
                        indicatorColor = WalnutBrown,
                        unselectedIconColor = MediumWarmBrown,
                        unselectedTextColor = MediumWarmBrown
                    )
                )
            }
        },
        floatingActionButton = {
            var showHeirloomDialog by remember { mutableStateOf(false) }
            FloatingActionButton(
                onClick = { showHeirloomDialog = true },
                containerColor = WalnutBrown,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("keeper_heirloom_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Preserve Heirloom"
                    )
                    Text("Preserve Heirloom", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            if (showHeirloomDialog) {
                HeirloomPreservationDialog(
                    viewModel = viewModel,
                    onDismiss = { showHeirloomDialog = false }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Mini Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FAMILY KEEPER PORTAL",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        fontSize = 11.sp,
                        color = MediumWarmBrown
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = currentVault?.name ?: "Family Vault",
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        color = NearBlackWarm
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Keeper Mode • ${userName ?: "Administrator"}",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 13.sp,
                        color = MediumWarmBrown
                    )
                }

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("keeper_exit_button")
                        .clickable { viewModel.leaveVault() }
                        .border(BorderStroke(2.dp, WalnutBrown), CircleShape)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(AgedParchment),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Logout",
                        tint = WalnutBrown,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Divider(color = WalnutBrown.copy(alpha = 0.15f), thickness = 1.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    0 -> TimelineFeedTab(stories = stories, viewModel = viewModel, onPlayStory = { viewModel.selectStory(it) })
                    1 -> AskPromptsTab(viewModel = viewModel, onSubmitPrompt = { category, text -> viewModel.submitKeeperQuestion(category, text) })
                    2 -> HeritageMapScreen(viewModel = viewModel)
                    3 -> RecipesTab(viewModel = viewModel)
                    4 -> FamilyTreeTab(relatives = relatives, stories = stories, viewModel = viewModel)
                    5 -> VaultCircleTab(vaultCode = currentVault?.inviteCode ?: "N/A", members = members, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun InteractiveTimelineChart(
    decades: List<String>,
    counts: Map<String, Int>,
    selectedDecade: String?,
    onDecadeClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (decades.isEmpty()) return

    val maxCount = remember(counts) {
        val maxVal = counts.values.maxOrNull() ?: 0
        if (maxVal == 0) 1 else maxVal
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AgedParchment),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_timeline_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timeline,
                        contentDescription = "Timeline distribution chart icon",
                        tint = WalnutBrown,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "FAMILY HISTORY ROADMAP",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = WalnutBrown,
                        letterSpacing = 1.2.sp
                    )
                }

                if (selectedDecade != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WalnutBrown)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Showing $selectedDecade",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Tap node to scroll",
                        fontStyle = FontStyle.Italic,
                        fontSize = 10.sp,
                        color = MediumWarmBrown
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Graph Canvas with overlay touch elements
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                // Background Gridlines & Area Graph & Nodes
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val width = size.width
                    val height = size.height
                    
                    val xStep = if (decades.size > 1) {
                        width / (decades.size - 1)
                    } else {
                        width
                    }

                    // Y translation helper (leaves 10dp bottom, 20dp top)
                    fun getY(count: Int): Float {
                        val percentage = count.toFloat() / maxCount
                        val range = height - 30.dp.toPx()
                        return height - 10.dp.toPx() - (percentage * range)
                    }

                    // 1. Draw horizontal gridlines (3 gridlines)
                    val gridlineColor = WalnutBrown.copy(alpha = 0.08f)
                    val strokeWidthValue = 1.dp.toPx()
                    for (i in 0..2) {
                        val gridY = 10.dp.toPx() + (height - 30.dp.toPx()) * (i / 2f)
                        drawLine(
                            color = gridlineColor,
                            start = androidx.compose.ui.geometry.Offset(0f, gridY),
                            end = androidx.compose.ui.geometry.Offset(width, gridY),
                            strokeWidth = strokeWidthValue
                        )
                    }

                    // 2. Draft the main Path of the curve
                    val curvePath = Path()
                    val fillPath = Path()

                    val coordinates = decades.mapIndexed { index, dec ->
                        val count = counts[dec] ?: 0
                        val x = index * xStep
                        val y = getY(count)
                        androidx.compose.ui.geometry.Offset(x, y)
                    }

                    if (coordinates.isNotEmpty()) {
                        // Populate stroke path
                        curvePath.moveTo(coordinates[0].x, coordinates[0].y)
                        for (i in 1 until coordinates.size) {
                            curvePath.lineTo(coordinates[i].x, coordinates[i].y)
                        }

                        // Populate fill path
                        fillPath.moveTo(coordinates[0].x, height)
                        for (i in coordinates.indices) {
                            fillPath.lineTo(coordinates[i].x, coordinates[i].y)
                        }
                        fillPath.lineTo(coordinates.last().x, height)
                        fillPath.close()

                        // Draw regional gradient fill (gorgeous premium graph style)
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    WalnutBrown.copy(alpha = 0.3f),
                                    WalnutBrown.copy(alpha = 0.01f)
                                ),
                                startY = 0f,
                                endY = height
                            ),
                            style = Fill
                        )

                        // Draw path outline
                        drawPath(
                            path = curvePath,
                            color = WalnutBrown,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )

                        // 3. Draw nodes for each decade
                        decades.forEachIndexed { index, dec ->
                            val pt = coordinates[index]
                            val isNodeSelected = selectedDecade == dec

                            if (isNodeSelected) {
                                // Double glowing halo rings
                                drawCircle(
                                    color = WalnutBrown.copy(alpha = 0.25f),
                                    radius = 12.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = WalnutBrown,
                                    radius = 6.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 3.dp.toPx(),
                                    center = pt
                                )
                            } else {
                                // Small neat node
                                drawCircle(
                                    color = WalnutBrown,
                                    radius = 4.5.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.dp.toPx(),
                                    center = pt
                                )
                            }
                        }
                    }
                }

                // 4. Row of invisible clickable targets over columns to capture taps with standard ripple!
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    decades.forEach { dec ->
                        val isNodeSelected = selectedDecade == dec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onDecadeClick(dec) }
                                .background(
                                    if (isNodeSelected) WalnutBrown.copy(alpha = 0.04f)
                                    else Color.Transparent
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 5. Explicit, beautifully spaced years along X-Axis matching the Canvas step positions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                decades.forEach { dec ->
                    val isNodeSelected = selectedDecade == dec
                    Text(
                        text = dec,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = if (isNodeSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp,
                        color = if (isNodeSelected) WalnutBrown else MediumWarmBrown,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Stat tag bar underneath
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val totalStoriesMapped = counts.values.sum()
                Text(
                    text = "Chart mapped $totalStoriesMapped memories",
                    fontSize = 11.sp,
                    color = MediumWarmBrown
                )
                
                if (selectedDecade != null) {
                    Text(
                        text = "Clear Focus ×",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WalnutBrown,
                        modifier = Modifier.clickable { onDecadeClick("") }
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineFeedTab(stories: List<Story>, viewModel: MainViewModel, onPlayStory: (Story) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    var chronologicalOrderAscending by remember { mutableStateOf(true) } // default true = Oldest First (Historical chronology)
    var selectedDecadeFocus by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    if (stories.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.HourglassEmpty,
                    contentDescription = null,
                    tint = MediumWarmBrown.copy(0.4f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "A blank book waits to be written.",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = NearBlackWarm
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "When the Storyteller records voice memories, they will populate here on your live timeline chronologically.",
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    color = MediumWarmBrown,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }
    } else {
        // Compile static decades for baseline chart tracking (always reflects full archive landscape)
        val allDecades = remember(stories) {
            val years = stories.mapNotNull { it.estimatedYear }
            val minDec = if (years.isNotEmpty()) (years.minOrNull()!! / 10) * 10 else 1940
            val maxDec = if (years.isNotEmpty()) (years.maxOrNull()!! / 10) * 10 else 2020
            
            val start = minOf(minDec, 1950)
            val end = maxOf(maxDec, 2020)
            (start..end step 10).map { "${it}s" }
        }

        val decadeCounts = remember(stories, allDecades) {
            allDecades.associateWith { dec ->
                val decInt = dec.dropLast(1).toIntOrNull() ?: 1970
                stories.count { story ->
                    val year = story.estimatedYear ?: 1970
                    year >= decInt && year < decInt + 10
                }
            }
        }

        // Active filtered elements based on search query
        val filteredStories = remember(stories, searchQuery) {
            if (searchQuery.isBlank()) {
                stories
            } else {
                stories.filter { story ->
                    story.title.contains(searchQuery, ignoreCase = true) ||
                    story.description.contains(searchQuery, ignoreCase = true) ||
                    story.aiSummary?.contains(searchQuery, ignoreCase = true) == true ||
                    story.aiTags?.contains(searchQuery, ignoreCase = true) == true
                }
            }
        }

        // Group the filtered elements by decade, and sort depending on user request
        val grouped = remember(filteredStories, chronologicalOrderAscending) {
            filteredStories.groupBy { story ->
                val year = story.estimatedYear ?: 1970
                val decadeStart = (year / 10) * 10
                "${decadeStart}s"
            }.toSortedMap(if (chronologicalOrderAscending) compareBy { it } else compareByDescending { it })
        }

        // Map decade headers to their actual item indices in the lazy list
        // Items in list:
        // Item 0: Search & sort controls
        // Item 1: InteractiveTimelineChart
        // Item 2: Spacer / divider
        // Headers start at Item 3
        val decadeToIndexMap = remember(grouped) {
            val map = mutableMapOf<String, Int>()
            var currentIndex = 3
            grouped.forEach { (decade, decadeStories) ->
                map[decade] = currentIndex
                currentIndex += 1 + decadeStories.size
            }
            map
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag("timeline_list"),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row: Search query field & chronological order toggles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timeline_search_field"),
                        placeholder = { Text("Search memories, tags, topics...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = WalnutBrown, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search query", tint = WalnutBrown)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = WalnutBrown,
                            cursorColor = WalnutBrown
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Chronological Toggle Button
                    OutlinedButton(
                        onClick = { chronologicalOrderAscending = !chronologicalOrderAscending },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = AgedParchment),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("timeline_sort_toggle"),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Toggle chronological direction",
                                tint = WalnutBrown,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (chronologicalOrderAscending) "Oldest" else "Newest",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WalnutBrown
                            )
                        }
                    }
                }
            }

            // Roadmap Area Chart - The "Recharts" style visualizer
            item {
                InteractiveTimelineChart(
                    decades = allDecades,
                    counts = decadeCounts,
                    selectedDecade = selectedDecadeFocus,
                    onDecadeClick = { decade ->
                        if (decade.isBlank()) {
                            selectedDecadeFocus = null
                        } else {
                            selectedDecadeFocus = decade
                            coroutineScope.launch {
                                val targetIndex = decadeToIndexMap[decade]
                                if (targetIndex != null) {
                                    listState.animateScrollToItem(targetIndex)
                                }
                            }
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
            }

            // Render current filtered groups
            if (grouped.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.HourglassEmpty,
                                contentDescription = null,
                                tint = MediumWarmBrown.copy(0.4f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No memories match your filter criteria.", fontWeight = FontWeight.Bold, color = NearBlackWarm, fontSize = 14.sp)
                            Text("Try searching another keyword or clearing search term.", color = MediumWarmBrown, fontSize = 11.sp)
                        }
                    }
                }
            } else {
                grouped.forEach { (decade, decadeStories) ->
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(WalnutBrown)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "The $decade Era",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                color = WalnutBrown
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Divider(
                                color = WalnutBrown.copy(alpha = 0.15f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    items(decadeStories) { story ->
                        KeeperTimelineCard(story = story, viewModel = viewModel, onPlay = { onPlayStory(story) })
                    }
                }
            }
        }
    }
}

@Composable
fun KeeperTimelineCard(story: Story, viewModel: MainViewModel, onPlay: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() }
            .testTag("keeper_story_card_${story.id}"),
        colors = CardDefaults.cardColors(containerColor = AgedParchment),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(WalnutBrown),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play recording",
                        tint = WarmOffWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = NearBlackWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Spoken in ${story.estimatedYear ?: "Unknown Year"}",
                        fontSize = 12.sp,
                        color = MediumWarmBrown
                    )
                }

                // Emotional Tone Badge
                story.emotionalTone?.let { tone ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WalnutBrown.copy(0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "♥ $tone",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WalnutBrown
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // AI summary
            story.aiSummary?.let { summary ->
                Text(
                    text = summary,
                    fontSize = 13.sp,
                    color = NearBlackWarm.copy(0.85f),
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Golden Quote (Indented with elegant styling)
            story.aiGoldenQuote?.let { quote ->
                Column(
                    modifier = Modifier
                        .background(WarmOffWhite.copy(0.5f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = quote,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                        color = NearBlackWarm,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Commas separated tags
            story.aiTags?.split(",")?.let { tags ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tags.take(3).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(WalnutBrown.copy(0.08f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "#${tag.trim()}",
                                fontSize = 11.sp,
                                color = MediumWarmBrown
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Interactive Reaction buttons
            MemoryReactionsBar(storyId = story.id, viewModel = viewModel)
        }
    }
}

@Composable
fun MemoryReactionsBar(
    storyId: String,
    viewModel: MainViewModel,
) {
    val reactions by viewModel.storyReactions.collectAsState()
    val activeUserId by viewModel.currentUserId.collectAsState()
    val userId = activeUserId ?: "guest_user"

    // Group reactions for this story
    val storyReactionsList = remember(reactions) {
        reactions.filter { it.storyId == storyId }
    }

    val reactionTypes = listOf(
        Triple("HEART", "❤️", "Heart"),
        Triple("TEAR", "😢", "Tear"),
        Triple("SMILE", "😊", "Smile")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        reactionTypes.forEach { (type, emoji, label) ->
            val count = storyReactionsList.count { it.reactionType == type }
            val hasActiveReacted = storyReactionsList.any { it.reactionType == type && it.userId == userId }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (hasActiveReacted) {
                            WalnutBrown.copy(alpha = 0.15f)
                        } else {
                            WalnutBrown.copy(alpha = 0.04f)
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (hasActiveReacted) WalnutBrown else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        viewModel.toggleStoryReaction(storyId, type)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("reaction_${storyId}_${type.lowercase()}")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = emoji,
                        fontSize = 14.sp
                    )
                    if (count > 0) {
                        Text(
                            text = count.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = WalnutBrown
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AskPromptsTab(viewModel: MainViewModel, onSubmitPrompt: (String, String) -> Unit) {
    val categories = listOf(
        "Childhood & Growing Up",
        "Love & Marriage",
        "Raising Children",
        "Lessons & Wisdom",
        "Hardest Moments",
        "Greatest Joys",
        "A Generational Blessing"
    )

    val pregeneratedQuestions = mapOf(
        "Childhood & Growing Up" to listOf(
            "What was your favorite recess game in elementary school?",
            "What did you and your siblings argue about the most?",
            "Can you describe your favorite grandparent's facial features?"
        ),
        "Love & Marriage" to listOf(
            "What did your spouse wear on your very first date together?",
            "What is the secret to staying devoted to someone for fifty years?",
            "What song first defined your romance?"
        ),
        "Raising Children" to listOf(
            "What was the most humorous trouble your kids got into as toddlers?",
            "What advice did you give your children when they left home?",
            "What single memory of your children makes you swell with pride?"
        ),
        "Lessons & Wisdom" to listOf(
            "What is something you believed to be true in your youth that you now know is false?",
            "What advice would you give to a 15-year old struggling with comparison?",
            "What does a 'successful life' look like from your vantage point?"
        )
    )

    var selectedCategory by remember { mutableStateOf(categories[0]) }
    var promptText by remember { mutableStateOf("") }
    var submitSuccess by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCategory) {
        // Feed in a pregenerated suggestion immediately when switching category
        val list = pregeneratedQuestions[selectedCategory] ?: listOf("Tell me a beautiful memory about this category.")
        promptText = list.random()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("prompts_tab"),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "AI Question Sparks",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = NearBlackWarm
            )
            Text(
                text = "Select an heirloom category below to select a beautiful prompt, or compose your own to schedule directly onto the Storyteller's screen.",
                fontSize = 14.sp,
                color = MediumWarmBrown
            )
        }

        // Category Pills Row
        item {
            Text(
                text = "1. Choose a Category:",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = WalnutBrown
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.chunked(2).forEach { chunk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chunk.forEach { cat ->
                            val isSelected = cat == selectedCategory
                            Card(
                                onClick = {
                                    selectedCategory = cat
                                    submitSuccess = false
                                },
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) WalnutBrown else AgedParchment
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) WarmOffWhite else NearBlackWarm,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gemini API Interview Prompt Generator Card
        item {
            var topicText by remember { mutableStateOf("") }
            val isGenerating by viewModel.isGeneratingInterviewPrompt.collectAsState()

            Card(
                colors = CardDefaults.cardColors(containerColor = WalnutBrown.copy(alpha = 0.05f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth().testTag("gemini_prompt_generator_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Gemini AI",
                            tint = WalnutBrown,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "GEMINI CO-WRITER",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = WalnutBrown,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Spark a Custom Memory",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = NearBlackWarm
                    )
                    Text(
                        text = "Describe a specific story or topic, and Gemini will craft an evocative interview question to get them writing or talking.",
                        fontSize = 12.sp,
                        color = MediumWarmBrown,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = topicText,
                        onValueChange = { topicText = it },
                        modifier = Modifier.fillMaxWidth().testTag("gemini_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = WalnutBrown,
                            cursorColor = WalnutBrown
                        ),
                        placeholder = { Text("e.g. Grandma's first day of nursing school, or moving to Denver in 1974", fontSize = 13.sp) },
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (topicText.isNotBlank()) {
                                viewModel.generateInterviewPrompt(topicText, selectedCategory) { craftedQuestion ->
                                    promptText = craftedQuestion
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                        enabled = topicText.isNotBlank() && !isGenerating,
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("gemini_generate_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Crafting question...", fontSize = 13.sp, color = Color.White)
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Interview Prompt", fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Custom / Pregenerated Question Field
        item {
            Text(
                text = "2. Prompt to Send Grandma (or preview generated):",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = WalnutBrown
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it; submitSuccess = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .testTag("prompt_question_text_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = WalnutBrown,
                    focusedLabelColor = WalnutBrown,
                    cursorColor = WalnutBrown
                ),
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("E.g., Tell me about...") }
            )

            // Suggestion quick reshuffle
            val suggestedList = pregeneratedQuestions[selectedCategory]
            if (suggestedList != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clickable {
                            promptText = suggestedList.random()
                            submitSuccess = false
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = "Shuffle",
                        tint = WalnutBrown,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Suggest another matching question",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WalnutBrown
                    )
                }
            }
        }

        // Send Buttons
        item {
            Button(
                onClick = {
                    if (promptText.isNotBlank()) {
                        onSubmitPrompt(selectedCategory, promptText)
                        promptText = ""
                        submitSuccess = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("submit_prompt_button")
            ) {
                Icon(Icons.Default.Send, contentDescription = null, tint = WarmOffWhite)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Deliver Question to Storyteller", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            AnimatedVisibility(visible = submitSuccess) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = WalnutBrown.copy(0.1f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = WalnutBrown,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Delivered! This prompt is now active on the Storyteller's home dashboard.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = WalnutBrown
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VaultCircleTab(
    vaultCode: String,
    members: List<com.example.data.local.VaultMember>,
    viewModel: MainViewModel
) {
    var showInviteDialog by remember { mutableStateOf(false) }
    var selectedMemberForManagement by remember { mutableStateOf<com.example.data.local.VaultMember?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("vault_circle_tab"),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Our Private Vault Circle",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = NearBlackWarm
                    )
                    Text(
                        text = "Every member joined below can access historical recording feeds and submit warm audio spark questions. Securely isolated in a family vault.",
                        fontSize = 13.sp,
                        color = MediumWarmBrown
                    )
                }
            }
        }

        // Private Inviting Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AgedParchment),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, WalnutBrown.copy(0.2f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "FAMILY SHARE CODE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MediumWarmBrown,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = vaultCode,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = WalnutBrown,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Share this secure code with other relatives to join this archive.",
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        color = NearBlackWarm.copy(alpha = 0.75f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Joined Caretakers, Storytellers & Contributors:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = WalnutBrown
                )
                
                Button(
                    onClick = { showInviteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp).testTag("invite_member_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Invite Member", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(members) { m ->
            Card(
                colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(0.5f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, WalnutBrown.copy(0.12f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedMemberForManagement = m }
                    .testTag("manage_member_${m.userId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(WalnutBrown),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (m.role) {
                                "STORYTELLER" -> Icons.Default.RecordVoiceOver
                                "KEEPER" -> Icons.Default.Person
                                else -> Icons.Default.EditNote
                            },
                            contentDescription = null,
                            tint = WarmOffWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = m.displayName,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = NearBlackWarm
                        )
                        Text(
                            text = when (m.role) {
                                "STORYTELLER" -> "Primary Storyteller (Elder)"
                                "KEEPER" -> "Vault Keeper"
                                else -> "Family Contributor"
                            },
                            fontSize = 12.sp,
                            color = MediumWarmBrown
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(WalnutBrown.copy(0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = m.role,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = WalnutBrown
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Manage Permissions",
                            tint = WalnutBrown.copy(0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Modal dialogue to invite new member
    if (showInviteDialog) {
        InviteMemberDialog(
            onDismiss = { showInviteDialog = false },
            onSave = { name, role ->
                val newMem = com.example.data.local.VaultMember(
                    userId = UUID.randomUUID().toString(),
                    role = role,
                    displayName = name,
                    photoUrl = null,
                    joinedAt = System.currentTimeMillis()
                )
                viewModel.saveMember(newMem)
                showInviteDialog = false
            }
        )
    }

    // Modal dialogue to manage permissions and profile
    if (selectedMemberForManagement != null) {
        val member = selectedMemberForManagement!!
        ManageMemberPermissionsDialog(
            member = member,
            viewModel = viewModel,
            onDismiss = { selectedMemberForManagement = null }
        )
    }
}

@Composable
fun InviteMemberDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("CONTRIBUTOR") } // "STORYTELLER", "KEEPER", "CONTRIBUTOR"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Invite Family Member",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = NearBlackWarm
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Add their details to invite them into your secure family archives.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    modifier = Modifier.fillMaxWidth().testTag("add_member_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WalnutBrown,
                        cursorColor = WalnutBrown
                    )
                )

                Text("System Role", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WalnutBrown)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val roles = listOf("CONTRIBUTOR", "KEEPER", "STORYTELLER")
                    roles.forEach { role ->
                        val isSelected = selectedRole == role
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) WalnutBrown else WarmOffWhite
                            ),
                            border = BorderStroke(1.dp, WalnutBrown.copy(0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedRole = role }
                                .testTag("role_select_${role.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = role,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) WarmOffWhite else WalnutBrown
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, selectedRole)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                modifier = Modifier.testTag("submit_invite_member_btn")
            ) {
                Text("Invite Member", color = WarmOffWhite)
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
fun ManageMemberPermissionsDialog(
    member: com.example.data.local.VaultMember,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val relatives by viewModel.relatives.collectAsState()
    val permissions by viewModel.permissions.collectAsState()

    var name by remember { mutableStateOf(member.displayName) }
    var role by remember { mutableStateOf(member.role) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Manage ${member.displayName}",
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_member_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WalnutBrown,
                        cursorColor = WalnutBrown
                    )
                )

                Text("System Role", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WalnutBrown)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val roles = listOf("CONTRIBUTOR", "KEEPER", "STORYTELLER")
                    roles.forEach { r ->
                        val isSel = role == r
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSel) WalnutBrown else WarmOffWhite
                            ),
                            border = BorderStroke(1.dp, WalnutBrown.copy(0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { role = r }
                                .testTag("edit_role_select_${r.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = r,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) WarmOffWhite else WalnutBrown
                                )
                            }
                        }
                    }
                }

                Divider(color = WalnutBrown.copy(0.15f))

                Text(
                    text = "Archive Access Levels",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = WalnutBrown
                )
                Text(
                    text = "Define exactly which ancestral archives this family member can add new records to.",
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                relatives.forEach { relative ->
                    val curPerm = permissions.find { it.userId == member.userId && it.relativeId == relative.id }
                    val currentLevel = curPerm?.permissionLevel ?: "VIEWER"

                    Card(
                        colors = CardDefaults.cardColors(containerColor = WarmOffWhite),
                        border = BorderStroke(1.dp, WalnutBrown.copy(0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${relative.firstName} ${relative.lastName}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = NearBlackWarm
                                )
                                Text(
                                    text = relative.relationship,
                                    fontSize = 10.sp,
                                    color = MediumWarmBrown
                                )
                            }

                            // Selection Pills: Viewer vs Contributor
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("VIEWER", "CONTRIBUTOR").forEach { level ->
                                    val active = currentLevel == level
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) WalnutBrown else WalnutBrown.copy(0.06f))
                                            .border(1.dp, if (active) WalnutBrown else Color.Transparent, RoundedCornerShape(8.dp))
                                            .clickable {
                                                viewModel.updatePermission(member.userId, relative.id, level)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("perm_${member.userId}_${relative.id}_${level.lowercase()}")
                                    ) {
                                        Text(
                                            text = level,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) WarmOffWhite else WalnutBrown
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        viewModel.deleteMember(member)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("delete_member_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove Member from Portal", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedMember = member.copy(
                        displayName = name,
                        role = role
                    )
                    viewModel.saveMember(updatedMember)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                modifier = Modifier.testTag("submit_manage_member_btn")
            ) {
                Text("Save Changes", color = WarmOffWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = WalnutBrown)
            }
        }
    )
}
