package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface V3Dao {

    // ----- JOY Conversation History -----
    @Query("SELECT * FROM joy_messages ORDER BY timestampMs ASC")
    fun observeJoyMessages(): Flow<List<JoyMessageEntity>>

    @Query("SELECT * FROM joy_messages ORDER BY timestampMs ASC")
    suspend fun getJoyMessagesOnce(): List<JoyMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJoyMessage(msg: JoyMessageEntity)

    @Query("DELETE FROM joy_messages")
    suspend fun clearJoyMessages()

    // ----- Calculation Verification Logs -----
    @Query("SELECT * FROM verification_logs ORDER BY checkedAtMs DESC LIMIT 30")
    fun observeVerificationLogs(): Flow<List<VerificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerificationLog(log: VerificationLogEntity)

    // ----- Deletion Audit Logs -----
    @Query("SELECT * FROM deletion_audit_logs ORDER BY deletedAtMs DESC LIMIT 50")
    fun observeDeletionAudits(): Flow<List<DeletionAuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeletionAudit(audit: DeletionAuditEntity)
}
