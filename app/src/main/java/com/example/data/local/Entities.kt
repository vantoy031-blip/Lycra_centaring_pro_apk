package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Sync-ready Room entity representing a single centering inspection session
 * for a Lycra Ring Spinning Machine.
 */
@Entity(
    tableName = "inspection_sessions",
    indices = [
        Index(value = ["machineNumber"]),
        Index(value = ["updatedAtMs"])
    ]
)
data class InspectionSessionEntity(
    @PrimaryKey val id: String,
    val machineNumber: String,
    val inspectionDate: String,
    val startTimeMs: Long,
    val updatedAtMs: Long,
    val completedAtMs: Long? = null,
    val status: String = "IN_PROGRESS",
    val notes: String = "",
    val syncStatus: String = "LOCAL_ONLY"
)

/**
 * Sync-ready Room entity representing a single recorded problem spindle.
 * Composite primary key guarantees zero duplicate spindle records per session.
 */
@Entity(
    tableName = "spindle_problems",
    primaryKeys = ["sessionId", "spindleNumber"],
    foreignKeys = [
        ForeignKey(
            entity = InspectionSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class SpindleProblemEntity(
    val sessionId: String,
    val spindleNumber: Int,
    val side: String,
    val recordedAtMs: Long,
    val syncStatus: String = "LOCAL_ONLY"
)

data class SessionWithProblems(
    val session: InspectionSessionEntity,
    val problemSpindles: List<SpindleProblemEntity>
) {
    val sideAProblems: List<Int>
        get() = problemSpindles
            .filter { com.example.domain.SpindleSpec.sideFor(it.spindleNumber) == "A" }
            .map { it.spindleNumber }
            .sorted()

    val sideBProblems: List<Int>
        get() = problemSpindles
            .filter { com.example.domain.SpindleSpec.sideFor(it.spindleNumber) == "B" }
            .map { it.spindleNumber }
            .sorted()

    val problemCount: Int
        get() = problemSpindles.size

    val normalCount: Int
        get() = (528 - problemSpindles.size).coerceAtLeast(0)

    val problemSet: Set<Int>
        get() = problemSpindles.mapTo(HashSet()) { it.spindleNumber }
}
