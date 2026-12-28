package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InspectionDao {

    @Query("SELECT * FROM inspection_sessions ORDER BY updatedAtMs DESC")
    fun observeAllSessions(): Flow<List<InspectionSessionEntity>>

    @Query("SELECT * FROM spindle_problems ORDER BY spindleNumber ASC")
    fun observeAllProblems(): Flow<List<SpindleProblemEntity>>

    @Query("SELECT * FROM inspection_sessions WHERE id = :sessionId LIMIT 1")
    fun observeSessionById(sessionId: String): Flow<InspectionSessionEntity?>

    @Query("SELECT * FROM inspection_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): InspectionSessionEntity?

    @Query("SELECT * FROM spindle_problems WHERE sessionId = :sessionId ORDER BY spindleNumber ASC")
    fun observeProblemsForSession(sessionId: String): Flow<List<SpindleProblemEntity>>

    @Query("SELECT * FROM spindle_problems WHERE sessionId = :sessionId ORDER BY spindleNumber ASC")
    suspend fun getProblemsForSession(sessionId: String): List<SpindleProblemEntity>

    @Query("SELECT * FROM inspection_sessions ORDER BY updatedAtMs DESC")
    suspend fun getAllSessionsOnce(): List<InspectionSessionEntity>

    @Query("SELECT * FROM spindle_problems ORDER BY sessionId, spindleNumber ASC")
    suspend fun getAllProblemsOnce(): List<SpindleProblemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: InspectionSessionEntity)

    @Update
    suspend fun updateSession(session: InspectionSessionEntity)

    @Query(
        "UPDATE inspection_sessions SET updatedAtMs = :updatedAtMs, syncStatus = 'LOCAL_ONLY' WHERE id = :sessionId"
    )
    suspend fun touchSession(sessionId: String, updatedAtMs: Long)

    @Query(
        "UPDATE inspection_sessions SET status = :status, completedAtMs = :completedAtMs, updatedAtMs = :updatedAtMs WHERE id = :sessionId"
    )
    suspend fun updateSessionStatus(
        sessionId: String,
        status: String,
        completedAtMs: Long?,
        updatedAtMs: Long
    )

    @Query("UPDATE inspection_sessions SET notes = :notes, updatedAtMs = :updatedAtMs WHERE id = :sessionId")
    suspend fun updateSessionNotes(sessionId: String, notes: String, updatedAtMs: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProblemIgnore(problem: SpindleProblemEntity): Long

    @Query("DELETE FROM spindle_problems WHERE sessionId = :sessionId AND spindleNumber = :spindleNumber")
    suspend fun deleteProblem(sessionId: String, spindleNumber: Int): Int

    @Query("DELETE FROM spindle_problems WHERE sessionId = :sessionId")
    suspend fun deleteProblemsForSession(sessionId: String)

    @Query("DELETE FROM inspection_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM spindle_problems")
    suspend fun deleteAllProblemsRaw(): Int

    @Query("DELETE FROM inspection_sessions")
    suspend fun deleteAllSessionsRaw(): Int

    @Transaction
    suspend fun deleteAllCenteringSessionsOnly(): Int {
        deleteAllProblemsRaw()
        return deleteAllSessionsRaw()
    }

    @Transaction
    suspend fun recordSpindleProblem(problem: SpindleProblemEntity): Boolean {
        val rowId = insertProblemIgnore(problem)
        if (rowId != -1L) {
            touchSession(problem.sessionId, problem.recordedAtMs)
            return true
        }
        return false
    }

    @Transaction
    suspend fun removeSpindleProblem(sessionId: String, spindleNumber: Int, timestampMs: Long): Boolean {
        val deleted = deleteProblem(sessionId, spindleNumber)
        if (deleted > 0) {
            touchSession(sessionId, timestampMs)
            return true
        }
        return false
    }

    @Transaction
    suspend fun importBundle(
        sessions: List<InspectionSessionEntity>,
        problems: List<SpindleProblemEntity>
    ): Int {
        val acceptedSessionIds = HashSet<String>()
        var importedCount = 0
        for (session in sessions) {
            val existing = getSessionById(session.id)
            if (existing == null || session.updatedAtMs > existing.updatedAtMs) {
                insertSession(session)
                deleteProblemsForSession(session.id)
                acceptedSessionIds.add(session.id)
                importedCount++
            }
        }
        for (problem in problems) {
            if (acceptedSessionIds.contains(problem.sessionId)) {
                insertProblemIgnore(problem)
            }
        }
        return importedCount
    }
}
