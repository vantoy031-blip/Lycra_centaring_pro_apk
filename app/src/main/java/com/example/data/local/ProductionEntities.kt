package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.ColorSpec
import com.example.domain.ConeColorItem

@Entity(
    tableName = "count_library",
    indices = [Index(value = ["label"])]
)
data class CountEntity(
    @PrimaryKey val id: String,
    val label: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(
    tableName = "lot_library",
    indices = [Index(value = ["label"])]
)
data class LotEntity(
    @PrimaryKey val id: String,
    val label: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(
    tableName = "cone_colors",
    indices = [Index(value = ["name"])]
)
data class ConeColorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val hex: String,
    val isDefault: Boolean = false,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(tableName = "color_combinations")
data class ColorCombinationEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** JSONArray of individual {id, name, hex} objects in exact user order */
    val colorsJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    val colors: List<ConeColorItem>
        get() = ColorSpec.decodeColors(colorsJson)
}

@Entity(
    tableName = "production_profiles",
    indices = [Index(value = ["countLabel"]), Index(value = ["lotLabel"])]
)
data class ProductionProfileEntity(
    @PrimaryKey val id: String,
    val countLabel: String,
    val lotLabel: String,
    /** JSONArray of individual {id, name, hex} objects — never blended */
    val colorsJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    val colors: List<ConeColorItem>
        get() = ColorSpec.decodeColors(colorsJson)

    val colorDisplay: String
        get() = ColorSpec.formatColorNames(colors)

    val summaryLabel: String
        get() = "$countLabel / $lotLabel / $colorDisplay"
}

/**
 * Snapshot-preserving production entry record.
 * Even if the active library profile, count, lot, or color is edited or deleted later,
 * this entry keeps its exact original values intact forever.
 */
@Entity(
    tableName = "production_entries",
    indices = [
        Index(value = ["entryDate"]),
        Index(value = ["entryTimeMs"]),
        Index(value = ["countSnapshot"]),
        Index(value = ["lotSnapshot"]),
        Index(value = ["profileId"])
    ]
)
data class ProductionEntryEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val countSnapshot: String,
    val lotSnapshot: String,
    val colorsSnapshotJson: String,
    val totalCones: Int,
    val completeBags: Int,
    val remainingCones: Int,
    val entryDate: String,
    val entryTimeMs: Long,
    val updatedAtMs: Long,
    val notes: String = "",
    val syncStatus: String = "LOCAL_ONLY"
) {
    val colors: List<ConeColorItem>
        get() = ColorSpec.decodeColors(colorsSnapshotJson)

    val colorDisplay: String
        get() = ColorSpec.formatColorNames(colors)

    val profileKey: String
        get() = "${countSnapshot.trim()}|${lotSnapshot.trim()}|${ColorSpec.formatColorKey(colors)}"
}

/**
 * Persistent Undo/Redo operation log stored in Room so recoverable operations
 * survive app restarts.
 */
@Entity(
    tableName = "undo_redo_ops",
    indices = [Index(value = ["sequence"])]
)
data class OperationLogEntity(
    @PrimaryKey val id: String,
    val sequence: Long,
    val entityType: String, // ENTRY, COUNT, LOT, COLOR, COMBINATION, PROFILE
    val entityId: String,
    val operation: String,  // CREATE, UPDATE, DELETE
    val beforeJson: String?,
    val afterJson: String?,
    val summary: String,
    val createdAtMs: Long,
    val isUndone: Boolean = false
)
