package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.ConeColorEntity
import com.example.data.local.CountEntity
import com.example.data.local.InspectionSessionEntity
import com.example.data.local.LotEntity
import com.example.data.local.ProductionEntryEntity
import com.example.data.local.ProductionProfileEntity
import com.example.data.local.SpindleProblemEntity
import com.example.domain.ColorSpec
import com.example.domain.ConeColorItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    /**
     * Test H: Strictly-scoped Delete All verification against real Room SQLite v3 schema.
     * Deleting all Production History must NEVER touch libraries, profiles, or centering sessions.
     * Deleting all Centering History must NEVER touch production entries or libraries.
     */
    @Test
    fun `testH scoped delete all preserves unrelated data`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val prodDao = db.productionDao()
            val inspDao = db.inspectionDao()
            val now = System.currentTimeMillis()
            val redJson = ColorSpec.encodeColors(listOf(ConeColorItem("default_red", "Red", "#DC2626")))

            // Seed libraries + profile + production entries + centering session
            prodDao.upsertCount(CountEntity("c1", "24s", now, now))
            prodDao.upsertLot(LotEntity("l1", "L-101", now, now))
            prodDao.upsertColor(ConeColorEntity("default_red", "Red", "#DC2626", true, now, now))
            prodDao.upsertProfile(ProductionProfileEntity("p1", "24s", "L-101", redJson, now, now))
            prodDao.upsertEntry(
                ProductionEntryEntity("e1", "p1", "24s", "L-101", redJson, 50, 2, 2, "2026-12-27", now, now)
            )
            prodDao.upsertEntry(
                ProductionEntryEntity("e2", "p1", "24s", "L-101", redJson, 25, 1, 1, "2026-12-27", now, now)
            )
            inspDao.insertSession(
                InspectionSessionEntity("s1", "RM-01", "2026-12-27", now, now, null, "IN_PROGRESS")
            )
            inspDao.insertProblemIgnore(
                SpindleProblemEntity("s1", 12, "A", now)
            )

            // 1. Delete ALL Production Entries ONLY
            val deletedProd = prodDao.deleteAllProductionEntriesOnly()
            assertEquals(2, deletedProd)
            assertEquals(0, prodDao.getEntriesOnce().size)
            // Everything else MUST remain intact
            assertEquals(1, prodDao.getCountsOnce().size)
            assertEquals(1, prodDao.getLotsOnce().size)
            assertEquals(1, prodDao.getColorsOnce().size)
            assertEquals(1, prodDao.getProfilesOnce().size)
            assertEquals(1, inspDao.getAllSessionsOnce().size)
            assertEquals(1, inspDao.getAllProblemsOnce().size)

            // 2. Re-add a production entry, then Delete ALL Centering Sessions ONLY
            prodDao.upsertEntry(
                ProductionEntryEntity("e3", "p1", "24s", "L-101", redJson, 24, 1, 0, "2026-12-27", now, now)
            )
            val deletedCentering = inspDao.deleteAllCenteringSessionsOnly()
            assertEquals(1, deletedCentering)
            assertEquals(0, inspDao.getAllSessionsOnce().size)
            assertEquals(0, inspDao.getAllProblemsOnce().size)
            // Production entry & libraries MUST remain intact
            assertEquals(1, prodDao.getEntriesOnce().size)
            assertEquals(1, prodDao.getProfilesOnce().size)
        } finally {
            db.close()
        }
    }
}
