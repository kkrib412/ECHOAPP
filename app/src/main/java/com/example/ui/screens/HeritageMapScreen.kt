package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FamilyTreeRelative
import com.example.data.local.LifeEvent
import com.example.data.local.Story
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch

// Predefined geographic markers corresponding to seeded places
data class GeoLocation(val name: String, val lat: Float, val lon: Float)

val PredefinedLocations = mapOf(
    "Iowa State Academy" to GeoLocation("Iowa State Academy", 42.0347f, -93.6201f),
    "Vance Parlor, Family Homestead" to GeoLocation("Vance Parlor", 41.5910f, -93.6037f),
    "Local Mercy Hospital" to GeoLocation("Local Mercy Hospital", 41.6005f, -93.6120f),
    "Backyard Homestead" to GeoLocation("Backyard Homestead", 41.5915f, -93.6035f),
    "Homestead Backyard" to GeoLocation("Backyard Homestead", 41.5915f, -93.6035f),
    "Backyard" to GeoLocation("Backyard Homestead", 41.5915f, -93.6035f),
    "Oak Ridge High School" to GeoLocation("Oak Ridge High School", 41.6140f, -93.5200f),
    "Vance Peach Orchard" to GeoLocation("Vance Peach Orchard", 41.4820f, -93.4110f),
    "Iowa State Library" to GeoLocation("Iowa State Library", 41.5912f, -93.6040f),
    "Midwest Terminal" to GeoLocation("Midwest Railroad Terminal", 41.9300f, -93.6000f),
    "County Fair Grounds" to GeoLocation("County Fair Grounds", 41.4020f, -93.5100f),
    "Homestead Parlor" to GeoLocation("Vance Parlor, Family Homestead", 41.5910f, -93.6037f),
    "The Parlor, Family Home" to GeoLocation("Vance Parlor, Family Homestead", 41.5910f, -93.6037f),
    "Garden Center" to GeoLocation("Garden Center", 41.5850f, -93.5900f),
)

// Helper to project latitude/longitude coordinates dynamically to standard 2D flat plate-carree space
fun getCoordinatesForPlace(placeName: String): Pair<Float, Float> {
    val trimmed = placeName.trim().lowercase()
    
    // Check match in Predefined
    for (key in PredefinedLocations.keys) {
        if (trimmed.contains(key.lowercase()) || key.lowercase().contains(trimmed)) {
            val loc = PredefinedLocations[key]!!
            return Pair(loc.lat, loc.lon)
        }
    }
    
    // Common landmarks outside the general US Midwest
    if (trimmed.contains("chicago")) return Pair(41.8781f, -87.6298f)
    if (trimmed.contains("new york")) return Pair(40.7128f, -74.0060f)
    if (trimmed.contains("california") || trimmed.contains("los angeles")) return Pair(34.0522f, -118.2437f)
    if (trimmed.contains("london")) return Pair(51.5074f, -0.1278f)
    if (trimmed.contains("paris")) return Pair(48.8566f, 2.3522f)
    if (trimmed.contains("boston")) return Pair(42.3601f, -71.0589f)
    if (trimmed.contains("texas") || trimmed.contains("houston")) return Pair(29.7604f, -95.3698f)
    if (trimmed.contains("san francisco")) return Pair(37.7749f, -122.4194f)
    
    // Fallback spread: static deterministic coordinate map range based on title name hash
    val hash = placeName.hashCode()
    val lat = 35.0f + (Math.abs(hash % 1200) / 100f) // between 35 and 47 North (Midwest / US lat range)
    val lon = -115.0f + (Math.abs((hash / 13) % 4500) / 100f) // between -115 and -70 West (US lon range)
    return Pair(lat, lon)
}

