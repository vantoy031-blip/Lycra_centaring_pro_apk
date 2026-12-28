package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.OperationLogEntity
import com.example.data.local.ProductionEntryEntity
import com.example.domain.ColorSpec
import com.example.domain.ConeBagMath
import com.example.domain.DateTimeUtil
import com.example.domain.LocalAppStrings
import com.example.report.ProductionSummaryHelper
import com.example.ui.components.ConeTipColorLegend
import com.example.ui.components.ConeTipColorSwatch
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialFilterChip
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.industrialBoxShape
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndTextMuted

@Composable
fun ProductionHistoryScreen(
    entries: List<ProductionEntryEntity>,
    nextUndoOp: OperationLogEntity?,
    nextRedoOp: OperationLogEntity?,
    onEditEntry: (entryId: String, rawCones: String, notes: String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDeleteAll: () -> Unit,
    onDeleteFiltered: (ids: List<String>, description: String) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val v3 = s.v3
    var search by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var selectedColorKey by remember { mutableStateOf<String?>(null) }
    var editingEntry by remember { mutableStateOf<ProductionEntryEntity?>(null) }
    var deletingEntry by remember { mutableStateOf<ProductionEntryEntity?>(null) }
    var deleteAllStep by remember { mutableStateOf(0) } // 0=closed, 1=first confirm, 2=final confirm
    var showSelectiveDeleteDialog by remember { mutableStateOf(false) }

    val availableDates = remember(entries) { entries.map { it.entryDate }.distinct().sortedDescending() }
    val availableColors = remember(entries) {
        entries.map { ColorSpec.formatColorKey(it.colors) to it.colorDisplay }.distinctBy { it.first }
    }

    val filtered = remember(entries, search, selectedDate, selectedColorKey) {
        val q = search.trim().lowercase()
        entries.filter { e ->
            val matchDate = selectedDate == null || e.entryDate == selectedDate
            val matchColor = selectedColorKey == null || ColorSpec.formatColorKey(e.colors) == selectedColorKey
            val matchQuery = q.isEmpty() ||
                e.countSnapshot.lowercase().contains(q) ||
                e.lotSnapshot.lowercase().contains(q) ||
                e.colorDisplay.lowercase().contains(q) ||
                e.notes.lowercase().contains(q)
            matchDate && matchColor && matchQuery
        }
    }
    val totals = remember(filtered) { ProductionSummaryHelper.overall(filtered) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.prodHistoryTitle, style = MaterialTheme.typography.headlineMedium.copy(color = IndNavy, fontWeight = FontWeight.Bold))
                    Text(
                        "${filtered.size}  •  ${totals.totalCones} ${s.conesUnit}  •  ${totals.combinedCompleteBags} ${s.bagsUnit} + ${totals.combinedRemainingCones}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = IbmPlexMonoFamily, color = IndTextMuted)
                    )
                }
                IconButton(onClick = onUndo, enabled = nextUndoOp != null) {
                    Icon(Icons.AutoMirrored.Filled.Undo, s.undo, tint = if (nextUndoOp != null) IndNavy else IndTextMuted.copy(alpha = 0.4f))
                }
                IconButton(onClick = onRedo, enabled = nextRedoOp != null) {
                    Icon(Icons.AutoMirrored.Filled.Redo, s.redo, tint = if (nextRedoOp != null) IndNavy else IndTextMuted.copy(alpha = 0.4f))
                }
            }

            // Version 03 Delete All & Selective Delete Action Bar (strictly Production History only)
            if (entries.isNotEmpty()) {
                val hasActiveFilter = search.isNotBlank() || selectedDate != null || selectedColorKey != null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasActiveFilter && filtered.isNotEmpty()) {
                        IndustrialButton(
                            text = "${v3.selectiveDeleteBtn} (${filtered.size})",
                            onClick = { showSelectiveDeleteDialog = true },
                            style = IndButtonStyle.AMBER,
                            icon = Icons.Default.Delete,
                            height = 48.dp,
                            modifier = Modifier.weight(1f).testTag("prod_delete_filtered_button")
                        )
                    }
                    IndustrialButton(
                        text = "${v3.deleteAllBtn} (${entries.size})",
                        onClick = { deleteAllStep = 1 },
                        style = IndButtonStyle.RED,
                        icon = Icons.Default.DeleteSweep,
                        chamfered = true,
                        height = 48.dp,
                        modifier = Modifier.weight(1f).testTag("prod_delete_all_button")
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(s.prodHistorySearchHint, color = IndTextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = IndCharcoal) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, s.clear, tint = IndCharcoal) }
                    }
                },
                singleLine = true,
                shape = industrialBoxShape(2.dp),
                modifier = Modifier.fillMaxWidth().testTag("prod_history_search"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndNavy,
                    unfocusedBorderColor = IndBorderDark,
                    focusedContainerColor = IndIvoryBright,
                    unfocusedContainerColor = IndIvoryBright
                )
            )

            if (availableDates.isNotEmpty() || availableColors.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedDate != null || selectedColorKey != null) {
                        IndustrialFilterChip(s.resetFilters, true, { selectedDate = null; selectedColorKey = null })
                    }
                    availableDates.take(8).forEach { date ->
                        IndustrialFilterChip(date, selectedDate == date, { selectedDate = if (selectedDate == date) null else date })
                    }
                    availableColors.take(8).forEach { (key, label) ->
                        IndustrialFilterChip(label, selectedColorKey == key, { selectedColorKey = if (selectedColorKey == key) null else key })
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (entries.isEmpty()) s.noProdEntries else s.noProdFilterMatch, color = IndTextMuted)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { entry ->
                        IndustrialPanel(accentColor = IndNavy) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ConeTipColorSwatch(colors = entry.colors, width = 54.dp, height = 26.dp, cornerRadius = 1.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${entry.countSnapshot} • ${entry.lotSnapshot}", style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                                        Text("${entry.entryDate} • ${DateTimeUtil.formatTime(entry.entryTimeMs)}", style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                                    }
                                    IconButton(onClick = { editingEntry = entry }) { Icon(Icons.Default.Edit, s.edit, tint = IndNavy) }
                                    IconButton(onClick = { deletingEntry = entry }) { Icon(Icons.Default.Delete, s.delete, tint = IndRed) }
                                }
                                ConeTipColorLegend(colors = entry.colors, showSplitPercent = true)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${entry.totalCones} ${s.conesUnit}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold, color = IndCharcoal))
                                    Text("${entry.completeBags} ${s.completeBagsWord} + ${entry.remainingCones} ${s.remainingWord}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMonoFamily, color = IndNavy, fontWeight = FontWeight.Bold))
                                }
                                if (entry.notes.isNotBlank()) {
                                    Text("${s.notes}: ${entry.notes}", style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }

    editingEntry?.let { entry ->
        var conesDraft by remember(entry.id) { mutableStateOf(entry.totalCones.toString()) }
        var notesDraft by remember(entry.id) { mutableStateOf(entry.notes) }
        val previewCalc = ConeBagMath.calculate(ConeBagMath.parseWholeCones(conesDraft) ?: 0)
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(s.editEntryTitle, color = IndNavy, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${entry.countSnapshot} • ${entry.lotSnapshot} • ${entry.colorDisplay}", style = MaterialTheme.typography.labelMedium.copy(color = IndTextMuted))
                    OutlinedTextField(
                        value = conesDraft,
                        onValueChange = { conesDraft = ConeBagMath.sanitizeWholeDigits(it) },
                        label = { Text(s.totalConesInputLabel) },
                        singleLine = true,
                        shape = industrialBoxShape(2.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${s.liveCalcPrefix} ${previewCalc.completeBags} ${s.completeBagsWord} + ${previewCalc.remainingCones} ${s.remainingWord}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = IbmPlexMonoFamily,
                            color = if (ConeBagMath.parseWholeCones(conesDraft) != null) IndNavy else IndAmberDark,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text(s.notes) },
                        shape = industrialBoxShape(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                IndustrialButton(
                    text = s.saveChanges,
                    onClick = { onEditEntry(entry.id, conesDraft, notesDraft); editingEntry = null },
                    enabled = ConeBagMath.parseWholeCones(conesDraft) != null,
                    style = IndButtonStyle.NAVY,
                    height = 48.dp
                )
            },
            dismissButton = { TextButton(onClick = { editingEntry = null }) { Text(s.cancel, color = IndTextMuted) } }
        )
    }

    deletingEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deletingEntry = null },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(s.deleteEntryTitle, color = IndRed, fontWeight = FontWeight.Bold) },
            text = { Text("${entry.totalCones} ${s.conesUnit} (${entry.countSnapshot} / ${entry.lotSnapshot})\n${s.deleteEntryBody}", color = IndCharcoal) },
            confirmButton = {
                IndustrialButton(text = s.delete, onClick = { onDeleteEntry(entry.id); deletingEntry = null }, style = IndButtonStyle.RED, height = 48.dp)
            },
            dismissButton = { TextButton(onClick = { deletingEntry = null }) { Text(s.cancel, color = IndTextMuted) } }
        )
    }

    // Step 1: Delete All Production History Warning + Backup Offer
    if (deleteAllStep == 1) {
        AlertDialog(
            onDismissRequest = { deleteAllStep = 0 },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            icon = { Icon(Icons.Default.Warning, null, tint = IndRed) },
            title = { Text(v3.deleteAllStep1Title, color = IndRed, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${entries.size} ${s.statEntries}\n\n${v3.deleteAllStep1BodyProd}",
                        color = IndCharcoal
                    )
                    TextButton(onClick = { deleteAllStep = 0; onOpenBackupSettings() }) {
                        Text(v3.deleteAllBackupFirstBtn, color = IndNavy, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                IndustrialButton(
                    text = v3.deleteAllContinueBtn,
                    onClick = { deleteAllStep = 2 },
                    style = IndButtonStyle.RED,
                    height = 48.dp,
                    modifier = Modifier.testTag("prod_delete_all_step1_confirm")
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteAllStep = 0 }) { Text(s.cancel, color = IndTextMuted) }
            }
        )
    }

    // Step 2: Final Irreversible Confirmation
    if (deleteAllStep == 2) {
        AlertDialog(
            onDismissRequest = { deleteAllStep = 0 },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            icon = { Icon(Icons.Default.DeleteSweep, null, tint = IndRed) },
            title = { Text(v3.deleteAllStep2Title, color = IndRed, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${entries.size} ${s.statEntries}\n\n${v3.deleteAllStep2BodyProd}",
                    color = IndCharcoal
                )
            },
            confirmButton = {
                IndustrialButton(
                    text = v3.deleteAllConfirmFinalBtn,
                    onClick = {
                        deleteAllStep = 0
                        onDeleteAll()
                    },
                    style = IndButtonStyle.RED,
                    height = 48.dp,
                    modifier = Modifier.testTag("prod_delete_all_step2_confirm")
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteAllStep = 0 }) { Text(s.cancel, color = IndTextMuted) }
            }
        )
    }

    if (showSelectiveDeleteDialog) {
        val desc = buildList {
            if (search.isNotBlank()) add("Search='$search'")
            selectedDate?.let { add("Date=$it") }
            selectedColorKey?.let { add("Color=$it") }
        }.joinToString(", ").ifBlank { "Filtered" }
        AlertDialog(
            onDismissRequest = { showSelectiveDeleteDialog = false },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(v3.selectiveDeleteTitle, color = IndAmberDark, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${filtered.size} ${s.statEntries} ($desc)\n\n${v3.selectiveDeleteHint}",
                    color = IndCharcoal
                )
            },
            confirmButton = {
                IndustrialButton(
                    text = v3.selectiveDeleteConfirmBtn,
                    onClick = {
                        val ids = filtered.map { it.id }
                        showSelectiveDeleteDialog = false
                        onDeleteFiltered(ids, desc)
                    },
                    style = IndButtonStyle.RED,
                    height = 48.dp
                )
            },
            dismissButton = {
                TextButton(onClick = { showSelectiveDeleteDialog = false }) { Text(s.cancel, color = IndTextMuted) }
            }
        )
    }
}
