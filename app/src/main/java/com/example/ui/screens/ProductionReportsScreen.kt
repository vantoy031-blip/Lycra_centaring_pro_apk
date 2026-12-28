package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ProductionEntryEntity
import com.example.domain.ColorSpec
import com.example.domain.DateTimeUtil
import com.example.domain.LocalAppStrings
import com.example.domain.ProductionCalculationEngine
import com.example.report.ProductionGroupSummary
import com.example.report.ProductionSummaryHelper
import com.example.ui.components.ConeTipColorSwatch
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialBadge
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialFilterChip
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.IndustrialTabBar
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberTint
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndGreenTint
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndRedTint
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted

@Composable
fun ProductionReportsScreen(
    entries: List<ProductionEntryEntity>,
    verificationResult: ProductionCalculationEngine.VerificationResult?,
    initialCount: String? = null,
    initialLot: String? = null,
    initialColorKey: String? = null,
    initialStartDate: String? = null,
    initialEndDate: String? = null,
    initialTab: Int = 0,
    onVerifyNow: () -> Unit = {},
    onRepairCalculations: () -> Unit = {},
    onExportExcel: (Uri, List<ProductionEntryEntity>, String) -> Unit,
    onShareExcel: (List<ProductionEntryEntity>, String) -> Unit,
    onExportPdf: (Uri, List<ProductionEntryEntity>, String) -> Unit,
    onSharePdf: (List<ProductionEntryEntity>, String) -> Unit,
    onGenerateImage: (List<ProductionEntryEntity>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val v3 = s.v3
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var filterCount by remember(initialCount) { mutableStateOf(initialCount) }
    var filterLot by remember(initialLot) { mutableStateOf(initialLot) }
    var filterColorKey by remember(initialColorKey) { mutableStateOf(initialColorKey) }
    var filterStartDate by remember(initialStartDate) { mutableStateOf(initialStartDate) }
    var filterEndDate by remember(initialEndDate) { mutableStateOf(initialEndDate) }
    var activeDatePreset by remember(initialStartDate, initialEndDate) {
        mutableStateOf(if (initialStartDate != null || initialEndDate != null) "CUSTOM" else "ALL")
    }

    val allCounts = remember(entries) { entries.map { it.countSnapshot }.distinct().sorted() }
    val allLots = remember(entries) { entries.map { it.lotSnapshot }.distinct().sorted() }
    val allColors = remember(entries) {
        entries.map { ColorSpec.normalizeColorIdentityKey(it.colors) to it.colorDisplay }
            .distinctBy { it.first }
    }

    val initialComputed = remember {
        Triple(
            emptyList<ProductionEntryEntity>(),
            emptyList<ProductionCalculationEngine.ProductionGroupRecord>(),
            ProductionCalculationEngine.calculateGrandTotals(emptyList())
        )
    }
    val computed by produceState(
        initialValue = initialComputed,
        key1 = entries,
        key2 = listOf(filterCount, filterLot, filterColorKey, filterStartDate, filterEndDate)
    ) {
        value = withContext(Dispatchers.Default) {
            val f = entries.filter { e ->
                (filterCount == null || e.countSnapshot.equals(filterCount, ignoreCase = true)) &&
                    (filterLot == null || e.lotSnapshot.equals(filterLot, ignoreCase = true)) &&
                    (filterColorKey == null || ColorSpec.normalizeColorIdentityKey(e.colors) == filterColorKey) &&
                    DateTimeUtil.isWithinDateRange(e.entryDate, filterStartDate, filterEndDate)
            }
            val groups = ProductionCalculationEngine.aggregateProductionGroups(f)
            val totals = ProductionCalculationEngine.calculateGrandTotals(groups)
            Triple(f, groups, totals)
        }
    }
    val filtered = computed.first
    val bagWiseGroups = computed.second
    val grandTotals = computed.third

    val liveVerification by produceState(
        initialValue = ProductionCalculationEngine.VerificationResult(
            isValid = true,
            sourceEntryCount = 0,
            duplicateIdsDetected = 0,
            groupCount = 0,
            sourceTotalCones = 0L,
            groupTotalCones = 0L,
            grandTotalFullBags = 0L,
            grandTotalRemainingCones = 0L,
            discrepancies = emptyList()
        ),
        key1 = filtered
    ) {
        value = withContext(Dispatchers.Default) {
            ProductionCalculationEngine.verifyCalculationIntegrity(filtered)
        }
    }
    val effectiveVerification = verificationResult ?: liveVerification

    val filterTitle = remember(filterCount, filterLot, filterColorKey, filterStartDate, filterEndDate, allColors, s.allRecordsLabel) {
        buildList {
            if (filterStartDate != null && filterEndDate != null) {
                add(if (filterStartDate == filterEndDate) filterStartDate!! else "$filterStartDate – $filterEndDate")
            } else {
                filterStartDate?.let { add("From $it") }
                filterEndDate?.let { add("To $it") }
            }
            filterCount?.let { add(it) }
            filterLot?.let { add(it) }
            filterColorKey?.let { key -> add(allColors.firstOrNull { it.first == key }?.second ?: key) }
        }.ifEmpty { listOf(s.allRecordsLabel) }.joinToString(" • ")
    }

    val categoryItems by produceState(
        initialValue = emptyList<ProductionGroupSummary>(),
        key1 = filtered,
        key2 = selectedTab
    ) {
        value = withContext(Dispatchers.Default) {
            when (selectedTab) {
                1 -> ProductionSummaryHelper.byCount(filtered)
                2 -> ProductionSummaryHelper.byLot(filtered)
                3 -> ProductionSummaryHelper.byColor(filtered)
                4 -> ProductionSummaryHelper.byDate(filtered)
                else -> emptyList()
            }
        }
    }

    val excelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> uri?.let { onExportExcel(it, filtered, filterTitle) } }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let { onExportPdf(it, filtered, filterTitle) } }

    val tabLabels = listOf(v3.tabBagWise, s.tabCount, s.tabLot, s.tabColor, s.tabDate)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column {
                    Text(v3.bagWiseTitle, style = MaterialTheme.typography.headlineMedium.copy(color = IndNavy, fontWeight = FontWeight.Bold))
                    Text("${s.filterLabel} $filterTitle  •  ${grandTotals.groupCount} ${v3.strictGroupsLabel}  •  ${grandTotals.entryCount}", style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                }
            }

            // Verification Integrity Banner (Verify / Repair)
            item {
                val ok = effectiveVerification.isValid && liveVerification.isValid
                IndustrialPanel(
                    accentColor = if (ok) IndGreen else IndRed,
                    backgroundColor = if (ok) IndGreenTint else IndRedTint,
                    borderColor = if (ok) IndGreen.copy(alpha = 0.55f) else IndRed.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (ok) Icons.Default.VerifiedUser else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (ok) IndGreen else IndRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (ok) v3.verifyPassedText else {
                                val err = effectiveVerification.discrepancies.firstOrNull()
                                    ?: liveVerification.discrepancies.firstOrNull()
                                "${v3.verifyWarningPrefix} ${if (s.isBangla) err?.messageBn.orEmpty() else err?.messageEn.orEmpty()}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = IndCharcoal,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (ok) {
                            IndustrialButton(
                                text = v3.verifyNowBtn,
                                onClick = onVerifyNow,
                                style = IndButtonStyle.GREEN,
                                icon = Icons.Default.CheckCircle,
                                height = 48.dp,
                                modifier = Modifier.testTag("verify_calc_button")
                            )
                        } else {
                            IndustrialButton(
                                text = v3.repairBtn,
                                onClick = onRepairCalculations,
                                style = IndButtonStyle.RED,
                                icon = Icons.Default.Build,
                                height = 48.dp,
                                modifier = Modifier.testTag("repair_calc_button")
                            )
                        }
                    }
                }
            }

            // Quick Date-Range Filter Row (All / Today / 7 Days / This Month / Last Month)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IndustrialFilterChip(v3.dateRangeAll, activeDatePreset == "ALL", {
                        activeDatePreset = "ALL"; filterStartDate = null; filterEndDate = null
                    })
                    IndustrialFilterChip(v3.dateRangeToday, activeDatePreset == "TODAY", {
                        val today = DateTimeUtil.todayKey()
                        activeDatePreset = "TODAY"; filterStartDate = today; filterEndDate = today
                    })
                    IndustrialFilterChip(v3.dateRange7Days, activeDatePreset == "7D", {
                        activeDatePreset = "7D"
                        filterStartDate = DateTimeUtil.daysAgoKey(6)
                        filterEndDate = DateTimeUtil.todayKey()
                    })
                    IndustrialFilterChip(v3.dateRangeThisMonth, activeDatePreset == "THIS_MO", {
                        val (st, en) = DateTimeUtil.thisMonthRange()
                        activeDatePreset = "THIS_MO"; filterStartDate = st; filterEndDate = en
                    })
                    IndustrialFilterChip(v3.dateRangeLastMonth, activeDatePreset == "LAST_MO", {
                        val (st, en) = DateTimeUtil.lastMonthRange()
                        activeDatePreset = "LAST_MO"; filterStartDate = st; filterEndDate = en
                    })
                }
            }

            // Count / Lot / Color Filter Chips
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (filterCount != null || filterLot != null || filterColorKey != null || filterStartDate != null || filterEndDate != null) {
                        IndustrialFilterChip(s.resetFilters, true, {
                            filterCount = null; filterLot = null; filterColorKey = null
                            filterStartDate = null; filterEndDate = null; activeDatePreset = "ALL"
                        })
                    }
                    allCounts.take(8).forEach { c ->
                        IndustrialFilterChip("C:$c", filterCount == c, { filterCount = if (filterCount == c) null else c })
                    }
                    allLots.take(8).forEach { l ->
                        IndustrialFilterChip("L:$l", filterLot == l, { filterLot = if (filterLot == l) null else l })
                    }
                    allColors.take(8).forEach { (k, name) ->
                        IndustrialFilterChip(name, filterColorKey == k, { filterColorKey = if (filterColorKey == k) null else k })
                    }
                }
            }

            // Strict Grand Total KPI Strip (Groups / Cones / Full Bags / Remaining)
            item {
                IndustrialPanel(chamfered = true, accentColor = IndAmber, backgroundColor = IndSteelTint, borderColor = IndNavy.copy(alpha = 0.4f)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(v3.bagWiseRuleBanner, style = MaterialTheme.typography.labelSmall.copy(color = IndNavy, fontWeight = FontWeight.SemiBold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StrictKpiBox(v3.strictGroupsLabel, "${grandTotals.groupCount}", IndCharcoal, Modifier.weight(1f))
                            StrictKpiBox(s.kpiTotalCones, "${grandTotals.totalCones}", IndGreen, Modifier.weight(1f))
                            StrictKpiBox(v3.strictFullBagsLabel, "${grandTotals.totalFullBags}", IndNavy, Modifier.weight(1f))
                            StrictKpiBox(v3.strictRemainingLabel, "${grandTotals.totalRemainingCones}", IndAmberDark, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Offline Export Suite
            item {
                IndustrialPanel(accentColor = IndNavy) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderLabel(s.exportSuiteHeader)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IndustrialButton(
                                text = s.exportExcelBtn,
                                onClick = { excelLauncher.launch("lycra_bagwise_v3_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.xlsx") },
                                style = IndButtonStyle.GREEN,
                                icon = Icons.Default.TableChart,
                                modifier = Modifier.weight(1f).testTag("export_excel_button")
                            )
                            IconButton(onClick = { onShareExcel(filtered, filterTitle) }) {
                                Icon(Icons.Default.Share, s.share, tint = IndGreen)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IndustrialButton(
                                text = s.exportPdfBtn,
                                onClick = { pdfLauncher.launch("lycra_bagwise_v3_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.pdf") },
                                style = IndButtonStyle.NAVY,
                                icon = Icons.Default.PictureAsPdf,
                                modifier = Modifier.weight(1f).testTag("export_pdf_button")
                            )
                            IconButton(onClick = { onSharePdf(filtered, filterTitle) }) {
                                Icon(Icons.Default.Share, s.share, tint = IndNavy)
                            }
                        }
                        IndustrialButton(
                            text = s.exportPngBtn,
                            onClick = { onGenerateImage(filtered, filterTitle) },
                            style = IndButtonStyle.STEEL,
                            icon = Icons.Default.Image,
                            chamfered = true,
                            modifier = Modifier.fillMaxWidth().testTag("generate_prod_image_button")
                        )
                    }
                }
            }

            item { IndustrialTabBar(labels = tabLabels, selectedIndex = selectedTab, onSelect = { selectedTab = it }) }

            if (selectedTab == 0) {
                if (bagWiseGroups.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(if (entries.isEmpty()) s.noProdEntries else s.noProdFilterMatch, color = IndTextMuted)
                        }
                    }
                } else {
                    items(bagWiseGroups, key = { it.groupKey }) { g ->
                        BagWiseGroupCard(
                            group = g,
                            conesUnit = s.conesUnit,
                            bagsUnit = s.bagsUnit,
                            remWord = s.remainingWord,
                            noFullBagTag = v3.noFullBagTag
                        )
                    }
                }
            } else {
                if (categoryItems.isEmpty()) {
                    item { Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text(s.noGroupRecords, color = IndTextMuted) } }
                } else {
                    items(categoryItems, key = { it.key }) { g ->
                        IndStrictCategoryCard(g, showSwatch = selectedTab == 3, conesUnit = s.conesUnit, bagsUnit = s.bagsUnit, remWord = s.remainingWord)
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                DeveloperCreditButton(compact = true)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun StrictKpiBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.85f))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = IbmPlexMonoFamily,
                fontWeight = FontWeight.Bold,
                color = color,
                fontSize = 18.sp
            ),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = IndCharcoal,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BagWiseGroupCard(
    group: ProductionCalculationEngine.ProductionGroupRecord,
    conesUnit: String,
    bagsUnit: String,
    remWord: String,
    noFullBagTag: String
) {
    IndustrialPanel(
        chamfered = true,
        accentColor = if (group.hasNoFullBagYet) IndAmberDark else IndNavy
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IndustrialBadge(
                    text = "#${group.serialNumber}",
                    backgroundColor = IndNavy,
                    contentColor = Color.White,
                    borderColor = IndNavy
                )
                ConeTipColorSwatch(colors = group.colors, width = 52.dp, height = 24.dp, cornerRadius = 1.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${group.countLabel}  •  ${group.lotLabel}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = IndCharcoal,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = group.colorDisplay,
                        style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (group.hasNoFullBagYet) {
                    IndustrialBadge(
                        text = noFullBagTag,
                        backgroundColor = IndAmberTint,
                        contentColor = IndAmberDark,
                        borderColor = IndAmberDark
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${group.totalCones} $conesUnit (${group.entryCount})",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = IbmPlexMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = IndCharcoal
                    )
                )
                Text(
                    text = "${group.fullBags} $bagsUnit + ${group.remainingCones} $remWord",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = IbmPlexMonoFamily,
                        color = if (group.hasNoFullBagYet) IndAmberDark else IndGreen,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Text(
                text = group.dateRangeDisplay,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = IbmPlexMonoFamily,
                    color = IndTextMuted,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
private fun IndStrictCategoryCard(
    item: ProductionGroupSummary,
    showSwatch: Boolean,
    conesUnit: String,
    bagsUnit: String,
    remWord: String
) {
    IndustrialPanel(accentColor = IndNavy) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showSwatch) {
                    ConeTipColorSwatch(colors = item.colors, width = 48.dp, height = 22.dp, cornerRadius = 1.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.label, style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                    Text(item.subLabel, style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                }
                Text("${item.totals.totalCones} $conesUnit", style = MaterialTheme.typography.titleSmall.copy(fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold, color = IndCharcoal))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${item.groupCount} grp", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndTextMuted))
                Text("${item.totals.combinedCompleteBags} $bagsUnit + ${item.totals.combinedRemainingCones} $remWord", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMonoFamily, color = IndNavy, fontWeight = FontWeight.Bold))
            }
        }
    }
}
