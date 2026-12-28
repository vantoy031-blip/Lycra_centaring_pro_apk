package com.example.domain

import com.example.data.local.ProductionEntryEntity
import java.util.Locale

/**
 * LYCRA CENTERING PRO – VERSION 03
 * Centralized, exact-integer Production Calculation Engine.
 *
 * UNIVERSAL RULE:
 *   24 Cones = 1 Full Bag (exact integer division & modulo — zero floating-point math).
 *
 * STRICT BAG GROUPING RULE:
 *   Cones may ONLY be combined when ALL THREE match exactly:
 *     1. Same Count
 *     2. Same Lot
 *     3. Same complete Cone Tip Color Combination (order-independent ID normalization,
 *        preserving the user's display order for UI & reports).
 *
 * GRAND TOTAL RULE:
 *   Grand Total Full Bags = SUM of each separate group's Full Bags.
 *   Grand Total Remaining Cones = SUM of each separate group's Remaining Cones.
 *   NEVER pool remainders across different groups to invent extra bags.
 */
object ProductionCalculationEngine {

    const val CONES_PER_BAG = 24
    const val MAX_SINGLE_ENTRY_CONES = 1_000_000
    const val SAFE_MAX_TOTAL_CONES = 9_000_000_000_000L

    data class ExactBagBreakdown(
        val totalCones: Long,
        val fullBags: Long,
        val remainingCones: Long
    )

    data class ValidationResult(
        val isValid: Boolean,
        val parsedCones: Int? = null,
        val errorEn: String? = null,
        val errorBn: String? = null
    )

    data class ProductionGroupRecord(
        val serialNumber: Int,
        val groupKey: String,
        val countLabel: String,
        val lotLabel: String,
        val colorIdentityKey: String,
        val colors: List<ConeColorItem>,
        val colorDisplay: String,
        val entryCount: Int,
        val totalCones: Long,
        val fullBags: Long,
        val remainingCones: Long,
        val firstDate: String,
        val lastDate: String,
        val entryIds: List<String>
    ) {
        val dateRangeDisplay: String
            get() = if (firstDate == lastDate) firstDate else "$firstDate – $lastDate"

        val hasNoFullBagYet: Boolean
            get() = fullBags == 0L && remainingCones > 0L
    }

    data class GrandTotals(
        val groupCount: Int,
        val entryCount: Int,
        val totalCones: Long,
        /** Strict sum of full bags computed per Count+Lot+Color group (physical bags). */
        val totalFullBags: Long,
        /** Strict sum of remaining cones across separate groups (never cross-group pooled). */
        val totalRemainingCones: Long,
        val overflowDetected: Boolean = false
    )

    data class CategorySummary(
        val key: String,
        val label: String,
        val subLabel: String,
        val colors: List<ConeColorItem> = emptyList(),
        val groupCount: Int,
        val entryCount: Int,
        val totalCones: Long,
        val totalFullBags: Long,
        val totalRemainingCones: Long,
        val groups: List<ProductionGroupRecord>
    )

    data class VerificationDiscrepancy(
        val groupKey: String?,
        val messageEn: String,
        val messageBn: String
    )

    data class VerificationResult(
        val isValid: Boolean,
        val sourceEntryCount: Int,
        val duplicateIdsDetected: Int,
        val groupCount: Int,
        val sourceTotalCones: Long,
        val groupTotalCones: Long,
        val grandTotalFullBags: Long,
        val grandTotalRemainingCones: Long,
        val discrepancies: List<VerificationDiscrepancy>,
        val checkedAtMs: Long = System.currentTimeMillis()
    )

    /** Exact integer arithmetic: never uses floating-point division. */
    fun calculateBagBreakdown(totalCones: Long): ExactBagBreakdown {
        val safe = totalCones.coerceAtLeast(0L)
        return ExactBagBreakdown(
            totalCones = safe,
            fullBags = Math.floorDiv(safe, CONES_PER_BAG.toLong()),
            remainingCones = Math.floorMod(safe, CONES_PER_BAG.toLong())
        )
    }

    fun calculateBagBreakdownInt(totalCones: Int): ExactBagBreakdown =
        calculateBagBreakdown(totalCones.toLong())

