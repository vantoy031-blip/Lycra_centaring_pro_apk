package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BackupScope
import com.example.data.local.ColorCombinationEntity
import com.example.data.local.ConeColorEntity
import com.example.data.local.CountEntity
import com.example.data.local.DeletionAuditEntity
import com.example.data.local.JoyMessageEntity
import com.example.data.local.LotEntity
import com.example.data.local.OperationLogEntity
import com.example.data.local.ProductionEntryEntity
import com.example.data.local.ProductionProfileEntity
import com.example.data.local.ProductionRepository
import com.example.data.local.SessionWithProblems
import com.example.domain.AppLanguage
import com.example.domain.ConeBagMath
import com.example.domain.ConeColorItem
import com.example.domain.JoyAssistantEngine
import com.example.domain.ProductionCalculationEngine
import com.example.report.ProductionExcelExporter
import com.example.report.ProductionPdfGenerator
import com.example.report.ProductionReportImageGenerator
import com.example.ui.components.BitmapPreviewState
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductionViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = ProductionRepository(
        dao = database.productionDao(),
        inspectionDao = database.inspectionDao(),
        v3Dao = database.v3Dao()
    )

    val counts: StateFlow<List<CountEntity>> = repository.counts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lots: StateFlow<List<LotEntity>> = repository.lots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val colors: StateFlow<List<ConeColorEntity>> = repository.colors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val combinations: StateFlow<List<ColorCombinationEntity>> = repository.combinations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val profiles: StateFlow<List<ProductionProfileEntity>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entries: StateFlow<List<ProductionEntryEntity>> = repository.entries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val nextUndoOp: StateFlow<OperationLogEntity?> = repository.nextUndoOp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val nextRedoOp: StateFlow<OperationLogEntity?> = repository.nextRedoOp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val joyMessages: StateFlow<List<JoyMessageEntity>> =
        (repository.joyMessages ?: kotlinx.coroutines.flow.flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val deletionAudits: StateFlow<List<DeletionAuditEntity>> =
        (repository.deletionAudits ?: kotlinx.coroutines.flow.flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedProfileId = MutableStateFlow<String?>(null)
    val selectedProfileId: StateFlow<String?> = _selectedProfileId.asStateFlow()

    private val _coneInput = MutableStateFlow("")
    val coneInput: StateFlow<String> = _coneInput.asStateFlow()

    private val _entryNotes = MutableStateFlow("")
    val entryNotes: StateFlow<String> = _entryNotes.asStateFlow()

    private val _previewState = MutableStateFlow(BitmapPreviewState())
    val previewState: StateFlow<BitmapPreviewState> = _previewState.asStateFlow()

    private val _verificationResult = MutableStateFlow<ProductionCalculationEngine.VerificationResult?>(null)
    val verificationResult: StateFlow<ProductionCalculationEngine.VerificationResult?> = _verificationResult.asStateFlow()

    private val _lastJoyFilter = MutableStateFlow<JoyAssistantEngine.JoyReportFilter?>(null)
    val lastJoyFilter: StateFlow<JoyAssistantEngine.JoyReportFilter?> = _lastJoyFilter.asStateFlow()

    private val _isJoyThinking = MutableStateFlow(false)
    val isJoyThinking: StateFlow<Boolean> = _isJoyThinking.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultColors()
            _verificationResult.value = withContext(Dispatchers.Default) {
                repository.runAndLogVerification()
            }
        }
    }

    fun selectProfile(profileId: String?) {
        _selectedProfileId.value = profileId
    }

    fun updateConeInput(raw: String) {
        _coneInput.value = ConeBagMath.sanitizeWholeDigits(raw)
    }

    fun updateEntryNotes(value: String) {
        _entryNotes.value = value
    }

    fun saveProductionEntry() {
        val profileId = _selectedProfileId.value
        val activeProfile = profiles.value.firstOrNull { it.id == profileId }
            ?: profiles.value.firstOrNull()
        if (activeProfile == null) {
            _messages.tryEmit("Create a Production Profile (Count / Lot / Color) first.")
            return
        }
        val parsed = ConeBagMath.parseWholeCones(_coneInput.value)
        if (parsed == null) {
            _messages.tryEmit("Enter a valid whole-number cone count (0 or more).")
            return
        }
        val notesSnapshot = _entryNotes.value
        viewModelScope.launch {
            repository.addProductionEntry(activeProfile, parsed, notesSnapshot)
                .onSuccess { saved ->
                    _selectedProfileId.value = activeProfile.id
                    _coneInput.value = ""
                    _entryNotes.value = ""
                    _messages.tryEmit("Saved ${saved.totalCones} cones → ${saved.completeBags} bag(s) + ${saved.remainingCones} rem.")
                    _verificationResult.value = repository.runAndLogVerification()
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Could not save production entry.") }
        }
    }

    fun updateEntry(entryId: String, rawCones: String, notes: String) {
        val parsed = ConeBagMath.parseWholeCones(rawCones)
        if (parsed == null) {
            _messages.tryEmit("Enter a valid whole-number cone count.")
            return
        }
        viewModelScope.launch {
            repository.updateProductionEntry(entryId, parsed, notes)
                .onSuccess {
                    _messages.tryEmit("Updated to ${it.totalCones} cones (${it.completeBags}b + ${it.remainingCones}c).")
                    _verificationResult.value = repository.runAndLogVerification()
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Could not update entry.") }
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteProductionEntry(entryId)
            _verificationResult.value = repository.runAndLogVerification()
            _messages.tryEmit("Entry deleted (tap Undo to restore).")
        }
    }

    // ---------- Version 03: Strictly-Scoped Delete All & Selective Delete ----------
    fun deleteAllProductionEntries(language: AppLanguage) {
        viewModelScope.launch {
            val count = repository.deleteAllProductionEntries()
            _verificationResult.value = repository.runAndLogVerification()
            val msg = if (language == AppLanguage.BANGLA) {
                "$count টি প্রোডাকশন এন্ট্রি মুছে ফেলা হয়েছে। লাইব্রেরি ও সেন্টারিং রেকর্ড অক্ষুণ্ণ রয়েছে।"
            } else {
                "Deleted $count production entry(ies). Libraries & centering history are intact."
            }
            _messages.tryEmit(msg)
        }
    }

    fun deleteFilteredProductionEntries(ids: List<String>, filterDesc: String, language: AppLanguage) {
        viewModelScope.launch {
            val count = repository.deleteFilteredProductionEntries(ids, filterDesc)
            _verificationResult.value = repository.runAndLogVerification()
            val msg = if (language == AppLanguage.BANGLA) {
                "নির্বাচিত $count টি প্রোডাকশন এন্ট্রি মুছে ফেলা হয়েছে।"
            } else {
                "Deleted $count selected production entry(ies)."
            }
            _messages.tryEmit(msg)
        }
    }

    fun recordCenteringDeletionAudit(deletedCount: Int) {
        viewModelScope.launch {
            repository.recordCenteringDeletionAudit(deletedCount)
        }
    }

    // ---------- Version 03: Verification Integrity & Safe Repair ----------
    fun runIntegrityCheck(language: AppLanguage, notify: Boolean = true) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.Default) { repository.runAndLogVerification() }
            _verificationResult.value = res
            if (notify) {
                val msg = if (res.isValid) {
                    if (language == AppLanguage.BANGLA) "হিসাব যাচাই সম্পন্ন — কোনো অমিল নেই।"
                    else "Verification passed — all totals match."
                } else {
                    if (language == AppLanguage.BANGLA) "হিসাব যাচাইয়ে ${res.discrepancies.size} টি অমিল পাওয়া গেছে।"
                    else "Verification found ${res.discrepancies.size} discrepancy(ies)."
                }
                _messages.tryEmit(msg)
            }
        }
    }

    fun repairCalculations(language: AppLanguage) {
        viewModelScope.launch {
            val (repaired, res) = withContext(Dispatchers.Default) {
                repository.recalculateAndRepairEntries()
            }
            _verificationResult.value = res
            val msg = if (language == AppLanguage.BANGLA) {
                "$repaired টি এন্ট্রির ব্যাগ হিসাব পুনরায় যাচাই ও ঠিক করা হয়েছে।"
            } else {
                "Verified & repaired $repaired entry bag breakdown(s)."
            }
            _messages.tryEmit(msg)
        }
    }

    // ---------- Version 03: Built-in Offline AI Assistant "জয় (JOY)" ----------
    fun sendJoyQuestion(
        question: String,
        language: AppLanguage,
        centeringSessions: List<SessionWithProblems> = emptyList()
    ) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _isJoyThinking.value = true
            try {
                val now = System.currentTimeMillis()
                val entriesSnapshot = entries.value
                val messagesSnapshot = joyMessages.value
                val lastCtx = messagesSnapshot.lastOrNull { !it.isUser && it.contextJson.isNotBlank() }
                    ?.let { JoyAssistantEngine.JoyQueryContext.fromJson(it.contextJson) }
                    ?: JoyAssistantEngine.JoyQueryContext()

                val userMsg = JoyMessageEntity(
                    id = UUID.randomUUID().toString(),
                    isUser = true,
                    text = trimmed,
                    timestampMs = now
                )
                repository.saveJoyMessage(userMsg)

                val response = withContext(Dispatchers.Default) {
                    JoyAssistantEngine.answer(
                        question = trimmed,
                        entries = entriesSnapshot,
                        centeringSessions = centeringSessions,
                        language = language,
                        priorContext = lastCtx,
                        nowMs = now
                    )
                }
                _lastJoyFilter.value = response.reportFilter
                val botMsg = JoyMessageEntity(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = response.text,
                    timestampMs = now + 1L,
                    contextJson = response.updatedContext.toJson(),
                    reportFilterLabel = response.reportFilter?.label.orEmpty(),
                    hasReportShortcut = response.hasReportShortcut,
                    isVerified = response.isVerified
                )
                repository.saveJoyMessage(botMsg)
            } finally {
                _isJoyThinking.value = false
            }
        }
    }

    fun clearJoyConversation() {
        viewModelScope.launch {
            repository.clearJoyConversation()
            _lastJoyFilter.value = null
        }
    }

    fun clearLastJoyFilter() {
        _lastJoyFilter.value = null
    }

    // ---------- Counts / Lots / Colors / Combinations / Profiles ----------
    fun saveCount(label: String, existingId: String? = null) {
        viewModelScope.launch {
            repository.saveCount(label, existingId)
                .onSuccess { _messages.tryEmit(if (existingId == null) "Count added: ${it.label}" else "Count updated: ${it.label}") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to save count.") }
        }
    }

    suspend fun getCountReferenceCount(label: String): Int = repository.countReferences(label)

    fun deleteCount(id: String) {
        viewModelScope.launch {
            repository.deleteCount(id)
            _messages.tryEmit("Count deleted. Historical entries remain intact.")
        }
    }

    fun saveLot(label: String, existingId: String? = null) {
        viewModelScope.launch {
            repository.saveLot(label, existingId)
                .onSuccess { _messages.tryEmit(if (existingId == null) "Lot added: ${it.label}" else "Lot updated: ${it.label}") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to save lot.") }
        }
    }

    suspend fun getLotReferenceCount(label: String): Int = repository.lotReferences(label)

    fun deleteLot(id: String) {
        viewModelScope.launch {
            repository.deleteLot(id)
            _messages.tryEmit("Lot deleted. Historical entries remain intact.")
        }
    }

    fun saveColor(name: String, hex: String, existingId: String? = null) {
        viewModelScope.launch {
            repository.saveColor(name, hex, existingId)
                .onSuccess { _messages.tryEmit(if (existingId == null) "Color added: ${it.name}" else "Color updated: ${it.name}") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to save color.") }
        }
    }

    fun deleteColor(id: String) {
        viewModelScope.launch {
            repository.deleteColor(id)
            _messages.tryEmit("Color removed from library. Historical entries keep their snapshot.")
        }
    }

    fun saveCombination(name: String, colors: List<ConeColorItem>, existingId: String? = null) {
        viewModelScope.launch {
            repository.saveCombination(name, colors, existingId)
                .onSuccess { _messages.tryEmit("Saved color combination: ${it.name}") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to save combination.") }
        }
    }

    fun deleteCombination(id: String) {
        viewModelScope.launch {
            repository.deleteCombination(id)
            _messages.tryEmit("Color combination deleted.")
        }
    }

    fun saveProfile(
        countLabel: String,
        lotLabel: String,
        colors: List<ConeColorItem>,
        existingId: String? = null,
        selectAfterSave: Boolean = true
    ) {
        viewModelScope.launch {
            // Auto-add Count & Lot to their libraries if missing so dropdowns stay convenient
            val countNorm = countLabel.trim()
            val lotNorm = lotLabel.trim()
            if (countNorm.isNotEmpty() && counts.value.none { it.label.equals(countNorm, ignoreCase = true) }) {
                repository.saveCount(countNorm)
            }
            if (lotNorm.isNotEmpty() && lots.value.none { it.label.equals(lotNorm, ignoreCase = true) }) {
                repository.saveLot(lotNorm)
            }
            repository.saveProfile(countNorm, lotNorm, colors, existingId)
                .onSuccess { profile ->
                    if (selectAfterSave) _selectedProfileId.value = profile.id
                    _messages.tryEmit("Profile saved: ${profile.summaryLabel}")
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to save profile.") }
        }
    }

    suspend fun getProfileReferenceCount(profileId: String): Int = repository.profileReferences(profileId)

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            repository.deleteProfile(id)
            if (_selectedProfileId.value == id) _selectedProfileId.value = null
            _messages.tryEmit("Profile deleted. Historical entries remain intact.")
        }
    }

    // ---------- Persistent Undo / Redo ----------
    fun undo() {
        viewModelScope.launch {
            val msg = repository.undo()
            _messages.tryEmit(msg ?: "Nothing to undo.")
        }
    }

    fun redo() {
        viewModelScope.launch {
            val msg = repository.redo()
            _messages.tryEmit(msg ?: "Nothing to redo.")
        }
    }

    // ---------- Exports: Excel (.xlsx), PDF (.pdf), PNG (.png) ----------
    fun exportExcelToUri(uri: Uri, filteredEntries: List<ProductionEntryEntity>, filterTitle: String) {
        viewModelScope.launch {
            ProductionExcelExporter.exportToUri(getApplication(), uri, filteredEntries, filterTitle)
                .onSuccess { _messages.tryEmit(it) }
                .onFailure { _messages.tryEmit("Excel export failed: ${it.localizedMessage}") }
        }
    }

    fun shareExcel(filteredEntries: List<ProductionEntryEntity>, filterTitle: String) {
        viewModelScope.launch {
            ProductionExcelExporter.shareXlsx(getApplication(), filteredEntries, filterTitle)
                .onFailure { _messages.tryEmit("Excel share failed: ${it.localizedMessage}") }
        }
    }

    fun exportPdfToUri(uri: Uri, filteredEntries: List<ProductionEntryEntity>, filterTitle: String) {
        viewModelScope.launch {
            ProductionPdfGenerator.exportToUri(getApplication(), uri, filteredEntries, filterTitle)
                .onSuccess { _messages.tryEmit(it) }
                .onFailure { _messages.tryEmit("PDF export failed: ${it.localizedMessage}") }
        }
    }

    fun sharePdf(filteredEntries: List<ProductionEntryEntity>, filterTitle: String) {
        viewModelScope.launch {
            ProductionPdfGenerator.sharePdf(getApplication(), filteredEntries, filterTitle)
                .onFailure { _messages.tryEmit("PDF share failed: ${it.localizedMessage}") }
        }
    }

    fun generateProductionReportImage(filteredEntries: List<ProductionEntryEntity>, filterTitle: String) {
        previewJob?.cancel()
        _previewState.value = BitmapPreviewState(
            isGenerating = true,
            title = "Production Report Image",
            subtitle = "$filterTitle • ${filteredEntries.size} entry(ies)"
        )
        previewJob = viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    ProductionReportImageGenerator.generateBitmap(filteredEntries, filterTitle)
                }
            }
                .onSuccess { bmp ->
                    _previewState.value = BitmapPreviewState(
                        isGenerating = false,
                        bitmap = bmp,
                        title = "Production Report Image",
                        subtitle = "$filterTitle • ${filteredEntries.size} entry(ies)"
                    )
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    _previewState.value = BitmapPreviewState()
                    _messages.tryEmit("Could not render production report image.")
                }
        }
    }

    fun dismissPreview() {
        previewJob?.cancel()
        previewJob = null
        _previewState.value = BitmapPreviewState()
    }

    fun savePreviewImage() {
        val bmp = _previewState.value.bitmap ?: return
        viewModelScope.launch {
            ProductionReportImageGenerator.saveBitmapToGallery(getApplication(), bmp, "Report")
                .onSuccess { _messages.tryEmit(it) }
                .onFailure { _messages.tryEmit("Save failed: ${it.localizedMessage}") }
        }
    }

    fun sharePreviewImage() {
        val bmp = _previewState.value.bitmap ?: return
        viewModelScope.launch {
            ProductionReportImageGenerator.shareBitmap(getApplication(), bmp, "Report")
                .onFailure { _messages.tryEmit("Share failed: ${it.localizedMessage}") }
        }
    }

    // ---------- Scoped JSON Backup & Restore (v1 + v2) ----------
    suspend fun buildBackupJson(scope: BackupScope): String = repository.exportBackupJson(scope)

    fun importBackupJson(rawJson: String, overwriteExisting: Boolean) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson, overwriteExisting)
                .onSuccess { _messages.tryEmit(it) }
                .onFailure { _messages.tryEmit("Restore failed: ${it.localizedMessage ?: "Invalid JSON file"}") }
        }
    }

    override fun onCleared() {
        previewJob?.cancel()
        previewJob = null
        _previewState.value = BitmapPreviewState()
        super.onCleared()
    }
}
