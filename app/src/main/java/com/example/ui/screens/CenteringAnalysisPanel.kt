package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SessionWithProblems
import com.example.domain.AppLanguage
import com.example.domain.CenteringAnalysisEngine
import com.example.domain.CenteringAnalysisEngine.CenteringReportType
import com.example.domain.DateTimeUtil
import com.example.domain.LocalAppStrings
import com.example.domain.SpindleSpec
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialBadge
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialFilterChip
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.industrialBoxShape
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberTint
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndSteelBlue
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted
import java.util.Locale

@Composable
fun CenteringAnalysisPanel(
    sessions: List<SessionWithProblems>,
    initialReportType: CenteringReportType? = null,
    initialMachineFilter: String? = null,
    initialSideFilter: String? = null,
    initialStartDate: String? = null,
    initialEndDate: String? = null,
    onExportImage: (CenteringReportType, String?, String?, String?, String?) -> Unit,
    onExportPdf: (CenteringReportType, String?, String?, String?, String?) -> Unit,
    onExportExcel: (CenteringReportType, String?, String?, String?, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = LocalAppStrings.current.isBangla

    var reportType by remember(initialReportType) {
        mutableStateOf(initialReportType ?: CenteringReportType.MACHINE_COMPARISON)
    }
    var selectedMachine by remember(initialMachineFilter) { mutableStateOf(initialMachineFilter) }
    var selectedSide by remember(initialSideFilter) { mutableStateOf(initialSideFilter) }
    var datePreset by remember(initialStartDate, initialEndDate) {
        mutableStateOf(if (initialStartDate != null || initialEndDate != null) "CUSTOM" else "ALL")
    }

    val nowMs = remember { System.currentTimeMillis() }
    val (effStart, effEnd) = remember(datePreset, initialStartDate, initialEndDate) {
        when (datePreset) {
            "TODAY" -> DateTimeUtil.todayKey(nowMs).let { it to it }
            "YESTERDAY" -> DateTimeUtil.daysAgoKey(1, nowMs).let { it to it }
            "7D" -> DateTimeUtil.daysAgoKey(6, nowMs) to DateTimeUtil.todayKey(nowMs)
            "30D" -> DateTimeUtil.daysAgoKey(29, nowMs) to DateTimeUtil.todayKey(nowMs)
            "THIS_MONTH" -> DateTimeUtil.thisMonthRange(nowMs)
            "LAST_MONTH" -> DateTimeUtil.lastMonthRange(nowMs)
            "CUSTOM" -> initialStartDate to initialEndDate
            else -> null to null
        }
    }

    val allMachines = remember(sessions) {
        sessions.map { it.session.machineNumber }.distinct().sorted()
    }
    val emptyHistory = remember {
        CenteringAnalysisEngine.FilteredHistoryResult(
            sessions = emptyList(),
            totalSessions = 0,
            totalProblemRecords = 0,
            uniqueSpindleNumbers = emptySet(),
            repeatedSpindleNumbers = emptySet(),
            sideARecords = 0,
            sideBRecords = 0,
            startDate = null,
            endDate = null,
            machineFilter = null,
            sideFilter = null
        )
    }
    val history by produceState(
        initialValue = emptyHistory,
        key1 = sessions,
        key2 = arrayOf(effStart, effEnd, selectedMachine, selectedSide)
    ) {
        value = withContext(Dispatchers.Default) {
            CenteringAnalysisEngine.getCenteringHistory(sessions, effStart, effEnd, selectedMachine, selectedSide)
        }
    }

    val reportTypes = remember(isBn) {
        listOf(
            CenteringReportType.MACHINE_COMPARISON to if (isBn) "মেশিন তুলনা" else "Machine Compare",
            CenteringReportType.MACHINE_SUMMARY to if (isBn) "মেশিন সারাংশ" else "Machine Summary",
            CenteringReportType.TOP_10_SPINDLES to if (isBn) "শীর্ষ ১০ স্পিন্ডল" else "Top 10 Spindles",
            CenteringReportType.SPINDLE_FREQUENCY to if (isBn) "স্পিন্ডল ফ্রিকোয়েন্সি" else "Spindle Freq",
            CenteringReportType.REPEATED_SPINDLES to if (isBn) "Repeat সমস্যা" else "Repeated",
            CenteringReportType.SIDE_COMPARISON to if (isBn) "Side A বনাম B" else "Side A vs B",
            CenteringReportType.DATE_WISE to if (isBn) "তারিখভিত্তিক" else "Date-wise",
            CenteringReportType.LATEST_INSPECTION to if (isBn) "সর্বশেষ ইন্সপেকশন" else "Latest Session"
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Report type selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reportTypes.forEach { (type, label) ->
                        IndustrialFilterChip(
                            label = label,
                            selected = reportType == type,
                            onClick = { reportType = type },
                            modifier = Modifier.testTag("centering_report_type_${type.name.lowercase(Locale.US)}")
                        )
                    }
                }
            }

            // Date range chips
            item {
                val dateChips = buildList {
                    add("ALL" to if (isBn) "সব" else "All")
                    add("TODAY" to if (isBn) "আজ" else "Today")
                    add("YESTERDAY" to if (isBn) "গতকাল" else "Yesterday")
                    add("7D" to if (isBn) "৭ দিন" else "7 Days")
                    add("30D" to if (isBn) "৩০ দিন" else "30 Days")
                    add("THIS_MONTH" to if (isBn) "এই মাস" else "This Mo")
                    add("LAST_MONTH" to if (isBn) "গত মাস" else "Last Mo")
                    if (initialStartDate != null || initialEndDate != null) {
                        add("CUSTOM" to "${initialStartDate ?: ""}–${initialEndDate ?: ""}")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dateChips.forEach { (key, label) ->
                        IndustrialFilterChip(
                            label = label,
                            selected = datePreset == key,
                            onClick = { datePreset = key }
                        )
                    }
                }
            }

            // Side & Machine filters
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IndustrialFilterChip(
                        label = if (isBn) "সব সাইড" else "All Sides",
                        selected = selectedSide == null,
                        onClick = { selectedSide = null }
                    )
                    IndustrialFilterChip(
                        label = "Side A (1–262)",
                        selected = selectedSide == "A",
                        onClick = { selectedSide = "A" }
                    )
                    IndustrialFilterChip(
                        label = "Side B (263–528)",
                        selected = selectedSide == "B",
                        onClick = { selectedSide = "B" }
                    )
                    if (allMachines.isNotEmpty()) {
                        IndustrialFilterChip(
                            label = if (isBn) "সব মেশিন" else "All M/C",
                            selected = selectedMachine == null,
                            onClick = { selectedMachine = null }
                        )
                        allMachines.forEach { mc ->
                            IndustrialFilterChip(
                                label = "M/C $mc",
                                selected = selectedMachine == mc,
                                onClick = { selectedMachine = mc }
                            )
                        }
                    }
                }
            }

            // Strict 3-metric KPI Strip (Total Records vs Unique Spindles vs Repeated Spindles)
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnalysisKpiTile(if (isBn) "সেশন" else "SESSIONS", "${history.totalSessions}", IndNavy, Modifier.weight(1f))
                    AnalysisKpiTile(if (isBn) "মোট রেকর্ড" else "TOTAL REC", "${history.totalProblemRecords}", IndRed, Modifier.weight(1f))
                    AnalysisKpiTile(if (isBn) "ইউনিক" else "UNIQUE", "${history.uniqueSpindleNumbers.size}", IndSteelBlue, Modifier.weight(1f))
                    AnalysisKpiTile(if (isBn) "রিপিট" else "REPEAT", "${history.repeatedSpindleNumbers.size}", IndAmberDark, Modifier.weight(1f))
                }
            }

            // Export buttons (Excel, PDF, PNG)
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndustrialButton(
                        text = "Excel",
                        onClick = { onExportExcel(reportType, effStart, effEnd, selectedMachine, selectedSide) },
                        style = IndButtonStyle.GREEN,
                        icon = Icons.Default.TableChart,
                        height = 48.dp,
                        modifier = Modifier.weight(1f).testTag("centering_export_xlsx")
                    )
                    IndustrialButton(
                        text = "PDF",
                        onClick = { onExportPdf(reportType, effStart, effEnd, selectedMachine, selectedSide) },
                        style = IndButtonStyle.RED,
                        icon = Icons.Default.PictureAsPdf,
                        height = 48.dp,
                        modifier = Modifier.weight(1f).testTag("centering_export_pdf")
                    )
                    IndustrialButton(
                        text = "PNG",
                        onClick = { onExportImage(reportType, effStart, effEnd, selectedMachine, selectedSide) },
                        style = IndButtonStyle.NAVY,
                        icon = Icons.Default.Image,
                        height = 48.dp,
                        modifier = Modifier.weight(1f).testTag("centering_export_png")
                    )
                }
            }

            // Honest scope & verification note
            item {
                IndustrialPanel(
                    accentColor = IndAmberDark,
                    backgroundColor = IndAmberTint,
                    borderColor = IndAmberDark.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = if (isBn) {
                            "৫২৮ স্পিন্ডল (Side A: ১–২৬২ = ২৬২, Side B: ২৬৩–৫২৮ = ২৬৬)। মোট রেকর্ড, ইউনিক স্পিন্ডল ও Repeat স্পিন্ডল আলাদাভাবে দেখানো হয়েছে। পরবর্তী সেশনে অনুপস্থিতি মানেই মেরামত নিশ্চিত নয়।"
                        } else {
                            "528 spindles (Side A: 1–262 = 262, Side B: 263–528 = 266). Total records, unique spindles, and repeated spindles are counted separately. Absence in a later session does not prove repair."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal, lineHeight = 17.sp),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Dynamic Report Body
            when (reportType) {
                CenteringReportType.MACHINE_SUMMARY,
                CenteringReportType.MACHINE_COMPARISON -> {
                    val cmp = CenteringAnalysisEngine.compareMachineInspectionHistory(sessions, effStart, effEnd, selectedSide)
                    if (cmp.inspectionFrequencyDiffers) {
                        item {
                            IndustrialBadge(
                                text = if (isBn) "সতর্কতা: মেশিনগুলোর সেশন সংখ্যা ভিন্ন (${cmp.minSessions}–${cmp.maxSessions})"
                                else "Caution: Session counts differ (${cmp.minSessions}–${cmp.maxSessions})",
                                backgroundColor = IndSteelTint,
                                contentColor = IndNavy
                            )
                        }
                    }
                    if (cmp.machines.isEmpty()) {
                        item { EmptyAnalysisCard(isBn) }
                    } else {
                        itemsIndexed(cmp.machines) { idx, m ->
                            IndustrialPanel(chamfered = true, accentColor = if (idx == 0) IndRed else IndNavy) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IndustrialBadge("#${idx + 1}", IndNavy, IndIvoryBright)
                                        Text(
                                            "Machine ${m.machineNumber}",
                                            style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${m.totalSessions} ${if (isBn) "সেশন" else "sess"}",
                                            style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted, fontFamily = IbmPlexMonoFamily)
                                        )
                                    }
                                    Text(
                                        if (isBn) "মোট রেকর্ড: ${m.totalProblemRecords}  •  Unique: ${m.uniqueProblemSpindles}  •  Repeat: ${m.repeatedProblemSpindleCount}"
                                        else "Total Records: ${m.totalProblemRecords}  •  Unique: ${m.uniqueProblemSpindles}  •  Repeat: ${m.repeatedProblemSpindleCount}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal, fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        "Side A: ${m.sideAProblemRecords}  |  Side B: ${m.sideBProblemRecords}  |  Latest: ${m.latestProblemCount}  |  Avg: ${String.format(Locale.US, "%.1f", m.avgProblemsPerSession)}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted, fontFamily = IbmPlexMonoFamily)
                                    )
                                }
                            }
                        }
                    }
                }

                CenteringReportType.TOP_10_SPINDLES,
                CenteringReportType.SPINDLE_FREQUENCY,
                CenteringReportType.REPEATED_SPINDLES -> {
                    val list = when (reportType) {
                        CenteringReportType.TOP_10_SPINDLES ->
                            CenteringAnalysisEngine.getTopProblemSpindles(sessions, 10, effStart, effEnd, selectedMachine, selectedSide)
                        CenteringReportType.REPEATED_SPINDLES ->
                            CenteringAnalysisEngine.getRepeatedProblemSpindles(sessions, effStart, effEnd, selectedMachine, selectedSide)
                        else ->
                            CenteringAnalysisEngine.getSpindleProblemFrequency(sessions, effStart, effEnd, selectedMachine, selectedSide)
                    }
                    if (list.isEmpty()) {
                        item { EmptyAnalysisCard(isBn) }
                    } else {
                        itemsIndexed(list) { idx, item ->
                            IndustrialPanel(chamfered = true, accentColor = if (item.isRepeated) IndRed else IndSteelBlue) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    IndustrialBadge("#${idx + 1}", if (item.isRepeated) IndRed else IndNavy, Color.White)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Spindle ${item.spindleNumber}  (Side ${item.side})",
                                            style = MaterialTheme.typography.titleSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold, fontFamily = IbmPlexMonoFamily)
                                        )
                                        Text(
                                            "M/C: ${item.machines.joinToString(", ")} • ${item.dates.take(2).joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted)
                                        )
                                        Text(
                                            if (item.presentInLatestSession) {
                                                if (isBn) "সর্বশেষ সেশনে উপস্থিত" else "Present in latest session"
                                            } else {
                                                if (isBn) "সর্বশেষ সেশনে নেই (মেরামত নিশ্চিত নয়)" else "Absent in latest (not verified repaired)"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(color = if (item.presentInLatestSession) IndRed else IndAmberDark)
                                        )
                                    }
                                    Text(
                                        "${item.occurrenceCount}×",
                                        style = MaterialTheme.typography.titleLarge.copy(color = IndRed, fontWeight = FontWeight.Bold, fontFamily = IbmPlexMonoFamily)
                                    )
                                }
                            }
                        }
                    }
                }

                CenteringReportType.SIDE_COMPARISON -> {
                    val s = CenteringAnalysisEngine.getSideWiseProblemSummary(sessions, effStart, effEnd, selectedMachine)
                    val pA = s.sideASharePercentOfProblems?.let { CenteringAnalysisEngine.formatPercent(it) } ?: "N/A"
                    val pB = s.sideBSharePercentOfProblems?.let { CenteringAnalysisEngine.formatPercent(it) } ?: "N/A"
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IndustrialPanel(chamfered = true, accentColor = IndNavy, modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SIDE A", style = MaterialTheme.typography.labelLarge.copy(color = IndNavy, fontWeight = FontWeight.Bold))
                                    Text("${s.sideARange} (${s.sideASpindleCapacity})", style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                                    Text("${s.sideAProblemCount}", style = MaterialTheme.typography.headlineLarge.copy(color = IndRed, fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold))
                                    Text(if (isBn) "সমস্যার অংশ: $pA" else "Problem share: $pA", style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal))
                                }
                            }
                            IndustrialPanel(chamfered = true, accentColor = IndSteelBlue, modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SIDE B", style = MaterialTheme.typography.labelLarge.copy(color = IndSteelBlue, fontWeight = FontWeight.Bold))
                                    Text("${s.sideBRange} (${s.sideBSpindleCapacity})", style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                                    Text("${s.sideBProblemCount}", style = MaterialTheme.typography.headlineLarge.copy(color = IndRed, fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold))
                                    Text(if (isBn) "সমস্যার অংশ: $pB" else "Problem share: $pB", style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal))
                                }
                            }
                        }
                    }
                    item {
                        IndustrialPanel(backgroundColor = IndSteelTint) {
                            Text(
                                text = if (isBn) {
                                    "মোট সেশন: ${s.sessionCount}। প্রকৃত পরীক্ষিত (inspected) স্পিন্ডল সংখ্যা আলাদাভাবে সংরক্ষিত না থাকায় ৫২৮ ধরে শতকরা হার তৈরি করা হয়নি; উপরের % শুধুমাত্র মোট Problem রেকর্ডের অংশ।"
                                } else {
                                    "Sessions analyzed: ${s.sessionCount}. Because actual inspected spindle count per session is not stored, percentages show share of recorded problems rather than an assumed rate against all 528 spindles."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                CenteringReportType.DATE_WISE -> {
                    val rows = CenteringAnalysisEngine.getDateWiseInspectionSummary(sessions, effStart, effEnd, selectedMachine, selectedSide)
                    if (rows.isEmpty()) {
                        item { EmptyAnalysisCard(isBn) }
                    } else {
                        itemsIndexed(rows) { _, r ->
                            IndustrialPanel(accentColor = IndGreen) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(r.dateKey, style = MaterialTheme.typography.titleSmall.copy(color = IndNavy, fontWeight = FontWeight.Bold, fontFamily = IbmPlexMonoFamily), modifier = Modifier.weight(1f))
                                        IndustrialBadge("${r.sessionCount} ${if (isBn) "সেশন" else "sess"}", IndGreen, Color.White)
                                    }
                                    Text("M/C: ${r.machines.joinToString(", ")}", style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                                    Text(
                                        "Total: ${r.totalProblemRecords}  •  Unique: ${r.uniqueSpindles}  •  A: ${r.sideARecords}  |  B: ${r.sideBRecords}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal, fontFamily = IbmPlexMonoFamily)
                                    )
                                }
                            }
                        }
                    }
                }

                CenteringReportType.LATEST_INSPECTION -> {
                    val latest = CenteringAnalysisEngine.getLatestMachineInspection(history.sessions, selectedMachine)
                    if (latest == null) {
                        item { EmptyAnalysisCard(isBn) }
                    } else {
                        item {
                            IndustrialPanel(chamfered = true, accentColor = IndNavy) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Machine ${latest.session.machineNumber}", style = MaterialTheme.typography.titleLarge.copy(color = IndNavy, fontWeight = FontWeight.Bold))
                                    Text("${DateTimeUtil.formatDateTime(latest.session.updatedAtMs)} • ${latest.session.status}", style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                                    Text(
                                        if (isBn) "মোট Problem Spindle: ${latest.problemCount} (Side A: ${latest.sideAProblems.size}, Side B: ${latest.sideBProblems.size})"
                                        else "Total Problem Spindles: ${latest.problemCount} (Side A: ${latest.sideAProblems.size}, Side B: ${latest.sideBProblems.size})",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = IndRed, fontWeight = FontWeight.Bold)
                                    )
                                    if (latest.sideAProblems.isNotEmpty()) {
                                        Text("Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${latest.sideAProblems.joinToString(", ")}", style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal, fontFamily = IbmPlexMonoFamily))
                                    }
                                    if (latest.sideBProblems.isNotEmpty()) {
                                        Text("Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${latest.sideBProblems.joinToString(", ")}", style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal, fontFamily = IbmPlexMonoFamily))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AnalysisKpiTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = IndIvoryBright,
        shape = industrialBoxShape(2.dp),
        border = BorderStroke(1.dp, IndBorderDark),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(accent))
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMonoFamily, color = accent, fontWeight = FontWeight.Bold), maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
            }
        }
    }
}

@Composable
private fun EmptyAnalysisCard(isBn: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, IndBorderDark, industrialBoxShape(2.dp))
            .background(IndIvoryBright)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isBn) "এই ফিল্টারে কোনো Centering Inspection রেকর্ড পাওয়া যায়নি।"
            else "No Centering Inspection records match this filter.",
            style = MaterialTheme.typography.bodyMedium.copy(color = IndTextMuted)
        )
    }
}
