package com.example

import com.example.domain.SpindleSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpindleSpecUnitTest {

    @Test
    fun spindleLayout_hasExact528UniqueSymmetricSpindles() {
        assertEquals(264, SpindleSpec.SIDE_A_SPINDLES.size)
        assertEquals(264, SpindleSpec.SIDE_B_SPINDLES.size)
        assertEquals(1, SpindleSpec.SIDE_A_SPINDLES.first())
        assertEquals(264, SpindleSpec.SIDE_A_SPINDLES.last())
        assertEquals(265, SpindleSpec.SIDE_B_SPINDLES.first())
        assertEquals(528, SpindleSpec.SIDE_B_SPINDLES.last())

        val combined = SpindleSpec.SIDE_A_SPINDLES + SpindleSpec.SIDE_B_SPINDLES
        assertEquals(528, combined.size)
        assertEquals(528, combined.toSet().size)
        assertEquals((1..528).toList(), combined)
    }

    @Test
    fun sideAssignment_matchesPhysicalMachineSides() {
        assertEquals("A", SpindleSpec.sideFor(1))
        assertEquals("A", SpindleSpec.sideFor(264))
        assertEquals("B", SpindleSpec.sideFor(265))
        assertEquals("B", SpindleSpec.sideFor(528))
        assertFalse(SpindleSpec.isValidSpindle(0))
        assertFalse(SpindleSpec.isValidSpindle(529))
        assertTrue(SpindleSpec.isValidSpindle(264))
        assertTrue(SpindleSpec.isValidSpindle(265))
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
