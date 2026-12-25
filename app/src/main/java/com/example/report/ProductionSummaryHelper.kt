package com.example.report

import com.example.data.local.ProductionEntryEntity
import com.example.domain.ColorSpec
import com.example.domain.ConeBagMath
import com.example.domain.ConeColorItem

data class ProductionGroupSummary(
    val key: String,
    val label: String,
    val subLabel: String = "",
    val colors: List<ConeColorItem> = emptyList(),
    val totals: ConeBagMath.SummaryTotals
)

object ProductionSummaryHelper {

    fun overall(entries: List<ProductionEntryEntity>): ConeBagMath.SummaryTotals =
        ConeBagMath.summarize(entries.map { Triple(it.totalCones, it.completeBags, it.remainingCones) })

    fun byCount(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        entries.groupBy { it.countSnapshot.trim().ifEmpty { "Unknown" } }
            .map { (count, list) ->
                ProductionGroupSummary(
                    key = count,
                    label = count,
                    subLabel = "${list.size} entry(ies)",
                    totals = overall(list)
                )
            }
            .sortedBy { it.label.lowercase() }

    fun byLot(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        entries.groupBy { it.lotSnapshot.trim().ifEmpty { "Unknown" } }
            .map { (lot, list) ->
                ProductionGroupSummary(
                    key = lot,
                    label = lot,
                    subLabel = "${list.size} entry(ies)",
                    totals = overall(list)
                )
            }
            .sortedBy { it.label.lowercase() }

    fun byColor(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        entries.groupBy { ColorSpec.formatColorKey(it.colors) }
            .map { (key, list) ->
                val colors = list.first().colors
                ProductionGroupSummary(
                    key = key,
                    label = ColorSpec.formatColorNames(colors),
                    subLabel = if (colors.size > 1) "${ColorSpec.splitPercentLabel(colors.size)} • ${list.size} entry(ies)" else "${list.size} entry(ies)",
                    colors = colors,
                    totals = overall(list)
                )
            }
            .sortedBy { it.label.lowercase() }

    fun byDate(entries: List<ProductionEntryEntity>): List<ProductionGroupSummary> =
        entries.groupBy { it.entryDate }
            .map { (date, list) ->
                ProductionGroupSummary(
                    key = date,
                    label = date,
                    subLabel = "${list.size} entry(ies)",
                    totals = overall(list)
                )
            }
            .sortedByDescending { it.key }
}
