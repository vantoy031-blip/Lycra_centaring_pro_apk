package com.example

import com.example.domain.ColorSpec
import com.example.domain.ConeBagMath
import com.example.domain.ConeColorItem
import com.example.domain.SpindleSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpindleSpecUnitTest {

    @Test
    fun spindleLayout_hasExact528UniqueSymmetricSpindles() {
        assertEquals(262, SpindleSpec.SIDE_A_SPINDLES.size)
        assertEquals(266, SpindleSpec.SIDE_B_SPINDLES.size)
        assertEquals(1, SpindleSpec.SIDE_A_SPINDLES.first())
        assertEquals(262, SpindleSpec.SIDE_A_SPINDLES.last())
        assertEquals(263, SpindleSpec.SIDE_B_SPINDLES.first())
        assertEquals(528, SpindleSpec.SIDE_B_SPINDLES.last())

        val combined = SpindleSpec.SIDE_A_SPINDLES + SpindleSpec.SIDE_B_SPINDLES
        assertEquals(528, combined.size)
        assertEquals(528, combined.toSet().size)
        assertEquals((1..528).toList(), combined)
    }

    @Test
    fun sideAssignment_matchesPhysicalMachineSides() {
        assertEquals("A", SpindleSpec.sideFor(1))
        assertEquals("A", SpindleSpec.sideFor(262))
        assertEquals("B", SpindleSpec.sideFor(263))
        assertEquals("B", SpindleSpec.sideFor(528))
        assertFalse(SpindleSpec.isValidSpindle(0))
        assertFalse(SpindleSpec.isValidSpindle(529))
        assertTrue(SpindleSpec.isValidSpindle(262))
        assertTrue(SpindleSpec.isValidSpindle(263))
    }

    @Test
    fun normalizeMachineNumber_trimsAndUppercases() {
        assertEquals("RM-14", SpindleSpec.normalizeMachineNumber("  rm-14  "))
        assertEquals("01", SpindleSpec.normalizeMachineNumber("01"))
        assertEquals("LINE A 2", SpindleSpec.normalizeMachineNumber(" line   a   2 "))
    }

    @Test
    fun developerFacebookUrl_matchesRequiredLink() {
        assertEquals(
            "https://www.facebook.com/share/1A6qd1doJg/",
            SpindleSpec.DEVELOPER_FACEBOOK_URL
        )
    }
}

class ConeBagMathUnitTest {

    @Test
    fun calculate_matchesUniversal24ConesPerBagExamples() {
        val cases = listOf(
            0 to (0 to 0),
            24 to (1 to 0),
            50 to (2 to 2),
            72 to (3 to 0),
            100 to (4 to 4),
            250 to (10 to 10),
            528 to (22 to 0)
        )
        for ((cones, expected) in cases) {
            val res = ConeBagMath.calculate(cones)
            assertEquals("Cones $cones total", cones, res.totalCones)
            assertEquals("Cones $cones bags", expected.first, res.completeBags)
            assertEquals("Cones $cones rem", expected.second, res.remainingCones)
        }
    }

    @Test
    fun parseWholeCones_rejectsInvalidInputs() {
        assertNull(ConeBagMath.parseWholeCones(""))
        assertNull(ConeBagMath.parseWholeCones("   "))
        assertNull(ConeBagMath.parseWholeCones("-5"))
        assertNull(ConeBagMath.parseWholeCones("12.5"))
        assertNull(ConeBagMath.parseWholeCones("abc"))
        assertNull(ConeBagMath.parseWholeCones("24 5"))
    }

    @Test
    fun parseWholeCones_acceptsWholeNumbersAndSanitizes() {
        assertEquals(0, ConeBagMath.parseWholeCones("0"))
        assertEquals(240, ConeBagMath.parseWholeCones(" 240 "))
        assertEquals("1234", ConeBagMath.sanitizeWholeDigits("12a.3-4"))
    }

