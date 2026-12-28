package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.SessionWithProblems
import com.example.domain.AppLanguage
import com.example.domain.CenteringAnalysisEngine
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.LocalAppStrings
import com.example.domain.SpindleSpec
import com.example.ui.ReportPreviewState
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.IndustrialTabBar
import com.example.ui.components.MiniSpindleMapCanvas
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.components.industrialBoxShape
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndRedLip
import com.example.ui.theme.IndSilverGrey
import com.example.ui.theme.IndTextMuted

@Composable
fun ReportsScreen(
    sessions: List<SessionWithProblems>,
    initialSessionId: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onReopenSession: (String) -> Unit,
    onToggleComplete: (String, Boolean) -> Unit,
    onUpdateNotes: (String, String) -> Unit,
    onGenerateReportImage: (SessionWithProblems) -> Unit,
    onDeleteSession: (String) -> Unit,
    initialTab: Int = 0,
    initialAnalysisType: CenteringAnalysisEngine.CenteringReportType? = null,
    initialMachineFilter: String? = null,
    initialSideFilter: String? = null,
    initialStartDate: String? = null,
    initialEndDate: String? = null,
    onExportAnalysisImage: (CenteringAnalysisEngine.CenteringReportType, String?, String?, String?, String?) -> Unit = { _, _, _, _, _ -> },
    onExportAnalysisPdf: (CenteringAnalysisEngine.CenteringReportType, String?, String?, String?, String?) -> Unit = { _, _, _, _, _ -> },
    onExportAnalysisExcel: (CenteringAnalysisEngine.CenteringReportType, String?, String?, String?, String?) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val isBn = s.isBangla
    var activeTab by remember(initialTab, initialAnalysisType) {
        mutableStateOf(if (initialAnalysisType != null) 1 else initialTab)
    }
    var selectedSessionId by remember(initialSessionId) { mutableStateOf(initialSessionId) }
    val selectedSession = remember(sessions, selectedSessionId) {
        selectedSessionId?.let { id -> sessions.firstOrNull { it.session.id == id } }
    }

    if (selectedSession != null) {
        BackHandler { selectedSessionId = null }
        ReportDetailView(
            data = selectedSession,
            onBack = { selectedSessionId = null },
            onReopen = { onReopenSession(selectedSession.session.id) },
            onToggleComplete = { completed -> onToggleComplete(selectedSession.session.id, completed) },
            onUpdateNotes = { notes -> onUpdateNotes(selectedSession.session.id, notes) },
            onGenerateImage = { onGenerateReportImage(selectedSession) },
            onDelete = {
                onDeleteSession(selectedSession.session.id)
                selectedSessionId = null
            },
            modifier = modifier
        )
        return
    }

    val filtered = remember(sessions, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) sessions
        else sessions.filter { it.session.machineNumber.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IndIvory)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            IndustrialTabBar(
                labels = listOf(
                    if (isBn) "সেশন রিপোর্ট" else "Session Reports",
                    if (isBn) "বিশ্লেষণ রিপোর্ট" else "Analysis Reports"
                ),
                selectedIndex = activeTab,
                onSelect = { activeTab = it }
            )
        }

        if (activeTab == 1) {
            CenteringAnalysisPanel(
                sessions = sessions,
                initialReportType = initialAnalysisType,
                initialMachineFilter = initialMachineFilter,
                initialSideFilter = initialSideFilter,
                initialStartDate = initialStartDate,
                initialEndDate = initialEndDate,
                onExportImage = onExportAnalysisImage,
                onExportPdf = onExportAnalysisPdf,
                onExportExcel = onExportAnalysisExcel,
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SectionHeaderLabel(s.centeringReportsTitle)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = s.emptyReportsBody,
                style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal)
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(s.searchMachineHint, color = IndTextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = IndNavy) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, s.clear, tint = IndTextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = industrialBoxShape(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reports_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndNavy,
                    unfocusedBorderColor = IndBorderDark,
                    focusedContainerColor = IndIvoryBright,
                    unfocusedContainerColor = IndIvoryBright
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            tint = IndTextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = s.emptyReportsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = IndNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = s.emptyReportsBody,
                            style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(filtered, key = { it.session.id }) { item ->
                        Surface(
                            onClick = { selectedSessionId = item.session.id },
                            color = IndIvoryBright,
                            shape = industrialBoxShape(2.dp),
                            border = BorderStroke(1.dp, IndBorderDark.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_card_${item.session.id}")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(if (item.problemCount > 0) IndRed else IndGreen)
                                )
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "M/C #${item.session.machineNumber}",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFamily = BarlowCondensedFamily,
                                                color = IndNavy,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                        StatusBadge(InspectionStatus.fromStored(item.session.status))
                                    }
                                    Text(
                                        text = "${DateTimeUtil.formatDate(item.session.startTimeMs)}  •  ${DateTimeUtil.formatTime(item.session.startTimeMs)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = IbmPlexMonoFamily,
                                            color = IndCharcoal
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    MiniSpindleMapCanvas(problemSet = item.problemSet)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${s.problemLabel}: ${item.problemCount} (A:${item.sideAProblems.size}, B:${item.sideBProblems.size})",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = IbmPlexMonoFamily,
                                                color = if (item.problemCount > 0) IndRed else IndGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        IndustrialButton(
                                            text = "PNG",
                                            onClick = { onGenerateReportImage(item) },
                                            style = IndButtonStyle.STEEL,
                                            icon = Icons.Default.Image,
                                            height = 48.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportDetailView(
    data: SessionWithProblems,
    onBack: () -> Unit,
    onReopen: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onGenerateImage: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val session = data.session
    val status = InspectionStatus.fromStored(session.status)
    val isCompleted = status == InspectionStatus.COMPLETED
    var notesDraft by remember(session.id, session.notes) { mutableStateOf(session.notes) }
    var confirmDelete by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back, tint = IndNavy)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "M/C #${session.machineNumber}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = BarlowCondensedFamily,
                            color = IndNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = DateTimeUtil.formatDate(session.startTimeMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = IbmPlexMonoFamily,
                            color = IndCharcoal
                        )
                    )
                }
                StatusBadge(status)
            }

            IndustrialButton(
                text = s.generateImageBtn,
                onClick = onGenerateImage,
                style = IndButtonStyle.NAVY,
                icon = Icons.Default.Image,
                chamfered = true,
                height = 52.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_report_image_button")
            )

            IndustrialPanel(accentColor = IndNavy) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SectionHeaderLabel(s.timestampsHeader)
                    Spacer(modifier = Modifier.height(2.dp))
                    TimestampRow(s.inspectionDate, DateTimeUtil.formatDate(session.startTimeMs))
                    TimestampRow(s.startTime, DateTimeUtil.formatTimeSeconds(session.startTimeMs))
                    TimestampRow(s.lastUpdated, DateTimeUtil.formatTimeSeconds(session.updatedAtMs))
                    TimestampRow(
                        s.completionTime,
                        session.completedAtMs?.let { DateTimeUtil.formatTimeSeconds(it) } ?: s.notCompletedYet
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportStatBox(s.totalSpindlesLabel, "${SpindleSpec.TOTAL_SPINDLES}", IndNavy, Modifier.weight(1f))
                ReportStatBox(
                    s.problemLabel,
                    "${data.problemCount}",
                    if (data.problemCount > 0) IndRed else IndGreen,
                    Modifier.weight(1f)
                )
                ReportStatBox(s.normalLabel, "${data.normalCount}", IndGreen, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportStatBox("A TOT", "${SpindleSpec.SIDE_A_TOTAL}", IndCharcoal, Modifier.weight(1f))
                ReportStatBox("A PROB", "${data.sideAProblems.size}", IndRed, Modifier.weight(1f))
                ReportStatBox("B TOT", "${SpindleSpec.SIDE_B_TOTAL}", IndCharcoal, Modifier.weight(1f))
                ReportStatBox("B PROB", "${data.sideBProblems.size}", IndRed, Modifier.weight(1f))
            }

            IndustrialPanel(accentColor = IndAmber) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionHeaderLabel(s.sideALabel)
                        SectionHeaderLabel(s.sideBLabel)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MiniSpindleMapCanvas(
                        problemSet = data.problemSet,
                        modifier = Modifier.height(160.dp)
                    )
                }
            }

            IndustrialPanel(accentColor = IndRed) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeaderLabel("${s.sideAProbHeader} (${data.sideAProblems.size})")
                    if (data.sideAProblems.isEmpty()) {
                        Text(s.allSpindlesNormal, color = IndGreen, fontSize = 12.5.sp)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            data.sideAProblems.forEach { num -> SpindleProblemChip(num) }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    SectionHeaderLabel("${s.sideBProbHeader} (${data.sideBProblems.size})")
                    if (data.sideBProblems.isEmpty()) {
                        Text(s.allSpindlesNormal, color = IndGreen, fontSize = 12.5.sp)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            data.sideBProblems.forEach { num -> SpindleProblemChip(num) }
                        }
                    }
                }
            }

            IndustrialPanel(accentColor = IndNavy) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeaderLabel(s.inspectionNotesHeader)
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        placeholder = { Text(s.inspectionNotesHint, color = IndTextMuted) },
                        shape = industrialBoxShape(2.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndNavy,
                            unfocusedBorderColor = IndBorderDark,
                            focusedContainerColor = IndIvory,
                            unfocusedContainerColor = IndIvory
                        )
                    )
                    if (notesDraft != session.notes) {
                        IndustrialButton(
                            text = s.saveNotesBtn,
                            onClick = { onUpdateNotes(notesDraft) },
                            style = IndButtonStyle.GREEN,
                            height = 48.dp,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IndustrialButton(
                    text = s.editSpindlesBtn,
                    onClick = onReopen,
                    style = IndButtonStyle.STEEL,
                    icon = Icons.Default.Edit,
                    chamfered = true,
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
                IndustrialButton(
                    text = if (isCompleted) s.reopen else s.markDoneBtn,
                    onClick = { onToggleComplete(!isCompleted) },
                    style = if (isCompleted) IndButtonStyle.IVORY else IndButtonStyle.GREEN,
                    chamfered = true,
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
            }

            IndustrialButton(
                text = s.deleteReportBtn,
                onClick = { confirmDelete = true },
                style = IndButtonStyle.RED,
                icon = Icons.Default.Delete,
                chamfered = true,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth()
            )

            DeveloperCreditButton(compact = true)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(s.deleteReportTitle, color = IndNavy, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${s.deleteReportBody}\nM/C #${session.machineNumber}",
                    color = IndCharcoal
                )
            },
            confirmButton = {
                IndustrialButton(
                    text = s.delete,
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    style = IndButtonStyle.RED,
                    height = 48.dp
                )
            },
            dismissButton = {
                IndustrialButton(
                    text = s.cancel,
                    onClick = { confirmDelete = false },
                    style = IndButtonStyle.IVORY,
                    height = 48.dp
                )
            }
        )
    }
}

