package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Story
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import java.io.File
import java.util.Locale
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryDetailScreen(
    story: Story,
    viewModel: MainViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.playbackProgress.collectAsState()
    val positionMs by viewModel.playbackPositionMs.collectAsState()
    val durationMs by viewModel.playbackDurationMs.collectAsState()

    val scrollState = rememberScrollState()

    // Trigger auto-play when screen opens to respect natural elder UX
    LaunchedEffect(story.id) {
        viewModel.playStory(story, context)
    }

    // State holders for image gallery sub-actions
    var selectedPhotoForPreview by remember { mutableStateOf<String?>(null) }
    var showPinPhotoDialog by remember { mutableStateOf(false) }

    val attachedPhotos = remember(story.thumbnailUrl) {
        story.thumbnailUrl?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
    }

    AlertDialog(
        onDismissRequest = {
            viewModel.stopStory()
            onClose()
        },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxSize()
            .background(WarmOffWhite)
            .padding(WindowInsets.statusBars.asPaddingValues())
            .testTag("story_detail_dialog"),
        content = {
            Scaffold(
                containerColor = WarmOffWhite,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = "Preserved Memory",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = NearBlackWarm
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = WarmOffWhite),
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    viewModel.stopStory()
                                    onClose()
                                },
                                modifier = Modifier.testTag("story_detail_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close details",
                                    tint = NearBlackWarm
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleFavorite(story) },
                                modifier = Modifier.testTag("story_detail_favorite")
                            ) {
                                Icon(
                                    imageVector = if (story.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite memory",
                                    tint = if (story.isFavorite) DeepRecordingRed else NearBlackWarm
                                )
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 24.dp)
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // Decades and estimated years badge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        story.estimatedYear?.let { year ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WalnutBrown)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                TEXT_LABEL(text = "YEAR $year", color = WarmOffWhite)
                            }
                        }

                        story.emotionalTone?.let { tone ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WalnutBrown.copy(0.12f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "♥ Tone: $tone",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WalnutBrown
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Title
                    Text(
                        text = story.title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        color = NearBlackWarm,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Description text
                    Text(
                        text = story.description,
                        fontSize = 15.sp,
                        color = MediumWarmBrown,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // POLAROID SNAPSHOTS ARCHIVE SECTION (Fulfilling photo details request)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "FAMILY POLAROID SNAPS",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 2.sp,
                                color = MediumWarmBrown
                            )
                            Text(
                                text = "${attachedPhotos.size} pinned",
                                fontSize = 12.sp,
                                color = WalnutBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        ) {
                            items(attachedPhotos) { photoKey ->
                                PolaroidPhotoFrame(
                                    photoKey = photoKey,
                                    storyTitle = story.title,
                                    estimatedYear = story.estimatedYear,
                                    onClick = { selectedPhotoForPreview = photoKey }
                                )
                            }
                            item {
                                AddPolaroidCardButton(
                                    onAddClick = { showPinPhotoDialog = true }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ACTIVE AUDIO PLAYER SCRUBBER CENTER (Tactile touch targets for seniors)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AgedParchment),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, WalnutBrown.copy(0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val currentSec = positionMs / 1000
                                val totalSec = durationMs / 1000
                                Text(
                                    text = String.format("%02d:%02d", currentSec / 60, currentSec % 60),
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = NearBlackWarm
                                )

                                Text(
                                    text = String.format("%02d:%02d", totalSec / 60, totalSec % 60),
                                    fontSize = 14.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = NearBlackWarm
                                )
                            }

                            // Tactile Scrubber
                            Slider(
                                value = progress,
                                onValueChange = { viewModel.seekStory(it) },
                                colors = SliderDefaults.colors(
                                    thumbColor = WalnutBrown,
                                    activeTrackColor = WalnutBrown,
                                    inactiveTrackColor = WalnutBrown.copy(0.2f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audio_playback_slider")
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Play and Pause Buttons with beautiful design (Touch Target size 56dp minimum)
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(WalnutBrown)
                                    .clickable {
                                        if (isPlaying) viewModel.pauseStory() else viewModel.resumeStory()
                                    }
                                    .testTag("playback_toggle_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = WarmOffWhite,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // SECTION 1: GOLDEN QUOTE HIGHLIGHT
                    story.aiGoldenQuote?.let { quote ->
                        Text(
                            text = "GOLDEN MEMORY QUOTE",
                            style = MaterialTheme.typography.labelLarge,
                            color = WalnutBrown,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(alpha = 0.4f)),
                            border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = quote,
                                fontStyle = FontStyle.Italic,
                                fontFamily = FontFamily.Serif,
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                color = NearBlackWarm,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // SECTION 2: THE TRANSCRIPT
                    Text(
                        text = "WORD-FOR-WORD TRANSCRIPT",
                        style = MaterialTheme.typography.labelLarge,
                        color = WalnutBrown,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AgedParchment),
                        border = BorderStroke(1.dp, WalnutBrown.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            story.transcriptText?.let { transcript ->
                                Text(
                                    text = transcript,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 17.sp, // large clear typography for reading
                                    lineHeight = 26.sp,
                                    color = NearBlackWarm
                                )
                            } ?: Text(
                                text = "Transcription is running in the background.",
                                fontSize = 15.sp,
                                fontStyle = FontStyle.Italic,
                                color = MediumWarmBrown
                              )
                        }
                    }
                }
            }

            // Expanded Preview Modal
            selectedPhotoForPreview?.let { key ->
                PhotoPreviewDialog(
                    photoKey = key,
                    storyTitle = story.title,
                    estimatedYear = story.estimatedYear,
                    onClose = { selectedPhotoForPreview = null }
                )
            }

            // Pin Photo Selector Choice
            if (showPinPhotoDialog) {
                PinPhotoDialog(
                    onDismiss = { showPinPhotoDialog = false },
                    onSelect = { chosenPhoto ->
                        val currentList = story.thumbnailUrl
                        val newList = if (currentList.isNullOrBlank()) {
                            chosenPhoto
                        } else {
                            val list = currentList.split(",").filter { it.isNotBlank() }
                            if (list.contains(chosenPhoto)) currentList else "$currentList,$chosenPhoto"
                        }
                        viewModel.updateStory(story.copy(thumbnailUrl = newList))
                        showPinPhotoDialog = false
                    }
                )
            }
        }
    )
}

@Composable
fun TEXT_LABEL(text: String, color: Color) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = color
    )
}

// --------------------------------------------------------------------------------------
// GORGEOUS RETRO VECTOR ART & DECORATIVE COMPOSABLES (VIBRANT & ACCESSIBLE)
// --------------------------------------------------------------------------------------

@Composable
fun RetroPhoto(photoKey: String, modifier: Modifier = Modifier) {
    if (photoKey.startsWith("/") || (!photoKey.startsWith("photo_") && photoKey.isNotBlank())) {
        AsyncImage(
            model = File(photoKey),
            contentDescription = "Family Heirloom or Document Photo",
            modifier = modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        return
    }

    val brush = remember(photoKey) {
        Brush.verticalGradient(
            colors = when (photoKey) {
                "photo_backyard" -> listOf(Color(0xFFE5A65D), Color(0xFF8B5A2B)) // Golden sunset
                "photo_parlor" -> listOf(Color(0xFF3F2B1D), Color(0xFF1E120A))   // Mahogany hearth
                "photo_wedding" -> listOf(Color(0xFFEDE6D6), Color(0xFFBFAF9F))  // Champagne lace
                "photo_holiday" -> listOf(Color(0xFF163C24), Color(0xFF0F2012))  // Christmas moss
                "photo_roadtrip" -> listOf(Color(0xFF3B5998), Color(0xFFD35400)) // Open road twilight
                "photo_childhood" -> listOf(Color(0xFF4A6B82), Color(0xFF2C3E50)) // Nostalgia denim
                else -> listOf(Color(0xFF8F7A66), Color(0xFF5C4D3C))              // Sepia vault
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            when (photoKey) {
                "photo_backyard" -> {
                    // Sunset Sun
                    drawCircle(
                        color = Color(0xFFFEE180),
                        radius = h * 0.28f,
                        center = Offset(w * 0.5f, h * 0.42f)
                    )
                    // Trunk
                    val path = Path().apply {
                        moveTo(w * 0.46f, h)
                        lineTo(w * 0.49f, h * 0.6f)
                        lineTo(w * 0.41f, h * 0.52f)
                        lineTo(w * 0.49f, h * 0.48f)
                        lineTo(w * 0.51f, h * 0.48f)
                        lineTo(w * 0.59f, h * 0.52f)
                        lineTo(w * 0.51f, h * 0.60f)
                        lineTo(w * 0.54f, h)
                        close()
                    }
                    drawPath(path, Color(0xFF40220F))
                    // Leaves Crown
                    drawCircle(
                        color = Color(0xFF275F38),
                        radius = h * 0.22f,
                        center = Offset(w * 0.46f, h * 0.4f)
                    )
                    drawCircle(
                        color = Color(0xFF327A49),
                        radius = h * 0.18f,
                        center = Offset(w * 0.54f, h * 0.35f)
                    )
                }
                "photo_parlor" -> {
                    // Stone fireplace outline
                    val chimney = Path().apply {
                        moveTo(w * 0.2f, h)
                        lineTo(w * 0.2f, h * 0.35f)
                        lineTo(w * 0.8f, h * 0.35f)
                        lineTo(w * 0.8f, h)
                        close()
                    }
                    drawPath(chimney, Color(0xFF5A2A1E))
                    // Hearth
                    val hearth = Path().apply {
                        moveTo(w * 0.32f, h)
                        lineTo(w * 0.32f, h * 0.52f)
                        quadraticTo(w * 0.5f, h * 0.46f, w * 0.68f, h * 0.52f)
                        lineTo(w * 0.68f, h)
                        close()
                    }
                    drawPath(hearth, Color(0xFF151515))
                    // Orange fire glow
                    val fire = Path().apply {
                        moveTo(w * 0.42f, h)
                        quadraticTo(w * 0.5f, h * 0.6f, w * 0.58f, h)
                        close()
                    }
                    drawPath(fire, Color(0xFFE67E22))
                    drawCircle(Color(0xFFF1C40F), h * 0.06f, Offset(w * 0.5f, h * 0.85f))
                }
                "photo_wedding" -> {
                    // Wedding Ring intersections
                    drawCircle(
                        color = Color(0xFFD4AF37),
                        radius = h * 0.18f,
                        center = Offset(w * 0.43f, h * 0.5f),
                        style = Stroke(width = 10f)
                    )
                    drawCircle(
                        color = Color(0xFFD4AF37),
                        radius = h * 0.18f,
                        center = Offset(w * 0.57f, h * 0.5f),
                        style = Stroke(width = 10f)
                    )
                    // Floating tiny red hearts
                    drawCircle(Color(0xFFE74C3C), h * 0.04f, Offset(w * 0.5f, h * 0.25f))
                }
                "photo_holiday" -> {
                    // Christmas Tree Profile
                    val tree = Path().apply {
                        moveTo(w * 0.5f, h * 0.22f)
                        lineTo(w * 0.25f, h * 0.82f)
                        lineTo(w * 0.75f, h * 0.82f)
                        close()
                    }
                    drawPath(tree, Color(0xFF1E5C2D))
                    // Star on top
                    drawCircle(Color(0xFFF1C40F), 12f, Offset(w * 0.5f, h * 0.2f))
                    // Mini colorful light points
                    drawCircle(Color(0xFFE73C3C), 6f, Offset(w * 0.42f, h * 0.55f))
                    drawCircle(Color(0xFF3498DB), 6f, Offset(w * 0.58f, h * 0.68f))
                    drawCircle(Color(0xFFFFF176), 6f, Offset(w * 0.5f, h * 0.45f))
                }
                "photo_roadtrip" -> {
                    // Scenic Road towards Golden Sun
                    drawCircle(Color(0xFFF39C12), h * 0.2f, Offset(w * 0.5f, h * 0.5f))
                    // Road lines converging to the center horizon
                    val road = Path().apply {
                        moveTo(w * 0.46f, h * 0.55f)
                        lineTo(w * 0.1f, h)
                        lineTo(w * 0.9f, h)
                        lineTo(w * 0.54f, h * 0.55f)
                        close()
                    }
                    drawPath(road, Color(0xFF2C3E50))
                }
                "photo_childhood" -> {
                    // Wooden rocking toy arc
                    drawArc(
                        color = Color(0xFFBCAAA4),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * 0.2f, h * 0.5f),
                        size = Size(w * 0.6f, h * 0.35f),
                        style = Stroke(width = 14f)
                    )
                    // Rocking horse saddle box
                    drawRect(
                        color = Color(0xFF8D6E63),
                        topLeft = Offset(w * 0.38f, h * 0.42f),
                        size = Size(w * 0.24f, h * 0.16f)
                    )
                }
                else -> {
                    // Vintage Family Archive Crest
                    drawCircle(
                        color = Color(0xFFEDE6D6).copy(0.12f),
                        radius = h * 0.35f,
                        center = Offset(w * 0.5f, h * 0.5f)
                    )
                    drawCircle(
                        color = Color(0xFFD4AF37),
                        radius = h * 0.13f,
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = 4f)
                    )
                }
            }
        }
    }
}

@Composable
fun PolaroidPhotoFrame(
    photoKey: String,
    storyTitle: String,
    estimatedYear: Int?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .fillMaxHeight()
            .clickable { onClick() }
            .testTag("polaroid_card_$photoKey"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, AgedParchment.copy(0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            // Retro Vector Illustration Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
            ) {
                RetroPhoto(photoKey = photoKey)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Text Label Box (Polaroid handwritten-style margins)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val caption = when (photoKey) {
                    "photo_backyard" -> "Setting Root"
                    "photo_parlor" -> "The Parlor"
                    "photo_wedding" -> "Lace Rings"
                    "photo_holiday" -> "Christmas Pines"
                    "photo_roadtrip" -> "Sunset Highway"
                    "photo_childhood" -> "First Rocking"
                    else -> "Preserved snap"
                }

                Text(
                    text = caption,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.DarkGray,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = estimatedYear?.let { "est. $it" } ?: "Archives",
                    fontSize = 9.sp,
                    fontFamily = FontFamily.SansSerif,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun AddPolaroidCardButton(onAddClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .fillMaxHeight()
            .clickable { onAddClick() },
        colors = CardDefaults.cardColors(containerColor = AgedParchment.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.5.dp, WalnutBrown.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.AddCircleOutline,
                contentDescription = "Pin new photo",
                tint = WalnutBrown,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Pin Polaroid",
                fontFamily = FontFamily.Serif,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = WalnutBrown,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Attach photo",
                fontSize = 10.sp,
                color = MediumWarmBrown,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoPreviewDialog(
    photoKey: String,
    storyTitle: String,
    estimatedYear: Int?,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.85f)),
        content = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                // Expanded polaroid center
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .aspectRatio(0.76f)
                        .clickable(enabled = false) {}, // Consume clicks
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            RetroPhoto(photoKey = photoKey)
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        val (caption, details) = when (photoKey) {
                            "photo_backyard" -> Pair("Setting Root in our Backyard", "We planted the grand walnut sapling. It now stands 50 feet tall, offering memories for multiple generations of our babies.")
                            "photo_parlor" -> Pair("Cozy Parlor Wedding", "Lit every lantern and cooked hand-spun warm wedding cherry pies in the cold winter storm. Warmest parlor in the world.")
                            "photo_wedding" -> Pair("Lace Wedding Rings", "Arthur Vance and Beatrice Vance wedding day. Arthur played the fiddle around the warm cabin logs.")
                            "photo_holiday" -> Pair("Nostalgic Christmas Pine", "Grandma Eleanor and Grandfather Thomas' very first hand-selected pine needles smelling of peppermint and smoke.")
                            "photo_roadtrip" -> Pair("Sunset Route Family Drive", "Thomas driving our vintage station wagon over the high red-rock mountains towards California.")
                            "photo_childhood" -> Pair("Nostalgic Play rocking Horse", "The wooden rocker Charles designed, sanded, and varnished down in his woodworking shop.")
                            else -> Pair("Preserved Family Archive Snap", "Captured family heirloom photo documenting precious heritage moments and emotional connections.")
                        }

                        Text(
                            text = caption,
                            fontFamily = FontFamily.Serif,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = NearBlackWarm,
                            textAlign = TextAlign.Start
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = details,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = Color.DarkGray,
                            textAlign = TextAlign.Start
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "HISTORICAL VAULT ITEM",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.LightGray,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = estimatedYear?.let { "Est. Year $it" } ?: "Heritage",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                color = WalnutBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun PinPhotoDialog(
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val templates = listOf(
        Pair("photo_wedding", "Arthur's Gold Wedding Day"),
        Pair("photo_holiday", "Grandma's Christmas Pines"),
        Pair("photo_roadtrip", "Mountain Road Station wagon"),
        Pair("photo_childhood", "Sanded Toy Rocking Horse"),
        Pair("photo_backyard", "Setting Root Walnut tree"),
        Pair("photo_parlor", "Parlor Cherry Pies Hearth")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pin Nostalgic Polaroid",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Select a historical snapshot or nostalgic heirloom memory to attach to this active audio archive:",
                    fontSize = 14.sp,
                    color = MediumWarmBrown
                )
                
                templates.forEach { (key, title) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AgedParchment.copy(0.4f))
                            .clickable { onSelect(key) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(4.dp))
                        ) {
                            RetroPhoto(photoKey = key)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = title,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NearBlackWarm
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = WalnutBrown)
            }
        }
    )
}
