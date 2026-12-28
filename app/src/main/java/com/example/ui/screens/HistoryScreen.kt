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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SessionWithProblems
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.LocalAppStrings
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.components.industrialBoxShape
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndSteelBlue
import com.example.ui.theme.IndTextMuted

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
    onDeleteAllSessions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val v3 = s.v3
    var pendingDelete by remember { mutableStateOf<SessionWithProblems?>(null) }
    var deleteAllStep by remember { mutableStateOf(0) }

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
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionHeaderLabel(s.centeringHistoryTitle)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${groupedByMachine.size} • ${filtered.size} ${s.statSessions}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = IbmPlexMonoFamily,
                            color = IndCharcoal
                        )
                    )
                }
                if (sessions.isNotEmpty()) {
                    IndustrialButton(
                        text = v3.deleteAllBtn,
                        onClick = { deleteAllStep = 1 },
                        style = IndButtonStyle.RED,
                        icon = Icons.Default.DeleteSweep,
                        height = 48.dp,
                        modifier = Modifier.testTag("centering_delete_all_button")
                    )
                }
            }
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
                    .testTag("history_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndNavy,
                    unfocusedBorderColor = IndBorderDark,
                    focusedContainerColor = IndIvoryBright,
                    unfocusedContainerColor = IndIvoryBright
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
                            tint = IndTextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = s.emptyHistoryTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = IndNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = s.emptyHistoryBody,
                            style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal)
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
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(s.deleteReportTitle, color = IndNavy, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "${s.deleteReportBody}\nM/C #${target.session.machineNumber} • ${DateTimeUtil.formatDateTime(target.session.startTimeMs)}",
                    color = IndCharcoal
                )
            },
            confirmButton = {
                IndustrialButton(
                    text = s.delete,
                    onClick = {
                        onDeleteSession(target.session.id)
                        pendingDelete = null
                    },
                    style = IndButtonStyle.RED,
                    height = 48.dp
                )
            },
            dismissButton = {
                IndustrialButton(
                    text = s.cancel,
                    onClick = { pendingDelete = null },
                    style = IndButtonStyle.IVORY,
                    height = 48.dp
                )
            }
        )
    }

    if (deleteAllStep == 1) {
        AlertDialog(
            onDismissRequest = { deleteAllStep = 0 },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            icon = { Icon(Icons.Default.Warning, null, tint = IndRed) },
            title = { Text(v3.deleteAllBtn + " (${sessions.size})", color = IndRed, fontWeight = FontWeight.Bold) },
            text = { Text(v3.deleteAllStep1BodyCentering, color = IndCharcoal) },
            confirmButton = {
                IndustrialButton(
                    text = v3.deleteAllContinueBtn,
                    onClick = { deleteAllStep = 2 },
                    style = IndButtonStyle.RED,
                    height = 48.dp
                )
            },
            dismissButton = {
                IndustrialButton(
                    text = s.cancel,
                    onClick = { deleteAllStep = 0 },
                    style = IndButtonStyle.IVORY,
                    height = 48.dp
                )
            }
        )
    }

    if (deleteAllStep == 2) {
        AlertDialog(
            onDismissRequest = { deleteAllStep = 0 },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            icon = { Icon(Icons.Default.DeleteSweep, null, tint = IndRed) },
            title = { Text(v3.deleteAllStep2Title, color = IndRed, fontWeight = FontWeight.Bold) },
            text = { Text("${sessions.size} ${s.statSessions}\n\n${v3.deleteAllStep2BodyCentering}", color = IndCharcoal) },
            confirmButton = {
                IndustrialButton(
                    text = v3.deleteAllConfirmFinalBtn,
                    onClick = {
                        deleteAllStep = 0
                        onDeleteAllSessions()
                    },
                    style = IndButtonStyle.RED,
                    height = 48.dp
                )
            },
            dismissButton = {
                IndustrialButton(
                    text = s.cancel,
                    onClick = { deleteAllStep = 0 },
                    style = IndButtonStyle.IVORY,
                    height = 48.dp
                )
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
    val s = LocalAppStrings.current
    IndustrialPanel(
        chamfered = true,
        accentColor = IndNavy,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "M/C #$machineNumber",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = BarlowCondensedFamily,
                            color = IndNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = "${sessions.size} ${s.statSessions}",
                        style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal)
                    )
                }
                IndustrialButton(
                    text = s.add,
                    onClick = onStartNew,
                    style = IndButtonStyle.STEEL,
                    icon = Icons.Default.Add,
                    chamfered = true,
                    height = 48.dp,
                    modifier = Modifier.testTag("history_new_session_$machineNumber")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sessions.forEach { entry ->
                    Surface(
                        color = IndIvory,
                        shape = industrialBoxShape(2.dp),
                        border = BorderStroke(1.dp, IndBorderDark.copy(alpha = 0.65f)),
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
                                        color = IndNavy,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                StatusBadge(InspectionStatus.fromStored(entry.session.status))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${s.problemLabel}: ${entry.problemCount} (A:${entry.sideAProblems.size}, B:${entry.sideBProblems.size}) • ${s.normalLabel}: ${entry.normalCount}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = IbmPlexMonoFamily,
                                    color = if (entry.problemCount > 0) IndRed else IndGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IndustrialButton(
                                    text = s.reopen,
                                    onClick = { onReopen(entry.session.id) },
                                    style = IndButtonStyle.IVORY,
                                    icon = Icons.Default.PlayArrow,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                IndustrialButton(
                                    text = s.navReportsShort,
                                    onClick = { onViewReport(entry.session.id) },
                                    style = IndButtonStyle.NAVY,
                                    icon = Icons.Default.Assessment,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onGenerateImage(entry) }) {
                                    Icon(
                                        Icons.Default.Image,
                                        contentDescription = s.generateImageBtn,
                                        tint = IndSteelBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(onClick = { onRequestDelete(entry) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = s.delete,
                                        tint = IndRed,
                                        modifier = Modifier.size(22.dp)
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
