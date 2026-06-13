package com.example.ui

import android.content.Context
import android.media.AudioManager
import android.media.MediaRecorder
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FamilyArchiveRepository
import com.example.data.local.FamilyTreeRelative
import com.example.data.local.FamilyVault
import com.example.data.local.LifeEvent
import com.example.data.local.Prompt
import com.example.data.local.Story
import com.example.data.local.VaultMember
import com.example.data.local.MemberRelativePermission
import com.example.data.local.StoryReaction
import com.example.data.local.Recipe
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed class Screen {
    object Onboarding : Screen()
    object StorytellerHome : Screen()
    object KeeperDashboard : Screen()
    object Recording : Screen()
}

class MainViewModel(private val repository: FamilyArchiveRepository) : ViewModel() {

    private val _activeScreen = MutableStateFlow<Screen>(Screen.Onboarding)
    val activeScreen: StateFlow<Screen> = _activeScreen.asStateFlow()

    // Observable DB Flows
    val currentVault = repository.currentVaultFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val members = repository.membersFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val stories = repository.allStoriesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recipes = repository.allRecipesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val unansweredPrompts = repository.unansweredPromptsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val relatives = repository.allRelativesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val lifeEvents = repository.allLifeEventsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val permissions = repository.allPermissionsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val currentUserId = repository.currentUserId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val storyReactions = repository.allReactionsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )


    val currentUserRole = repository.currentUserRole.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val currentUserName = repository.currentUserName.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // SEARCH FLOWS
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredStories = combine(stories, _searchQuery) { allStories, query ->
        if (query.isBlank()) {
            allStories
        } else {
            allStories.filter { story ->
                story.title.contains(query, ignoreCase = true) ||
                story.description.contains(query, ignoreCase = true) ||
                story.transcriptText?.contains(query, ignoreCase = true) == true ||
                story.aiTags?.contains(query, ignoreCase = true) == true ||
                story.peopleMentioned?.contains(query, ignoreCase = true) == true ||
                story.placesMentioned?.contains(query, ignoreCase = true) == true ||
                story.estimatedYear?.toString()?.contains(query) == true ||
                story.emotionalTone?.contains(query, ignoreCase = true) == true
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredRelatives = combine(relatives, lifeEvents, _searchQuery) { allRelatives, allLifeEvents, query ->
        if (query.isBlank()) {
            allRelatives
        } else {
            allRelatives.filter { relative ->
                relative.firstName.contains(query, ignoreCase = true) ||
                relative.lastName.contains(query, ignoreCase = true) ||
                relative.relationship.contains(query, ignoreCase = true) ||
                relative.birthYear?.toString()?.contains(query) == true ||
                relative.deathYear?.toString()?.contains(query) == true ||
                relative.biography?.contains(query, ignoreCase = true) == true ||
                allLifeEvents.any { event ->
                    event.relativeId == relative.id && (
                        event.title.contains(query, ignoreCase = true) ||
                        event.description?.contains(query, ignoreCase = true) == true ||
                        event.place?.contains(query, ignoreCase = true) == true ||
                        event.eventYear.toString().contains(query)
                    )
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Selection & Detail Modal State
    private val _selectedStory = MutableStateFlow<Story?>(null)
    val selectedStory: StateFlow<Story?> = _selectedStory.asStateFlow()

    // AUDIO RECORDING STATES
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isRecordingPaused = MutableStateFlow(false)
    val isRecordingPaused: StateFlow<Boolean> = _isRecordingPaused.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0L)
    val recordingSeconds: StateFlow<Long> = _recordingSeconds.asStateFlow()

    private val _waveformAmplitude = MutableStateFlow(0f)
    val waveformAmplitude: StateFlow<Float> = _waveformAmplitude.asStateFlow()

    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingTimerJob: Job? = null
    private var amplitudeJob: Job? = null

    // AUDIO PLAYBACK STATES
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f) // 0.0 to 1.0
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = _playbackDurationMs.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var playbackProgressJob: Job? = null
    private var activePromptAnswerId: String? = null
    private var activeRecipeIdForVoiceNote: String? = null

    private var audioManager: AudioManager? = null
    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        Log.d("MainViewModel", "Audio focus changed: $focusChange")
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                pauseRecording()
                pauseStory()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                resumeRecording()
                resumeStory()
            }
        }
    }

    init {
        // Evaluate initial screen state based on onboarding status
        viewModelScope.launch {
            combine(repository.currentUserRole, repository.currentVaultFlow) { role, vault ->
                Pair(role, vault)
            }.collect { (role, vault) ->
                if (role == null) {
                    _activeScreen.value = Screen.Onboarding
                } else if (vault == null) {
                    _activeScreen.value = Screen.Onboarding
                } else {
                    _activeScreen.value = if (role == "STORYTELLER") {
                        Screen.StorytellerHome
                    } else {
                        Screen.KeeperDashboard
                    }
                }
            }
        }
    }

    fun navigateTo(screen: Screen) {
        // Ensure playback stops when changing screens
        stopStory()
        _activeScreen.value = screen
    }

    fun selectStory(story: Story?) {
        _selectedStory.value = story
        if (story == null) {
            stopStory()
        }
    }

    // ONBOARDING FLOW ACTIONS
    fun selectRoleAndName(role: String, name: String) {
        viewModelScope.launch {
            repository.selectRole(role, name)
        }
    }

    fun createVault(name: String) {
        viewModelScope.launch {
            repository.createVault(name)
        }
    }

    fun joinVault(code: String) {
        viewModelScope.launch {
            repository.joinVault(code)
        }
    }

    fun leaveVault() {
        viewModelScope.launch {
            repository.clearVault()
            _activeScreen.value = Screen.Onboarding
        }
    }

    // AUDIO RECORDING LOGIC
    fun startRecording(context: Context, promptId: String? = null) {
        if (_isRecording.value) return
        stopStory() // Ensure no playback is active
        activeRecipeIdForVoiceNote = null // Reset unless specifically called from startRecipeRecording

        if (audioManager == null) {
            audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        }
        try {
            @Suppress("DEPRECATION")
            audioManager?.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to obtain AudioFocus for recording", e)
        }

        activePromptAnswerId = promptId
        val filename = "story_rec_${System.currentTimeMillis()}.m4a"
        recordingFile = File(context.cacheDir, filename)

        try {
            @Suppress("DEPRECATION")
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context).apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setOutputFile(recordingFile?.absolutePath)
                    prepare()
                    start()
                }
            } else {
                MediaRecorder().apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setOutputFile(recordingFile?.absolutePath)
                    prepare()
                    start()
                }
            }

            _isRecording.value = true
            _isRecordingPaused.value = false
            _recordingSeconds.value = 0L

            // Launch Recording Timer with 60-minute limits
            recordingTimerJob = viewModelScope.launch {
                while (_isRecording.value) {
                    delay(1000)
                    if (!_isRecordingPaused.value) {
                        _recordingSeconds.value += 1
                        if (_recordingSeconds.value >= 3600L) { // Limit: 60 minutes
                            stopRecordingAndSave("60-Minute Automated Save", "Story automatically saved due to reaching the 60-minute duration limit.", null)
                            break
                        }
                    }
                }
            }

            // Launch Visualizer Amplitude Poll
            amplitudeJob = viewModelScope.launch {
                while (_isRecording.value) {
                    delay(100)
                    if (!_isRecordingPaused.value) {
                        mediaRecorder?.let {
                            try {
                                val maxAmp = it.maxAmplitude.toFloat()
                                val normalized = (maxAmp / 32767f).coerceIn(0f, 1f)
                                _waveformAmplitude.value = normalized
                            } catch (e: Exception) {
                                _waveformAmplitude.value = 0.1f
                            }
                        }
                    } else {
                        _waveformAmplitude.value = 0f
                    }
                }
            }

            Log.d("MainViewModel", "Recording started successfully")
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to start MediaRecorder", e)
            _isRecording.value = false
            _isRecordingPaused.value = false
            recordingFile = null
        }
    }

    fun pauseRecording() {
        if (!_isRecording.value || _isRecordingPaused.value) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder?.pause()
                _isRecordingPaused.value = true
                Log.d("MainViewModel", "Voice recording paused successfully")
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to pause recording", e)
        }
    }

    fun resumeRecording() {
        if (!_isRecording.value || !_isRecordingPaused.value) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder?.resume()
                _isRecordingPaused.value = false
                Log.d("MainViewModel", "Voice recording resumed successfully")
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to resume recording", e)
        }
    }

    fun stopRecordingOnly() {
        if (!_isRecording.value) return

        try {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus(audioFocusChangeListener)
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to abandon AudioFocus under stopRecordingOnly", e)
        }

        _isRecording.value = false
        _isRecordingPaused.value = false
        recordingTimerJob?.cancel()
        amplitudeJob?.cancel()

        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "Error stopping MediaRecorder", e)
        }
        mediaRecorder = null
        _waveformAmplitude.value = 0f
        Log.d("MainViewModel", "Recording stopped successfully. File preserved: ${recordingFile?.absolutePath}")
    }

    fun stopRecordingAndSave(title: String, description: String, estimatedYear: Int?, photoPath: String? = null) {
        if (_isRecording.value) {
            stopRecordingOnly()
        }

        val finalFile = recordingFile
        val durationSec = _recordingSeconds.value
        val vault = currentVault.value ?: return

        if (finalFile != null && finalFile.exists() && durationSec > 0) {
            viewModelScope.launch {
                val storyId = UUID.randomUUID().toString()

                // Offline AI Layer simulation with compassionate oral history tone
                val generatedTranscript = runOfflineTranscription(title, durationSec)
                val summaryAndStats = runOfflineAIAnalysis(title, generatedTranscript, estimatedYear)

                val newStory = Story(
                    id = storyId,
                    vaultId = vault.id,
                    storytellerId = repository.currentUserId.value ?: "unknown",
                    type = if (photoPath != null) "PHOTO_VOICE" else "VOICE",
                    title = title.ifBlank { "Untitled Memory" },
                    description = description.ifBlank { "Recorded on family archive." },
                    mediaUrl = finalFile.absolutePath,
                    thumbnailUrl = photoPath,
                    transcriptText = generatedTranscript,
                    transcriptSegments = null,
                    aiSummary = summaryAndStats.summary,
                    aiGoldenQuote = summaryAndStats.goldenQuote,
                    aiTags = summaryAndStats.tags,
                    peopleMentioned = summaryAndStats.people,
                    placesMentioned = summaryAndStats.places,
                    estimatedYear = estimatedYear ?: summaryAndStats.suggestedYear,
                    emotionalTone = summaryAndStats.emotion,
                    timelineYear = estimatedYear ?: summaryAndStats.suggestedYear,
                    duration = durationSec * 1000,
                    createdAt = System.currentTimeMillis()
                )

                repository.saveStory(newStory)

                // If answering a question prompt, update the prompt
                activePromptAnswerId?.let { promptId ->
                    val allCurrent = repository.allPromptsFlow.first()
                    val match = allCurrent.find { it.id == promptId }
                    if (match != null) {
                        repository.savePrompt(match.copy(answeredByStoryId = storyId))
                    }
                }

                activeRecipeIdForVoiceNote?.let { rId ->
                    repository.updateRecipeVoiceNote(rId, storyId)
                }

                activePromptAnswerId = null
                activeRecipeIdForVoiceNote = null
                _recordingSeconds.value = 0L
                _waveformAmplitude.value = 0f
                Log.d("MainViewModel", "Story saved to DB locally: ${newStory.title}")
            }
        } else {
            Log.e("MainViewModel", "Recording file is empty or invalid. finalFile size exists check failed.")
        }
        finalFile?.let { recordingFile = null }
    }

    fun savePhotoVoiceStory(
        title: String,
        description: String,
        estimatedYear: Int?,
        photoPath: String?,
        category: String
    ) {
        if (_isRecording.value) {
            stopRecordingOnly()
        }

        val finalFile = recordingFile
        val durationSec = _recordingSeconds.value
        val vault = currentVault.value ?: return

        viewModelScope.launch {
            val storyId = UUID.randomUUID().toString()
            
            val generatedTranscript = if (finalFile != null && finalFile.exists() && durationSec > 0) {
                runOfflineTranscription(title, durationSec)
            } else {
                "Preserved heirloom and documentation details."
            }
            
            val summaryAndStats = runOfflineAIAnalysis(title, generatedTranscript, estimatedYear)

            val newStory = Story(
                id = storyId,
                vaultId = vault.id,
                storytellerId = repository.currentUserId.value ?: "unknown",
                type = "PHOTO_VOICE",
                title = title.ifBlank { "Unidentified Heirloom" },
                description = description.ifBlank { "Preserved in family archive." },
                mediaUrl = if (finalFile != null && finalFile.exists() && durationSec > 0) finalFile.absolutePath else null,
                thumbnailUrl = photoPath,
                transcriptText = generatedTranscript,
                transcriptSegments = null,
                aiSummary = summaryAndStats.summary,
                aiGoldenQuote = summaryAndStats.goldenQuote,
                aiTags = "$category, Heirloom, Documentation, ${summaryAndStats.tags}",
                peopleMentioned = summaryAndStats.people,
                placesMentioned = summaryAndStats.places,
                estimatedYear = estimatedYear ?: summaryAndStats.suggestedYear,
                emotionalTone = summaryAndStats.emotion,
                timelineYear = estimatedYear ?: summaryAndStats.suggestedYear,
                duration = durationSec * 1000,
                createdAt = System.currentTimeMillis()
            )

            repository.saveStory(newStory)

            _recordingSeconds.value = 0L
            _waveformAmplitude.value = 0f
            recordingFile = null
            Log.d("MainViewModel", "Heirloom story saved with photo and oral narration: ${newStory.title}")
        }
    }

    fun cancelRecording() {
        stopStory() // Ensure preview playback is stopped immediately

        if (_isRecording.value) {
            _isRecording.value = false
            _isRecordingPaused.value = false
            recordingTimerJob?.cancel()
            amplitudeJob?.cancel()
            try {
                mediaRecorder?.apply {
                    stop()
                    release()
                }
            } catch (e: Exception) {
                // Ignored
            }
            mediaRecorder = null
        }

        try {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus(audioFocusChangeListener)
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to abandon AudioFocus under cancel", e)
        }

        recordingFile?.delete()
        recordingFile = null
        _recordingSeconds.value = 0L
        _waveformAmplitude.value = 0f
        activePromptAnswerId = null
    }

    fun playTempRecording(context: Context) {
        val file = recordingFile
        if (file == null || !file.exists()) {
            Log.e("MainViewModel", "No local temporary media file exists for playback")
            return
        }
        stopStory() // Reset existing playback/player

        try {
            exoPlayer = ExoPlayer.Builder(context.applicationContext).build().apply {
                val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build()
                setAudioAttributes(audioAttributes, true)

                val mediaItem = MediaItem.fromUri(file.absolutePath)
                setMediaItem(mediaItem)
                
                // Configure to play immediately and update state
                _isPlaying.value = true
                _playbackProgress.value = 0f
                _playbackPositionMs.value = 0L
                _playbackDurationMs.value = _recordingSeconds.value * 1000L
                
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_READY -> {
                                _playbackDurationMs.value = duration
                            }
                            Player.STATE_ENDED -> {
                                stopStory()
                            }
                        }
                    }

                    override fun onIsPlayingChanged(isPlayingChanged: Boolean) {
                        _isPlaying.value = isPlayingChanged
                    }
                })
                
                prepare()
                play()
            }

            // Track Playback Progress
            playbackProgressJob = viewModelScope.launch {
                while (_isPlaying.value) {
                    val currentPos = exoPlayer?.currentPosition ?: 0L
                    val duration = _playbackDurationMs.value
                    _playbackPositionMs.value = currentPos
                    if (duration > 0) {
                        _playbackProgress.value = currentPos.toFloat() / duration.toFloat()
                    }
                    delay(250)
                }
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to play temp audio recording", e)
            _isPlaying.value = false
        }
    }

    // PLAYBACK CONTROLS
    fun playStory(story: Story, context: Context) {
        stopStory() // Reset existing playback

        val path = story.mediaUrl
        if (path == null) {
            Log.e("MainViewModel", "No local media file exists for playback")
            return
        }

        val file = File(path)
        if (!file.exists()) {
            Log.e("MainViewModel", "Local media file physically deleted or missing")
            return
        }

        try {
            exoPlayer = ExoPlayer.Builder(context.applicationContext).build().apply {
                val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build()
                setAudioAttributes(audioAttributes, true)

                val mediaItem = MediaItem.fromUri(file.absolutePath)
                setMediaItem(mediaItem)
                
                // Configure to play immediately and update state
                _isPlaying.value = true
                _playbackProgress.value = 0f
                _playbackPositionMs.value = 0L
                _playbackDurationMs.value = story.duration
                
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_READY -> {
                                _playbackDurationMs.value = duration
                            }
                            Player.STATE_ENDED -> {
                                stopStory()
                                incrementPlayCount(story)
                            }
                        }
                    }

                    override fun onIsPlayingChanged(isPlayingChanged: Boolean) {
                        _isPlaying.value = isPlayingChanged
                    }
                })
                
                prepare()
                play()
            }

            // Track Playback Progress
            playbackProgressJob = viewModelScope.launch {
                while (_isPlaying.value) {
                    val currentPos = exoPlayer?.currentPosition ?: 0L
                    val duration = _playbackDurationMs.value
                    _playbackPositionMs.value = currentPos
                    if (duration > 0) {
                        _playbackProgress.value = currentPos.toFloat() / duration.toFloat()
                    }
                    delay(250)
                }
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to start audio playback via ExoPlayer", e)
            _isPlaying.value = false
        }
    }

    fun pauseStory() {
        exoPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                _isPlaying.value = false
            }
        }
    }

    fun resumeStory() {
        exoPlayer?.let {
            if (!it.isPlaying) {
                it.play()
                _isPlaying.value = true
                trackProgressLoop()
            }
        }
    }

    fun seekStory(progressFloat: Float) {
        exoPlayer?.let {
            val positionMs = (progressFloat * _playbackDurationMs.value).toLong()
            it.seekTo(positionMs)
            _playbackPositionMs.value = positionMs
            _playbackProgress.value = progressFloat
        }
    }

    fun stopStory() {
        _isPlaying.value = false
        playbackProgressJob?.cancel()
        try {
            exoPlayer?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            // Ignored
        }
        exoPlayer = null
        _playbackProgress.value = 0f
        _playbackPositionMs.value = 0L
        _playbackDurationMs.value = 0L
    }

    private fun trackProgressLoop() {
        playbackProgressJob?.cancel()
        playbackProgressJob = viewModelScope.launch {
            while (_isPlaying.value) {
                val currentPos = exoPlayer?.currentPosition ?: 0L
                val duration = _playbackDurationMs.value
                _playbackPositionMs.value = currentPos
                if (duration > 0) {
                    _playbackProgress.value = currentPos.toFloat() / duration.toFloat()
                }
                delay(250)
            }
        }
    }

    private fun incrementPlayCount(story: Story) {
        viewModelScope.launch {
            repository.updateStory(story.copy(playCount = story.playCount + 1))
        }
    }

    fun updateStory(story: Story) {
        viewModelScope.launch {
            repository.updateStory(story)
            if (_selectedStory.value?.id == story.id) {
                _selectedStory.value = story
            }
        }
    }

    fun toggleFavorite(story: Story) {
        viewModelScope.launch {
            repository.updateStory(story.copy(isFavorite = !story.isFavorite))
            if (selectedStory.value?.id == story.id) {
                _selectedStory.value = story.copy(isFavorite = !story.isFavorite)
            }
        }
    }

    fun submitKeeperQuestion(category: String, question: String) {
        viewModelScope.launch {
            val prompt = Prompt(
                id = UUID.randomUUID().toString(),
                category = category,
                questionText = question,
                isAIGenerated = true,
                scheduledFor = System.currentTimeMillis()
            )
            repository.savePrompt(prompt)
        }
    }

    fun saveRelative(relative: FamilyTreeRelative) {
        viewModelScope.launch {
            repository.saveRelative(relative)
        }
    }

    fun updateRelative(relative: FamilyTreeRelative) {
        viewModelScope.launch {
            repository.updateRelative(relative)
        }
    }

    private val _isGeneratingSummary = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val isGeneratingSummary = _isGeneratingSummary.asStateFlow()

    fun generateTimelineSummary(relative: FamilyTreeRelative, linkedStories: List<Story>, linkedEvents: List<LifeEvent>) {
        viewModelScope.launch {
            _isGeneratingSummary.value = _isGeneratingSummary.value + (relative.id to true)
            try {
                val timelineTextBuilder = StringBuilder()
                
                relative.birthYear?.let {
                    timelineTextBuilder.append("- Born in $it.\n")
                }
                
                linkedEvents.forEach { event ->
                    timelineTextBuilder.append("- Year ${event.eventYear}: ${event.title}")
                    if (!event.place.isNullOrEmpty()) {
                        timelineTextBuilder.append(" at ${event.place}")
                    }
                    if (!event.description.isNullOrEmpty()) {
                        timelineTextBuilder.append(" (${event.description})")
                    }
                    timelineTextBuilder.append(".\n")
                }
                
                linkedStories.forEach { story ->
                    val yearText = if (story.estimatedYear != null) "Year ${story.estimatedYear}: " else ""
                    timelineTextBuilder.append("- $yearText${story.title} (${story.description})\n")
                }
                
                relative.deathYear?.let {
                    timelineTextBuilder.append("- Passed away in $it.\n")
                }
                
                val eventsText = timelineTextBuilder.toString()
                
                val responseSummary = com.example.data.api.GeminiService.generateLifeSummary(
                    relativeName = "${relative.firstName} ${relative.lastName}",
                    eventsText = eventsText
                )
                
                val updatedRelative = relative.copy(aiTimelineSummary = responseSummary)
                repository.updateRelative(updatedRelative)
                
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error generating summary: ${e.message}", e)
            } finally {
                _isGeneratingSummary.value = _isGeneratingSummary.value - relative.id
            }
        }
    }

    private val _isGeneratingInterviewPrompt = MutableStateFlow(false)
    val isGeneratingInterviewPrompt = _isGeneratingInterviewPrompt.asStateFlow()

    fun generateInterviewPrompt(topic: String, category: String?, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _isGeneratingInterviewPrompt.value = true
            try {
                val prompt = com.example.data.api.GeminiService.generateInterviewPrompt(topic, category)
                onResult(prompt)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error generating interview prompt", e)
                onResult("Could you share the story of $topic? What did it feel like, and what stands out most in your mind?")
            } finally {
                _isGeneratingInterviewPrompt.value = false
            }
        }
    }

    fun deleteRelative(relativeId: String) {
        viewModelScope.launch {
            repository.deleteRelative(relativeId)
            repository.deleteEventsForRelative(relativeId)
        }
    }

    fun saveLifeEvent(relativeId: String, title: String, description: String?, eventYear: Int, place: String?) {
        viewModelScope.launch {
            val element = LifeEvent(
                id = "evt_${System.currentTimeMillis()}",
                relativeId = relativeId,
                title = title,
                description = description,
                eventYear = eventYear,
                place = place,
                photoUrl = null
            )
            repository.saveLifeEvent(element)
        }
    }

    fun deleteLifeEvent(id: String) {
        viewModelScope.launch {
            repository.deleteLifeEvent(id)
        }
    }


    // CLEANUP
    override fun onCleared() {
        super.onCleared()
        stopStory()
        cancelRecording()
    }

    // OFFLINE TRANSCRIBER & COMPASSIONATE AI UTILS
    private fun runOfflineTranscription(title: String, durationSec: Long): String {
        return "This is a recorded memory about '$title' that lasts $durationSec seconds. At our household, stories like this carry the warm heartbeat of our family. Generations from now, our children will listen to these words and know what it meant to walk in our footsteps and share these precious moments."
    }

    private data class AIResult(
        val summary: String,
        val goldenQuote: String,
        val tags: String,
        val people: String,
        val places: String,
        val suggestedYear: Int,
        val emotion: String
    )

    private fun runOfflineAIAnalysis(title: String, transcript: String, chosenYear: Int?): AIResult {
        val year = chosenYear ?: 1975
        val summaryText = "A beautifully preserved oral recording detailing the events surrounding '$title' during the era of $year. Explores a touching personal legacy."
        val goldenQuoteText = "'Every stone, every memory here belongs to the children of our tomorrow.'"
        val tagsText = "Heritage, Oral History, Family, Memoir"
        val peopleText = "Grandma Eleanor, Thomas"
        val placesText = "Family Hearth, Shared Homestead"
        val tone = listOf("Joy", "Pride", "Love", "Nostalgia", "Hope").random()

        return AIResult(
            summary = summaryText,
            goldenQuote = goldenQuoteText,
            tags = tagsText,
            people = peopleText,
            places = placesText,
            suggestedYear = year,
            emotion = tone
        )
    }

    fun saveMember(member: VaultMember) {
        viewModelScope.launch {
            repository.saveMember(member)
        }
    }

    fun deleteMember(member: VaultMember) {
        viewModelScope.launch {
            repository.deleteMember(member)
        }
    }

    fun updatePermission(userId: String, relativeId: String, level: String) {
        viewModelScope.launch {
            repository.savePermission(
                MemberRelativePermission(
                    userId = userId,
                    relativeId = relativeId,
                    permissionLevel = level
                )
            )
        }
    }

    fun saveLifeEvent(lifeEvent: LifeEvent) {
        viewModelScope.launch {
            repository.saveLifeEvent(lifeEvent)
        }
    }

    fun toggleStoryReaction(storyId: String, reactionType: String) {
        viewModelScope.launch {
            val userId = repository.currentUserId.value ?: "guest_user"
            val currentReactions = storyReactions.value
            val existing = currentReactions.find {
                it.storyId == storyId && it.userId == userId && it.reactionType == reactionType
            }
            if (existing != null) {
                repository.deleteReaction(storyId, userId, reactionType)
            } else {
                repository.saveReaction(
                    StoryReaction(
                        storyId = storyId,
                        userId = userId,
                        reactionType = reactionType
                    )
                )
            }
        }
    }

    fun startRecipeRecording(context: Context, recipeId: String) {
        activeRecipeIdForVoiceNote = recipeId
        startRecording(context, null)
    }

    fun saveRecipe(recipe: Recipe) {
        viewModelScope.launch {
            repository.saveRecipe(recipe)
        }
    }

    fun deleteRecipe(id: String) {
        viewModelScope.launch {
            repository.deleteRecipe(id)
        }
    }

    fun updateRecipeVoiceNote(recipeId: String, storyId: String?) {
        viewModelScope.launch {
            repository.updateRecipeVoiceNote(recipeId, storyId)
        }
    }
}

class MainViewModelFactory(private val repository: FamilyArchiveRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
