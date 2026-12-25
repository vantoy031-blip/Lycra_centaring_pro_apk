package com.example.domain

/**
 * Universal Cone-to-Bag calculation engine.
 * Rule: 24 CONES = 1 COMPLETE BAG for every Count, Lot, and Color profile.
 */
object ConeBagMath {
    const val CONES_PER_BAG = 24
    private const val MAX_SINGLE_ENTRY_CONES = 1_000_000

    data class BagBreakdown(
        val totalCones: Int,
        val completeBags: Int,
        val remainingCones: Int
    )

    data class SummaryTotals(
        val entryCount: Int,
        val totalCones: Long,
        /** A. Sum of complete bags computed separately for each individual saved entry */
        val sumOfIndividualBags: Long,
        /** Sum of remaining cones across individual saved entries */
        val sumOfIndividualRemaining: Long,
        /** B. Complete bags computed from the combined total cone quantity */
        val combinedCompleteBags: Long,
        /** Remaining cones after grouping combined total cones into 24-cone bags */
        val combinedRemainingCones: Long
    )

    fun calculate(totalCones: Int): BagBreakdown {
        val safe = totalCones.coerceAtLeast(0)
        return BagBreakdown(
            totalCones = safe,
            completeBags = safe / CONES_PER_BAG,
            remainingCones = safe % CONES_PER_BAG
        )
    }

    fun calculateLong(totalCones: Long): Pair<Long, Long> {
        val safe = totalCones.coerceAtLeast(0L)
        return (safe / CONES_PER_BAG) to (safe % CONES_PER_BAG)
    }

    /**
     * Strictly accepts only non-negative whole-number strings (digits only, no signs, no decimals).
     * Returns null if invalid or out of safe bounds.
     */
    fun parseWholeCones(raw: String): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.all { it in '0'..'9' }) return null
        val parsed = trimmed.toLongOrNull() ?: return null
        if (parsed < 0L || parsed > MAX_SINGLE_ENTRY_CONES) return null
        return parsed.toInt()
    }

    fun sanitizeWholeDigits(raw: String): String =
        raw.filter { it in '0'..'9' }.take(7)

    fun summarize(entries: List<Triple<Int, Int, Int>>): SummaryTotals {
        // Triple = (totalCones, completeBags, remainingCones)
        var totalCones = 0L
        var sumIndBags = 0L
        var sumIndRem = 0L
        for ((cones, bags, rem) in entries) {
            totalCones += cones.toLong()
            sumIndBags += bags.toLong()
            sumIndRem += rem.toLong()
        }
        val (combBags, combRem) = calculateLong(totalCones)
        return SummaryTotals(
            entryCount = entries.size,
            totalCones = totalCones,
            sumOfIndividualBags = sumIndBags,
            sumOfIndividualRemaining = sumIndRem,
            combinedCompleteBags = combBags,
            combinedRemainingCones = combRem
        )
    }
}
