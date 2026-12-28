package com.example.report

import com.example.data.local.ProductionEntryEntity
import com.example.domain.ConeBagMath
import com.example.domain.ConeColorItem
import com.example.domain.ProductionCalculationEngine

data class ProductionGroupSummary(
    val key: String,
    val label: String,
    val subLabel: String = "",
    val colors: List<ConeColorItem> = emptyList(),
    val totals: ConeBagMath.SummaryTotals,
    val groupCount: Int = 0
)

/**
 * Delegates ALL summaries directly to the centralized Version 03
 * ProductionCalculationEngine (strict Count + Lot + Color Combination grouping).
 *
 * NOTE: SummaryTotals.combinedCompleteBags holds the STRICT physical bag sum
 * (sum of full bags from each separate group) — never pooled across different groups.
 */
object ProductionSummaryHelper {

    fun overall(entries: List<ProductionEntryEntity>): ConeBagMath.SummaryTotals {
        val groups = ProductionCalculationEngine.aggregateProductionGroups(entries)
        val grand = ProductionCalculationEngine.calculateGrandTotals(groups)
        var sumIndBags = 0L
        var sumIndRem = 0L
        for (e in entries) {
            val b = ProductionCalculationEngine.calculateBagBreakdownInt(e.totalCones)
            sumIndBags += b.fullBags
            sumIndRem += b.remainingCones
        }
        return ConeBagMath.SummaryTotals(
            entryCount = grand.entryCount,
            totalCones = grand.totalCones,
            sumOfIndividualBags = sumIndBags,
            sumOfIndividualRemaining = sumIndRem,
            combinedCompleteBags = grand.totalFullBags,
            combinedRemainingCones = grand.totalRemainingCones
        )
    }

    fun bagWiseGroups(entries: List<ProductionEntryEntity>): List<ProductionCalculationEngine.ProductionGroupRecord> =
        ProductionCalculationEngine.aggregateProductionGroups(entries)

    fun byCount(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        ProductionCalculationEngine.calculateCountWiseSummary(entries).map { cat ->
            ProductionGroupSummary(
                key = cat.key,
                label = cat.label,
                subLabel = cat.subLabel,
                colors = cat.colors,
                groupCount = cat.groupCount,
                totals = ConeBagMath.SummaryTotals(
                    entryCount = cat.entryCount,
                    totalCones = cat.totalCones,
                    sumOfIndividualBags = cat.totalFullBags,
                    sumOfIndividualRemaining = cat.totalRemainingCones,
                    combinedCompleteBags = cat.totalFullBags,
                    combinedRemainingCones = cat.totalRemainingCones
                )
            )
        }

    fun byLot(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        ProductionCalculationEngine.calculateLotWiseSummary(entries).map { cat ->
            ProductionGroupSummary(
                key = cat.key,
                label = cat.label,
                subLabel = cat.subLabel,
                colors = cat.colors,
                groupCount = cat.groupCount,
                totals = ConeBagMath.SummaryTotals(
                    entryCount = cat.entryCount,
                    totalCones = cat.totalCones,
                    sumOfIndividualBags = cat.totalFullBags,
                    sumOfIndividualRemaining = cat.totalRemainingCones,
                    combinedCompleteBags = cat.totalFullBags,
                    combinedRemainingCones = cat.totalRemainingCones
                )
            )
        }

    fun byColor(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        ProductionCalculationEngine.calculateColorWiseSummary(entries).map { cat ->
            ProductionGroupSummary(
                key = cat.key,
                label = cat.label,
                subLabel = cat.subLabel,
                colors = cat.colors,
                groupCount = cat.groupCount,
                totals = ConeBagMath.SummaryTotals(
                    entryCount = cat.entryCount,
                    totalCones = cat.totalCones,
                    sumOfIndividualBags = cat.totalFullBags,
                    sumOfIndividualRemaining = cat.totalRemainingCones,
                    combinedCompleteBags = cat.totalFullBags,
                    combinedRemainingCones = cat.totalRemainingCones
                )
            )
        }

    fun byDate(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        ProductionCalculationEngine.calculateDateWiseSummary(entries).map { cat ->
            ProductionGroupSummary(
                key = cat.key,
                label = cat.label,
                subLabel = cat.subLabel,
                colors = cat.colors,
                groupCount = cat.groupCount,
                totals = ConeBagMath.SummaryTotals(
                    entryCount = cat.entryCount,
                    totalCones = cat.totalCones,
                    sumOfIndividualBags = cat.totalFullBags,
                    sumOfIndividualRemaining = cat.totalRemainingCones,
                    combinedCompleteBags = cat.totalFullBags,
                    combinedRemainingCones = cat.totalRemainingCones
                )
            )
        }
}
