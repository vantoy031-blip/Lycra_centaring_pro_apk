package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductionDao {

    // ----- Counts -----
    @Query("SELECT * FROM count_library ORDER BY label COLLATE NOCASE ASC")
    fun observeCounts(): Flow<List<CountEntity>>

    @Query("SELECT * FROM count_library ORDER BY label COLLATE NOCASE ASC")
    suspend fun getCountsOnce(): List<CountEntity>

    @Query("SELECT * FROM count_library WHERE id = :id LIMIT 1")
    suspend fun getCountById(id: String): CountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCount(item: CountEntity)

    @Query("DELETE FROM count_library WHERE id = :id")
    suspend fun deleteCountById(id: String)

    // ----- Lots -----
    @Query("SELECT * FROM lot_library ORDER BY label COLLATE NOCASE ASC")
    fun observeLots(): Flow<List<LotEntity>>

    @Query("SELECT * FROM lot_library ORDER BY label COLLATE NOCASE ASC")
    suspend fun getLotsOnce(): List<LotEntity>

    @Query("SELECT * FROM lot_library WHERE id = :id LIMIT 1")
    suspend fun getLotById(id: String): LotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLot(item: LotEntity)

    @Query("DELETE FROM lot_library WHERE id = :id")
    suspend fun deleteLotById(id: String)

    // ----- Single Cone Colors -----
    @Query("SELECT * FROM cone_colors ORDER BY isDefault DESC, name COLLATE NOCASE ASC")
    fun observeColors(): Flow<List<ConeColorEntity>>

    @Query("SELECT * FROM cone_colors ORDER BY isDefault DESC, name COLLATE NOCASE ASC")
    suspend fun getColorsOnce(): List<ConeColorEntity>

    @Query("SELECT * FROM cone_colors WHERE id = :id LIMIT 1")
    suspend fun getColorById(id: String): ConeColorEntity?

    @Query("SELECT COUNT(*) FROM cone_colors")
    suspend fun getColorCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertColor(item: ConeColorEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertColorsIgnore(items: List<ConeColorEntity>)

    @Query("DELETE FROM cone_colors WHERE id = :id")
    suspend fun deleteColorById(id: String)

    // ----- Saved Multi-Color Combinations -----
    @Query("SELECT * FROM color_combinations ORDER BY updatedAtMs DESC")
    fun observeCombinations(): Flow<List<ColorCombinationEntity>>

    @Query("SELECT * FROM color_combinations ORDER BY updatedAtMs DESC")
    suspend fun getCombinationsOnce(): List<ColorCombinationEntity>

    @Query("SELECT * FROM color_combinations WHERE id = :id LIMIT 1")
    suspend fun getCombinationById(id: String): ColorCombinationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCombination(item: ColorCombinationEntity)

    @Query("DELETE FROM color_combinations WHERE id = :id")
    suspend fun deleteCombinationById(id: String)

    // ----- Production Profiles -----
    @Query("SELECT * FROM production_profiles ORDER BY updatedAtMs DESC")
    fun observeProfiles(): Flow<List<ProductionProfileEntity>>

    @Query("SELECT * FROM production_profiles ORDER BY updatedAtMs DESC")
    suspend fun getProfilesOnce(): List<ProductionProfileEntity>

    @Query("SELECT * FROM production_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: String): ProductionProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(item: ProductionProfileEntity)

    @Query("DELETE FROM production_profiles WHERE id = :id")
    suspend fun deleteProfileById(id: String)

    // ----- Production Entries -----
    @Query("SELECT * FROM production_entries ORDER BY entryTimeMs DESC")
    fun observeEntries(): Flow<List<ProductionEntryEntity>>

    @Query("SELECT * FROM production_entries ORDER BY entryTimeMs DESC")
    suspend fun getEntriesOnce(): List<ProductionEntryEntity>

    @Query("SELECT * FROM production_entries WHERE id = :id LIMIT 1")
    suspend fun getEntryById(id: String): ProductionEntryEntity?

    @Query("SELECT COUNT(*) FROM production_entries WHERE countSnapshot = :countLabel")
    suspend fun countEntriesForCount(countLabel: String): Int

    @Query("SELECT COUNT(*) FROM production_entries WHERE lotSnapshot = :lotLabel")
    suspend fun countEntriesForLot(lotLabel: String): Int

    @Query("SELECT COUNT(*) FROM production_entries WHERE profileId = :profileId")
    suspend fun countEntriesForProfile(profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(item: ProductionEntryEntity)

    @Query("DELETE FROM production_entries WHERE id = :id")
    suspend fun deleteEntryById(id: String)

    @Query("DELETE FROM production_entries")
    suspend fun deleteAllEntriesRaw(): Int

    @Query("DELETE FROM production_entries WHERE id IN (:ids)")
    suspend fun deleteEntriesByIdsRaw(ids: List<String>): Int

    @Query("DELETE FROM undo_redo_ops WHERE entityType = 'ENTRY'")
    suspend fun clearEntryUndoOps()

    @Transaction
    suspend fun deleteAllProductionEntriesOnly(): Int {
        val count = deleteAllEntriesRaw()
        clearEntryUndoOps()
        return count
    }

    @Transaction
    suspend fun deleteProductionEntriesBatch(ids: List<String>): Int {
        if (ids.isEmpty()) return 0
        var total = 0
        // Chunk by 400 to stay safely within SQLite variable binding limit
        ids.chunked(400).forEach { chunk ->
            total += deleteEntriesByIdsRaw(chunk)
        }
        clearEntryUndoOps()
        return total
    }

    // ----- Persistent Undo / Redo Log -----
    @Query("SELECT * FROM undo_redo_ops ORDER BY sequence DESC LIMIT 1")
    fun observeLatestOp(): Flow<OperationLogEntity?>

    @Query("SELECT * FROM undo_redo_ops WHERE isUndone = 0 ORDER BY sequence DESC LIMIT 1")
    fun observeNextUndoOp(): Flow<OperationLogEntity?>

    @Query("SELECT * FROM undo_redo_ops WHERE isUndone = 1 ORDER BY sequence ASC LIMIT 1")
    fun observeNextRedoOp(): Flow<OperationLogEntity?>

    @Query("SELECT * FROM undo_redo_ops WHERE isUndone = 0 ORDER BY sequence DESC LIMIT 1")
    suspend fun getNextUndoOp(): OperationLogEntity?

    @Query("SELECT * FROM undo_redo_ops WHERE isUndone = 1 ORDER BY sequence ASC LIMIT 1")
    suspend fun getNextRedoOp(): OperationLogEntity?

    @Query("SELECT COALESCE(MAX(sequence), 0) FROM undo_redo_ops")
    suspend fun getMaxSequence(): Long

    @Query("DELETE FROM undo_redo_ops WHERE isUndone = 1")
    suspend fun clearUndoneOps()

    @Query("UPDATE undo_redo_ops SET isUndone = :isUndone WHERE id = :id")
    suspend fun setOpUndone(id: String, isUndone: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOp(op: OperationLogEntity)

    @Query("DELETE FROM undo_redo_ops WHERE sequence <= :cutoff")
    suspend fun pruneOpsUpTo(cutoff: Long)

    @Transaction
    suspend fun appendUndoOp(
        id: String,
        entityType: String,
        entityId: String,
        operation: String,
        beforeJson: String?,
        afterJson: String?,
        summary: String,
        createdAtMs: Long
    ) {
        // New user mutation discards previously undone redo branch
        clearUndoneOps()
        val nextSeq = getMaxSequence() + 1L
        insertOp(
            OperationLogEntity(
                id = id,
                sequence = nextSeq,
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                beforeJson = beforeJson,
                afterJson = afterJson,
                summary = summary,
                createdAtMs = createdAtMs,
                isUndone = false
            )
        )
        // Retain last 150 operations locally
        if (nextSeq > 150L) {
            pruneOpsUpTo(nextSeq - 150L)
        }
    }
}
