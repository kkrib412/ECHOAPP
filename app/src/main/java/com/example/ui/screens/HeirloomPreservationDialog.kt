package com.example.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.io.File

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HeirloomPreservationDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val recordPermissionState = rememberPermissionState(Manifest.permission.RECORD_AUDIO)
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var estimatedYearText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Physical Heirloom") }
    var capturedPhotoPath by remember { mutableStateOf<String?>(null) }

    val isRecording by viewModel.isRecording.collectAsState()
    val isRecordingPaused by viewModel.isRecordingPaused.collectAsState()
    val recordingSeconds by viewModel.recordingSeconds.collectAsState()
    val amplitude by viewModel.waveformAmplitude.collectAsState()
    val isTempPlaying by viewModel.isPlaying.collectAsState()

    val categories = listOf(
        "Physical Heirloom",
        "Historical Document",
        "Old Photograph",
        "Handwritten Letter",
        "Family Recipe",
        "Other Vault Item"
    )

    // Launchers for Camera & Gallery
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            try {
                val file = File(context.cacheDir, "heirloom_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                capturedPhotoPath = file.absolutePath
                Toast.makeText(context, "Heirloom photo captured successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to save captured photo: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val file = File(context.cacheDir, "heirloom_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                capturedPhotoPath = file.absolutePath
                Toast.makeText(context, "Heirloom image selected!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to copy image: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Dialog(
        onDismissRequest = {
            viewModel.cancelRecording()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = WarmOffWhite,
            modifier = Modifier
                .fillMaxSize()
                .padding(WindowInsets.statusBars.asPaddingValues())
                .testTag("heirloom_preservation_scaffold"),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "Preserve Heirloom",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = NearBlackWarm,
                            fontSize = 20.sp
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = WarmOffWhite),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                viewModel.cancelRecording()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("heirloom_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = NearBlackWarm)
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
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "HEIRLOOM DOCUMENTATION STATION",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    color = WalnutBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Digitize and Narrate Vault Items",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = NearBlackWarm,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Capture a high-quality photo of physical heirlooms, historical papers, or letters. Then, record a short oral narrative explaining its provenance so it's always remembered.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MediumWarmBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // SECTION 1: PHOTO CAPTURING AREA
                Card(
                    colors = CardDefaults.cardColors(containerColor = AgedParchment),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, WalnutBrown.copy(0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "1. CAPTURE HEALTHY SPECIMEN PHOTO",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = WalnutBrown,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (capturedPhotoPath == null) {
                            // Blank state of Polaroid frame
                            Box(
                                modifier = Modifier
                                    .size(160.dp, 190.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(BorderStroke(1.dp, Color.LightGray), RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (cameraPermissionState.status.isGranted) {
                                            cameraLauncher.launch()
                                        } else {
                                            cameraPermissionState.launchPermissionRequest()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Capture Heirloom",
                                        tint = MediumWarmBrown.copy(0.6f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Tap to Capture",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MediumWarmBrown
                                    )
                                    Text(
                                        text = "Camera viewfinder",
                                        fontSize = 10.sp,
                                        color = MediumWarmBrown.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        } else {
                            // Beautiful Polaroid snapshot frame
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, AgedParchment.copy(0.7f)),
                                modifier = Modifier
                                    .size(170.dp, 210.dp)
                                    .testTag("heirloom_photo_preview")
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(2.dp))
                                    ) {
                                        AsyncImage(
                                            model = File(capturedPhotoPath!!),
                                            contentDescription = "Heirloom Photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )

                                        // Delete / Clear button overlayed
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(0.6f))
                                                .clickable { capturedPhotoPath = null },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = title.ifBlank { "Nostalgic Heirloom" },
                                        fontFamily = FontFamily.Serif,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 12.sp,
                                        color = NearBlackWarm,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    if (cameraPermissionState.status.isGranted) {
                                        cameraLauncher.launch()
                                    } else {
                                        cameraPermissionState.launchPermissionRequest()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("heirloom_capture_btn")
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Use Camera", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                border = BorderStroke(1.1.dp, WalnutBrown),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("heirloom_gallery_btn")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = WalnutBrown, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import Photo", fontSize = 12.sp, color = WalnutBrown, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // SECTION 2: INPUT FIELDS
                Card(
                    colors = CardDefaults.cardColors(containerColor = AgedParchment),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, WalnutBrown.copy(0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "2. CATALOG DETAILS",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = WalnutBrown
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Heirloom or Document Name", fontSize = 13.sp) },
                            placeholder = { Text("e.g. Great-Grandfather Arthur's Pocket Watch", fontSize = 13.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("heirloom_title_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = WalnutBrown,
                                focusedLabelColor = WalnutBrown,
                                cursorColor = WalnutBrown
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Category:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MediumWarmBrown
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Category choice flow
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { cat ->
                                    val isSelected = selectedCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) WalnutBrown else Color.Transparent)
                                            .border(
                                                BorderStroke(1.dp, if (isSelected) WalnutBrown else MediumWarmBrown.copy(0.4f)),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { selectedCategory = cat }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = cat,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MediumWarmBrown
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = estimatedYearText,
                                onValueChange = { estimatedYearText = it },
                                label = { Text("Estimated Year", fontSize = 13.sp) },
                                placeholder = { Text("e.g. 1945", fontSize = 13.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("heirloom_year_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = WalnutBrown,
                                    focusedLabelColor = WalnutBrown,
                                    cursorColor = WalnutBrown
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("The Story or Provenance Notes", fontSize = 13.sp) },
                            placeholder = { Text("Where did this come from? Who did it belong to? Why is it historically significant in your family?", fontSize = 13.sp) },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("heirloom_desc_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = WalnutBrown,
                                focusedLabelColor = WalnutBrown,
                                cursorColor = WalnutBrown
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // SECTION 3: VOICE STORY NARRATION BUTTON / GRAPHICS
                Card(
                    colors = CardDefaults.cardColors(containerColor = AgedParchment),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, WalnutBrown.copy(0.15f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "3. ATTACH SPOKEN HISTORY ORAL JOURNAL",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = WalnutBrown,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Record yourself (or are elderly relative) telling the personal backstory of this item. Tape it directly to the digital item card.",
                            fontSize = 12.sp,
                            color = MediumWarmBrown,
                            lineHeight = 16.sp,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Real-time voice meter amplitude bars
                        if (isRecording) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                (0 until 12).forEach { index ->
                                    val randomMultiplier = remember(index) { (6..14).random() / 10f }
                                    val scale by animateFloatAsState(
                                        targetValue = (amplitude * 24f * randomMultiplier).coerceIn(4f, 32f),
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                                        label = "v_bar"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(5.dp)
                                            .height(scale.dp)
                                            .clip(CircleShape)
                                            .background(DeepRecordingRed)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Elapsed time or instructions display
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isRecording) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(DeepRecordingRed)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val minutes = recordingSeconds / 60
                                val seconds = recordingSeconds % 60
                                Text(
                                    text = String.format("Recording: %02d:%02d", minutes, seconds),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = DeepRecordingRed
                                )
                            } else if (recordingSeconds > 0) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                val minutes = recordingSeconds / 60
                                val seconds = recordingSeconds % 60
                                Text(
                                    text = String.format("Story Recorded • %02d:%02d preserved", minutes, seconds),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NearBlackWarm
                                )
                            } else {
                                Text(
                                    text = "Tap microphone below to record oral narrative story...",
                                    fontSize = 12.sp,
                                    color = MediumWarmBrown,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // ROW OF VOICE ACTIONS: RECORD BUTTON & PREVIEW PLAYBACK
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Left action button: Reset / Clear Recording
                            if (recordingSeconds > 0 && !isRecording) {
                                IconButton(
                                    onClick = { viewModel.cancelRecording() },
                                    modifier = Modifier
                                        .background(WarmOffWhite, CircleShape)
                                        .border(BorderStroke(1.dp, WalnutBrown.copy(0.2f)), CircleShape)
                                        .size(44.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Clear narration", tint = DeepRecordingRed)
                                }
                            } else {
                                Spacer(modifier = Modifier.size(44.dp))
                            }

                            // Center Action: VOICE RECORD MIC BUTTON (requested)
                            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                            val pulseScale by if (isRecording) {
                                infiniteTransition.animateFloat(
                                    initialValue = 0.95f,
                                    targetValue = 1.15f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(800, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "micPulse"
                                )
                            } else {
                                remember { mutableStateOf(1f) }
                            }

                            Box(
                                modifier = Modifier
                                    .scale(pulseScale)
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecording) DeepRecordingRed else WalnutBrown)
                                    .clickable {
                                        if (recordPermissionState.status.isGranted) {
                                            if (isRecording) {
                                                viewModel.stopRecordingOnly()
                                            } else {
                                                viewModel.startRecording(context)
                                            }
                                        } else {
                                            recordPermissionState.launchPermissionRequest()
                                        }
                                    }
                                    .testTag("heirloom_mic_record_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Voice Record microphone button",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            // Right action button: Preview Recording
                            if (recordingSeconds > 0 && !isRecording) {
                                IconButton(
                                    onClick = {
                                        if (isTempPlaying) {
                                            viewModel.stopStory()
                                        } else {
                                            viewModel.playTempRecording(context)
                                        }
                                    },
                                    modifier = Modifier
                                        .background(if (isTempPlaying) DeepRecordingRed else Color.White, CircleShape)
                                        .border(BorderStroke(1.dp, WalnutBrown.copy(0.2f)), CircleShape)
                                        .size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTempPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Preview sound story",
                                        tint = if (isTempPlaying) Color.White else WalnutBrown
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(44.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // FOOTER: PRESERVE & FINISH ACTIONS
                Button(
                    onClick = {
                        val estYear = estimatedYearText.trim().toIntOrNull()
                        viewModel.savePhotoVoiceStory(
                            title = title,
                            description = description,
                            estimatedYear = estYear,
                            photoPath = capturedPhotoPath,
                            category = selectedCategory
                        )
                        Toast.makeText(context, "$selectedCategory Saved! Digitized successfully.", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                    shape = RoundedCornerShape(16.dp),
                    enabled = title.isNotBlank() && capturedPhotoPath != null && !isRecording,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("heirloom_save_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Beenhere,
                        contentDescription = "Preserve to Archive",
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Commit Photo & Voice to Vault",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = {
                        viewModel.cancelRecording()
                        onDismiss()
                    },
                    modifier = Modifier.padding(bottom = 32.dp)
                ) {
                    Text("Discard Changes", color = MediumWarmBrown)
                }
            }
        }
    }
}