// Projection: Standard flat plate-carree focused around North America / Mid-West center
fun getCanvasOffset(lat: Float, lon: Float, canvasWidth: Float, canvasHeight: Float): Offset {
    // For our custom map: we focus the viewport around Latitude 25°N to 52°N, and Longitude -125°W to -65°W
    // Map bounds:
    val minLat = 24.0f
    val maxLat = 53.0f
    val minLon = -126.0f
    val maxLon = -64.0f
    
    // Interpolate offset
    val pctX = (lon - minLon) / (maxLon - minLon)
    val pctY = (maxLat - lat) / (maxLat - minLat)
    
    val x = pctX * canvasWidth
    val y = pctY * canvasHeight
    return Offset(x, y)
}

sealed class MapItem {
    abstract val id: String
    abstract val title: String
    abstract val place: String
    abstract val lat: Float
    abstract val lon: Float
    abstract val year: Int
    abstract val keyPersonName: String

    data class SpokenMemory(val story: Story, override val lat: Float, override val lon: Float, override val keyPersonName: String) : MapItem() {
        override val id: String = story.id
        override val title: String = story.title
        override val place: String = story.placesMentioned?.split(",")?.firstOrNull()?.trim() ?: "Family Backyard Homestead"
        override val year: Int = story.estimatedYear ?: story.timelineYear ?: 1968
    }

    data class LifeMilestone(val event: LifeEvent, override val lat: Float, override val lon: Float, override val keyPersonName: String) : MapItem() {
        override val id: String = event.id
        override val title: String = event.title
        override val place: String = event.place ?: "Homestead"
        override val year: Int = event.eventYear
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun HeritageMapScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val stories by viewModel.stories.collectAsState()
    val lifeEvents by viewModel.lifeEvents.collectAsState()
    val relatives by viewModel.relatives.collectAsState()
    
    // Map items mapping
    val mapItems = remember(stories, lifeEvents, relatives) {
        val list = mutableListOf<MapItem>()
        
        // Match stories
        stories.forEach { story ->
            val placeStr = story.placesMentioned?.split(",")?.firstOrNull()?.trim()
            if (!placeStr.isNullOrEmpty()) {
                val coords = getCoordinatesForPlace(placeStr)
                val relative = relatives.find { r -> story.peopleMentioned?.contains(r.firstName, ignoreCase = true) == true }
                val personName = relative?.let { "${it.firstName} ${it.lastName}" } ?: "Family Memory"
                list.add(MapItem.SpokenMemory(story, coords.first, coords.second, personName))
            }
        }
        
        // Match life events
        lifeEvents.forEach { event ->
            val placeStr = event.place
            if (!placeStr.isNullOrEmpty()) {
                val coords = getCoordinatesForPlace(placeStr)
                val relative = relatives.find { it.id == event.relativeId }
                val personName = relative?.let { "${it.firstName} ${it.lastName}" } ?: "Relative Milestone"
                list.add(MapItem.LifeMilestone(event, coords.first, coords.second, personName))
            }
        }
        
        list
    }

    // Filter properties
    var searchFilter by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") } // ALL, SPOKEN, MILESTONE
    var selectedRelativeFilter by remember { mutableStateOf<FamilyTreeRelative?>(null) }
    
    val filteredMapItems = remember(mapItems, searchFilter, selectedTypeFilter, selectedRelativeFilter) {
        mapItems.filter { item ->
            // Type Match
            val typeMatches = when (selectedTypeFilter) {
                "SPOKEN" -> item is MapItem.SpokenMemory
                "MILESTONE" -> item is MapItem.LifeMilestone
                else -> true
            }
            
            // Relative match
            val relativeMatches = if (selectedRelativeFilter != null) {
                val relativeFirstName = selectedRelativeFilter!!.firstName
                item.keyPersonName.contains(relativeFirstName, ignoreCase = true) || 
                (item is MapItem.LifeMilestone && item.event.relativeId == selectedRelativeFilter!!.id)
            } else true
            
            // Text Search match
            val searchMatches = if (searchFilter.isNotBlank()) {
                item.title.contains(searchFilter, ignoreCase = true) ||
                item.place.contains(searchFilter, ignoreCase = true) ||
                item.keyPersonName.contains(searchFilter, ignoreCase = true)
            } else true
            
            typeMatches && relativeMatches && searchMatches
        }
    }

