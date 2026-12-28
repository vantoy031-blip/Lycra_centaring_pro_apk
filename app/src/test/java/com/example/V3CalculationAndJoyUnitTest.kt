package com.example

import com.example.data.local.ProductionEntryEntity
import com.example.domain.AppLanguage
import com.example.domain.ColorSpec
import com.example.domain.ConeColorItem
import com.example.domain.JoyAssistantEngine
import com.example.domain.ProductionCalculationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Version 03 Mandatory Test Matrix (Tests A–G + Validation + Integrity Verification).
 * (Room database scoping Test H runs in ExampleRobolectricTest.)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V3CalculationAndJoyUnitTest {

    private val red = ConeColorItem("default_red", "Red", "#DC2626")
    private val green = ConeColorItem("default_green", "Green", "#16A34A")
    private val blue = ConeColorItem("default_blue", "Blue", "#2563EB")

    private fun entry(
        id: String,
        count: String,
        lot: String,
        colors: List<ConeColorItem>,
        cones: Int,
        date: String = "2026-12-27"
    ): ProductionEntryEntity {
        val b = ProductionCalculationEngine.calculateBagBreakdownInt(cones)
        return ProductionEntryEntity(
            id = id,
            profileId = "p_$id",
            countSnapshot = count,
            lotSnapshot = lot,
            colorsSnapshotJson = ColorSpec.encodeColors(colors),
            totalCones = b.totalCones.toInt(),
            completeBags = b.fullBags.toInt(),
            remainingCones = b.remainingCones.toInt(),
            entryDate = date,
            entryTimeMs = 1_700_000_000_000L,
            updatedAtMs = 1_700_000_000_000L
        )
    }

    @Test
    fun testA_sameGroup_combinesConesAndComputesExactBags() {
        val entries = listOf(
            entry("1", "24s", "L-101", listOf(red), 30),
            entry("2", "24s", "L-101", listOf(red), 20)
        )
        val groups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        assertEquals(1, groups.size)
        assertEquals(50L, groups[0].totalCones)
        assertEquals(2L, groups[0].fullBags)
        assertEquals(2L, groups[0].remainingCones)
    }

    @Test
    fun testB_differentColor_staysSeparateGroups() {
        val entries = listOf(
            entry("1", "24s", "L-101", listOf(red), 30),
            entry("2", "24s", "L-101", listOf(green), 20)
        )
        val groups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        assertEquals(2, groups.size)
        val gRed = groups.first { it.colorDisplay == "Red" }
        val gGreen = groups.first { it.colorDisplay == "Green" }
        assertEquals(1L, gRed.fullBags)
        assertEquals(6L, gRed.remainingCones)
        assertEquals(0L, gGreen.fullBags)
        assertEquals(20L, gGreen.remainingCones)
    }

    @Test
    fun testC_differentLot_staysSeparateGroups() {
        val entries = listOf(
            entry("1", "24s", "L-101", listOf(red), 30),
            entry("2", "24s", "L-102", listOf(red), 20)
        )
        val groups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        assertEquals(2, groups.size)
        val grand = ProductionCalculationEngine.calculateGrandTotals(groups)
        assertEquals(50L, grand.totalCones)
        assertEquals(1L, grand.totalFullBags)
        assertEquals(26L, grand.totalRemainingCones)
    }

    @Test
    fun testD_differentCount_staysSeparateGroups() {
        val entries = listOf(
            entry("1", "24s", "L-101", listOf(red), 30),
            entry("2", "30s", "L-101", listOf(red), 20)
        )
        val groups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        assertEquals(2, groups.size)
        val grand = ProductionCalculationEngine.calculateGrandTotals(groups)
        assertEquals(50L, grand.totalCones)
        assertEquals(1L, grand.totalFullBags)
        assertEquals(26L, grand.totalRemainingCones)
    }

    @Test
    fun testE_mixedColorCombination_neverMixesWithSingle_andOrderNormalizes() {
        val entries = listOf(
            entry("1", "24s", "L-101", listOf(red), 30),
            entry("2", "24s", "L-101", listOf(red, green), 25),
            entry("3", "24s", "L-101", listOf(green, red), 25)
        )
        val groups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        assertEquals(2, groups.size)
        val singleRed = groups.first { it.colors.size == 1 }
        val combo = groups.first { it.colors.size == 2 }
        assertEquals(30L, singleRed.totalCones)
        assertEquals(1L, singleRed.fullBags)
        assertEquals(6L, singleRed.remainingCones)
        // Red+Green (25) and Green+Red (25) normalize to ONE group = 50 cones -> 2 bags + 2 rem
        assertEquals(50L, combo.totalCones)
        assertEquals(2L, combo.fullBags)
        assertEquals(2L, combo.remainingCones)
        // Display order preserved from first entry
        assertEquals("Red + Green", combo.colorDisplay)
    }

    @Test
    fun testF_separateRemainders_neverPooledIntoExtraBags() {
        val entries = listOf(
            entry("1", "24s", "L-101", listOf(red), 20),
            entry("2", "24s", "L-101", listOf(blue), 20)
        )
        val groups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        val grand = ProductionCalculationEngine.calculateGrandTotals(groups)
        assertEquals(40L, grand.totalCones)
        assertEquals(0L, grand.totalFullBags)
        assertEquals(40L, grand.totalRemainingCones)
    }

    @Test
    fun testG_joyAssistant_bengaliAndEnglishAccuracy_withFollowUpContext() {
        val entries = listOf(
            entry("1", "24s", "L-101", listOf(red), 50),    // 2 bags + 2 rem
            entry("2", "24s", "L-101", listOf(green), 25),  // 1 bag + 1 rem
            entry("3", "24s", "L-102", listOf(red), 40)     // 1 bag + 16 rem
        )
        // Total = 115 cones, Strict Full Bags = 2+1+1 = 4, Remaining = 2+1+16 = 19
        val bnResp = JoyAssistantEngine.answer(
            question = "২৪ কাউন্টে মোট কয় ব্যাগ হয়েছে?",
            entries = entries,
            language = AppLanguage.BANGLA
        )
        assertTrue(bnResp.isVerified)
        assertTrue(bnResp.hasReportShortcut)
        assertTrue("Expected 115 in BN: ${bnResp.text}", bnResp.text.contains("১১৫"))
        assertTrue("Expected 4 bags in BN: ${bnResp.text}", bnResp.text.contains("৪"))
        assertTrue("Expected 19 rem in BN: ${bnResp.text}", bnResp.text.contains("১৯"))

        // Context-aware follow-up: "আর কত Cone বাকি?"
        val followUp = JoyAssistantEngine.answer(
            question = "আর কত Cone বাকি?",
            entries = entries,
            language = AppLanguage.BANGLA,
            priorContext = bnResp.updatedContext
        )
        assertTrue("Follow-up should retain 24s count context and report 19: ${followUp.text}", followUp.text.contains("১৯"))
        assertTrue(followUp.text.contains("24s"))

        // English query
        val enResp = JoyAssistantEngine.answer(
            question = "How many bags for 24 count?",
            entries = entries,
            language = AppLanguage.ENGLISH
        )
        assertTrue(enResp.text.contains("115"))
        assertTrue(enResp.text.contains("4"))
        assertTrue(enResp.text.contains("19"))

        // After records deleted (empty list) — never hallucinates
        val emptyResp = JoyAssistantEngine.answer(
            question = "২৪ কাউন্টে মোট কয় ব্যাগ হয়েছে?",
            entries = emptyList(),
            language = AppLanguage.BANGLA
        )
        assertFalse(emptyResp.text.contains("১১৫"))
        assertTrue(emptyResp.text.contains("কোনো প্রোডাকশন এন্ট্রি সংরক্ষিত নেই"))
    }

    @Test
    fun validationAndIntegrity_rejectsBadInputsAndDetectsDuplicates() {
        assertFalse(ProductionCalculationEngine.validateProductionEntry("-5", "24s", "L-101", listOf(red)).isValid)
        assertFalse(ProductionCalculationEngine.validateProductionEntry("12.5", "24s", "L-101", listOf(red)).isValid)
        assertFalse(ProductionCalculationEngine.validateProductionEntry("abc", "24s", "L-101", listOf(red)).isValid)
        assertFalse(ProductionCalculationEngine.validateProductionEntry("100", "", "L-101", listOf(red)).isValid)
        assertFalse(ProductionCalculationEngine.validateProductionEntry("100", "24s", "L-101", emptyList()).isValid)
        assertTrue(ProductionCalculationEngine.validateProductionEntry("240", "24s", "L-101", listOf(red)).isValid)

        val valid = listOf(entry("1", "24s", "L-101", listOf(red), 48))
        assertTrue(ProductionCalculationEngine.verifyCalculationIntegrity(valid).isValid)

        val withDup = listOf(
            entry("dup", "24s", "L-101", listOf(red), 48),
            entry("dup", "24s", "L-101", listOf(red), 24)
        )
        val dupCheck = ProductionCalculationEngine.verifyCalculationIntegrity(withDup)
        assertFalse(dupCheck.isValid)
        assertEquals(1, dupCheck.duplicateIdsDetected)
    }

    @Test
    fun v3Strings_nonBlankAndVersion03TaglineInBothLanguages() {
        val bn = com.example.domain.stringsFor(AppLanguage.BANGLA)
        val en = com.example.domain.stringsFor(AppLanguage.ENGLISH)
        assertEquals("সংস্করণ ০৩", bn.versionTag)
        assertEquals("VERSION 03", en.versionTag)
        assertTrue(bn.v3.joyTitle.contains("JOY"))
        assertTrue(en.v3.joyTitle.contains("JOY"))
        assertTrue(bn.v3.joyQuickPrompts.isNotEmpty())
        assertTrue(en.v3.joyQuickPrompts.isNotEmpty())
        assertTrue(bn.v3.deleteAllBtn.isNotBlank())
        assertTrue(en.v3.deleteAllBtn.isNotBlank())
    }
}
