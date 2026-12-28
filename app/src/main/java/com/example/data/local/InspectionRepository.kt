package com.example.data.local

import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.SpindleSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class InspectionRepository(private val dao: InspectionDao) {

    val allSessionsWithProblems: Flow<List<SessionWithProblems>> = combine(
        dao.observeAllSessions(),
        dao.observeAllProblems()
    ) { sessions, problems ->
        val grouped = problems.groupBy { it.sessionId }
        sessions.map { session ->
            SessionWithProblems(
                session = session,
                problemSpindles = grouped[session.id].orEmpty().sortedBy { it.spindleNumber }
            )
        }
    }

    fun observeSession(sessionId: String): Flow<SessionWithProblems?> = combine(
        dao.observeSessionById(sessionId),
        dao.observeProblemsForSession(sessionId)
    ) { session, problems ->
        session?.let {
            SessionWithProblems(
                session = it,
                problemSpindles = problems.sortedBy { p -> p.spindleNumber }
            )
        }
    }

    suspend fun createSession(rawMachineNumber: String): InspectionSessionEntity {
        val normalized = SpindleSpec.normalizeMachineNumber(rawMachineNumber)
        val now = System.currentTimeMillis()
        val session = InspectionSessionEntity(
            id = UUID.randomUUID().toString(),
            machineNumber = normalized,
            inspectionDate = DateTimeUtil.toDateKey(now),
            startTimeMs = now,
            updatedAtMs = now,
            completedAtMs = null,
            status = InspectionStatus.IN_PROGRESS.name,
            notes = "",
            syncStatus = "LOCAL_ONLY"
        )
        dao.insertSession(session)
        return session
    }

    suspend fun markSpindleProblem(sessionId: String, spindleNumber: Int): Boolean {
        if (!SpindleSpec.isValidSpindle(spindleNumber)) return false
        val now = System.currentTimeMillis()
        val entity = SpindleProblemEntity(
            sessionId = sessionId,
            spindleNumber = spindleNumber,
            side = SpindleSpec.sideFor(spindleNumber),
            recordedAtMs = now,
            syncStatus = "LOCAL_ONLY"
        )
        return dao.recordSpindleProblem(entity)
    }

    suspend fun clearSpindleProblem(sessionId: String, spindleNumber: Int): Boolean {
        if (!SpindleSpec.isValidSpindle(spindleNumber)) return false
        return dao.removeSpindleProblem(sessionId, spindleNumber, System.currentTimeMillis())
    }

    suspend fun setSessionCompleted(sessionId: String, completed: Boolean) {
        val now = System.currentTimeMillis()
        dao.updateSessionStatus(
            sessionId = sessionId,
            status = if (completed) InspectionStatus.COMPLETED.name else InspectionStatus.IN_PROGRESS.name,
            completedAtMs = if (completed) now else null,
            updatedAtMs = now
        )
    }

    suspend fun updateNotes(sessionId: String, notes: String) {
        dao.updateSessionNotes(sessionId, notes.trim(), System.currentTimeMillis())
    }

    suspend fun deleteSession(sessionId: String) {
        dao.deleteSession(sessionId)
    }

    suspend fun deleteAllCenteringSessions(): Int =
        dao.deleteAllCenteringSessionsOnly()

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val sessions = dao.getAllSessionsOnce()
        val problems = dao.getAllProblemsOnce()
        val grouped = problems.groupBy { it.sessionId }

        val root = JSONObject().apply {
            put("app", "LYCRA CENTERING PRO")
            put("developer", "Inaya's Home Software")
            put("schemaVersion", 1)
            put("exportedAtMs", System.currentTimeMillis())
            put("totalSpindlesPerMachine", SpindleSpec.TOTAL_SPINDLES)
            val sessionsArray = JSONArray()
            for (s in sessions) {
                val obj = JSONObject().apply {
                    put("id", s.id)
                    put("machineNumber", s.machineNumber)
                    put("inspectionDate", s.inspectionDate)
                    put("startTimeMs", s.startTimeMs)
                    put("updatedAtMs", s.updatedAtMs)
                    if (s.completedAtMs != null) put("completedAtMs", s.completedAtMs)
                    put("status", s.status)
                    put("notes", s.notes)
                    put("syncStatus", s.syncStatus)
                    val probArray = JSONArray()
                    for (p in grouped[s.id].orEmpty()) {
                        probArray.put(
                            JSONObject().apply {
                                put("spindleNumber", p.spindleNumber)
                                put("side", p.side)
                                put("recordedAtMs", p.recordedAtMs)
                                put("syncStatus", p.syncStatus)
                            }
                        )
                    }
                    put("problems", probArray)
                }
                sessionsArray.put(obj)
            }
            put("sessions", sessionsArray)
        }
        root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            val sessionsArray = root.getJSONArray("sessions")
            val parsedSessions = ArrayList<InspectionSessionEntity>(sessionsArray.length())
            val parsedProblems = ArrayList<SpindleProblemEntity>()

            for (i in 0 until sessionsArray.length()) {
                val obj = sessionsArray.getJSONObject(i)
                val id = optNonNullString(obj, "id").trim().take(80)
                val rawMachine = optNonNullString(obj, "machineNumber")
                val machine = SpindleSpec.normalizeMachineNumber(rawMachine).take(40)
                if (id.isEmpty() || machine.isEmpty()) continue

                val nowFallback = System.currentTimeMillis()
                val startMs = obj.optLong("startTimeMs", nowFallback).coerceAtLeast(0L)
                val updatedMs = obj.optLong("updatedAtMs", startMs).coerceAtLeast(startMs)
                val completedMs = if (obj.has("completedAtMs") && !obj.isNull("completedAtMs")) {
                    obj.optLong("completedAtMs").takeIf { it > 0L }
                } else null
                val dateKey = optNonNullString(obj, "inspectionDate").ifBlank {
                    DateTimeUtil.toDateKey(startMs)
                }
                val status = optNonNullString(obj, "status", InspectionStatus.IN_PROGRESS.name)
                val notes = optNonNullString(obj, "notes", "").take(2000)

                parsedSessions.add(
                    InspectionSessionEntity(
                        id = id,
                        machineNumber = machine,
                        inspectionDate = dateKey,
                        startTimeMs = startMs,
                        updatedAtMs = updatedMs,
                        completedAtMs = completedMs,
                        status = if (status == InspectionStatus.COMPLETED.name) status else InspectionStatus.IN_PROGRESS.name,
                        notes = notes,
                        syncStatus = "LOCAL_ONLY"
                    )
                )

                val probs = obj.optJSONArray("problems") ?: continue
                for (j in 0 until probs.length()) {
                    val pObj = probs.optJSONObject(j) ?: continue
                    val num = pObj.optInt("spindleNumber", -1)
                    if (!SpindleSpec.isValidSpindle(num)) continue
                    parsedProblems.add(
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

            if (parsedSessions.isEmpty()) {
                throw IllegalArgumentException("No valid inspection sessions found in backup file.")
            }
            dao.importBundle(parsedSessions, parsedProblems)
        }
    }

    private fun optNonNullString(obj: JSONObject, key: String, default: String = ""): String {
        if (!obj.has(key) || obj.isNull(key)) return default
        return obj.optString(key, default).trim()
    }
}
