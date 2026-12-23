package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SessionWithProblems
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicCanvas
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicMuted
import com.example.ui.theme.ClassicSlate
import com.example.ui.theme.ClassicSurface
import com.example.ui.theme.ClassicSurfaceAlt
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald

@Composable
fun HistoryScreen(
    sessions: List<SessionWithProblems>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onReopenSession: (String) -> Unit,
    onStartNewForMachine: (String) -> Unit,
    onViewReport: (String) -> Unit,
    onGenerateImage: (SessionWithProblems) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<SessionWithProblems?>(null) }

    val filtered = remember(sessions, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) sessions
        else sessions.filter { it.session.machineNumber.contains(q, ignoreCase = true) }
    }

    val groupedByMachine = remember(filtered) {
        filtered.groupBy { it.session.machineNumber }
            .toList()
            .sortedByDescending { (_, list) -> list.maxOfOrNull { it.session.updatedAtMs } ?: 0L }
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
            SectionHeaderLabel("Machine Inspection History")
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${groupedByMachine.size} machine(s) • ${filtered.size} inspection session(s)",
                style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search by machine number...", color = ClassicMuted) },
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
                    .testTag("history_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ClassicBlue,
                    unfocusedBorderColor = ClassicHairline,
                    focusedContainerColor = ClassicSurface,
                    unfocusedContainerColor = ClassicSurface
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (groupedByMachine.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = ClassicMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No matching machine found"
                            else stringResource(R.string.empty_history_title),
                            style = MaterialTheme.typography.titleMedium.copy(color = ClassicInk)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "Try another machine number."
                            else stringResource(R.string.empty_history_body),
                            style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(groupedByMachine, key = { it.first }) { (machineNo, machineSessions) ->
                        MachineHistoryGroupCard(
                            machineNumber = machineNo,
                            sessions = machineSessions,
                            onStartNew = { onStartNewForMachine(machineNo) },
                            onReopen = onReopenSession,
                            onViewReport = onViewReport,
                            onGenerateImage = onGenerateImage,
                            onRequestDelete = { pendingDelete = it }
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = ClassicSurface,
            title = { Text("Delete Inspection Report?", color = ClassicInk) },
            text = {
                Text(
                    text = "Permanently delete M/C #${target.session.machineNumber} (${DateTimeUtil.formatDateTime(target.session.startTimeMs)}) with ${target.problemCount} recorded problem spindle(s)?",
                    color = ClassicSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(target.session.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalCrimson)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = ClassicSlate)
                }
            }
        )
    }
}

@Composable
private fun MachineHistoryGroupCard(
    machineNumber: String,
    sessions: List<SessionWithProblems>,
    onStartNew: () -> Unit,
    onReopen: (String) -> Unit,
    onViewReport: (String) -> Unit,
    onGenerateImage: (SessionWithProblems) -> Unit,
    onRequestDelete: (SessionWithProblems) -> Unit
) {
    Surface(
        color = ClassicSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ClassicHairline),
        shadowElevation = 0.5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MACHINE #$machineNumber",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = BarlowCondensedFamily,
                            color = ClassicBlue,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${sessions.size} inspection session(s) recorded",
                        style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
                    )
                }
                OutlinedButton(
                    onClick = onStartNew,
                    border = BorderStroke(1.dp, ClassicBlue.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("history_new_session_$machineNumber")
                ) {
                    Icon(Icons.Default.Add, null, tint = ClassicBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Check", color = ClassicBlue, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sessions.forEach { entry ->
                    Surface(
                        color = ClassicSurfaceAlt,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ClassicHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = DateTimeUtil.formatDateTime(entry.session.startTimeMs),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = IbmPlexMonoFamily,
                                        color = ClassicInk,
                                        fontSize = 12.sp
                                    )
                                )
                                StatusBadge(InspectionStatus.fromStored(entry.session.status))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Problems: ${entry.problemCount}  (A: ${entry.sideAProblems.size}, B: ${entry.sideBProblems.size})  •  Normal: ${entry.normalCount}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (entry.problemCount > 0) SignalCrimson else SignalEmerald,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onReopen(entry.session.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, ClassicHairline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, tint = ClassicInk, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Open", color = ClassicInk, fontSize = 11.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { onViewReport(entry.session.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, ClassicBlue.copy(alpha = 0.5f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Assessment, null, tint = ClassicBlue, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Report", color = ClassicBlue, fontSize = 11.5.sp)
                                }
                                IconButton(onClick = { onGenerateImage(entry) }) {
                                    Icon(
                                        Icons.Default.Image,
                                        contentDescription = "Generate report image",
                                        tint = ClassicBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { onRequestDelete(entry) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete report",
                                        tint = SignalCrimson,
                                        modifier = Modifier.size(20.dp)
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