    @Test
    fun summarize_distinguishesIndividualSumVsCombinedBags() {
        // Entry 1: 25 cones = 1 bag + 1 rem
        // Entry 2: 23 cones = 0 bags + 23 rem
        // Total = 48 cones -> A: 1 bag + 24 rem vs B: 2 bags + 0 rem
        val e1 = ConeBagMath.calculate(25)
        val e2 = ConeBagMath.calculate(23)
        val summary = ConeBagMath.summarize(
            listOf(
                Triple(e1.totalCones, e1.completeBags, e1.remainingCones),
                Triple(e2.totalCones, e2.completeBags, e2.remainingCones)
            )
        )
        assertEquals(2, summary.entryCount)
        assertEquals(48L, summary.totalCones)
        assertEquals(1L, summary.sumOfIndividualBags)
        assertEquals(24L, summary.sumOfIndividualRemaining)
        assertEquals(2L, summary.combinedCompleteBags)
        assertEquals(0L, summary.combinedRemainingCones)
    }
}

class ColorSpecUnitTest {

    @Test
    fun hexAndRgbConversion_worksDeterministically() {
        assertEquals("#DC2626", ColorSpec.normalizeHex("dc2626"))
        assertEquals("#FF00AA", ColorSpec.normalizeHex("#f0a"))
        assertTrue(ColorSpec.isValidHex("#1E40AF"))
        assertFalse(ColorSpec.isValidHex("#12345"))
        assertEquals("RGB(30, 64, 175)", ColorSpec.hexToRgbString("#1E40AF"))
        assertEquals("#1E40AF", ColorSpec.rgbToHex(30, 64, 175))
    }

    @Test
    fun multiColorFormattingAndSplitPercentages_preserveExactOrder() {
        val combo = listOf(
            ConeColorItem("c1", "Red", "#DC2626"),
            ConeColorItem("c2", "Blue", "#2563EB"),
            ConeColorItem("c3", "Yellow", "#EAB308")
        )
        assertEquals("Red + Blue + Yellow", ColorSpec.formatColorNames(combo))
        assertEquals("RED:#DC2626|BLUE:#2563EB|YELLOW:#EAB308", ColorSpec.formatColorKey(combo))
        assertEquals("50% each", ColorSpec.splitPercentLabel(2))
        assertEquals("33.33% each", ColorSpec.splitPercentLabel(3))
        assertEquals("25% each", ColorSpec.splitPercentLabel(4))
        assertEquals("20% each", ColorSpec.splitPercentLabel(5))
    }
}

class AppLanguageUnitTest {

    @Test
    fun fromCode_defaultsToBanglaAndParsesEnglish() {
        assertEquals(com.example.domain.AppLanguage.BANGLA, com.example.domain.AppLanguage.fromCode(null))
        assertEquals(com.example.domain.AppLanguage.BANGLA, com.example.domain.AppLanguage.fromCode(""))
        assertEquals(com.example.domain.AppLanguage.BANGLA, com.example.domain.AppLanguage.fromCode("bn"))
        assertEquals(com.example.domain.AppLanguage.ENGLISH, com.example.domain.AppLanguage.fromCode("en"))
        assertEquals(com.example.domain.AppLanguage.ENGLISH, com.example.domain.AppLanguage.fromCode("EN"))
    }

    @Test
    fun dictionaries_provideNonBlankCoreLabelsInBothLanguages() {
        val bn = com.example.domain.stringsFor(com.example.domain.AppLanguage.BANGLA)
        val en = com.example.domain.stringsFor(com.example.domain.AppLanguage.ENGLISH)

        assertTrue(bn.isBangla)
        assertFalse(en.isBangla)
        assertTrue(bn.appTitleUpper.isNotBlank())
        assertTrue(bn.startCenteringBtn.isNotBlank())
        assertTrue(bn.saveProductionBtn.isNotBlank())
        assertTrue(bn.skipIntro.isNotBlank())
        assertTrue(bn.developerButtonText.contains("Inaya's Home Software"))
        assertTrue(en.appTitleUpper.isNotBlank())
        assertTrue(en.startCenteringBtn.isNotBlank())
        assertTrue(en.saveProductionBtn.isNotBlank())
        assertTrue(en.skipIntro.isNotBlank())
        assertTrue(en.developerButtonText.contains("Inaya's Home Software"))
    }
}
