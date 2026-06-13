package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.Screen
import com.example.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import java.io.File
import android.widget.Toast

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun RecordingScreen(
    viewModel: MainViewModel,
    promptId: String?,
    questionText: String?,
    onBack: () -> Unit
) {
    val micPermissionState = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    if (micPermissionState.status.isGranted) {
        ActiveVoiceRecorder(viewModel, promptId, questionText, onBack)
    } else {
        PermissionRequestView(onGrantClick = { micPermissionState.launchPermissionRequest() }, onBack = onBack)
    }
}

@Composable
fun PermissionRequestView(onGrantClick: () -> Unit, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmOffWhite)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.MicOff,
                contentDescription = null,
                tint = DeepRecordingRed,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Enable Memory Microphone",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = NearBlackWarm,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "In order to record and preserve your spoken memories, Family Archive requires your permission to access the microphone.\n\nAll recorded files remain strictly on this device until you choose to upload them.",
                fontFamily = FontFamily.SansSerif,
                fontSize = 15.sp,
                color = MediumWarmBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("grant_mic_button")
            ) {
                Text("Allow Microphone Access", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onBack) {
                Text("Go Back", color = MediumWarmBrown)
            }
        }
    }
}

@Composable
fun VoiceWaveformVisualizer(
    amplitude: Float,
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    val barCount = 32
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    
    // Create subtle animated noise states for each of the bar heights so they move dynamically
    val animations = (0 until barCount).map { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 400 + (index % 5) * 120,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar_$index"
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val animValue = if (isRecording) animations[i].value else 0.1f
            // Base height calculation on the real-time amplitude with varying bar scale factor
            val factor = 0.3f + 0.7f * animValue
            val scale = if (i < barCount / 2) {
                (i.toFloat() / (barCount / 2))
            } else {
                ((barCount - i).toFloat() / (barCount / 2))
            }
            val barBaseHeight = 40f + (amplitude * 60f)
            val barHeight = (barBaseHeight * factor * (0.4f + 0.6f * scale)).dp
            
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (isRecording) DeepRecordingRed else Color.Gray.copy(alpha = 0.3f)
                    )
            )
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
fun ActiveVoiceRecorder(
    viewModel: MainViewModel,
    promptId: String?,
    questionText: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val HighlightGold = Color(0xFFD4AF37)
    
    val isRecording by viewModel.isRecording.collectAsState()
    val isRecordingPaused by viewModel.isRecordingPaused.collectAsState()
    val recordingSeconds by viewModel.recordingSeconds.collectAsState()
    val waveformAmplitude by viewModel.waveformAmplitude.collectAsState()

    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackProgress by viewModel.playbackProgress.collectAsState()
    val playbackPositionMs by viewModel.playbackPositionMs.collectAsState()
    val playbackDurationMs by viewModel.playbackDurationMs.collectAsState()

    var isReviewMode by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showDiscardConfirmation by remember { mutableStateOf(false) }
    
    var storyTitle by remember { mutableStateOf("") }
    var storyDescription by remember { mutableStateOf("") }
    var storyYear by remember { mutableStateOf("") }
    var storyPhotoPath by remember { mutableStateOf<String?>(null) }

    val recordGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val file = File(context.cacheDir, "story_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                storyPhotoPath = file.absolutePath
                Toast.makeText(context, "Memory photo selected!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to copy image: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Pre-populate prompt question if available to save time
    LaunchedEffect(promptId) {
        if (!promptId.isNullOrBlank() && !questionText.isNullOrBlank()) {
            val length = minOf(questionText.length, 24)
            val sub = questionText.take(length)
            storyTitle = "Answer: $sub..."
            storyDescription = "My response to the prompt: \"$questionText\""
        } else {
            storyTitle = "Memory of ${java.text.SimpleDateFormat("MMM dd, yyyy", Locale.US).format(java.util.Date())}"
        }
    }

    // Auto-transition to review mode if a recording was successfully completed
    var wasRecordingStarted by remember { mutableStateOf(false) }
    LaunchedEffect(isRecording) {
        if (isRecording) {
            wasRecordingStarted = true
        } else if (wasRecordingStarted) {
            // Recording was started and has now stopped
            isReviewMode = true
            wasRecordingStarted = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground) // Emotive dark focus room
            .padding(WindowInsets.safeDrawing.asPaddingValues())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // HEADER - Back Arrow & Stage Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (isReviewMode) {
                            showDiscardConfirmation = true
                        } else {
                            viewModel.cancelRecording()
                            onBack()
                        }
                    },
                    modifier = Modifier.testTag("cancel_record_arrow")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Cancel and Go Back",
                        tint = DarkTextSecondary
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (isReviewMode) "Review Your Story" else (if (isRecording) "Recording Story..." else "Ready to Record"),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = DarkTextPrimary
                )
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(48.dp)) // Centering compensation
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Body Area
            if (!isReviewMode) {
                // ============== RECORD STAGE ==============
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Prompt Guideline
                    if (!questionText.isNullOrBlank()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "GUIDED QUESTION:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkPrimary,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = questionText,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    color = DarkTextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Huge Readability Timer
                    val minutes = recordingSeconds / 60
                    val seconds = recordingSeconds % 60
                    val timeString = String.format("%02d:%02d", minutes, seconds)
                    
                    Text(
                        text = timeString,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecordingPaused) Color.Gray else (if (isRecording) DeepRecordingRed else DarkTextSecondary),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = if (isRecordingPaused) "RECORDING PAUSED" else (if (isRecording) "SPOKEN WORDS PRESERVED" else "TAP SPHERE TO BEGIN"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecordingPaused) HighlightGold else DarkTextSecondary,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    // HIGH-FIDELITY AUDIO COUTDOWN & WAVEFORM ANIMATION
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VoiceWaveformVisualizer(
                            amplitude = waveformAmplitude,
                            isRecording = isRecording && !isRecordingPaused
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Giant Elder-Safe Recording trigger button
                    Box(
                        modifier = Modifier
                            .size(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Pulsing Outer Rings for tactile guidance
                        if (isRecording && !isRecordingPaused) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val maxRadius = size.minDimension / 2f
                                val amplitudeWithBase = waveformAmplitude.coerceIn(0.1f, 1f)
                                drawCircle(
                                    color = DeepRecordingRed.copy(alpha = 0.15f),
                                    radius = maxRadius * (0.7f + amplitudeWithBase * 0.3f)
                                )
                                drawCircle(
                                    color = DeepRecordingRed.copy(alpha = 0.25f),
                                    radius = maxRadius * (0.5f + amplitudeWithBase * 0.2f)
                                )
                            }
                        } else {
                            // Soft ring for ready state
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = DarkSurface,
                                    radius = (size.minDimension / 2f) * 0.8f
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(CircleShape)
                                .background(if (isRecording) Color.White else DeepRecordingRed)
                                .clickable {
                                    if (isRecording) {
                                        viewModel.stopRecordingOnly()
                                    } else {
                                        viewModel.startRecording(context, promptId)
                                    }
                                }
                                .testTag("recorder_pulse_sphere"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
                                tint = if (isRecording) DeepRecordingRed else Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Manual Pause/Resume sub-control
                    if (isRecording) {
                        Button(
                            onClick = {
                                if (isRecordingPaused) {
                                    viewModel.resumeRecording()
                                } else {
                                    viewModel.pauseRecording()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.testTag("manual_pause_resume_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRecordingPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (isRecordingPaused) "Resume" else "Pause",
                                    tint = HighlightGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isRecordingPaused) "RESUME RECORDING" else "PAUSE RECORDING",
                                    color = HighlightGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1.2f))
                }
            } else {
                // ============== REVIEW & PLAYBACK STAGE ==============
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    
                    // PREVIEW AUDIO PLAYER CARD
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_player_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "LISTEN TO YOUR STORY",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkPrimary,
                                letterSpacing = 1.5.sp
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))

                            // Playback timeline slider
                            Slider(
                                value = playbackProgress,
                                onValueChange = { progress ->
                                    viewModel.seekStory(progress)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = DarkPrimary,
                                    activeTrackColor = DarkPrimary,
                                    inactiveTrackColor = DarkTextSecondary.copy(alpha = 0.24f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("preview_playback_slider")
                            )

                            // Timestamp row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val currentMin = (playbackPositionMs / 1000) / 60
                                val currentSec = (playbackPositionMs / 1000) % 60
                                val durationMin = (playbackDurationMs / 1000) / 60
                                val durationSec = (playbackDurationMs / 1000) % 60

                                Text(
                                    text = String.format("%02d:%02d", currentMin, currentSec),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = DarkTextSecondary
                                )
                                Text(
                                    text = String.format("%02d:%02d", durationMin, durationSec),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = DarkTextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Custom Playback controls
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                // -10s Skip Back
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(DarkBackground)
                                        .border(BorderStroke(1.dp, DarkTextSecondary.copy(0.4f)), CircleShape)
                                        .clickable {
                                            val newProgress = (playbackPositionMs - 10000f) / playbackDurationMs.coerceAtLeast(1)
                                            viewModel.seekStory(newProgress.coerceIn(0f, 1f))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "-10s",
                                        color = DarkTextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Play/Pause Player Toggle
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(DarkPrimary)
                                        .clickable {
                                            if (isPlaying) {
                                                viewModel.pauseStory()
                                            } else {
                                                viewModel.playTempRecording(context)
                                            }
                                        }
                                        .testTag("preview_playback_toggle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause Playback" else "Play Recording",
                                        tint = NearBlackWarm,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                // +10s Skip Forward
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(DarkBackground)
                                        .border(BorderStroke(1.dp, DarkTextSecondary.copy(0.4f)), CircleShape)
                                        .clickable {
                                            val newProgress = (playbackPositionMs + 10000f) / playbackDurationMs.coerceAtLeast(1)
                                            viewModel.seekStory(newProgress.coerceIn(0f, 1f))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+10s",
                                        color = DarkTextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // ARCHIVE REGISTRY DETAILS FORM
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "ARCHIVE REGISTRY DETAILS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkPrimary,
                                letterSpacing = 1.5.sp
                            )

                            // Title Input
                            OutlinedTextField(
                                value = storyTitle,
                                onValueChange = { storyTitle = it },
                                label = { Text("Memory Title", color = DarkTextSecondary) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DarkPrimary,
                                    unfocusedBorderColor = DarkTextSecondary.copy(0.3f),
                                    focusedLabelColor = DarkPrimary,
                                    unfocusedLabelColor = DarkTextSecondary,
                                    focusedTextColor = DarkTextPrimary,
                                    unfocusedTextColor = DarkTextPrimary,
                                    cursorColor = DarkPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_save_title_input")
                            )

                            // Description Input
                            OutlinedTextField(
                                value = storyDescription,
                                onValueChange = { storyDescription = it },
                                label = { Text("Describe what happened", color = DarkTextSecondary) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DarkPrimary,
                                    unfocusedBorderColor = DarkTextSecondary.copy(0.3f),
                                    focusedLabelColor = DarkPrimary,
                                    unfocusedLabelColor = DarkTextSecondary,
                                    focusedTextColor = DarkTextPrimary,
                                    unfocusedTextColor = DarkTextPrimary,
                                    cursorColor = DarkPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_save_desc_input")
                            )

                            // Estimated Year Input
                            OutlinedTextField(
                                value = storyYear,
                                onValueChange = { storyYear = it },
                                label = { Text("What Year? (e.g., 1974)", color = DarkTextSecondary) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DarkPrimary,
                                    unfocusedBorderColor = DarkTextSecondary.copy(0.3f),
                                    focusedLabelColor = DarkPrimary,
                                    unfocusedLabelColor = DarkTextSecondary,
                                    focusedTextColor = DarkTextPrimary,
                                    unfocusedTextColor = DarkTextPrimary,
                                    cursorColor = DarkPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_save_year_input")
                            )

                            // Photo Attachment Section
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "ASSOCIATE MEMORY PHOTO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkPrimary,
                                letterSpacing = 1.2.sp
                            )

                            if (storyPhotoPath == null) {
                                OutlinedButton(
                                    onClick = { recordGalleryLauncher.launch("image/*") },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, DarkPrimary.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("post_save_photo_picker_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = "Select a Photo",
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Choose Photo File", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(BorderStroke(1.dp, DarkPrimary.copy(alpha = 0.3f)), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(220.dp, 160.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(0.2f))
                                    ) {
                                        AsyncImage(
                                            model = File(storyPhotoPath!!),
                                            contentDescription = "Selected Memory Photo Preview",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )

                                        IconButton(
                                            onClick = { storyPhotoPath = null },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .background(Color.Black.copy(0.6f), CircleShape)
                                                .size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear Photo attachment",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Photo Associated Successfully",
                                        color = DarkTextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tap X to remove the file association.",
                                        color = DarkTextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Buttons Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Discard Button
                        OutlinedButton(
                            onClick = { showDiscardConfirmation = true },
                            border = BorderStroke(1.dp, DeepRecordingRed.copy(0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepRecordingRed),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(56.dp)
                                .testTag("review_discard_button")
                        ) {
                            Text("Discard", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }

                        // Save Button
                        Button(
                            onClick = {
                                val parsedDuration = playbackDurationMs / 1000L
                                if (parsedDuration <= 0) {
                                    showErrorDialog = true
                                } else {
                                    val finalTitle = storyTitle.ifBlank {
                                        "Memory of ${java.text.SimpleDateFormat("MMM dd, yyyy", Locale.US).format(java.util.Date())}"
                                    }
                                    val parsedYear = storyYear.toIntOrNull()
                                    viewModel.stopRecordingAndSave(finalTitle, storyDescription, parsedYear, storyPhotoPath)
                                    showSuccessDialog = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.8f)
                                .height(56.dp)
                                .testTag("post_save_confirm")
                        ) {
                            Text(
                                "Save Story Forever",
                                color = NearBlackWarm,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // SUCCESS DIALOG
    if (showSuccessDialog) {
        val currentVault by viewModel.currentVault.collectAsState()
        AlertDialog(
            onDismissRequest = { /* force explicit click */ },
            containerColor = AgedParchment,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(WalnutBrown),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Success",
                        tint = WarmOffWhite,
                        modifier = Modifier.size(36.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Story Registered!",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = NearBlackWarm,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Your oral story has been safely encoded and preserved locally in ${currentVault?.name ?: "your family vault"}.\n\nGenerations from now, your descendants will hear the real warmth, tone, and texture of your voice.",
                    fontSize = 15.sp,
                    color = NearBlackWarm.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        viewModel.stopStory()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("success_continue_button")
                ) {
                    Text("Wonderful", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        )
    }

    // ERROR DIALOG
    if (showErrorDialog) {
        AlertDialog(
            onDismissRequest = { showErrorDialog = false },
            containerColor = AgedParchment,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Mic Capture Error",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = NearBlackWarm
                )
            },
            text = {
                Text(
                    text = "A valid voice recording could not be found. Please check your mic permissions and make sure to speak clearly into your device's microphone.",
                    fontSize = 15.sp,
                    color = NearBlackWarm.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                Button(
                    onClick = { showErrorDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = WalnutBrown)
                ) {
                    Text("Ok, Let's Try Again", color = Color.White)
                }
            }
        )
    }

    // DISCARD CONFIRMATION DIALOG
    if (showDiscardConfirmation) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmation = false },
            containerColor = AgedParchment,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Discard Recording?",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = NearBlackWarm
                )
            },
            text = {
                Text(
                    text = "This will permanently delete your temporary voice recording. It cannot be recovered. Are you sure you wish to start over?",
                    fontSize = 15.sp,
                    color = NearBlackWarm.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirmation = false
                        viewModel.cancelRecording()
                        isReviewMode = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepRecordingRed)
                ) {
                    Text("Yes, Discard", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirmation = false }) {
                    Text("Keep Recording", color = MediumWarmBrown)
                }
            }
        )
    }
}