    /**
     * Normalizes a color combination for group identity (Red + Green == Green + Red),
     * while preserving distinct sets (Red != Red + Green != Green) and keeping
     * the original user display list untouched.
     */
    fun normalizeColorCombination(colors: List<ConeColorItem>): String =
        ColorSpec.normalizeColorIdentityKey(colors)

    /**
     * Creates a unique, stable production group key from Count, Lot, and normalized Color Combination.
     * Never groups by Count alone or Lot alone.
     */
    fun createProductionGroupKey(
        countLabel: String,
        lotLabel: String,
        colors: List<ConeColorItem>
    ): String {
        val normCount = countLabel.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")
        val normLot = lotLabel.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")
        val normColor = normalizeColorCombination(colors)
        return "C=$normCount||L=$normLot||COL=$normColor"
    }

    fun validateProductionEntry(
        rawCones: String,
        countLabel: String,
        lotLabel: String,
        colors: List<ConeColorItem>
    ): ValidationResult {
        if (countLabel.trim().isEmpty()) {
            return ValidationResult(
                isValid = false,
                errorEn = "Count is required.",
                errorBn = "কাউন্ট নির্বাচন করুন।"
            )
        }
        if (lotLabel.trim().isEmpty()) {
            return ValidationResult(
                isValid = false,
                errorEn = "Lot number is required.",
                errorBn = "লট নম্বর নির্বাচন করুন।"
            )
        }
        if (colors.isEmpty()) {
            return ValidationResult(
                isValid = false,
                errorEn = "Select at least one Cone Tip Color.",
                errorBn = "অন্তত একটি কোন টিপ কালার নির্বাচন করুন।"
            )
        }
        val trimmed = rawCones.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(
                isValid = false,
                errorEn = "Enter a cone quantity.",
                errorBn = "কোন সংখ্যা লিখুন।"
            )
        }
        if (trimmed.startsWith("-")) {
            return ValidationResult(
                isValid = false,
                errorEn = "Negative cone quantities are not allowed.",
                errorBn = "ঋণাত্মক সংখ্যা গ্রহণযোগ্য নয়।"
            )
        }
        if (trimmed.contains(".")) {
            return ValidationResult(
                isValid = false,
                errorEn = "Decimal cone quantities are not allowed. Use whole numbers only.",
                errorBn = "দশমিক সংখ্যা গ্রহণযোগ্য নয়। পূর্ণ সংখ্যা লিখুন।"
            )
        }
        if (!trimmed.all { it in '0'..'9' }) {
            return ValidationResult(
                isValid = false,
                errorEn = "Only numeric digits (0-9) are allowed.",
                errorBn = "শুধুমাত্র সংখ্যা (0-9) ব্যবহার করুন।"
            )
        }
        val parsed = trimmed.toLongOrNull() ?: return ValidationResult(
            isValid = false,
            errorEn = "Number is too large or unsafe.",
            errorBn = "সংখ্যাটি অনেক বড় বা নিরাপদ সীমার বাইরে।"
        )
        if (parsed < 0L || parsed > MAX_SINGLE_ENTRY_CONES.toLong()) {
            return ValidationResult(
                isValid = false,
                errorEn = "Quantity must be between 0 and $MAX_SINGLE_ENTRY_CONES.",
                errorBn = "কোন সংখ্যা ০ থেকে $MAX_SINGLE_ENTRY_CONES এর মধ্যে হতে হবে।"
            )
        }
        return ValidationResult(isValid = true, parsedCones = parsed.toInt())
    }

    /** Deduplicates by stable entry ID and excludes any invalid/negative records. */
    private fun validUniqueEntries(entries: List<ProductionEntryEntity>): List<ProductionEntryEntity> {
        val seen = HashSet<String>()
        return entries.filter { e ->
            e.totalCones >= 0 && seen.add(e.id)
        }
    }

    /**
     * Groups source entries STRICTLY by (Count + Lot + normalized Color Combination),
     * summing cones per group and applying exact integer /24 and %24 per group.
     */
    fun aggregateProductionGroups(entries: List<ProductionEntryEntity>): List<ProductionGroupRecord> {
        val clean = validUniqueEntries(entries)
        if (clean.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, MutableList<ProductionEntryEntity>>()
        for (entry in clean) {
            val key = createProductionGroupKey(
                countLabel = entry.countSnapshot,
                lotLabel = entry.lotSnapshot,
                colors = entry.colors
            )
            grouped.getOrPut(key) { mutableListOf() }.add(entry)
        }

        val sorted = grouped.entries
            .map { (groupKey, list) ->
                val representative = list.first()
                var totalCones = 0L
                var firstDate = representative.entryDate
                var lastDate = representative.entryDate
                for (item in list) {
                    totalCones += item.totalCones.toLong()
                    if (item.entryDate < firstDate) firstDate = item.entryDate
                    if (item.entryDate > lastDate) lastDate = item.entryDate
                }
                val breakdown = calculateBagBreakdown(totalCones)
                ProductionGroupRecord(
                    serialNumber = 0,
                    groupKey = groupKey,
                    countLabel = representative.countSnapshot.trim().ifEmpty { "Unknown" },
                    lotLabel = representative.lotSnapshot.trim().ifEmpty { "Unknown" },
                    colorIdentityKey = normalizeColorCombination(representative.colors),
                    colors = representative.colors,
                    colorDisplay = ColorSpec.formatColorNames(representative.colors),
                    entryCount = list.size,
                    totalCones = breakdown.totalCones,
                    fullBags = breakdown.fullBags,
                    remainingCones = breakdown.remainingCones,
                    firstDate = firstDate,
                    lastDate = lastDate,
                    entryIds = list.map { it.id }
                )
            }
            .sortedWith(
                compareBy<ProductionGroupRecord>(
                    { it.countLabel.lowercase(Locale.US) },
                    { it.lotLabel.lowercase(Locale.US) },
                    { it.colorDisplay.lowercase(Locale.US) }
                )
            )

        return sorted.mapIndexed { idx, rec -> rec.copy(serialNumber = idx + 1) }
    }

    fun calculateGroupTotals(group: ProductionGroupRecord): ExactBagBreakdown =
        calculateBagBreakdown(group.totalCones)

    /**
     * Grand Totals strictly sum each separate group's physical bags and remaining cones.
     * NEVER mixes remaining cones across different groups.
     */
    fun calculateGrandTotals(groups: List<ProductionGroupRecord>): GrandTotals {
        var totalEntries = 0
        var totalCones = 0L
        var totalBags = 0L
        var totalRemaining = 0L
        var overflow = false
        for (g in groups) {
            totalEntries += g.entryCount
            if (totalCones > SAFE_MAX_TOTAL_CONES - g.totalCones) {
                overflow = true
            } else {
                totalCones += g.totalCones
            }
            totalBags += g.fullBags
            totalRemaining += g.remainingCones
        }
        return GrandTotals(
            groupCount = groups.size,
            entryCount = totalEntries,
            totalCones = totalCones,
            totalFullBags = totalBags,
            totalRemainingCones = totalRemaining,
            overflowDetected = overflow
        )
    }

    fun calculateDateRangeSummary(
        entries: List<ProductionEntryEntity>,
        startDate: String?,
        endDate: String?
    ): Pair<List<ProductionGroupRecord>, GrandTotals> {
        val filtered = entries.filter { DateTimeUtil.isWithinDateRange(it.entryDate, startDate, endDate) }
        val groups = aggregateProductionGroups(filtered)
        return groups to calculateGrandTotals(groups)
    }

    fun calculateCountWiseSummary(entries: List<ProductionEntryEntity>): List<CategorySummary> {
        val groups = aggregateProductionGroups(entries)
        return groups
            .groupBy { it.countLabel.trim().lowercase(Locale.US) }
            .values
            .map { subGroups ->
                val rep = subGroups.first()
                val totals = calculateGrandTotals(subGroups)
                CategorySummary(
                    key = rep.countLabel.trim().lowercase(Locale.US),
                    label = rep.countLabel,
                    subLabel = "${totals.groupCount} group(s) • ${totals.entryCount} entry(ies)",
                    groupCount = totals.groupCount,
                    entryCount = totals.entryCount,
                    totalCones = totals.totalCones,
                    totalFullBags = totals.totalFullBags,
                    totalRemainingCones = totals.totalRemainingCones,
                    groups = subGroups
                )
            }
            .sortedBy { it.label.lowercase(Locale.US) }
    }

    fun calculateLotWiseSummary(entries: List<ProductionEntryEntity>): List<CategorySummary> {
        val groups = aggregateProductionGroups(entries)
        return groups
            .groupBy { it.lotLabel.trim().lowercase(Locale.US) }
            .values
            .map { subGroups ->
                val rep = subGroups.first()
                val totals = calculateGrandTotals(subGroups)
                CategorySummary(
                    key = rep.lotLabel.trim().lowercase(Locale.US),
                    label = rep.lotLabel,
                    subLabel = "${totals.groupCount} group(s) • ${totals.entryCount} entry(ies)",
                    groupCount = totals.groupCount,
                    entryCount = totals.entryCount,
                    totalCones = totals.totalCones,
                    totalFullBags = totals.totalFullBags,
                    totalRemainingCones = totals.totalRemainingCones,
                    groups = subGroups
                )
            }
            .sortedBy { it.label.lowercase(Locale.US) }
    }

    fun calculateColorWiseSummary(entries: List<ProductionEntryEntity>): List<CategorySummary> {
        val groups = aggregateProductionGroups(entries)
        return groups
            .groupBy { it.colorIdentityKey }
            .values
            .map { subGroups ->
                val rep = subGroups.first()
                val totals = calculateGrandTotals(subGroups)
                val splitInfo = if (rep.colors.size > 1) "${ColorSpec.splitPercentLabel(rep.colors.size)} • " else ""
                CategorySummary(
                    key = rep.colorIdentityKey,
                    label = rep.colorDisplay,
                    subLabel = "${splitInfo}${totals.groupCount} group(s) • ${totals.entryCount} entry(ies)",
                    colors = rep.colors,
                    groupCount = totals.groupCount,
                    entryCount = totals.entryCount,
                    totalCones = totals.totalCones,
                    totalFullBags = totals.totalFullBags,
                    totalRemainingCones = totals.totalRemainingCones,
                    groups = subGroups
                )
            }
            .sortedBy { it.label.lowercase(Locale.US) }
    }

    fun calculateDateWiseSummary(entries: List<ProductionEntryEntity>): List<CategorySummary> {
        val clean = validUniqueEntries(entries)
        return clean
            .groupBy { it.entryDate }
            .entries
            .map { (date, list) ->
                val subGroups = aggregateProductionGroups(list)
                val totals = calculateGrandTotals(subGroups)
                CategorySummary(
                    key = date,
                    label = date,
                    subLabel = "${totals.groupCount} group(s) • ${totals.entryCount} entry(ies)",
                    groupCount = totals.groupCount,
                    entryCount = totals.entryCount,
                    totalCones = totals.totalCones,
                    totalFullBags = totals.totalFullBags,
                    totalRemainingCones = totals.totalRemainingCones,
                    groups = subGroups
                )
            }
            .sortedByDescending { it.key }
    }

    /**
     * Independent verification pass that recomputes every single total directly from
     * source records and flags any discrepancy, duplicate ID, or invalid arithmetic.
     */
    fun verifyCalculationIntegrity(entries: List<ProductionEntryEntity>): VerificationResult {
        val discrepancies = mutableListOf<VerificationDiscrepancy>()
        val seenIds = HashSet<String>()
        var duplicateCount = 0
        var sourceTotalCones = 0L

        // Independent grouping map (separate from aggregateProductionGroups)
        val independentGroupCones = HashMap<String, Long>()
        for (e in entries) {
            if (!seenIds.add(e.id)) {
                duplicateCount++
                discrepancies.add(
                    VerificationDiscrepancy(
                        groupKey = null,
                        messageEn = "Duplicate entry ID detected: ${e.id}",
                        messageBn = "ডুপ্লিকেট এন্ট্রি আইডি পাওয়া গেছে: ${e.id}"
                    )
                )
                continue
            }
            if (e.totalCones < 0) {
                discrepancies.add(
                    VerificationDiscrepancy(
                        groupKey = null,
                        messageEn = "Negative cone count found in entry ${e.id}",
                        messageBn = "এন্ট্রি ${e.id}-এ ঋণাত্মক কোন সংখ্যা পাওয়া গেছে।"
                    )
                )
                continue
            }
            val cones = e.totalCones.toLong()
            sourceTotalCones += cones
            val key = createProductionGroupKey(e.countSnapshot, e.lotSnapshot, e.colors)
            independentGroupCones[key] = (independentGroupCones[key] ?: 0L) + cones
        }

        val groups = aggregateProductionGroups(entries)
        val grandTotals = calculateGrandTotals(groups)

        if (grandTotals.overflowDetected) {
            discrepancies.add(
                VerificationDiscrepancy(
                    groupKey = null,
                    messageEn = "Total cone calculation approached safe integer overflow limit.",
                    messageBn = "মোট কোন সংখ্যা নিরাপদ পূর্ণ সংখ্যার সীমা অতিক্রম করতে চলেছে।"
                )
            )
        }

        for (g in groups) {
            val expectedCones = independentGroupCones[g.groupKey] ?: -1L
            if (g.totalCones != expectedCones) {
                discrepancies.add(
                    VerificationDiscrepancy(
                        groupKey = g.groupKey,
                        messageEn = "Group ${g.countLabel}/${g.lotLabel}/${g.colorDisplay} cone mismatch ($expectedCones vs ${g.totalCones}).",
                        messageBn = "গ্রুপ ${g.countLabel}/${g.lotLabel}/${g.colorDisplay}-এর কোন সংখ্যায় অমিল পাওয়া গেছে।"
                    )
                )
            }
            val recomputedBags = g.totalCones / CONES_PER_BAG.toLong()
            val recomputedRem = g.totalCones % CONES_PER_BAG.toLong()
            if (g.fullBags != recomputedBags || g.remainingCones != recomputedRem || g.remainingCones !in 0L until CONES_PER_BAG.toLong()) {
                discrepancies.add(
                    VerificationDiscrepancy(
                        groupKey = g.groupKey,
                        messageEn = "Group ${g.countLabel}/${g.lotLabel}/${g.colorDisplay} bag arithmetic mismatch.",
                        messageBn = "গ্রুপ ${g.countLabel}/${g.lotLabel}/${g.colorDisplay}-এর ব্যাগ হিসাবে অমিল পাওয়া গেছে।"
                    )
                )
            }
        }

        val sumGroupCones = groups.sumOf { it.totalCones }
        if (sourceTotalCones != sumGroupCones || sumGroupCones != grandTotals.totalCones) {
            discrepancies.add(
                VerificationDiscrepancy(
                    groupKey = null,
                    messageEn = "Source cones ($sourceTotalCones) do not equal grand total cones (${grandTotals.totalCones}).",
                    messageBn = "মোট সোর্স কোন ($sourceTotalCones) এবং গ্র্যান্ড টোটাল (${grandTotals.totalCones}) মিলছে না।"
                )
            )
        }

        val expectedTotalBags = groups.sumOf { it.fullBags }
        val expectedTotalRem = groups.sumOf { it.remainingCones }
        if (grandTotals.totalFullBags != expectedTotalBags || grandTotals.totalRemainingCones != expectedTotalRem) {
            discrepancies.add(
                VerificationDiscrepancy(
                    groupKey = null,
                    messageEn = "Grand total bags/remaining mismatch.",
                    messageBn = "সর্বমোট ব্যাগ ও অবশিষ্ট কোন হিসাবে অমিল পাওয়া গেছে।"
                )
            )
        }

        return VerificationResult(
            isValid = discrepancies.isEmpty(),
            sourceEntryCount = seenIds.size,
            duplicateIdsDetected = duplicateCount,
            groupCount = groups.size,
            sourceTotalCones = sourceTotalCones,
            groupTotalCones = sumGroupCones,
            grandTotalFullBags = grandTotals.totalFullBags,
            grandTotalRemainingCones = grandTotals.totalRemainingCones,
            discrepancies = discrepancies
        )
    }
}
