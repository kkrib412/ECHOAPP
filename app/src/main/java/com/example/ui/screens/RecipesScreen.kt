package com.example.ui.screens

import androidx.compose.animation.*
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Recipe
import com.example.data.local.Story
import com.example.ui.MainViewModel
import com.example.ui.Screen
import com.example.ui.theme.*
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecipesTab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recipes by viewModel.recipes.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val currentUserName by viewModel.currentUserName.collectAsState()
    val currentUserRole by viewModel.currentUserRole.collectAsState()

    var selectedRecipe by remember { mutableStateOf<Recipe?>(null) }
    var activeCategory by remember { mutableStateOf("All") }
    var showAddRecipeDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Main Dish", "Dessert", "Baking", "Drinks", "Other")

    val filteredRecipes = if (activeCategory == "All") {
        recipes
    } else {
        recipes.filter { it.category.equals(activeCategory, ignoreCase = true) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WarmOffWhite)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Search & Filter Category Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "HEIRLOOM FAMILY RECIPES",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    fontSize = 11.sp,
                    color = MediumWarmBrown
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "The Family Cookery",
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = NearBlackWarm
                )
                
                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable category select Row
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { category ->
                        val isSelected = category == activeCategory
                        FilterChip(
                            selected = isSelected,
                            onClick = { activeCategory = category },
                            label = { Text(category, fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WalnutBrown,
                                selectedLabelColor = WarmOffWhite,
                                containerColor = AgedParchment.copy(alpha = 0.5f),
                                labelColor = MediumWarmBrown
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = WalnutBrown,
                                borderColor = WalnutBrown.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }

            Divider(color = WalnutBrown.copy(alpha = 0.15f), thickness = 1.dp)

            if (filteredRecipes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = "Empty Recipes",
                            tint = MediumWarmBrown.copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Heirloom Recipes Yet",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = NearBlackWarm
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Be the first to preserve a generations-old family meal, sweet baked dessert, or kitchen secret.",
                            fontSize = 14.sp,
                            color = MediumWarmBrown,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { showAddRecipeDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("empty_add_recipe_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add First Recipe", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("recipe_list"),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(filteredRecipes) { recipe ->
                        RecipeHeirloomCard(
                            recipe = recipe,
                            onDetailClick = { selectedRecipe = recipe }
                        )
                    }
                }
            }
        }

        // Floating Action Button to Add Recipe (Visible always except when details open)
        if (selectedRecipe == null) {
            FloatingActionButton(
                onClick = { showAddRecipeDialog = true },
                containerColor = WalnutBrown,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .testTag("add_recipe_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Family Recipe", modifier = Modifier.size(24.dp))
            }
        }

        // Full Screen Recipe Detail Sheet/Page overlay
        AnimatedVisibility(
            visible = selectedRecipe != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            selectedRecipe?.let { recipe ->
                // Look up matching voice note story
                val matchingVoiceStory = stories.find { it.id == recipe.voiceNoteStoryId }

                RecipeDetailView(
                    recipe = recipe,
                    matchingStory = matchingVoiceStory,
                    viewModel = viewModel,
                    onBack = { selectedRecipe = null },
                    onRecordVoiceClick = {
                        viewModel.startRecipeRecording(context, recipe.id)
                        viewModel.navigateTo(Screen.Recording)
                    }
                )
            }
        }
    }

    // ADD HEIRLOOM RECIPE DIALOG
    if (showAddRecipeDialog) {
        var recTitle by remember { mutableStateOf("") }
        var recCategory by remember { mutableStateOf("Main Dish") }
        var recContributor by remember { mutableStateOf(currentUserName ?: "Family Member") }
        var recDesc by remember { mutableStateOf("") }
        var recIngredients by remember { mutableStateOf("") }
        var recInstructions by remember { mutableStateOf("") }
        var recPrep by remember { mutableStateOf("") }
        var recCook by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddRecipeDialog = false },
            containerColor = WarmOffWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Add Family Heirloom Recipe",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = NearBlackWarm
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = recTitle,
                        onValueChange = { recTitle = it },
                        label = { Text("Recipe Title (e.g. Eleanor's Apple Pie)") },
                        modifier = Modifier.fillMaxWidth().testTag("add_recipe_title_field")
                    )

                    // Simple Row for Preptime & Cooktime
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = recPrep,
                            onValueChange = { recPrep = it },
                            label = { Text("Prep Time") },
                            placeholder = { Text("e.g. 15 mins") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = recCook,
                            onValueChange = { recCook = it },
                            label = { Text("Cook Time") },
                            placeholder = { Text("e.g. 45 mins") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = recContributor,
                        onValueChange = { recContributor = it },
                        label = { Text("Contributor Display Name") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category Select Dropdown alternatives: simple horizontal options
                    Text(
                        text = "Category",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WalnutBrown,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categories.filter { it != "All" }.forEach { cat ->
                            val isSel = cat == recCategory
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSel) WalnutBrown else AgedParchment.copy(alpha = 0.4f))
                                    .clickable { recCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    color = if (isSel) WarmOffWhite else MediumWarmBrown,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = recDesc,
                        onValueChange = { recDesc = it },
                        label = { Text("Story / Description behind this recipe") },
                        placeholder = { Text("E.g. Passed down by Grandma for cold winter evenings when the blizzard hit...") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = recIngredients,
                        onValueChange = { recIngredients = it },
                        label = { Text("Ingredients List (One per line)") },
                        placeholder = { Text("E.g.\n2 cups sliced peaches\n1/2 cup white sugar\n1 tsp cinnamon") },
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    )

                    OutlinedTextField(
                        value = recInstructions,
                        onValueChange = { recInstructions = it },
                        label = { Text("Preparation Instructions / Directions") },
                        placeholder = { Text("1. Preheat oven to 375°F...\n2. In a medium bowl...") },
                        modifier = Modifier.fillMaxWidth().height(150.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (recTitle.isNotBlank() && recIngredients.isNotBlank()) {
                            val newRcp = Recipe(
                                id = "recipe_${UUID.randomUUID()}",
                                title = recTitle,
                                category = recCategory,
                                contributorId = viewModel.currentUserName.value ?: "unknown",
                                contributorName = recContributor,
                                description = recDesc,
                                ingredients = recIngredients,
                                instructions = recInstructions,
                                prepTime = recPrep.ifBlank { "15m" },
                                cookTime = recCook.ifBlank { "30m" },
                                voiceNoteStoryId = null
                            )
                            viewModel.saveRecipe(newRcp)
                            showAddRecipeDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                    enabled = recTitle.isNotBlank() && recIngredients.isNotBlank()
                ) {
                    Text("Save Family Recipe", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRecipeDialog = false }) {
                    Text("Cancel", color = MediumWarmBrown)
                }
            }
        )
    }
}

@Composable
fun RecipeHeirloomCard(
    recipe: Recipe,
    onDetailClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDetailClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(alpha = 0.4f)),
        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Category & Badge tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(WalnutBrown.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = recipe.category.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = WalnutBrown,
                        letterSpacing = 1.sp
                    )
                }

                // Spoken tips indicator tag
                if (!recipe.voiceNoteStoryId.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Spoken Audio Tips Included",
                            tint = DeepRecordingRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Oral Tips",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepRecordingRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title
            Text(
                text = recipe.title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = NearBlackWarm
            )

            // Contributor
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Shared by ${recipe.contributorName}",
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                color = MediumWarmBrown
            )

            // Short Desc
            if (recipe.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = recipe.description,
                    fontSize = 14.sp,
                    color = NearBlackWarm.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer parameters
            Divider(color = WalnutBrown.copy(alpha = 0.08f), thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 16.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = "Prep time",
                        tint = MediumWarmBrown,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Prep: ${recipe.prepTime ?: "15m"}",
                        fontSize = 12.sp,
                        color = MediumWarmBrown,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Fireplace,
                        contentDescription = "Cook time",
                        tint = MediumWarmBrown,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cook: ${recipe.cookTime ?: "30m"}",
                        fontSize = 12.sp,
                        color = MediumWarmBrown,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "Read Full Recipe",
                    tint = WalnutBrown,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun RecipeDetailView(
    recipe: Recipe,
    matchingStory: Story?,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onRecordVoiceClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmOffWhite)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Sub Header Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .border(BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.2f)), CircleShape)
                        .background(AgedParchment.copy(alpha = 0.3f), CircleShape)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Close details", tint = WalnutBrown)
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Culinary Archive",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = NearBlackWarm
                )
                Spacer(modifier = Modifier.weight(1f))
                
                IconButton(
                    onClick = { viewModel.deleteRecipe(recipe.id); onBack() },
                    modifier = Modifier
                        .size(44.dp)
                        .border(BorderStroke(1.dp, DeepRecordingRed.copy(0.2f)), CircleShape)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DeepRecordingRed)
                }
            }

            Divider(color = WalnutBrown.copy(alpha = 0.15f), thickness = 1.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Main Title Block
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(WalnutBrown)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = recipe.category.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarmOffWhite,
                                letterSpacing = 1.sp
                            )
                        }

                        // Prep/Cook parameters
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "⏱️ Prep: ${recipe.prepTime ?: "15m"}",
                                fontSize = 13.sp,
                                color = MediumWarmBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "🔥 Cook: ${recipe.cookTime ?: "30m"}",
                                fontSize = 13.sp,
                                color = MediumWarmBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = recipe.title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        color = NearBlackWarm
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Passed down securely by: ${recipe.contributorName}",
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        color = MediumWarmBrown,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Legacy Story / Description Box
                if (recipe.description.isNotBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.10f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, tint = WalnutBrown, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "THE STORY BEHIND",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WalnutBrown,
                                    letterSpacing = 1.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = recipe.description,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = NearBlackWarm.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // ================== ORAL STORY RECORDING ENGINE CARD ==================
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (matchingStory != null) AgedParchment else DarkSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        if (matchingStory != null) {
                            // Listening state
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(WalnutBrown),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "Has spoken audio",
                                            tint = WarmOffWhite,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column {
                                        Text(
                                            text = "SPOKEN TIPS RECORDED",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WalnutBrown,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = "Listen to the storyteller guide",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NearBlackWarm
                                        )
                                    }
                                }

                                // Play button that invokes VM selected story overlay
                                Button(
                                    onClick = { viewModel.selectStory(matchingStory) },
                                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Listen", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            // Encourage recording state
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Record Spoken Instructions",
                                    tint = DarkPrimary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "NO ORAL VOICE TIPS RECORDED YET",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkPrimary,
                                    letterSpacing = 1.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Record a short recording talking about seasoning tricks, heat levels, or how to plate it perfectly.",
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = DarkTextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onRecordVoiceClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepRecordingRed),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("record_recipe_voice_btn")
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Record Oral Story / Tips",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Ingredients Panel
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Assignment, contentDescription = null, tint = WalnutBrown)
                        Text(
                            text = "INGREDIENTS",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = WalnutBrown,
                            letterSpacing = 1.sp
                        )
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recipe.ingredients.split("\n")
                                .filter { it.isNotBlank() }
                                .forEach { ingredient ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(WalnutBrown)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = ingredient,
                                            fontSize = 15.sp,
                                            color = NearBlackWarm
                                        )
                                    }
                                }
                        }
                    }
                }

                // Instructions Panel
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.OutdoorGrill, contentDescription = null, tint = WalnutBrown)
                        Text(
                            text = "DIRECTIONS & STEPS",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = WalnutBrown,
                            letterSpacing = 1.sp
                        )
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            recipe.instructions.split("\n")
                                .filter { it.isNotBlank() }
                                .forEach { step ->
                                    Text(
                                        text = step,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        color = NearBlackWarm
                                    )
                                }
                        }
                    }
                }
            }
        }
    }
}