@Composable
private fun TimestampRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = IbmPlexMonoFamily,
                color = IndNavy,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun ReportStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = IndIvoryBright,
        shape = industrialBoxShape(2.dp),
        border = BorderStroke(1.dp, IndBorderDark.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = IbmPlexMonoFamily,
                    color = valueColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = IndTextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun SpindleProblemChip(number: Int) {
    Box(
        modifier = Modifier
            .background(IndRed, industrialBoxShape(1.5.dp))
            .border(1.dp, IndRedLip, industrialBoxShape(1.5.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = IbmPlexMonoFamily,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
fun ReportImagePreviewDialog(
    state: ReportPreviewState,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    if (!state.isGenerating && state.bitmap == null) return

    val s = LocalAppStrings.current
    var scale by remember(state.bitmap) { mutableFloatStateOf(1f) }
    var offsetX by remember(state.bitmap) { mutableFloatStateOf(0f) }
    var offsetY by remember(state.bitmap) { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = IndIvoryBright,
            shape = industrialBoxShape(2.dp),
            border = BorderStroke(1.5.dp, IndNavy),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndNavy)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, s.close, tint = IndIvoryBright)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.centeringReportsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = IndIvoryBright,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        state.session?.let {
                            Text(
                                text = "M/C #${it.session.machineNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = IbmPlexMonoFamily,
                                    color = IndSilverGrey
                                )
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(IndAmber)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(IndNavyDeep)
                        .pointerInput(state.bitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                if (newScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isGenerating) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = IndAmber)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(s.renderingImage, color = IndIvoryBright)
                        }
                    } else state.bitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = s.centeringReportsTitle,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                        )
                    }
                }

                if (state.bitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(IndIvoryBright)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IndustrialButton(
                            text = s.savePngBtn,
                            onClick = onSave,
                            style = IndButtonStyle.GREEN,
                            icon = Icons.Default.Download,
                            chamfered = true,
                            height = 48.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_report_image_button")
                        )
                        IndustrialButton(
                            text = s.share,
                            onClick = onShare,
                            style = IndButtonStyle.NAVY,
                            icon = Icons.Default.Share,
                            chamfered = true,
                            height = 48.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_report_image_button")
                        )
                    }
                }
            }
        }
    }
}
