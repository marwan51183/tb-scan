package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CoughAudioPlayer
import com.example.audio.CoughAudioRecorder
import com.example.data.ai.AiRepository
import com.example.data.ai.ApiHealthResult
import com.example.data.ai.DoctorChatMessage
import com.example.data.ai.DoctorChatRepository
import com.example.data.ai.SimulatedAiRepository
import com.example.data.ai.VeriCoughApiRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ReminderRepository
import com.example.data.local.ScanHistoryRepository
import com.example.data.model.AudioAnalysisMetrics
import com.example.data.model.BillingOption
import com.example.data.model.GenderOption
import com.example.data.model.ReminderItem
import com.example.data.model.ReminderRepeat
import com.example.data.model.ReminderType
import com.example.data.model.RiskLevel
import com.example.data.model.ScreeningInput
import com.example.data.model.ScreeningResult
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SymptomsInput
import com.example.data.model.ThemeMode
import com.example.data.preferences.ProfilePhotoStorage
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.google.firebase.ai.Chat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.UUID

private const val TAG = "TbScanViewModel"

data class RecordingUiState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val waveformBars: List<Float> = List(28) { 0.12f },
    val audioMetrics: AudioAnalysisMetrics? = null,
    val isPlaying: Boolean = false,
    val playbackProgress: Float = 0f,
    val errorMessage: String? = null
)

data class ProcessingUiState(
    val activeStep: Int = 0,
    val errorMessage: String? = null
)

data class ApiConnectionUiState(
    val isChecking: Boolean = false,
    val lastResult: ApiHealthResult? = null
)

data class DoctorChatUiState(
    val messages: List<DoctorChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val linkedScan: ScreeningResult? = null
)

class TbScanViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application)
    private val db = AppDatabase.getInstance(application)
    private val historyRepo = ScanHistoryRepository(db.scanDao())
    private val reminderRepo = ReminderRepository(db.reminderDao())
    private val aiRepository: AiRepository = VeriCoughApiRepository()
    private val simulatedAiRepository: AiRepository = SimulatedAiRepository()
    private val doctorChatRepo = DoctorChatRepository()
    private val recorder = CoughAudioRecorder(application)
    private val player = CoughAudioPlayer()

    init {
        ReminderScheduler.ensureNotificationChannel(application)
    }

    val userPreferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences()
    )

    val scanHistory: StateFlow<List<ScreeningResult>> = historyRepo.allScans.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val latestScan: StateFlow<ScreeningResult?> = historyRepo.latestScan.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val reminders: StateFlow<List<ReminderItem>> = reminderRepo.allReminders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _recordingState = MutableStateFlow(RecordingUiState())
    val recordingState: StateFlow<RecordingUiState> = _recordingState.asStateFlow()

    private val _symptomsState = MutableStateFlow(SymptomsInput())
    val symptomsState: StateFlow<SymptomsInput> = _symptomsState.asStateFlow()

    private val _processingState = MutableStateFlow(ProcessingUiState())
    val processingState: StateFlow<ProcessingUiState> = _processingState.asStateFlow()

    private val _activeResult = MutableStateFlow<ScreeningResult?>(null)
    val activeResult: StateFlow<ScreeningResult?> = _activeResult.asStateFlow()

    private val _selectedBillingOption = MutableStateFlow(BillingOption.ANNUAL)
    val selectedBillingOption: StateFlow<BillingOption> = _selectedBillingOption.asStateFlow()

    private val _historyFilter = MutableStateFlow<RiskLevel?>(null)
    val historyFilter: StateFlow<RiskLevel?> = _historyFilter.asStateFlow()

    private val _apiConnectionState = MutableStateFlow(ApiConnectionUiState())
    val apiConnectionState: StateFlow<ApiConnectionUiState> = _apiConnectionState.asStateFlow()

    private val _doctorChatState = MutableStateFlow(DoctorChatUiState())
    val doctorChatState: StateFlow<DoctorChatUiState> = _doctorChatState.asStateFlow()

    private var activeChatSession: Chat? = null
    private var chatJob: Job? = null
    private var lastUserChatPrompt: String? = null
    private var analysisJob: Job? = null

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (userPreferences.value.isArabic) "en" else "ar"
            prefsRepo.setLanguage(next)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefsRepo.setLanguage(code)
        }
    }

    fun acceptDisclaimer() {
        viewModelScope.launch {
            prefsRepo.setDisclaimerAccepted(true)
        }
    }

    fun updateApiBaseUrl(url: String) {
        viewModelScope.launch {
            prefsRepo.setApiBaseUrl(url)
            _apiConnectionState.value = ApiConnectionUiState()
        }
    }

    fun setSimulationMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSimulationMode(enabled)
            _apiConnectionState.value = ApiConnectionUiState()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun cycleThemeMode() {
        val next = when (userPreferences.value.themeMode) {
            ThemeMode.AUTO -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.AUTO
        }
        setThemeMode(next)
    }

    fun saveUserProfile(name: String, pendingPhotoUri: Uri?, removePhoto: Boolean) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            val resolvedPhotoPath: String? = when {
                removePhoto -> {
                    ProfilePhotoStorage.clearSavedAvatars(appContext)
                    ""
                }
                pendingPhotoUri != null -> {
                    ProfilePhotoStorage.savePickedAvatar(appContext, pendingPhotoUri)
                }
                else -> null
            }
            prefsRepo.updateUserProfile(
                userName = name,
                profilePhotoPath = resolvedPhotoPath
            )
        }
    }

    fun testApiConnection() {
        viewModelScope.launch {
            _apiConnectionState.value = ApiConnectionUiState(isChecking = true)
            val result = aiRepository.checkHealth(userPreferences.value.apiBaseUrl)
            _apiConnectionState.value = ApiConnectionUiState(
                isChecking = false,
                lastResult = result
            )
        }
    }

    fun selectBillingOption(option: BillingOption) {
        _selectedBillingOption.value = option
    }

    fun startFreeTrial() {
        viewModelScope.launch {
            prefsRepo.activateFreeTrial()
        }
    }

    fun subscribeSelectedPlan() {
        viewModelScope.launch {
            val plan = when (_selectedBillingOption.value) {
                BillingOption.MONTHLY -> SubscriptionPlan.MONTHLY
                BillingOption.ANNUAL -> SubscriptionPlan.ANNUAL
            }
            prefsRepo.activateSubscription(plan)
        }
    }

    fun startCoughRecording() {
        stopPlayback()
        deleteCurrentRecordingFile()
        _recordingState.value = RecordingUiState(
            isRecording = true,
            elapsedMs = 0L,
            waveformBars = List(28) { 0.12f },
            audioMetrics = null,
            errorMessage = null
        )
        recorder.startRecording(
            scope = viewModelScope,
            onProgress = { elapsedMs, amplitude ->
                _recordingState.update { state ->
                    val shifted = state.waveformBars.drop(1) + amplitude
                    state.copy(elapsedMs = elapsedMs, waveformBars = shifted)
                }
            },
            onCompleted = { metrics ->
                _recordingState.update { state ->
                    state.copy(
                        isRecording = false,
                        elapsedMs = (metrics.durationSeconds * 1000L).toLong(),
                        audioMetrics = metrics
                    )
                }
            },
            onError = { err ->
                _recordingState.update { state ->
                    state.copy(isRecording = false, errorMessage = err)
                }
            }
        )
    }

    fun stopCoughRecording() {
        recorder.stopRecording()
    }

    fun togglePlayback() {
        val path = _recordingState.value.audioMetrics?.filePath ?: return
        if (_recordingState.value.isPlaying) {
            stopPlayback()
        } else {
            _recordingState.update { it.copy(isPlaying = true, playbackProgress = 0f, errorMessage = null) }
            player.play(
                filePath = path,
                scope = viewModelScope,
                onProgress = { progress ->
                    _recordingState.update { it.copy(playbackProgress = progress) }
                },
                onCompleted = {
                    _recordingState.update { it.copy(isPlaying = false, playbackProgress = 0f) }
                },
                onError = { err ->
                    _recordingState.update { it.copy(isPlaying = false, errorMessage = err) }
                }
            )
        }
    }

    fun stopPlayback() {
        player.stop()
        _recordingState.update { it.copy(isPlaying = false, playbackProgress = 0f) }
    }

    fun deleteRecordedAudio() {
        stopPlayback()
        deleteCurrentRecordingFile()
        _recordingState.value = RecordingUiState()
    }

    private fun deleteCurrentRecordingFile() {
        _recordingState.value.audioMetrics?.filePath?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    fun updateSymptoms(transform: (SymptomsInput) -> SymptomsInput) {
        _symptomsState.update(transform)
    }

    fun updateGender(gender: GenderOption) {
        _symptomsState.update { it.copy(gender = gender) }
    }

    fun resetInputForm() {
        stopPlayback()
        recorder.stopRecording()
        _recordingState.value = RecordingUiState()
        _symptomsState.value = SymptomsInput()
    }

    fun canStartAnalysis(): Boolean {
        if (_recordingState.value.isRecording) return false
        if (userPreferences.value.simulationMode) return true
        val audio = _recordingState.value.audioMetrics
        return audio != null && !audio.filePath.isNullOrBlank()
    }

    fun startScreeningAnalysis(
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopPlayback()
        analysisJob?.cancel()
        _processingState.value = ProcessingUiState(activeStep = 0, errorMessage = null)

        analysisJob = viewModelScope.launch {
            try {
                val input = ScreeningInput(
                    audioMetrics = _recordingState.value.audioMetrics,
                    symptoms = _symptomsState.value
                )
                val engine = if (userPreferences.value.simulationMode) {
                    simulatedAiRepository
                } else {
                    aiRepository
                }
                val rawResult = engine.analyzeScreening(
                    input = input,
                    baseUrl = userPreferences.value.apiBaseUrl
                ) { step ->
                    _processingState.update { it.copy(activeStep = step) }
                }
                val savedId = historyRepo.saveScan(rawResult)
                prefsRepo.consumeTrialScanIfApplicable()
                val persisted = rawResult.copy(id = savedId)
                _activeResult.value = persisted
                onCompleted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analysis failed", e)
                val msg = e.localizedMessage ?: "Analysis failed"
                _processingState.update { it.copy(errorMessage = msg) }
                onError(msg)
            }
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
    }

    fun openSavedResult(result: ScreeningResult) {
        _activeResult.value = result
    }

    fun setHistoryFilter(riskLevel: RiskLevel?) {
        _historyFilter.value = riskLevel
    }

    fun deleteHistoryItem(result: ScreeningResult) {
        viewModelScope.launch {
            historyRepo.deleteScan(result)
            if (_activeResult.value?.id == result.id) {
                _activeResult.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepo.deleteAllScans(scanHistory.value)
            _activeResult.value = null
        }
    }

    // --- Follow-up & Medication Reminders ---

    fun addReminder(
        title: String,
        notes: String,
        type: ReminderType,
        repeatInterval: ReminderRepeat,
        hourOfDay: Int,
        minute: Int,
        daysOffset: Int
    ) {
        viewModelScope.launch {
            val triggerAt = ReminderScheduler.computeInitialTriggerMillis(
                hourOfDay = hourOfDay,
                minute = minute,
                daysOffset = daysOffset
            )
            val newItem = ReminderItem(
                title = title.trim(),
                notes = notes.trim(),
                type = type,
                repeatInterval = repeatInterval,
                hourOfDay = hourOfDay,
                minute = minute,
                nextTriggerAtMillis = triggerAt,
                isEnabled = true
            )
            val insertedId = reminderRepo.insert(newItem)
            ReminderScheduler.scheduleReminder(
                getApplication(),
                newItem.copy(id = insertedId)
            )
        }
    }

    fun toggleReminderEnabled(item: ReminderItem, enabled: Boolean) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updatedTrigger = if (enabled && item.nextTriggerAtMillis <= now) {
                ReminderScheduler.computeInitialTriggerMillis(
                    hourOfDay = item.hourOfDay,
                    minute = item.minute,
                    daysOffset = 0,
                    nowMillis = now
                )
            } else {
                item.nextTriggerAtMillis
            }
            val updated = item.copy(
                isEnabled = enabled,
                nextTriggerAtMillis = updatedTrigger
            )
            reminderRepo.update(updated)
            if (enabled) {
                ReminderScheduler.scheduleReminder(getApplication(), updated)
            } else {
                ReminderScheduler.cancelReminder(getApplication(), updated.id)
            }
        }
    }

    fun deleteReminder(item: ReminderItem) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(getApplication(), item.id)
            reminderRepo.delete(item)
        }
    }

    fun sendTestReminderNotification() {
        val isArabic = userPreferences.value.isArabic
        val strings = if (isArabic) ArabicStrings else EnglishStrings
        ReminderScheduler.showReminderNotification(
            context = getApplication(),
            reminderId = 9999L,
            title = strings.remindersTitle,
            notes = strings.reminderDefaultRescreenTitle,
            typeKey = ReminderType.COUGH_RESCREEN.key
        )
    }

    // --- Gemini Doctor Consultation ("استشارة طبيب") ---

    fun openDoctorConsultation(scanContext: ScreeningResult?) {
        val currentContextId = _doctorChatState.value.linkedScan?.id
        val newContextId = scanContext?.id
        if (activeChatSession == null || currentContextId != newContextId) {
            resetDoctorConsultation(scanContext)
        }
    }

    fun resetDoctorConsultation(scanContext: ScreeningResult? = _doctorChatState.value.linkedScan) {
        chatJob?.cancel()
        val isArabic = userPreferences.value.isArabic
        val strings = if (isArabic) ArabicStrings else EnglishStrings
        activeChatSession = doctorChatRepo.startSession(scanContext, isArabic)
        val greeting = if (scanContext != null) strings.doctorGreetingWithScan else strings.doctorGreetingNoScan
        _doctorChatState.value = DoctorChatUiState(
            messages = listOf(
                DoctorChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = greeting
                )
            ),
            isGenerating = false,
            errorMessage = null,
            linkedScan = scanContext
        )
    }

    fun sendDoctorMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _doctorChatState.value.isGenerating) return

        lastUserChatPrompt = trimmed
        val userMsgId = UUID.randomUUID().toString()
        val botMsgId = UUID.randomUUID().toString()

        _doctorChatState.update { state ->
            state.copy(
                messages = state.messages +
                    DoctorChatMessage(id = userMsgId, isFromUser = true, text = trimmed) +
                    DoctorChatMessage(id = botMsgId, isFromUser = false, text = "", isStreaming = true),
                isGenerating = true,
                errorMessage = null
            )
        }

        launchDoctorStream(trimmed, botMsgId)
    }

    fun retryLastDoctorMessage() {
        val lastPrompt = lastUserChatPrompt ?: return
        if (_doctorChatState.value.isGenerating) return

        val botMsgId = UUID.randomUUID().toString()
        _doctorChatState.update { state ->
            val cleaned = state.messages.dropLastWhile { !it.isFromUser && it.text.isBlank() }
            state.copy(
                messages = cleaned + DoctorChatMessage(
                    id = botMsgId,
                    isFromUser = false,
                    text = "",
                    isStreaming = true
                ),
                isGenerating = true,
                errorMessage = null
            )
        }

        launchDoctorStream(lastPrompt, botMsgId)
    }

    private fun launchDoctorStream(prompt: String, botMsgId: String) {
        val session = activeChatSession ?: doctorChatRepo.startSession(
            _doctorChatState.value.linkedScan,
            userPreferences.value.isArabic
        ).also { activeChatSession = it }

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            val accumulated = StringBuilder()
            try {
                withTimeout(60_000L) {
                    doctorChatRepo.sendMessageStream(session, prompt).collect { chunk ->
                        accumulated.append(chunk)
                        val snapshot = accumulated.toString()
                        _doctorChatState.update { state ->
                            state.copy(
                                messages = state.messages.map { msg ->
                                    if (msg.id == botMsgId) msg.copy(text = snapshot) else msg
                                }
                            )
                        }
                    }
                }
                val finalText = accumulated.toString().trim()
                if (finalText.isBlank()) {
                    throw IllegalStateException("Gemini returned an empty response.")
                }
                _doctorChatState.update { state ->
                    state.copy(
                        messages = state.messages.map { msg ->
                            if (msg.id == botMsgId) msg.copy(text = finalText, isStreaming = false) else msg
                        },
                        isGenerating = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini doctor chat timed out", e)
                val timeoutMsg = if (userPreferences.value.isArabic) {
                    "انتهت مهلة الاتصال بعد 60 ثانية. يرجى المحاولة مرة أخرى."
                } else {
                    "Consultation timed out after 60 seconds. Please try again."
                }
                removeEmptyStreamingBubbleAndSetError(botMsgId, timeoutMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini doctor chat failed", e)
                removeEmptyStreamingBubbleAndSetError(
                    botMsgId,
                    e.localizedMessage ?: "Gemini consultation error"
                )
            }
        }
    }

    private fun removeEmptyStreamingBubbleAndSetError(botMsgId: String, errorMsg: String) {
        _doctorChatState.update { state ->
            state.copy(
                messages = state.messages.filterNot { it.id == botMsgId && it.text.isBlank() }
                    .map { if (it.id == botMsgId) it.copy(isStreaming = false) else it },
                isGenerating = false,
                errorMessage = errorMsg
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        recorder.stopRecording()
        player.stop()
    }
}
