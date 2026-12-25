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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.report.ProductionGroupSummary
import com.example.report.ProductionSummaryHelper
import com.example.ui.components.ConeTipColorSwatch
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialFilterChip
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.IndustrialTabBar
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberTint
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndGreenTint
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted

@Composable
fun ProductionReportsScreen(
    entries: List<ProductionEntryEntity>,
    onExportExcel: (Uri, List<ProductionEntryEntity>, String) -> Unit,
    onShareExcel: (List<ProductionEntryEntity>, String) -> Unit,
    onExportPdf: (Uri, List<ProductionEntryEntity>, String) -> Unit,
    onSharePdf: (List<ProductionEntryEntity>, String) -> Unit,
    onGenerateImage: (List<ProductionEntryEntity>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var filterCount by remember { mutableStateOf<String?>(null) }
    var filterLot by remember { mutableStateOf<String?>(null) }
    var filterColor by remember { mutableStateOf<String?>(null) }
    var filterDate by remember { mutableStateOf<String?>(null) }

    val allCounts = remember(entries) { entries.map { it.countSnapshot }.distinct().sorted() }
    val allLots = remember(entries) { entries.map { it.lotSnapshot }.distinct().sorted() }
    val allDates = remember(entries) { entries.map { it.entryDate }.distinct().sortedDescending() }
    val allColors = remember(entries) {
        entries.map { ColorSpec.formatColorKey(it.colors) to it.colorDisplay }.distinctBy { it.first }
    }

    val filtered = remember(entries, filterCount, filterLot, filterColor, filterDate) {
        entries.filter { e ->
            (filterCount == null || e.countSnapshot == filterCount) &&
                (filterLot == null || e.lotSnapshot == filterLot) &&
                (filterColor == null || ColorSpec.formatColorKey(e.colors) == filterColor) &&
                (filterDate == null || e.entryDate == filterDate)
        }
    }
    val filterTitle = remember(filterCount, filterLot, filterColor, filterDate, allColors, s.allRecordsLabel) {
        buildList {
            filterDate?.let { add(it) }
            filterCount?.let { add(it) }
            filterLot?.let { add(it) }
            filterColor?.let { key -> add(allColors.firstOrNull { it.first == key }?.second ?: key) }
        }.ifEmpty { listOf(s.allRecordsLabel) }.joinToString(" • ")
    }

    val overall = remember(filtered) { ProductionSummaryHelper.overall(filtered) }
    val groupItems = remember(filtered, selectedTab) {
        when (selectedTab) {
            1 -> ProductionSummaryHelper.byCount(filtered)
            2 -> ProductionSummaryHelper.byLot(filtered)
            3 -> ProductionSummaryHelper.byColor(filtered)
            4 -> ProductionSummaryHelper.byDate(filtered)
            else -> emptyList()
        }
    }

    val excelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> uri?.let { onExportExcel(it, filtered, filterTitle) } }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let { onExportPdf(it, filtered, filterTitle) } }

    val tabLabels = listOf(s.tabSummary, s.tabCount, s.tabLot, s.tabColor, s.tabDate)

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
                    Text(s.prodReportsTitle, style = MaterialTheme.typography.headlineMedium.copy(color = IndNavy, fontWeight = FontWeight.Bold))
                    Text("${s.filterLabel} $filterTitle  •  ${filtered.size}", style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (filterCount != null || filterLot != null || filterColor != null || filterDate != null) {
                        IndustrialFilterChip(s.resetFilters, true, { filterCount = null; filterLot = null; filterColor = null; filterDate = null })
                    }
                    allDates.take(5).forEach { d -> IndustrialFilterChip(d, filterDate == d, { filterDate = if (filterDate == d) null else d }) }
                    allCounts.take(6).forEach { c -> IndustrialFilterChip("C:$c", filterCount == c, { filterCount = if (filterCount == c) null else c }) }
                    allLots.take(6).forEach { l -> IndustrialFilterChip("L:$l", filterLot == l, { filterLot = if (filterLot == l) null else l }) }
                    allColors.take(6).forEach { (k, name) -> IndustrialFilterChip(name, filterColor == k, { filterColor = if (filterColor == k) null else k }) }
                }
            }

            item {
                IndustrialPanel(chamfered = true, accentColor = IndGreen, backgroundColor = IndGreenTint, borderColor = IndGreen.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(s.combinedTotalConesLabel, style = MaterialTheme.typography.labelSmall.copy(color = IndGreen, fontWeight = FontWeight.Bold))
                            Text("${overall.totalCones}", style = MaterialTheme.typography.displaySmall.copy(fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold, color = IndCharcoal))
                        }
                        Text("${overall.entryCount}\n${s.coneRuleCaption}", style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal))
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndBagComparisonCard(s.bagMethodABadge, overall.sumOfIndividualBags, overall.sumOfIndividualRemaining, s.bagMethodANote, s.bagsUnit, s.remainingWord, IndSteelTint, IndNavy, Modifier.weight(1f))
                    IndBagComparisonCard(s.bagMethodBBadge, overall.combinedCompleteBags, overall.combinedRemainingCones, s.bagMethodBNote, s.bagsUnit, s.remainingWord, IndAmberTint, IndAmberDark, Modifier.weight(1f))
                }
            }

            item {
                IndustrialPanel(accentColor = IndNavy) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderLabel(s.exportSuiteHeader)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IndustrialButton(
                                text = s.exportExcelBtn,
                                onClick = { excelLauncher.launch("lycra_production_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.xlsx") },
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
                                onClick = { pdfLauncher.launch("lycra_production_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.pdf") },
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
                if (filtered.isEmpty()) {
                    item { Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text(s.noProdEntries, color = IndTextMuted) } }
                } else {
                    items(filtered, key = { it.id }) { e ->
                        IndustrialPanel(borderColor = IndBorderDark) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                ConeTipColorSwatch(colors = e.colors, width = 44.dp, height = 22.dp, cornerRadius = 1.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${e.countSnapshot} • ${e.lotSnapshot}", style = MaterialTheme.typography.titleSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                                    Text("${e.colorDisplay} • ${e.entryDate}", style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${e.totalCones} ${s.conesUnit}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMonoFamily, color = IndCharcoal, fontWeight = FontWeight.Bold))
                                    Text("${e.completeBags} ${s.bagsUnit} + ${e.remainingCones}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndNavy, fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            } else {
                if (groupItems.isEmpty()) {
                    item { Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text(s.noGroupRecords, color = IndTextMuted) } }
                } else {
                    items(groupItems, key = { it.key }) { g ->
                        IndGroupSummaryCard(g, showSwatch = selectedTab == 3, conesUnit = s.conesUnit, bagsUnit = s.bagsUnit)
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
private fun IndBagComparisonCard(
    badge: String,
    bags: Long,
    remaining: Long,
    note: String,
    bagsUnit: String,
    remUnit: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    IndustrialPanel(accentColor = fg, backgroundColor = bg, borderColor = fg.copy(alpha = 0.45f), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(badge, style = MaterialTheme.typography.labelSmall.copy(color = fg, fontWeight = FontWeight.Bold, fontSize = 10.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$bags $bagsUnit", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = IbmPlexMonoFamily, color = fg, fontWeight = FontWeight.Bold))
            Text("+ $remaining $remUnit", style = MaterialTheme.typography.labelMedium.copy(fontFamily = IbmPlexMonoFamily, color = IndCharcoal, fontWeight = FontWeight.SemiBold))
            Text(note, style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted, fontSize = 10.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun IndGroupSummaryCard(item: ProductionGroupSummary, showSwatch: Boolean, conesUnit: String, bagsUnit: String) {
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
                Text("A: ${item.totals.sumOfIndividualBags} $bagsUnit + ${item.totals.sumOfIndividualRemaining}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndNavy, fontWeight = FontWeight.Bold))
                Text("B: ${item.totals.combinedCompleteBags} $bagsUnit + ${item.totals.combinedRemainingCones}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndAmberDark, fontWeight = FontWeight.Bold))
            }
        }
    }
}