    // Selected Map Item focus
    var selectedItem by remember { mutableStateOf<MapItem?>(null) }
    var showAddEventDialog by remember { mutableStateOf(false) }

    // Map gesture transformations (Pan and Zoom)
    var scale by remember { mutableStateOf(1.0f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    
    // Zoom/Limits
    val minScale = 0.8f
    val maxScale = 3.5f
    val coroutineScope = rememberCoroutineScope()
    
    // Map dimensions (Large virtual dimension inside which user can pan and zoom)
    val mapWidth = 2200f
    val mapHeight = 1350f

    // Text Measurer for procedurally scale cartography labels
    val textMeasurer = rememberTextMeasurer()

    Column(modifier = modifier.fillMaxSize().background(WarmOffWhite)) {
        
        // --- Floating Search, Filters & Stats Station ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = AgedParchment),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            border = BorderStroke(1.dp, WalnutBrown.copy(0.15f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Search row
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { 
                        searchFilter = it
                        selectedItem = null // reset focus when searching
                    },
                    placeholder = { Text("Search places, ancestors, event titles...", fontSize = 13.sp, color = Color.Gray.copy(0.8f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon", tint = WalnutBrown, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (searchFilter.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchFilter = "" }, modifier = Modifier.size(20.dp)) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = Color.Gray, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    textStyle = TextStyle(fontSize = 13.sp, color = NearBlackWarm),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WalnutBrown,
                        unfocusedBorderColor = WalnutBrown.copy(0.3f),
                        focusedContainerColor = WarmOffWhite,
                        unfocusedContainerColor = WarmOffWhite
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("map_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable Chips Filter Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filter symbol",
                        tint = WalnutBrown,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "ALL",
                                onClick = { selectedTypeFilter = "ALL" },
                                label = { Text("All Markers", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WalnutBrown,
                                    selectedLabelColor = WarmOffWhite
                                ),
                                modifier = Modifier.testTag("filter_all_markers")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "SPOKEN",
                                onClick = { selectedTypeFilter = "SPOKEN" },
                                label = { Text("Spoken Memories", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WalnutBrown,
                                    selectedLabelColor = WarmOffWhite
                                ),
                                modifier = Modifier.testTag("filter_spoken_markers")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "MILESTONE",
                                onClick = { selectedTypeFilter = "MILESTONE" },
                                label = { Text("Life Landmarks", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WalnutBrown,
                                    selectedLabelColor = WarmOffWhite
                                ),
                                modifier = Modifier.testTag("filter_landmark_markers")
                            )
                        }
                    }
                }

                // Relative filter row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedRelativeFilter != null) "Focus: ${selectedRelativeFilter!!.firstName} ${selectedRelativeFilter!!.lastName}" else "Filter by Ancestral Lineage:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MediumWarmBrown
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedRelativeFilter != null) {
                            TextButton(
                                onClick = { selectedRelativeFilter = null },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("Clear Lineage", fontSize = 11.sp, color = DeepRecordingRed, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Short list of relatives
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(relatives) { relative ->
                                val isSelected = selectedRelativeFilter?.id == relative.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) WalnutBrown else WalnutBrown.copy(0.08f))
                                        .clickable { selectedRelativeFilter = if (isSelected) null else relative }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = relative.firstName,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) WarmOffWhite else WalnutBrown
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- MAP VIEW CANVAS & INTERACTIVE ENCLOSURE ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(BorderStroke(2.dp, WalnutBrown), RoundedCornerShape(16.dp))
                .background(Color(0xFFEADCC9)) // Soft Sepia ocean canvas base
                .pointerInput(Unit) {
                    // Touch gesture interpretation for Pan & Zoom
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(minScale, maxScale)
                        
                        // Apply scaled panning
                        val newOffset = offset + pan
                        // Limit offset boundary so container is reachable
                        val maxX = (mapWidth * scale) / 2f
                        val maxY = (mapHeight * scale) / 2f
                        offset = Offset(
                            newOffset.x.coerceIn(-maxX, maxX),
                            newOffset.y.coerceIn(-maxY, maxY)
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // High Fidelity Animated Cartographic Painter Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            ) {
                val compassAccent = Color(0xFF805A36)
                
                // 1. Draw procedurally elegant ocean grid lines (coordinates system)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                val gridStrokeWidth = 1.dp.toPx()
                
                // Draw Latitude parallels (Horizontal)
                for (i in 1..8) {
                    val y = (size.height / 9) * i
                    drawLine(
                        color = compassAccent.copy(alpha = 0.12f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = gridStrokeWidth,
                        pathEffect = dashEffect
                    )
                }

                // Draw Longitude meridians (Vertical)
                for (i in 1..9) {
                    val x = (size.width / 10) * i
                    drawLine(
                        color = compassAccent.copy(alpha = 0.12f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = gridStrokeWidth,
                        pathEffect = dashEffect
                    )
                }

                // 2. Draw procedural simplified continental boundaries of Midwest/USA Coastline
                // Let's create an elegant wave path that simulates landmass curves
                val landmassColor = Color(0xFFFAF6F0) // Antique parchment land fill
                val landBorderColor = Color(0xFFC4AD93) // soft contour trace

                val landPath = Path().apply {
                    // Approximate North American central land contours mapped to flat canvas percentage coordinates
                    moveTo(0f, size.height * 0.1f)
                    
                    // Hudson Bay / Northern Canada curve
                    quadraticTo(size.width * 0.3f, size.height * 0.05f, size.width * 0.5f, size.height * 0.15f)
                    // East Coast curve
                    cubicTo(size.width * 0.65f, size.height * 0.25f, size.width * 0.75f, size.height * 0.35f, size.width * 0.85f, size.height * 0.45f)
                    // Florida peninsula protruding bulge
                    cubicTo(size.width * 0.88f, size.height * 0.6f, size.width * 0.82f, size.height * 0.72f, size.width * 0.8f, size.height * 0.75f)
                    // Gulf Coast curve of Texas
                    cubicTo(size.width * 0.65f, size.height * 0.8f, size.width * 0.5f, size.height * 0.82f, size.width * 0.45f, size.height * 0.85f)
                    // Mexico bend
                    quadraticTo(size.width * 0.3f, size.height * 0.95f, size.width * 0.2f, size.height * 0.98f)
                    // West Coast curve back north
                    cubicTo(size.width * 0.15f, size.height * 0.75f, size.width * 0.08f, size.height * 0.5f, 0f, size.height * 0.35f)
                    
                    close()
                }

                // Draw solid landmass filling
                drawPath(
                    path = landPath,
                    color = landmassColor
                )

                // Draw land borders
                drawPath(
                    path = landPath,
                    color = landBorderColor,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Draw some mini islands to enrich look
                drawCircle(color = landmassColor, radius = 25f, center = Offset(size.width * 0.88f, size.height * 0.35f))
                drawCircle(color = landBorderColor, radius = 25f, center = Offset(size.width * 0.88f, size.height * 0.35f), style = Stroke(width = 1.dp.toPx()))

                // 3. Draw stunning historical Wind Rose / Compass in North-West corner
                val compassX = size.width * 0.15f
                val compassY = size.height * 0.25f
                
                // Draw circular degree guide
                drawCircle(
                    color = compassAccent.copy(alpha = 0.2f),
                    center = Offset(compassX, compassY),
                    radius = 120f,
                    style = Stroke(width = 2f)
                )
                
                // Drawn compass cardinal directions star lines
                drawLine(
                    color = compassAccent.copy(alpha = 0.4f),
                    start = Offset(compassX - 140f, compassY),
                    end = Offset(compassX + 140f, compassY),
                    strokeWidth = 3f
                )
                drawLine(
                    color = compassAccent.copy(alpha = 0.4f),
                    start = Offset(compassX, compassY - 140f),
                    end = Offset(compassX, compassY + 140f),
                    strokeWidth = 3f
                )

                // Diagonal pointers
                drawLine(
                    color = compassAccent.copy(alpha = 0.25f),
                    start = Offset(compassX - 100f, compassY - 100f),
                    end = Offset(compassX + 100f, compassY + 100f),
                    strokeWidth = 2f
                )
                drawLine(
                    color = compassAccent.copy(alpha = 0.25f),
                    start = Offset(compassX - 100f, compassY + 100f),
                    end = Offset(compassX + 100f, compassY - 100f),
                    strokeWidth = 2f
                )

                // Render beautiful Compass Labels "N W E S"
                val textStyle = TextStyle(fontFamily = FontFamily.Serif, fontSize = 10.sp, color = compassAccent.copy(0.6f), fontWeight = FontWeight.Bold)
                drawTextCustom(textMeasurer, "N", compassX - 10f, compassY - 170f, textStyle)
                drawTextCustom(textMeasurer, "S", compassX - 8f, compassY + 145f, textStyle)
                drawTextCustom(textMeasurer, "W", compassX - 175f, compassY - 14f, textStyle)
                drawTextCustom(textMeasurer, "E", compassX + 150f, compassY - 14f, textStyle)

                // 4. Stylized title text in South-West corner
                val titleStyle = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 12.sp, color = compassAccent.copy(0.5f), fontWeight = FontWeight.Bold)
                drawTextCustom(textMeasurer, "♣ HERITAGE GEOGRAPHICAL MAP ♣", size.width * 0.05f, size.height * 0.9f, titleStyle)
            }

            // 5. Draw Dynamic Coordinate Pins using Compose overlay elements
            // We overlay them directly inside the Box so they are interactive and clickable!
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                val availableWidth = constraints.maxWidth.toFloat()
                val availableHeight = constraints.maxHeight.toFloat()

                // Render all interactive points
                filteredMapItems.forEach { item ->
                    val offsetPin = getCanvasOffset(item.lat, item.lon, availableWidth, availableHeight)
                    val isSelected = selectedItem?.id == item.id

                    // Translate position to virtual offset with scale-correction
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (offsetPin.x / scale - 12.dp.value).dp,
                                y = (offsetPin.y / scale - 28.dp.value).dp
                            )
                            .graphicsLayer(
                                scaleX = if (isSelected) 1.25f else 1.0f,
                                scaleY = if (isSelected) 1.25f else 1.0f
                            )
                            .clickable {
                                selectedItem = item
                            }
                            .testTag("pin_${item.id}"),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            // Predefined location label tooltip on hover/click or always visible
                            if (isSelected) {
                                Surface(
                                    color = AgedParchment,
                                    border = BorderStroke(1.dp, WalnutBrown),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.padding(bottom = 2.dp)
                                ) {
                                    Text(
                                        text = "${item.place} (${item.year})",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NearBlackWarm,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // The Pin visual anchor
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (item) {
                                            is MapItem.SpokenMemory -> WalnutBrown
                                            is MapItem.LifeMilestone -> DeepRecordingRed
                                        }
                                    )
                                    .border(1.5.dp, WarmOffWhite, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (item) {
                                        is MapItem.SpokenMemory -> Icons.Default.Mic
                                        is MapItem.LifeMilestone -> Icons.Default.Star
                                    },
                                    contentDescription = null,
                                    tint = WarmOffWhite,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            
                            // Visual droplet anchor down-arrow
                            Box(
                                modifier = Modifier
                                    .size(6.dp, 4.dp)
                                    .background(
                                        color = when (item) {
                                            is MapItem.SpokenMemory -> WalnutBrown
                                            is MapItem.LifeMilestone -> DeepRecordingRed
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            // Quick Map Helper Controls Panel (floating inside box)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Zoom In
                SmallFloatingActionButton(
                    onClick = { scale = (scale + 0.3f).coerceAtMost(maxScale) },
                    containerColor = AgedParchment,
                    contentColor = WalnutBrown,
                    modifier = Modifier.size(36.dp).testTag("zoom_in_btn")
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
                }

                // Zoom Out
                SmallFloatingActionButton(
                    onClick = { scale = (scale - 0.3f).coerceAtLeast(minScale) },
                    containerColor = AgedParchment,
                    contentColor = WalnutBrown,
                    modifier = Modifier.size(36.dp).testTag("zoom_out_btn")
                ) {
                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
                }

                // Center view
                SmallFloatingActionButton(
                    onClick = {
                        scale = 1.0f
                        offset = Offset.Zero
                    },
                    containerColor = AgedParchment,
                    contentColor = WalnutBrown,
                    modifier = Modifier.size(36.dp).testTag("center_map_btn")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Recenter", modifier = Modifier.size(18.dp))
                }
            }

            // Floating Landmark pin button on the map
            LargeFloatingActionButton(
                onClick = { showAddEventDialog = true },
                containerColor = WalnutBrown,
                contentColor = WarmOffWhite,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(56.dp)
                    .testTag("fab_add_geo_landmark")
            ) {
                Icon(Icons.Default.AddLocationAlt, contentDescription = "Add Landmark", modifier = Modifier.size(24.dp))
            }
        }

        // --- ACTIVE LANDMARK POPUP DETAILS CARD (At the bottom of map) ---
        AnimatedVisibility(
            visible = selectedItem != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            selectedItem?.let { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focused_landmark_card"),
                    colors = CardDefaults.cardColors(containerColor = AgedParchment),
                    border = BorderStroke(1.5.dp, WalnutBrown),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left Visual type column
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (item) {
                                        is MapItem.SpokenMemory -> WalnutBrown.copy(0.12f)
                                        is MapItem.LifeMilestone -> DeepRecordingRed.copy(0.12f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (item) {
                                    is MapItem.SpokenMemory -> Icons.Default.Audiotrack
                                    is MapItem.LifeMilestone -> Icons.Default.Cake
                                },
                                contentDescription = null,
                                tint = when (item) {
                                    is MapItem.SpokenMemory -> WalnutBrown
                                    is MapItem.LifeMilestone -> DeepRecordingRed
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Text detail body
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.year} • Landmark",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MediumWarmBrown
                                )

                                IconButton(
                                    onClick = { selectedItem = null },
                                    modifier = Modifier.size(24.dp).testTag("close_pinfocus_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close description", tint = Color.Gray, modifier = Modifier.size(14.dp))
                                }
                            }

                            Text(
                                text = item.title,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = NearBlackWarm
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Place, contentDescription = null, tint = WalnutBrown, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = item.place,
                                    fontSize = 11.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = WalnutBrown,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = item.keyPersonName,
                                    fontSize = 11.sp,
                                    color = Color.DarkGray
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Expanded description according to subclass
                            when (item) {
                                is MapItem.SpokenMemory -> {
                                    val story = item.story
                                    Text(
                                        text = story.description,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = NearBlackWarm
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Direct Voice Playback controller inside Landmark panel
                                    val isPlaying by viewModel.isPlaying.collectAsState()
                                    val playProgress by viewModel.playbackProgress.collectAsState()
                                    val activePlaybackStory by viewModel.selectedStory.collectAsState()
                                    val context = LocalContext.current
                                    val isThisActive = (activePlaybackStory?.id == story.id)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(WalnutBrown.copy(0.08f))
                                            .padding(6.dp),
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
                                                modifier = Modifier.size(28.dp).testTag("play_pinstory_btn")
                                            ) {
                                                Icon(
                                                    imageVector = if (isThisActive && isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                                    contentDescription = "Trigger oral history audio option",
                                                    tint = WalnutBrown,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isThisActive && isPlaying) "Listening to spoken archive..." else "Listen Spoken Account",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = WalnutBrown
                                            )
                                        }

                                        if (isThisActive) {
                                            LinearProgressIndicator(
                                                progress = playProgress,
                                                color = WalnutBrown,
                                                trackColor = WalnutBrown.copy(0.12f),
                                                modifier = Modifier
                                                    .width(70.dp)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                            )
                                        }
                                    }
                                }
                                is MapItem.LifeMilestone -> {
                                    val ev = item.event
                                    Text(
                                        text = ev.description ?: "Chronicle details of this major historical family branch milestone.",
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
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

    if (showAddEventDialog) {
        val context = LocalContext.current
        AddMapLandmarkDialog(
            relatives = relatives,
            onDismiss = { showAddEventDialog = false },
            onSave = { name, year, place, desc, relativeId ->
                viewModel.saveLifeEvent(
                    relativeId = relativeId,
                    title = name,
                    description = desc,
                    eventYear = year,
                    place = place
                )
                Toast.makeText(context, "Landmark saved on Heritage Map!", Toast.LENGTH_SHORT).show()
                showAddEventDialog = false
            }
        )
    }
}

// Procedural DrawText Custom Helper for drawing map labels (workaround for Canvas text)
private fun DrawScope.drawTextCustom(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    x: Float,
    y: Float,
    style: TextStyle
) {
    val textLayoutResult = textMeasurer.measure(
        text = text,
        style = style
    )
    drawText(
        textLayoutResult = textLayoutResult,
        topLeft = Offset(x, y)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMapLandmarkDialog(
    relatives: List<FamilyTreeRelative>,
    onDismiss: () -> Unit,
    onSave: (String, Int, String, String?, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var yearStr by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    
    // Family Member pick dropdown
    var selectedRelative by remember { mutableStateOf(relatives.firstOrNull()) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Map Cherished Landmark",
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tag a coordinate-mapped event onto the heritage archive book.", fontSize = 11.sp, color = Color.Gray)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Landmark Title (e.g., Summer Parlor Vows)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_landmark_title"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )

                OutlinedTextField(
                    value = yearStr,
                    onValueChange = { yearStr = it },
                    label = { Text("Year (e.g., 1989)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_landmark_year"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )

                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = { Text("Location Name (e.g., Ames, IA)") },
                    placeholder = { Text("e.g. Backyard Homestead, County Fair Grounds") },
                    modifier = Modifier.fillMaxWidth().testTag("add_landmark_place"),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Narrative Sketch Description") },
                    modifier = Modifier.fillMaxWidth().testTag("add_landmark_description"),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WalnutBrown, cursorColor = WalnutBrown)
                )

                // Dropdown Selector to associate relative
                Text("Belongs To Which Relative?", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MediumWarmBrown)
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, WalnutBrown.copy(0.3f), RoundedCornerShape(8.dp))
                        .clickable { dropdownExpanded = true }
                        .background(WarmOffWhite)
                        .padding(12.dp)
                        .testTag("dropdown_select_relative")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedRelative?.let { "${it.firstName} ${it.lastName} (${it.relationship})" } ?: "General Family Event",
                            fontSize = 13.sp,
                            color = NearBlackWarm
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown expand", tint = WalnutBrown)
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        scrollState = rememberScrollState(),
                        modifier = Modifier.background(WarmOffWhite).testTag("relative_dropdown_menu")
                    ) {
                        relatives.forEach { rel ->
                            DropdownMenuItem(
                                text = { Text("${rel.firstName} ${rel.lastName} (${rel.relationship})", fontSize = 13.sp, color = NearBlackWarm) },
                                onClick = {
                                    selectedRelative = rel
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val year = yearStr.toIntOrNull() ?: 1980
                    val relId = selectedRelative?.id ?: ""
                    if (title.isNotBlank() && place.isNotBlank() && relId.isNotBlank()) {
                        onSave(title, year, place, description, relId)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                modifier = Modifier.testTag("save_landmark_btn")
            ) {
                Text("Pin Landmark", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}
