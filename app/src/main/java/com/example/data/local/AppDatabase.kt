package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.ColorSpec

@Database(
    entities = [
        InspectionSessionEntity::class,
        SpindleProblemEntity::class,
        CountEntity::class,
        LotEntity::class,
        ConeColorEntity::class,
        ColorCombinationEntity::class,
        ProductionProfileEntity::class,
        ProductionEntryEntity::class,
        OperationLogEntity::class,
        JoyMessageEntity::class,
        VerificationLogEntity::class,
        DeletionAuditEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao
    abstract fun productionDao(): ProductionDao
    abstract fun v3Dao(): V3Dao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Safe non-destructive migration from Version 01 -> Version 02.
         * Never touches or deletes existing inspection_sessions or spindle_problems records.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `count_library` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `label` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_count_library_label` ON `count_library` (`label`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lot_library` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `label` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_lot_library_label` ON `lot_library` (`label`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cone_colors` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `hex` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cone_colors_name` ON `cone_colors` (`name`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `color_combinations` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `colorsJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `production_profiles` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `countLabel` TEXT NOT NULL,
                        `lotLabel` TEXT NOT NULL,
                        `colorsJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_profiles_countLabel` ON `production_profiles` (`countLabel`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_profiles_lotLabel` ON `production_profiles` (`lotLabel`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `production_entries` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `profileId` TEXT NOT NULL,
                        `countSnapshot` TEXT NOT NULL,
                        `lotSnapshot` TEXT NOT NULL,
                        `colorsSnapshotJson` TEXT NOT NULL,
                        `totalCones` INTEGER NOT NULL,
                        `completeBags` INTEGER NOT NULL,
                        `remainingCones` INTEGER NOT NULL,
                        `entryDate` TEXT NOT NULL,
                        `entryTimeMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_entries_entryDate` ON `production_entries` (`entryDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_entries_entryTimeMs` ON `production_entries` (`entryTimeMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_entries_countSnapshot` ON `production_entries` (`countSnapshot`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_entries_lotSnapshot` ON `production_entries` (`lotSnapshot`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_production_entries_profileId` ON `production_entries` (`profileId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `undo_redo_ops` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `sequence` INTEGER NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `operation` TEXT NOT NULL,
                        `beforeJson` TEXT,
                        `afterJson` TEXT,
                        `summary` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `isUndone` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_undo_redo_ops_sequence` ON `undo_redo_ops` (`sequence`)")

                seedDefaultColors(db)
            }
        }

        /**
         * Safe non-destructive migration from Version 02 -> Version 03.
         * Never modifies or deletes any existing inspection or production records/libraries.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `joy_messages` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `isUser` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `contextJson` TEXT NOT NULL,
                        `reportFilterLabel` TEXT NOT NULL,
                        `hasReportShortcut` INTEGER NOT NULL,
                        `isVerified` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_joy_messages_timestampMs` ON `joy_messages` (`timestampMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verification_logs` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `checkedAtMs` INTEGER NOT NULL,
                        `sourceEntryCount` INTEGER NOT NULL,
                        `groupCount` INTEGER NOT NULL,
                        `totalCones` INTEGER NOT NULL,
                        `totalFullBags` INTEGER NOT NULL,
                        `totalRemainingCones` INTEGER NOT NULL,
                        `isValid` INTEGER NOT NULL,
                        `details` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_verification_logs_checkedAtMs` ON `verification_logs` (`checkedAtMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `deletion_audit_logs` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `scope` TEXT NOT NULL,
                        `deletedCount` INTEGER NOT NULL,
                        `filterDescription` TEXT NOT NULL,
                        `deletedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_deletion_audit_logs_deletedAtMs` ON `deletion_audit_logs` (`deletedAtMs`)")
            }
        }

        private fun seedDefaultColors(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            for ((id, name, hex) in ColorSpec.DEFAULT_COLORS) {
                db.execSQL(
                    "INSERT OR IGNORE INTO `cone_colors` (`id`, `name`, `hex`, `isDefault`, `createdAtMs`, `updatedAtMs`) VALUES (?, ?, ?, 1, ?, ?)",
                    arrayOf<Any>(id, name, hex, now, now)
                )
            }
        }

        private val DEFAULT_CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedDefaultColors(db)
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lycra_centering_pro.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(DEFAULT_CALLBACK)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
