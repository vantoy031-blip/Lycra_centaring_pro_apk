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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.SessionWithProblems
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.SpindleSpec
import com.example.ui.ReportPreviewState
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.MiniSpindleMapCanvas
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicCanvas
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicKeybed
import com.example.ui.theme.ClassicMuted
import com.example.ui.theme.ClassicSlate
import com.example.ui.theme.ClassicSurface
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalCrimsonLip
import com.example.ui.theme.SignalEmerald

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
    modifier: Modifier = Modifier
) {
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClassicCanvas),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SectionHeaderLabel("Inspection Reports")
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Tap any report to inspect spindle map or generate a printable image",
                style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Filter reports by machine number...", color = ClassicMuted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = ClassicBlue) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, "Clear search", tint = ClassicMuted)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reports_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ClassicBlue,
                    unfocusedBorderColor = ClassicHairline,
                    focusedContainerColor = ClassicSurface,
                    unfocusedContainerColor = ClassicSurface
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
                            tint = ClassicMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.empty_reports_title),
                            style = MaterialTheme.typography.titleMedium.copy(color = ClassicInk)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.empty_reports_body),
                            style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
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
                            color = ClassicSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ClassicHairline),
                            shadowElevation = 0.5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_card_${item.session.id}")
                        ) {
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
                                            color = ClassicBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    StatusBadge(InspectionStatus.fromStored(item.session.status))
                                }
                                Text(
                                    text = "${DateTimeUtil.formatDate(item.session.startTimeMs)}  •  Start ${DateTimeUtil.formatTime(item.session.startTimeMs)}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = ClassicSlate)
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
                                        text = "Problems: ${item.problemCount} (A:${item.sideAProblems.size}, B:${item.sideBProblems.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (item.problemCount > 0) SignalCrimson else SignalEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    TextButton(onClick = { onGenerateReportImage(item) }) {
                                        Icon(Icons.Default.Image, null, tint = ClassicBlue, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Image", color = ClassicBlue, fontSize = 12.sp)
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
    val session = data.session
    val status = InspectionStatus.fromStored(session.status)
    val isCompleted = status == InspectionStatus.COMPLETED
    var notesDraft by remember(session.id, session.notes) { mutableStateOf(session.notes) }
    var confirmDelete by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClassicCanvas),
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to reports", tint = ClassicInk)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "REPORT • M/C #${session.machineNumber}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = BarlowCondensedFamily,
                            color = ClassicBlue,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = DateTimeUtil.formatDate(session.startTimeMs),
                        style = MaterialTheme.typography.labelSmall.copy(color = ClassicSlate)
                    )
                }
                StatusBadge(status)
            }

            Button(
                onClick = onGenerateImage,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_report_image_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ClassicBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Image, null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "GENERATE REPORT IMAGE",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = BarlowCondensedFamily,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SectionHeaderLabel("Session Timestamps (Auto-Recorded)")
                    Spacer(modifier = Modifier.height(2.dp))
                    TimestampRow("Inspection Date", DateTimeUtil.formatDate(session.startTimeMs))
                    TimestampRow("Start Time", DateTimeUtil.formatTimeSeconds(session.startTimeMs))
                    TimestampRow("Last Updated", DateTimeUtil.formatTimeSeconds(session.updatedAtMs))
                    TimestampRow(
                        "Completion Time",
                        session.completedAtMs?.let { DateTimeUtil.formatTimeSeconds(it) } ?: "Not completed yet"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportStatBox("TOTAL", "${SpindleSpec.TOTAL_SPINDLES}", ClassicInk, Modifier.weight(1f))
                ReportStatBox(
                    "PROBLEMS",
                    "${data.problemCount}",
                    if (data.problemCount > 0) SignalCrimson else SignalEmerald,
                    Modifier.weight(1f)
                )
                ReportStatBox("NORMAL", "${data.normalCount}", SignalEmerald, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportStatBox("SIDE A TOT", "${SpindleSpec.SIDE_A_TOTAL}", ClassicSlate, Modifier.weight(1f))
                ReportStatBox("SIDE A PROB", "${data.sideAProblems.size}", SignalCrimson, Modifier.weight(1f))
                ReportStatBox("SIDE B TOT", "${SpindleSpec.SIDE_B_TOTAL}", ClassicSlate, Modifier.weight(1f))
                ReportStatBox("SIDE B PROB", "${data.sideBProblems.size}", SignalCrimson, Modifier.weight(1f))
            }

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionHeaderLabel("Side A (1–264)")
                        SectionHeaderLabel("Side B (265–528)")
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MiniSpindleMapCanvas(
                        problemSet = data.problemSet,
                        modifier = Modifier.height(160.dp)
                    )
                }
            }

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeaderLabel("Side A Problem Spindles (${data.sideAProblems.size})")
                    if (data.sideAProblems.isEmpty()) {
                        Text("None — All Side A spindles centered normally.", color = SignalEmerald, fontSize = 12.5.sp)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            data.sideAProblems.forEach { num -> SpindleProblemChip(num) }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    SectionHeaderLabel("Side B Problem Spindles (${data.sideBProblems.size})")
                    if (data.sideBProblems.isEmpty()) {
                        Text("None — All Side B spindles centered normally.", color = SignalEmerald, fontSize = 12.5.sp)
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

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeaderLabel("Inspection Notes")
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        placeholder = { Text("Optional maintenance remarks...", color = ClassicMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ClassicBlue,
                            unfocusedBorderColor = ClassicHairline,
                            focusedContainerColor = ClassicCanvas,
                            unfocusedContainerColor = ClassicCanvas
                        )
                    )
                    if (notesDraft != session.notes) {
                        Button(
                            onClick = { onUpdateNotes(notesDraft) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Save Notes")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReopen,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, ClassicBlue.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.Edit, null, tint = ClassicBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Spindles", color = ClassicBlue, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onToggleComplete(!isCompleted) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, if (isCompleted) ClassicSlate else SignalEmerald)
                ) {
                    Text(
                        text = if (isCompleted) "Reopen" else "Mark Done",
                        color = if (isCompleted) ClassicSlate else SignalEmerald,
                        fontSize = 12.sp
                    )
                }
            }

            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, SignalCrimson.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Default.Delete, null, tint = SignalCrimson, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete Inspection Report", color = SignalCrimson)
            }

            DeveloperCreditButton(compact = true)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = ClassicSurface,
            title = { Text("Delete Report?", color = ClassicInk) },
            text = {
                Text(
                    "Delete report for M/C #${session.machineNumber}? This cannot be undone.",
                    color = ClassicSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalCrimson)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = ClassicSlate)
                }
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
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = IbmPlexMonoFamily,
                color = ClassicInk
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
        color = ClassicSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, ClassicHairline),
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
                    color = ClassicMuted,
                    fontSize = 9.sp
                )
            )
        }
    }
}

@Composable
private fun SpindleProblemChip(number: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(SignalCrimson)
            .border(1.dp, SignalCrimsonLip, RoundedCornerShape(4.dp))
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

    var scale by remember(state.bitmap) { mutableFloatStateOf(1f) }
    var offsetX by remember(state.bitmap) { mutableFloatStateOf(0f) }
    var offsetY by remember(state.bitmap) { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ClassicKeybed,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ClassicSurface)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close preview", tint = ClassicInk)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "REPORT IMAGE PREVIEW",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = BarlowCondensedFamily,
                                color = ClassicBlue,
                                fontSize = 18.sp
                            )
                        )
                        state.session?.let {
                            Text(
                                text = "M/C #${it.session.machineNumber}  •  Pinch to zoom",
                                style = MaterialTheme.typography.labelSmall.copy(color = ClassicSlate)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ClassicKeybed)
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
                            CircularProgressIndicator(color = ClassicBlue)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Rendering high-resolution 528-spindle report...",
                                color = ClassicSlate
                            )
                        }
                    } else state.bitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Generated inspection report image",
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
                            .background(ClassicSurface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSave,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_report_image_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SAVE IMAGE", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onShare,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_report_image_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClassicBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SHARE", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
