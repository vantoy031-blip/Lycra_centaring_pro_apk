package com.example.data.local

import com.example.domain.ColorSpec
import com.example.domain.ConeBagMath
import com.example.domain.ConeColorItem
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.ProductionCalculationEngine
import com.example.domain.SpindleSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class BackupScope(val label: String) {
    FULL("All App Data (v1 + v2)"),
    CENTERING_ONLY("Centering Records Only"),
    PRODUCTION_ONLY("Production Entries Only"),
    PROFILES_ONLY("Production Profiles Only"),
    LIBRARIES_ONLY("Count / Lot / Color Libraries")
}

class ProductionRepository(
    private val dao: ProductionDao,
    private val inspectionDao: InspectionDao,
    private val v3Dao: V3Dao? = null
) {
    val counts: Flow<List<CountEntity>> = dao.observeCounts()
    val lots: Flow<List<LotEntity>> = dao.observeLots()
    val colors: Flow<List<ConeColorEntity>> = dao.observeColors()
    val combinations: Flow<List<ColorCombinationEntity>> = dao.observeCombinations()
    val profiles: Flow<List<ProductionProfileEntity>> = dao.observeProfiles()
    val entries: Flow<List<ProductionEntryEntity>> = dao.observeEntries()
    val nextUndoOp: Flow<OperationLogEntity?> = dao.observeNextUndoOp()
    val nextRedoOp: Flow<OperationLogEntity?> = dao.observeNextRedoOp()
    val joyMessages: Flow<List<JoyMessageEntity>>? = v3Dao?.observeJoyMessages()
    val deletionAudits: Flow<List<DeletionAuditEntity>>? = v3Dao?.observeDeletionAudits()
    val verificationLogs: Flow<List<VerificationLogEntity>>? = v3Dao?.observeVerificationLogs()

    suspend fun ensureDefaultColors() {
        if (dao.getColorCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertColorsIgnore(
                ColorSpec.DEFAULT_COLORS.map { (id, name, hex) ->
                    ConeColorEntity(id = id, name = name, hex = hex, isDefault = true, createdAtMs = now, updatedAtMs = now)
                }
            )
        }
    }

    // ---------- Counts ----------
    suspend fun saveCount(labelRaw: String, existingId: String? = null): Result<CountEntity> = runCatching {
        val label = labelRaw.trim()
        require(label.isNotEmpty()) { "Count name cannot be empty." }
        val now = System.currentTimeMillis()
        val before = existingId?.let { dao.getCountById(it) }
        val entity = if (before != null) {
            before.copy(label = label, updatedAtMs = now)
        } else {
            CountEntity(id = UUID.randomUUID().toString(), label = label, createdAtMs = now, updatedAtMs = now)
        }
        dao.upsertCount(entity)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "COUNT",
            entityId = entity.id,
            operation = if (before == null) "CREATE" else "UPDATE",
            beforeJson = before?.toJson(),
            afterJson = entity.toJson(),
            summary = if (before == null) "Added count $label" else "Updated count to $label",
            createdAtMs = now
        )
        entity
    }

    suspend fun countReferences(countLabel: String): Int = dao.countEntriesForCount(countLabel)

    suspend fun deleteCount(id: String) {
        val before = dao.getCountById(id) ?: return
        dao.deleteCountById(id)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "COUNT",
            entityId = id,
            operation = "DELETE",
            beforeJson = before.toJson(),
            afterJson = null,
            summary = "Deleted count ${before.label}",
            createdAtMs = System.currentTimeMillis()
        )
    }

    // ---------- Lots ----------
    suspend fun saveLot(labelRaw: String, existingId: String? = null): Result<LotEntity> = runCatching {
        val label = labelRaw.trim()
        require(label.isNotEmpty()) { "Lot number cannot be empty." }
        val now = System.currentTimeMillis()
        val before = existingId?.let { dao.getLotById(it) }
        val entity = if (before != null) {
            before.copy(label = label, updatedAtMs = now)
        } else {
            LotEntity(id = UUID.randomUUID().toString(), label = label, createdAtMs = now, updatedAtMs = now)
        }
        dao.upsertLot(entity)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "LOT",
            entityId = entity.id,
            operation = if (before == null) "CREATE" else "UPDATE",
            beforeJson = before?.toJson(),
            afterJson = entity.toJson(),
            summary = if (before == null) "Added lot $label" else "Updated lot to $label",
            createdAtMs = now
        )
        entity
    }

    suspend fun lotReferences(lotLabel: String): Int = dao.countEntriesForLot(lotLabel)

    suspend fun deleteLot(id: String) {
        val before = dao.getLotById(id) ?: return
        dao.deleteLotById(id)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "LOT",
            entityId = id,
            operation = "DELETE",
            beforeJson = before.toJson(),
            afterJson = null,
            summary = "Deleted lot ${before.label}",
            createdAtMs = System.currentTimeMillis()
        )
    }

    // ---------- Single Cone Colors ----------
    suspend fun saveColor(nameRaw: String, hexRaw: String, existingId: String? = null): Result<ConeColorEntity> = runCatching {
        val name = nameRaw.trim()
        require(name.isNotEmpty()) { "Color name cannot be empty." }
        val hex = ColorSpec.normalizeHex(hexRaw)
        val now = System.currentTimeMillis()
        val before = existingId?.let { dao.getColorById(it) }
        val entity = if (before != null) {
            before.copy(name = name, hex = hex, updatedAtMs = now)
        } else {
            ConeColorEntity(id = UUID.randomUUID().toString(), name = name, hex = hex, isDefault = false, createdAtMs = now, updatedAtMs = now)
        }
        dao.upsertColor(entity)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "COLOR",
            entityId = entity.id,
            operation = if (before == null) "CREATE" else "UPDATE",
            beforeJson = before?.toJson(),
            afterJson = entity.toJson(),
            summary = if (before == null) "Added color $name" else "Updated color $name",
            createdAtMs = now
        )
        entity
    }

    suspend fun deleteColor(id: String) {
        val before = dao.getColorById(id) ?: return
        dao.deleteColorById(id)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "COLOR",
            entityId = id,
            operation = "DELETE",
            beforeJson = before.toJson(),
            afterJson = null,
            summary = "Deleted color ${before.name}",
            createdAtMs = System.currentTimeMillis()
        )
    }

    // ---------- Saved Multi-Color Combinations ----------
    suspend fun saveCombination(
        nameRaw: String,
        colors: List<ConeColorItem>,
        existingId: String? = null
    ): Result<ColorCombinationEntity> = runCatching {
        require(colors.isNotEmpty()) { "Select at least one color." }
        val name = nameRaw.trim().ifEmpty { ColorSpec.formatColorNames(colors) }
        val now = System.currentTimeMillis()
        val before = existingId?.let { dao.getCombinationById(it) }
        val entity = if (before != null) {
            before.copy(name = name, colorsJson = ColorSpec.encodeColors(colors), updatedAtMs = now)
        } else {
            ColorCombinationEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                colorsJson = ColorSpec.encodeColors(colors),
                createdAtMs = now,
                updatedAtMs = now
            )
        }
        dao.upsertCombination(entity)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "COMBINATION",
            entityId = entity.id,
            operation = if (before == null) "CREATE" else "UPDATE",
            beforeJson = before?.toJson(),
            afterJson = entity.toJson(),
            summary = if (before == null) "Saved color combo $name" else "Updated combo $name",
            createdAtMs = now
        )
        entity
    }

    suspend fun deleteCombination(id: String) {
        val before = dao.getCombinationById(id) ?: return
        dao.deleteCombinationById(id)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "COMBINATION",
            entityId = id,
            operation = "DELETE",
            beforeJson = before.toJson(),
            afterJson = null,
            summary = "Deleted combo ${before.name}",
            createdAtMs = System.currentTimeMillis()
        )
    }

    // ---------- Production Profiles ----------
    suspend fun saveProfile(
        countLabelRaw: String,
        lotLabelRaw: String,
        colors: List<ConeColorItem>,
        existingId: String? = null
    ): Result<ProductionProfileEntity> = runCatching {
        val countLabel = countLabelRaw.trim()
        val lotLabel = lotLabelRaw.trim()
        require(countLabel.isNotEmpty()) { "Count is required." }
        require(lotLabel.isNotEmpty()) { "Lot number is required." }
        require(colors.isNotEmpty()) { "Select at least one Cone Tip Color." }
        val now = System.currentTimeMillis()
        val before = existingId?.let { dao.getProfileById(it) }
        val entity = if (before != null) {
            before.copy(
                countLabel = countLabel,
                lotLabel = lotLabel,
                colorsJson = ColorSpec.encodeColors(colors),
                updatedAtMs = now
            )
        } else {
            ProductionProfileEntity(
                id = UUID.randomUUID().toString(),
                countLabel = countLabel,
                lotLabel = lotLabel,
                colorsJson = ColorSpec.encodeColors(colors),
                createdAtMs = now,
                updatedAtMs = now
            )
        }
        dao.upsertProfile(entity)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "PROFILE",
            entityId = entity.id,
            operation = if (before == null) "CREATE" else "UPDATE",
            beforeJson = before?.toJson(),
            afterJson = entity.toJson(),
            summary = if (before == null) "Added profile $countLabel / $lotLabel" else "Updated profile $countLabel / $lotLabel",
            createdAtMs = now
        )
        entity
    }

    suspend fun profileReferences(profileId: String): Int = dao.countEntriesForProfile(profileId)

    suspend fun deleteProfile(id: String) {
        val before = dao.getProfileById(id) ?: return
        dao.deleteProfileById(id)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "PROFILE",
            entityId = id,
            operation = "DELETE",
            beforeJson = before.toJson(),
            afterJson = null,
            summary = "Deleted profile ${before.countLabel} / ${before.lotLabel}",
            createdAtMs = System.currentTimeMillis()
        )
    }

    // ---------- Production Entries (Always snapshots profile) ----------
    suspend fun addProductionEntry(
        profile: ProductionProfileEntity,
        totalCones: Int,
        notes: String = ""
    ): Result<ProductionEntryEntity> = runCatching {
        require(totalCones >= 0) { "Cone quantity must be non-negative." }
        val breakdown = ProductionCalculationEngine.calculateBagBreakdownInt(totalCones)
        val now = System.currentTimeMillis()
        val entity = ProductionEntryEntity(
            id = UUID.randomUUID().toString(),
            profileId = profile.id,
            countSnapshot = profile.countLabel,
            lotSnapshot = profile.lotLabel,
            colorsSnapshotJson = profile.colorsJson,
            totalCones = breakdown.totalCones.toInt(),
            completeBags = breakdown.fullBags.toInt(),
            remainingCones = breakdown.remainingCones.toInt(),
            entryDate = DateTimeUtil.toDateKey(now),
            entryTimeMs = now,
            updatedAtMs = now,
            notes = notes.trim(),
            syncStatus = "LOCAL_ONLY"
        )
        dao.upsertEntry(entity)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "ENTRY",
            entityId = entity.id,
            operation = "CREATE",
            beforeJson = null,
            afterJson = entity.toJson(),
            summary = "Saved ${entity.totalCones} cones (${entity.countSnapshot} / ${entity.lotSnapshot})",
            createdAtMs = now
        )
        entity
    }

    suspend fun updateProductionEntry(
        entryId: String,
        newTotalCones: Int,
        newNotes: String
    ): Result<ProductionEntryEntity> = runCatching {
        val before = dao.getEntryById(entryId) ?: error("Production entry not found.")
        require(newTotalCones >= 0) { "Cone quantity must be non-negative." }
        val breakdown = ProductionCalculationEngine.calculateBagBreakdownInt(newTotalCones)
        val now = System.currentTimeMillis()
        val updated = before.copy(
            totalCones = breakdown.totalCones.toInt(),
            completeBags = breakdown.fullBags.toInt(),
            remainingCones = breakdown.remainingCones.toInt(),
            notes = newNotes.trim(),
            updatedAtMs = now
        )
        dao.upsertEntry(updated)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "ENTRY",
            entityId = updated.id,
            operation = "UPDATE",
            beforeJson = before.toJson(),
            afterJson = updated.toJson(),
            summary = "Edited entry to ${updated.totalCones} cones (${updated.countSnapshot})",
            createdAtMs = now
        )
        updated
    }

    suspend fun deleteProductionEntry(entryId: String) {
        val before = dao.getEntryById(entryId) ?: return
        dao.deleteEntryById(entryId)
        dao.appendUndoOp(
            id = UUID.randomUUID().toString(),
            entityType = "ENTRY",
            entityId = entryId,
            operation = "DELETE",
            beforeJson = before.toJson(),
            afterJson = null,
            summary = "Deleted ${before.totalCones} cones (${before.countSnapshot})",
            createdAtMs = System.currentTimeMillis()
        )
    }

    // ---------- Version 03: Strictly-Scoped Delete All & Selective Deletion ----------
    suspend fun deleteAllProductionEntries(filterDescription: String = "All Production History"): Int =
        withContext(Dispatchers.IO) {
            val deleted = dao.deleteAllProductionEntriesOnly()
            v3Dao?.insertDeletionAudit(
                DeletionAuditEntity(
                    id = UUID.randomUUID().toString(),
                    scope = "PRODUCTION_ALL",
                    deletedCount = deleted,
                    filterDescription = filterDescription,
                    deletedAtMs = System.currentTimeMillis()
                )
            )
            deleted
        }

    suspend fun deleteFilteredProductionEntries(
        ids: List<String>,
        filterDescription: String
    ): Int = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext 0
        val deleted = dao.deleteProductionEntriesBatch(ids)
        v3Dao?.insertDeletionAudit(
            DeletionAuditEntity(
                id = UUID.randomUUID().toString(),
                scope = "PRODUCTION_FILTERED",
                deletedCount = deleted,
                filterDescription = filterDescription,
                deletedAtMs = System.currentTimeMillis()
            )
        )
        deleted
    }

    suspend fun recordCenteringDeletionAudit(deletedCount: Int) = withContext(Dispatchers.IO) {
        v3Dao?.insertDeletionAudit(
            DeletionAuditEntity(
                id = UUID.randomUUID().toString(),
                scope = "CENTERING_ALL",
                deletedCount = deletedCount,
                filterDescription = "All Centering History Sessions",
                deletedAtMs = System.currentTimeMillis()
            )
        )
    }

    // ---------- Version 03: Integrity Verification & Safe Recalculation Repair ----------
    suspend fun runAndLogVerification(): ProductionCalculationEngine.VerificationResult =
        withContext(Dispatchers.IO) {
            val entries = dao.getEntriesOnce()
            val res = ProductionCalculationEngine.verifyCalculationIntegrity(entries)
            v3Dao?.insertVerificationLog(
                VerificationLogEntity(
                    id = UUID.randomUUID().toString(),
                    checkedAtMs = res.checkedAtMs,
                    sourceEntryCount = res.sourceEntryCount,
                    groupCount = res.groupCount,
                    totalCones = res.sourceTotalCones,
                    totalFullBags = res.grandTotalFullBags,
                    totalRemainingCones = res.grandTotalRemainingCones,
                    isValid = res.isValid,
                    details = if (res.isValid) "OK" else res.discrepancies.joinToString("; ") { it.messageEn }
                )
            )
            res
        }

    /** Re-syncs derived bag/remainder columns from source totalCones without ever altering cones. */
    suspend fun recalculateAndRepairEntries(): Pair<Int, ProductionCalculationEngine.VerificationResult> =
        withContext(Dispatchers.IO) {
            val entries = dao.getEntriesOnce()
            var repaired = 0
            val now = System.currentTimeMillis()
            for (e in entries) {
                val safeCones = e.totalCones.coerceAtLeast(0)
                val exact = ProductionCalculationEngine.calculateBagBreakdownInt(safeCones)
                if (e.completeBags != exact.fullBags.toInt() || e.remainingCones != exact.remainingCones.toInt()) {
                    dao.upsertEntry(
                        e.copy(
                            completeBags = exact.fullBags.toInt(),
                            remainingCones = exact.remainingCones.toInt(),
                            updatedAtMs = now
                        )
                    )
                    repaired++
                }
            }
            repaired to runAndLogVerification()
        }

    // ---------- Version 03: JOY Assistant Persistent Chat ----------
    suspend fun saveJoyMessage(msg: JoyMessageEntity) {
        v3Dao?.insertJoyMessage(msg)
    }

    suspend fun clearJoyConversation() {
        v3Dao?.clearJoyMessages()
    }

    // ---------- Persistent Undo / Redo ----------
    suspend fun undo(): String? {
        val op = dao.getNextUndoOp() ?: return null
        applySnapshot(op.entityType, op.entityId, op.beforeJson)
        dao.setOpUndone(op.id, true)
        return "Undone: ${op.summary}"
    }

    suspend fun redo(): String? {
        val op = dao.getNextRedoOp() ?: return null
        applySnapshot(op.entityType, op.entityId, op.afterJson)
        dao.setOpUndone(op.id, false)
        return "Redone: ${op.summary}"
    }

    private suspend fun applySnapshot(entityType: String, entityId: String, jsonStr: String?) {
        when (entityType) {
            "COUNT" -> if (jsonStr == null) dao.deleteCountById(entityId) else dao.upsertCount(countFromJson(jsonStr))
            "LOT" -> if (jsonStr == null) dao.deleteLotById(entityId) else dao.upsertLot(lotFromJson(jsonStr))
            "COLOR" -> if (jsonStr == null) dao.deleteColorById(entityId) else dao.upsertColor(colorFromJson(jsonStr))
            "COMBINATION" -> if (jsonStr == null) dao.deleteCombinationById(entityId) else dao.upsertCombination(comboFromJson(jsonStr))
            "PROFILE" -> if (jsonStr == null) dao.deleteProfileById(entityId) else dao.upsertProfile(profileFromJson(jsonStr))
            "ENTRY" -> if (jsonStr == null) dao.deleteEntryById(entityId) else dao.upsertEntry(entryFromJson(jsonStr))
        }
    }

    // ---------- Scoped JSON Backup & Restore (v1 + v2 compatible) ----------
    suspend fun exportBackupJson(scope: BackupScope): String = withContext(Dispatchers.IO) {
        val root = JSONObject().apply {
            put("app", "LYCRA CENTERING PRO")
            put("version", 3)
            put("schemaVersion", 3)
            put("scope", scope.name)
            put("developer", "Inaya's Home Software")
            put("exportedAtMs", System.currentTimeMillis())
            put("conesPerBag", ConeBagMath.CONES_PER_BAG)
            put("totalSpindlesPerMachine", SpindleSpec.TOTAL_SPINDLES)
        }

        if (scope == BackupScope.FULL || scope == BackupScope.CENTERING_ONLY) {
            val sessions = inspectionDao.getAllSessionsOnce()
            val problems = inspectionDao.getAllProblemsOnce()
            val grouped = problems.groupBy { it.sessionId }
            val sessionsArray = JSONArray()
            for (s in sessions) {
                sessionsArray.put(JSONObject().apply {
                    put("id", s.id)
                    put("machineNumber", s.machineNumber)
                    put("inspectionDate", s.inspectionDate)
                    put("startTimeMs", s.startTimeMs)
                    put("updatedAtMs", s.updatedAtMs)
                    if (s.completedAtMs != null) put("completedAtMs", s.completedAtMs)
                    put("status", s.status)
                    put("notes", s.notes)
                    val probArray = JSONArray()
                    for (p in grouped[s.id].orEmpty()) {
                        probArray.put(JSONObject().apply {
                            put("spindleNumber", p.spindleNumber)
                            put("side", SpindleSpec.sideFor(p.spindleNumber))
                            put("recordedAtMs", p.recordedAtMs)
                        })
                    }
                    put("problems", probArray)
                })
            }
            root.put("sessions", sessionsArray)
        }

        if (scope == BackupScope.FULL || scope == BackupScope.LIBRARIES_ONLY) {
            root.put("counts", JSONArray().apply { dao.getCountsOnce().forEach { put(JSONObject(it.toJson())) } })
            root.put("lots", JSONArray().apply { dao.getLotsOnce().forEach { put(JSONObject(it.toJson())) } })
            root.put("colors", JSONArray().apply { dao.getColorsOnce().forEach { put(JSONObject(it.toJson())) } })
            root.put("colorCombinations", JSONArray().apply { dao.getCombinationsOnce().forEach { put(JSONObject(it.toJson())) } })
        }

        if (scope == BackupScope.FULL || scope == BackupScope.PROFILES_ONLY) {
            root.put("profiles", JSONArray().apply { dao.getProfilesOnce().forEach { put(JSONObject(it.toJson())) } })
        }

        if (scope == BackupScope.FULL || scope == BackupScope.PRODUCTION_ONLY) {
            root.put("productionEntries", JSONArray().apply { dao.getEntriesOnce().forEach { put(JSONObject(it.toJson())) } })
        }

        root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String, overwriteExisting: Boolean): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            var importedCentering = 0
            var importedCounts = 0
            var importedLots = 0
            var importedColors = 0
            var importedCombos = 0
            var importedProfiles = 0
            var importedEntries = 0

            // Centering sessions (v1 & v2 compatible)
            root.optJSONArray("sessions")?.let { arr ->
                val sessions = mutableListOf<InspectionSessionEntity>()
                val probs = mutableListOf<SpindleProblemEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = optStr(obj, "id").take(80)
                    val mc = SpindleSpec.normalizeMachineNumber(optStr(obj, "machineNumber")).take(40)
                    if (id.isEmpty() || mc.isEmpty()) continue
                    val startMs = obj.optLong("startTimeMs", System.currentTimeMillis()).coerceAtLeast(0L)
                    val updatedMs = obj.optLong("updatedAtMs", startMs).coerceAtLeast(startMs)
                    val compMs = if (obj.has("completedAtMs") && !obj.isNull("completedAtMs")) obj.optLong("completedAtMs").takeIf { it > 0L } else null
                    val status = optStr(obj, "status", InspectionStatus.IN_PROGRESS.name)
                    sessions.add(
                        InspectionSessionEntity(
                            id = id,
                            machineNumber = mc,
                            inspectionDate = optStr(obj, "inspectionDate").ifBlank { DateTimeUtil.toDateKey(startMs) },
                            startTimeMs = startMs,
                            updatedAtMs = updatedMs,
                            completedAtMs = compMs,
                            status = if (status == InspectionStatus.COMPLETED.name) status else InspectionStatus.IN_PROGRESS.name,
                            notes = optStr(obj, "notes").take(2000),
                            syncStatus = "LOCAL_ONLY"
                        )
                    )
                    obj.optJSONArray("problems")?.let { pArr ->
                        for (j in 0 until pArr.length()) {
                            val pObj = pArr.optJSONObject(j) ?: continue
                            val num = pObj.optInt("spindleNumber", -1)
                            if (!SpindleSpec.isValidSpindle(num)) continue
                            probs.add(
                                SpindleProblemEntity(
                                    sessionId = id,
                                    spindleNumber = num,
                                    side = SpindleSpec.sideFor(num),
                                    recordedAtMs = pObj.optLong("recordedAtMs", updatedMs).coerceAtLeast(0L),
                                    syncStatus = "LOCAL_ONLY"
                                )
                            )
                        }
                    }
                }
                if (sessions.isNotEmpty()) {
                    importedCentering = inspectionDao.importBundle(sessions, probs)
                }
            }

            // Counts
            root.optJSONArray("counts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val item = countFromJson(obj.toString())
                    if (item.id.isBlank() || item.label.isBlank()) continue
                    if (overwriteExisting || dao.getCountById(item.id) == null) {
                        dao.upsertCount(item)
                        importedCounts++
                    }
                }
            }

            // Lots
            root.optJSONArray("lots")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val item = lotFromJson(obj.toString())
                    if (item.id.isBlank() || item.label.isBlank()) continue
                    if (overwriteExisting || dao.getLotById(item.id) == null) {
                        dao.upsertLot(item)
                        importedLots++
                    }
                }
            }

            // Colors
            root.optJSONArray("colors")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val item = colorFromJson(obj.toString())
                    if (item.id.isBlank() || item.name.isBlank()) continue
                    if (overwriteExisting || dao.getColorById(item.id) == null) {
                        dao.upsertColor(item)
                        importedColors++
                    }
                }
            }

            // Color combinations
            root.optJSONArray("colorCombinations")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val item = comboFromJson(obj.toString())
                    if (item.id.isBlank()) continue
                    if (overwriteExisting || dao.getCombinationById(item.id) == null) {
                        dao.upsertCombination(item)
                        importedCombos++
                    }
                }
            }

            // Profiles
            root.optJSONArray("profiles")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val item = profileFromJson(obj.toString())
                    if (item.id.isBlank() || item.countLabel.isBlank() || item.lotLabel.isBlank()) continue
                    if (overwriteExisting || dao.getProfileById(item.id) == null) {
                        dao.upsertProfile(item)
                        importedProfiles++
                    }
                }
            }

            // Production Entries
            root.optJSONArray("productionEntries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val item = entryFromJson(obj.toString())
                    if (item.id.isBlank() || item.totalCones < 0) continue
                    val existing = dao.getEntryById(item.id)
                    if (existing == null || (overwriteExisting && item.updatedAtMs >= existing.updatedAtMs)) {
                        val calc = ConeBagMath.calculate(item.totalCones)
                        dao.upsertEntry(item.copy(completeBags = calc.completeBags, remainingCones = calc.remainingCones))
                        importedEntries++
                    }
                }
            }

            val total = importedCentering + importedCounts + importedLots + importedColors + importedCombos + importedProfiles + importedEntries
            if (total == 0) {
                "No new records to import (already up to date)."
            } else {
                "Restored: $importedCentering centering, $importedEntries production, $importedProfiles profiles, ${importedCounts + importedLots + importedColors + importedCombos} library items."
            }
        }
    }

    // ---------- JSON Snapshot Codecs ----------
    private fun optStr(obj: JSONObject, key: String, fallback: String = ""): String =
        if (!obj.has(key) || obj.isNull(key)) fallback else obj.optString(key, fallback).trim()

    private fun CountEntity.toJson() = JSONObject().apply {
        put("id", id); put("label", label); put("createdAtMs", createdAtMs); put("updatedAtMs", updatedAtMs)
    }.toString()

    private fun countFromJson(str: String): CountEntity {
        val o = JSONObject(str)
        val now = System.currentTimeMillis()
        return CountEntity(optStr(o, "id"), optStr(o, "label"), o.optLong("createdAtMs", now), o.optLong("updatedAtMs", now))
    }

    private fun LotEntity.toJson() = JSONObject().apply {
        put("id", id); put("label", label); put("createdAtMs", createdAtMs); put("updatedAtMs", updatedAtMs)
    }.toString()

    private fun lotFromJson(str: String): LotEntity {
        val o = JSONObject(str)
        val now = System.currentTimeMillis()
        return LotEntity(optStr(o, "id"), optStr(o, "label"), o.optLong("createdAtMs", now), o.optLong("updatedAtMs", now))
    }

    private fun ConeColorEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("hex", hex); put("isDefault", isDefault)
        put("createdAtMs", createdAtMs); put("updatedAtMs", updatedAtMs)
    }.toString()

    private fun colorFromJson(str: String): ConeColorEntity {
        val o = JSONObject(str)
        val now = System.currentTimeMillis()
        return ConeColorEntity(
            optStr(o, "id"), optStr(o, "name"), ColorSpec.normalizeHex(optStr(o, "hex", "#64748B")),
            o.optBoolean("isDefault", false), o.optLong("createdAtMs", now), o.optLong("updatedAtMs", now)
        )
    }

    private fun ColorCombinationEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("colorsJson", colorsJson)
        put("createdAtMs", createdAtMs); put("updatedAtMs", updatedAtMs)
    }.toString()

    private fun comboFromJson(str: String): ColorCombinationEntity {
        val o = JSONObject(str)
        val now = System.currentTimeMillis()
        return ColorCombinationEntity(
            optStr(o, "id"), optStr(o, "name"), optStr(o, "colorsJson", "[]"),
            o.optLong("createdAtMs", now), o.optLong("updatedAtMs", now)
        )
    }

    private fun ProductionProfileEntity.toJson() = JSONObject().apply {
        put("id", id); put("countLabel", countLabel); put("lotLabel", lotLabel); put("colorsJson", colorsJson)
        put("createdAtMs", createdAtMs); put("updatedAtMs", updatedAtMs)
    }.toString()

    private fun profileFromJson(str: String): ProductionProfileEntity {
        val o = JSONObject(str)
        val now = System.currentTimeMillis()
        return ProductionProfileEntity(
            optStr(o, "id"), optStr(o, "countLabel"), optStr(o, "lotLabel"),
            optStr(o, "colorsJson", "[]"), o.optLong("createdAtMs", now), o.optLong("updatedAtMs", now)
        )
    }

    private fun ProductionEntryEntity.toJson() = JSONObject().apply {
        put("id", id); put("profileId", profileId)
        put("countSnapshot", countSnapshot); put("lotSnapshot", lotSnapshot)
        put("colorsSnapshotJson", colorsSnapshotJson)
        put("totalCones", totalCones); put("completeBags", completeBags); put("remainingCones", remainingCones)
        put("entryDate", entryDate); put("entryTimeMs", entryTimeMs); put("updatedAtMs", updatedAtMs)
        put("notes", notes); put("syncStatus", syncStatus)
    }.toString()

    private fun entryFromJson(str: String): ProductionEntryEntity {
        val o = JSONObject(str)
        val now = System.currentTimeMillis()
        val timeMs = o.optLong("entryTimeMs", now)
        val cones = o.optInt("totalCones", 0).coerceAtLeast(0)
        val calc = ConeBagMath.calculate(cones)
        return ProductionEntryEntity(
            id = optStr(o, "id"),
            profileId = optStr(o, "profileId"),
            countSnapshot = optStr(o, "countSnapshot"),
            lotSnapshot = optStr(o, "lotSnapshot"),
            colorsSnapshotJson = optStr(o, "colorsSnapshotJson", "[]"),
            totalCones = calc.totalCones,
            completeBags = calc.completeBags,
            remainingCones = calc.remainingCones,
            entryDate = optStr(o, "entryDate").ifBlank { DateTimeUtil.toDateKey(timeMs) },
            entryTimeMs = timeMs,
            updatedAtMs = o.optLong("updatedAtMs", timeMs),
            notes = optStr(o, "notes").take(2000),
            syncStatus = optStr(o, "syncStatus", "LOCAL_ONLY")
        )
    }
}
