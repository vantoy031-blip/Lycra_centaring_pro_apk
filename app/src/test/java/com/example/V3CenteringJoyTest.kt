package com.example

import com.example.data.local.InspectionSessionEntity
import com.example.data.local.ProductionEntryEntity
import com.example.data.local.SessionWithProblems
import com.example.data.local.SpindleProblemEntity
import com.example.domain.AppLanguage
import com.example.domain.CenteringAnalysisEngine
import com.example.domain.ColorSpec
import com.example.domain.ConeColorItem
import com.example.domain.DateTimeUtil
import com.example.domain.JoyAssistantEngine
import com.example.domain.ProductionCalculationEngine
import com.example.domain.SpindleSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Acceptance tests 1–12 for JOY Advanced Centering Intelligence & 528-Spindle Spec (Side A 1–262, Side B 263–528).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V3CenteringJoyTest {

    private fun makeSession(
        id: String,
        machine: String,
        dateKey: String,
        updatedAtMs: Long,
        spindles: List<Int>
    ): SessionWithProblems = SessionWithProblems(
        session = InspectionSessionEntity(
            id = id,
            machineNumber = machine,
            inspectionDate = dateKey,
            startTimeMs = updatedAtMs - 60_000L,
            updatedAtMs = updatedAtMs,
            completedAtMs = updatedAtMs,
            status = "COMPLETED"
        ),
        problemSpindles = spindles.map { sp ->
            SpindleProblemEntity(id, sp, SpindleSpec.sideFor(sp), updatedAtMs)
        }
    )

    private fun sampleSessions(): List<SessionWithProblems> {
        val today = DateTimeUtil.todayKey()
        val now = System.currentTimeMillis()
        return listOf(
            // Machine 05: 3 sessions -> Spindle 125 appears 3 times, Spindle 48 appears 2 times, Spindle 301 appears 1 time (only in s1)
            makeSession("s1", "05", "2026-12-01", now - 20_000_000L, listOf(125, 48, 301)),
            makeSession("s2", "05", "2026-12-10", now - 10_000_000L, listOf(125, 48, 263)),
            makeSession("s3", "05", today, now - 1_000_000L, listOf(125, 262)),
            // Machine 03: 1 session -> Spindle 400 (Side B), Spindle 500 (Side B)
            makeSession("s4", "03", today, now - 2_000_000L, listOf(400, 500))
        )
    }

    @Test
    fun spindleSpec_528_sideA262_sideB266() {
        assertEquals(528, SpindleSpec.TOTAL_SPINDLES)
        assertEquals(1, SpindleSpec.SIDE_A_START)
        assertEquals(262, SpindleSpec.SIDE_A_END)
        assertEquals(262, SpindleSpec.SIDE_A_TOTAL)
        assertEquals(263, SpindleSpec.SIDE_B_START)
        assertEquals(528, SpindleSpec.SIDE_B_END)
        assertEquals(266, SpindleSpec.SIDE_B_TOTAL)
        assertEquals("A", SpindleSpec.sideFor(262))
        assertEquals("B", SpindleSpec.sideFor(263))
    }

    @Test
    fun acceptance1_2_3_4_topSpindle_topMachine_totalVsUnique_repeated() {
        val sessions = sampleSessions()
        // Total problem records = 3 + 3 + 2 + 2 = 10
        // Unique spindles = {125, 48, 301, 263, 262, 400, 500} = 7
        // Repeated spindles = {125 (3x), 48 (2x)} = 2
        val history = CenteringAnalysisEngine.getCenteringHistory(sessions)
        assertEquals(4, history.totalSessions)
        assertEquals(10, history.totalProblemRecords)
        assertEquals(7, history.uniqueSpindleNumbers.size)
        assertEquals(setOf(48, 125), history.repeatedSpindleNumbers)

        val top = CenteringAnalysisEngine.getTopProblemSpindles(sessions, 10)
        assertEquals(125, top[0].spindleNumber)
        assertEquals(3, top[0].occurrenceCount)
        assertEquals(48, top[1].spindleNumber)
        assertEquals(2, top[1].occurrenceCount)

        val ranking = CenteringAnalysisEngine.getMachineProblemRanking(sessions)
        assertEquals("05", ranking[0].machineNumber)
        assertEquals(8, ranking[0].totalProblemRecords)
        assertEquals(5, ranking[0].uniqueProblemSpindles)
        assertEquals(2, ranking[0].repeatedProblemSpindleCount)
        assertEquals("03", ranking[1].machineNumber)
        assertEquals(2, ranking[1].totalProblemRecords)
    }

    @Test
    fun acceptance5_sideAvsSideB_exactBoundary262_263() {
        val sessions = sampleSessions()
        // Side A (1..262): 125 (3x) + 48 (2x) + 262 (1x) = 6
        // Side B (263..528): 301 (1x) + 263 (1x) + 400 (1x) + 500 (1x) = 4
        val side = CenteringAnalysisEngine.getSideWiseProblemSummary(sessions)
        assertEquals(6, side.sideAProblemCount)
        assertEquals(4, side.sideBProblemCount)
        assertEquals(262, side.sideASpindleCapacity)
        assertEquals(266, side.sideBSpindleCapacity)
        assertEquals(60.0, side.sideASharePercentOfProblems!!, 0.01)
        assertEquals(40.0, side.sideBSharePercentOfProblems!!, 0.01)
        // Must NEVER invent inspected-spindle rate when count isn't tracked
        assertNull(CenteringAnalysisEngine.calculateVerifiedProblemRate(6, null))
        assertNull(CenteringAnalysisEngine.calculateVerifiedProblemRate(6, 0))
        assertEquals(10.0, CenteringAnalysisEngine.calculateVerifiedProblemRate(5, 50)!!, 0.01)
    }

    @Test
    fun acceptance6_7_8_dateRange_emptyData_noRepairClaim() {
        val sessions = sampleSessions()
        val today = DateTimeUtil.todayKey()
        val todayHistory = CenteringAnalysisEngine.getCenteringHistory(sessions, today, today)
        assertEquals(2, todayHistory.totalSessions)
        assertEquals(4, todayHistory.totalProblemRecords)

        val continuity = CenteringAnalysisEngine.classifySpindleContinuity(sessions, "05")
        assertTrue(continuity.historicalAbsentFromLatest.contains(301))
        assertTrue(continuity.historicalAbsentFromLatest.contains(48))
        assertTrue(continuity.newlyReportedInLatest.contains(262))

        val repeatRespBn = JoyAssistantEngine.answer(
            question = "Repeat Problem Spindle দেখাও",
            entries = emptyList(),
            centeringSessions = sessions,
            language = AppLanguage.BANGLA
        )
        assertTrue(repeatRespBn.text.contains("১২৫"))
        assertTrue("Must warn absence != repaired", repeatRespBn.text.contains("মেরামত নিশ্চিত নয়") || repeatRespBn.text.contains("মেরামত হয়েছে এমন নয়"))

        val emptyResp = JoyAssistantEngine.answer(
            question = "কোন Machine-এ সবচেয়ে বেশি Problem?",
            entries = emptyList(),
            centeringSessions = emptyList(),
            language = AppLanguage.ENGLISH
        )
        assertFalse(emptyResp.text.contains("Machine 05"))
        assertTrue(emptyResp.text.contains("No Centering Inspection records"))
    }

    @Test
    fun acceptance9_11_bilingual_followUpContext_andReportShortcuts() {
        val sessions = sampleSessions()

        // 1. Bengali top machine
        val r1 = JoyAssistantEngine.answer(
            question = "কোন Machine-এ সবচেয়ে বেশি Problem?",
            entries = emptyList(),
            centeringSessions = sessions,
            language = AppLanguage.BANGLA
        )
        assertTrue(r1.text.contains("Machine 05"))
        assertEquals(JoyAssistantEngine.Domain.CENTERING, r1.reportFilter?.domain)
        assertTrue(r1.text.contains("সতর্কতা")) // session counts differ (3 vs 1)

        // 2. Follow-up: "সেখানে কোন Spindle বেশি Problem হয়েছে?"
        val r2 = JoyAssistantEngine.answer(
            question = "সেখানে কোন Spindle বেশি Problem হয়েছে?",
            entries = emptyList(),
            centeringSessions = sessions,
            language = AppLanguage.BANGLA,
            priorContext = r1.updatedContext
        )
        assertTrue("Expected Spindle 125 in follow-up: ${r2.text}", r2.text.contains("১২৫"))
        assertTrue(r2.text.contains("Machine 05"))

        // 3. Follow-up ordinal: "আর দ্বিতীয়টি?"
        val r3 = JoyAssistantEngine.answer(
            question = "আর দ্বিতীয়টি?",
            entries = emptyList(),
            centeringSessions = sessions,
            language = AppLanguage.BANGLA,
            priorContext = r2.updatedContext
        )
        assertTrue("Expected Spindle 48 as 2nd: ${r3.text}", r3.text.contains("48"))

        // 4. English specific spindle lookup
        val r4 = JoyAssistantEngine.answer(
            question = "How many times was Spindle 125 recorded as problem?",
            entries = emptyList(),
            centeringSessions = sessions,
            language = AppLanguage.ENGLISH
        )
        assertTrue(r4.text.contains("3 time(s)"))
        assertEquals(CenteringAnalysisEngine.CenteringReportType.SPINDLE_FREQUENCY, r4.reportFilter?.centeringReportType)

        // 5. Combined Production + Centering question keeps categories separated
        val redJson = ColorSpec.encodeColors(listOf(ConeColorItem("default_red", "Red", "#DC2626")))
        val b = ProductionCalculationEngine.calculateBagBreakdownInt(50)
        val prod = listOf(
            ProductionEntryEntity("e1", "p1", "24s", "L-101", redJson, 50, b.fullBags.toInt(), b.remainingCones.toInt(), DateTimeUtil.todayKey(), 1L, 1L)
        )
        val combined = JoyAssistantEngine.answer(
            question = "আজকের Production ব্যাগ এবং Centering Problem summary দাও",
            entries = prod,
            centeringSessions = sessions,
            language = AppLanguage.BANGLA
        )
        assertTrue(combined.text.contains("প্রোডাকশন"))
        assertTrue(combined.text.contains("সেন্টারিং"))
        assertTrue(combined.text.contains("৫০"))
    }
}
