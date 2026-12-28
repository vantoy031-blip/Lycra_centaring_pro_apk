package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Version 03 persistent conversation history for built-in offline AI assistant JOY (জয়).
 */
@Entity(
    tableName = "joy_messages",
    indices = [Index(value = ["timestampMs"])]
)
data class JoyMessageEntity(
    @PrimaryKey val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long,
    val contextJson: String = "",
    val reportFilterLabel: String = "",
    val hasReportShortcut: Boolean = false,
    val isVerified: Boolean = true
)

/**
 * Version 03 calculation integrity audit log.
 */
@Entity(
    tableName = "verification_logs",
    indices = [Index(value = ["checkedAtMs"])]
)
data class VerificationLogEntity(
    @PrimaryKey val id: String,
    val checkedAtMs: Long,
    val sourceEntryCount: Int,
    val groupCount: Int,
    val totalCones: Long,
    val totalFullBags: Long,
    val totalRemainingCones: Long,
    val isValid: Boolean,
    val details: String
)

/**
 * Version 03 deletion audit record for scoped Delete All / selective deletions.
 * Scopes: "PRODUCTION_ALL", "PRODUCTION_FILTERED", "CENTERING_ALL".
 */
@Entity(
    tableName = "deletion_audit_logs",
    indices = [Index(value = ["deletedAtMs"])]
)
data class DeletionAuditEntity(
    @PrimaryKey val id: String,
    val scope: String,
    val deletedCount: Int,
    val filterDescription: String,
    val deletedAtMs: Long
)
