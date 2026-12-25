package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.InspectionRepository
import com.example.data.local.SessionWithProblems
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserSettings
import com.example.domain.AppLanguage
import com.example.domain.KeyDensity
import com.example.domain.SpindleSpec
import com.example.domain.stringsFor
import com.example.feedback.TactileFeedbackEngine
import com.example.report.ReportImageGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data class Inspect(val sessionId: String) : AppScreen
    data object ConeToBag : AppScreen
    data object ProductionHistory : AppScreen
    data object History : AppScreen
    data class Reports(val initialSessionId: String? = null) : AppScreen
    data object ProductionReports : AppScreen
    data class Library(val initialTab: Int = 0) : AppScreen
    data object Settings : AppScreen
    data object About : AppScreen
}

data class LastActionUndo(
    val sessionId: String,
    val spindleNumber: Int,
    val wasAdded: Boolean
)

data class ReportPreviewState(
    val isGenerating: Boolean = false,
    val bitmap: Bitmap? = null,
    val session: SessionWithProblems? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = InspectionRepository(database.inspectionDao())
    private val preferences = AppPreferences(application)
    val feedbackEngine = TactileFeedbackEngine(application)

    val allSessions: StateFlow<List<SessionWithProblems>> = repository.allSessionsWithProblems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _machineInput = MutableStateFlow("")
    val machineInput: StateFlow<String> = _machineInput.asStateFlow()

    private val _historySearch = MutableStateFlow("")
    val historySearch: StateFlow<String> = _historySearch.asStateFlow()

    private val _reportSearch = MutableStateFlow("")
    val reportSearch: StateFlow<String> = _reportSearch.asStateFlow()

    private val _lastUndo = MutableStateFlow<LastActionUndo?>(null)
    val lastUndo: StateFlow<LastActionUndo?> = _lastUndo.asStateFlow()

    private val _reportPreview = MutableStateFlow(ReportPreviewState())
    val reportPreview: StateFlow<ReportPreviewState> = _reportPreview.asStateFlow()

    private val _introVisible = MutableStateFlow(false)
    val introVisible: StateFlow<Boolean> = _introVisible.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var reportGenerationJob: Job? = null
    private var introChecked = false

    init {
        viewModelScope.launch {
            if (!introChecked) {
                introChecked = true
                val initial = preferences.settingsFlow.first()
                _introVisible.value = initial.introEnabled
            }
        }
    }

    fun dismissIntro() {
        _introVisible.value = false
    }

    fun replayIntro() {
        _introVisible.value = true
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun updateMachineInput(value: String) {
        _machineInput.value = value
    }

    fun updateHistorySearch(value: String) {
        _historySearch.value = value
    }

    fun updateReportSearch(value: String) {
        _reportSearch.value = value
    }

    fun startNewInspection(rawMachineNumber: String) {
        val normalized = SpindleSpec.normalizeMachineNumber(rawMachineNumber)
        if (normalized.isEmpty()) {
            _messages.tryEmit(stringsFor(settings.value.language).msgEnterMachineFirst)
            return
        }
        viewModelScope.launch {
            val session = repository.createSession(normalized)
            _machineInput.value = ""
            _lastUndo.value = null
            _currentScreen.value = AppScreen.Inspect(session.id)
        }
    }

    fun reopenInspection(sessionId: String) {
        _lastUndo.value = null
        _currentScreen.value = AppScreen.Inspect(sessionId)
    }

    fun markSpindle(sessionId: String, spindleNumber: Int) {
        val prefs = settings.value
        feedbackEngine.triggerKeyFeedback(
            isMarkingProblem = true,
            soundEnabled = prefs.soundEnabled,
            vibrationEnabled = prefs.vibrationEnabled
        )
        viewModelScope.launch {
            if (repository.markSpindleProblem(sessionId, spindleNumber)) {
                _lastUndo.value = LastActionUndo(
                    sessionId = sessionId,
                    spindleNumber = spindleNumber,
                    wasAdded = true
                )
            }
        }
    }

    fun clearSpindle(sessionId: String, spindleNumber: Int) {
        val prefs = settings.value
        feedbackEngine.triggerKeyFeedback(
            isMarkingProblem = false,
            soundEnabled = prefs.soundEnabled,
            vibrationEnabled = prefs.vibrationEnabled
        )
        viewModelScope.launch {
            if (repository.clearSpindleProblem(sessionId, spindleNumber)) {
                _lastUndo.value = LastActionUndo(
                    sessionId = sessionId,
                    spindleNumber = spindleNumber,
                    wasAdded = false
                )
            }
        }
    }

    fun undoLastAction() {
        val undo = _lastUndo.value ?: return
        _lastUndo.value = null
        viewModelScope.launch {
            if (undo.wasAdded) {
                repository.clearSpindleProblem(undo.sessionId, undo.spindleNumber)
                _messages.tryEmit("Undid spindle #${undo.spindleNumber}")
            } else {
                repository.markSpindleProblem(undo.sessionId, undo.spindleNumber)
                _messages.tryEmit("Restored spindle #${undo.spindleNumber}")
            }
        }
    }

    fun toggleSessionComplete(sessionId: String, markCompleted: Boolean) {
        viewModelScope.launch {
            repository.setSessionCompleted(sessionId, markCompleted)
            val s = stringsFor(settings.value.language)
            _messages.tryEmit(if (markCompleted) s.msgMarkedCompleted else s.msgSessionReopened)
        }
    }

    fun updateSessionNotes(sessionId: String, notes: String) {
        viewModelScope.launch {
            repository.updateNotes(sessionId, notes)
            _messages.tryEmit(stringsFor(settings.value.language).msgNotesSaved)
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_lastUndo.value?.sessionId == sessionId) {
                _lastUndo.value = null
            }
            if (_reportPreview.value.session?.session?.id == sessionId) {
                dismissReportPreview()
            }
            if (_currentScreen.value is AppScreen.Inspect &&
                (_currentScreen.value as AppScreen.Inspect).sessionId == sessionId
            ) {
                _currentScreen.value = AppScreen.Home
            }
            _messages.tryEmit(stringsFor(settings.value.language).msgReportDeleted)
        }
    }

    fun generateReportImage(data: SessionWithProblems) {
        reportGenerationJob?.cancel()
        _reportPreview.value = ReportPreviewState(isGenerating = true, session = data)
        reportGenerationJob = viewModelScope.launch {
            runCatching { ReportImageGenerator.generateReportBitmap(data) }
                .onSuccess { bmp ->
                    _reportPreview.value = ReportPreviewState(
                        isGenerating = false,
                        bitmap = bmp,
                        session = data
                    )
                }
                .onFailure {
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    _reportPreview.value = ReportPreviewState()
                    _messages.tryEmit("Failed to generate report image.")
                }
        }
    }

    fun dismissReportPreview() {
        reportGenerationJob?.cancel()
        reportGenerationJob = null
        _reportPreview.value = ReportPreviewState()
    }

    fun savePreviewBitmap() {
        val state = _reportPreview.value
        val bmp = state.bitmap ?: return
        val mc = state.session?.session?.machineNumber ?: "Unknown"
        viewModelScope.launch {
            val result = ReportImageGenerator.saveBitmapToGallery(getApplication(), bmp, mc)
            result.onSuccess { msg -> _messages.tryEmit(msg) }
                .onFailure { _messages.tryEmit("Could not save image: ${it.localizedMessage}") }
        }
    }

    fun sharePreviewBitmap() {
        val state = _reportPreview.value
        val bmp = state.bitmap ?: return
        val mc = state.session?.session?.machineNumber ?: "Unknown"
        viewModelScope.launch {
            ReportImageGenerator.shareBitmap(getApplication(), bmp, mc)
                .onFailure { _messages.tryEmit("Could not share image: ${it.localizedMessage}") }
        }
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson)
                .onSuccess { count -> _messages.tryEmit("Imported $count inspection session(s).") }
                .onFailure { _messages.tryEmit("Import failed: ${it.localizedMessage ?: "Invalid backup file"}") }
        }
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setVibrationEnabled(enabled) }
    }

    fun setConfirmBeforeClear(enabled: Boolean) {
        viewModelScope.launch { preferences.setConfirmBeforeClear(enabled) }
    }

    fun setKeyDensity(density: KeyDensity) {
        viewModelScope.launch { preferences.setKeyDensity(density) }
    }

    fun setAutoLandscape(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoLandscape(enabled) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferences.setLanguage(language) }
    }

    fun setIntroEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setIntroEnabled(enabled) }
    }

    override fun onCleared() {
        feedbackEngine.release()
        super.onCleared()
    }
}
