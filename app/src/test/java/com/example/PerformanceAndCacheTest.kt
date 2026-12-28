package com.example

import com.example.data.local.InspectionSessionEntity
import com.example.data.local.SessionWithProblems
import com.example.data.local.SpindleProblemEntity
import com.example.domain.AppLanguage
import com.example.domain.CenteringAnalysisEngine
import com.example.domain.stringsFor
import com.example.performance.AdaptiveTierEvaluator
import com.example.performance.EffectivePerformanceTier
import com.example.performance.PerformanceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceAndCacheTest {

    @Test
    fun joyGreeting_hasNoNamaskarWord_inBanglaOrEnglish() {
        val bn = stringsFor(AppLanguage.BANGLA)
        val en = stringsFor(AppLanguage.ENGLISH)

        assertFalse("Bangla welcome must not contain নমস্কার", bn.v3.joyWelcomeTitle.contains("নমস্কার"))
        assertTrue("Bangla welcome should greet with আসসালামু আলাইকুম", bn.v3.joyWelcomeTitle.contains("আসসালামু আলাইকুম"))
        assertFalse("English welcome must not contain নমস্কার", en.v3.joyWelcomeTitle.contains("নমস্কার"))
    }

    @Test
    fun performanceMode_fromStored_handlesInvalidAndValidValues() {
        assertEquals(PerformanceMode.AUTO, PerformanceMode.fromStored(null))
        assertEquals(PerformanceMode.AUTO, PerformanceMode.fromStored(""))
        assertEquals(PerformanceMode.AUTO, PerformanceMode.fromStored("UNKNOWN"))
        assertEquals(PerformanceMode.HIGH, PerformanceMode.fromStored("high"))
        assertEquals(PerformanceMode.BALANCED, PerformanceMode.fromStored("BALANCED"))
        assertEquals(PerformanceMode.POWER_SAVING, PerformanceMode.fromStored("POWER_SAVING"))
    }

    @Test
    fun adaptiveTierEvaluator_stepsDownOnSustainedJank_andRecoversWhenSmooth() {
        // 2 consecutive janky windows step HIGH -> BALANCED
        val jank1 = AdaptiveTierEvaluator.evaluateWindow(
            currentTier = EffectivePerformanceTier.HIGH,
            mode = PerformanceMode.AUTO,
            reduceMotion = false,
            avgFrameMs = 18f,
            droppedRatio = 0.35f,
            targetRefreshHz = 120f,
            consecutiveSmoothWindows = 0,
            consecutiveJankWindows = 0
        )
        assertEquals(EffectivePerformanceTier.HIGH, jank1.nextTier)
        assertEquals(1, jank1.jankWindows)

        val jank2 = AdaptiveTierEvaluator.evaluateWindow(
            currentTier = jank1.nextTier,
            mode = PerformanceMode.AUTO,
            reduceMotion = false,
            avgFrameMs = 18f,
            droppedRatio = 0.35f,
            targetRefreshHz = 120f,
            consecutiveSmoothWindows = jank1.smoothWindows,
            consecutiveJankWindows = jank1.jankWindows
        )
        assertEquals(EffectivePerformanceTier.BALANCED, jank2.nextTier)

        // 4 smooth windows recover BALANCED -> HIGH
        var state = AdaptiveTierEvaluator.WindowDecision(EffectivePerformanceTier.BALANCED, 0, 0)
        repeat(4) {
            state = AdaptiveTierEvaluator.evaluateWindow(
                currentTier = state.nextTier,
                mode = PerformanceMode.AUTO,
                reduceMotion = false,
                avgFrameMs = 8.2f,
                droppedRatio = 0.01f,
                targetRefreshHz = 120f,
                consecutiveSmoothWindows = state.smoothWindows,
                consecutiveJankWindows = state.jankWindows
            )
        }
        assertEquals(EffectivePerformanceTier.HIGH, state.nextTier)
    }

    @Test
    fun adaptiveTierEvaluator_manualOverrideAndReducedMotion() {
        assertEquals(
            EffectivePerformanceTier.POWER_SAVING,
            AdaptiveTierEvaluator.resolveInitialTier(PerformanceMode.AUTO, reduceMotion = true)
        )
        assertEquals(
            EffectivePerformanceTier.HIGH,
            AdaptiveTierEvaluator.resolveInitialTier(PerformanceMode.HIGH, reduceMotion = true)
        )
        val locked = AdaptiveTierEvaluator.evaluateWindow(
            currentTier = EffectivePerformanceTier.HIGH,
            mode = PerformanceMode.HIGH,
            reduceMotion = false,
            avgFrameMs = 40f,
            droppedRatio = 0.9f,
            targetRefreshHz = 120f,
            consecutiveSmoothWindows = 0,
            consecutiveJankWindows = 5
        )
        assertEquals(EffectivePerformanceTier.HIGH, locked.nextTier)
    }

    @Test
    fun pickPreferredRefreshRate_supports60_90_120HzDisplays() {
        val rates = listOf(60f, 90f, 120f)
        assertEquals(120f, AdaptiveTierEvaluator.pickPreferredRefreshRate(rates, EffectivePerformanceTier.HIGH))
        assertEquals(90f, AdaptiveTierEvaluator.pickPreferredRefreshRate(rates, EffectivePerformanceTier.BALANCED))
        assertEquals(60f, AdaptiveTierEvaluator.pickPreferredRefreshRate(rates, EffectivePerformanceTier.POWER_SAVING))
        assertEquals(60f, AdaptiveTierEvaluator.pickPreferredRefreshRate(listOf(60f), EffectivePerformanceTier.HIGH))
    }

    @Test
    fun centeringAnalysisCache_hitsOnSameData_andInvalidatesOnChange() {
        CenteringAnalysisEngine.clearCache()
        val s1 = makeSession("s1", "10", "2026-12-20", 1000L, listOf(12, 300))
        val list1 = listOf(s1)

        val first = CenteringAnalysisEngine.getCenteringHistory(list1)
        val second = CenteringAnalysisEngine.getCenteringHistory(list1)
        assertSame("Identical query should return cached instance", first, second)
        assertEquals(2, first.totalProblemRecords)

        // Modify problem spindle list -> signature changes -> fresh result computed
        val s1Updated = makeSession("s1", "10", "2026-12-20", 2000L, listOf(12, 300, 410))
        val third = CenteringAnalysisEngine.getCenteringHistory(listOf(s1Updated))
        assertEquals(3, third.totalProblemRecords)
        assertEquals(2, CenteringAnalysisEngine.cacheSizeForTest())
    }

    private fun makeSession(
        id: String,
        machine: String,
        date: String,
        updatedAt: Long,
        spindles: List<Int>
    ): SessionWithProblems = SessionWithProblems(
        session = InspectionSessionEntity(
            id = id,
            machineNumber = machine,
            inspectionDate = date,
            startTimeMs = updatedAt - 1000L,
            updatedAtMs = updatedAt,
            status = "COMPLETED"
        ),
        problemSpindles = spindles.map { num ->
            SpindleProblemEntity(
                sessionId = id,
                spindleNumber = num,
                side = com.example.domain.SpindleSpec.sideFor(num),
                recordedAtMs = updatedAt
            )
        }
    )
}
