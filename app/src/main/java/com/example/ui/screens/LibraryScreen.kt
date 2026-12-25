package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ColorCombinationEntity
import com.example.data.local.ConeColorEntity
import com.example.data.local.CountEntity
import com.example.data.local.LotEntity
import com.example.data.local.ProductionProfileEntity
import com.example.domain.ColorSpec
import com.example.domain.ConeColorItem
import com.example.domain.LocalAppStrings
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.ConeTipColorLegend
import com.example.ui.components.ConeTipColorSwatch
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.IndustrialTabBar
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.industrialBoxShape
import com.example.ui.components.parseHexColor
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    initialTab: Int,
    profiles: List<ProductionProfileEntity>,
    counts: List<CountEntity>,
    lots: List<LotEntity>,
    colors: List<ConeColorEntity>,
    combinations: List<ColorCombinationEntity>,
    onSaveProfile: (count: String, lot: String, colors: List<ConeColorItem>, existingId: String?) -> Unit,
    onDeleteProfile: (String) -> Unit,
    getProfileRefs: suspend (String) -> Int,
    onSaveCount: (label: String, existingId: String?) -> Unit,
    onDeleteCount: (String) -> Unit,
    getCountRefs: suspend (String) -> Int,
    onSaveLot: (label: String, existingId: String?) -> Unit,
    onDeleteLot: (String) -> Unit,
    getLotRefs: suspend (String) -> Int,
    onSaveColor: (name: String, hex: String, existingId: String?) -> Unit,
    onDeleteColor: (String) -> Unit,
    onSaveCombination: (name: String, colors: List<ConeColorItem>, existingId: String?) -> Unit,
    onDeleteCombination: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf(s.tabProfiles, s.tabCounts, s.tabLots, s.tabColors)

    var showProfileDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<ProductionProfileEntity?>(null) }
    var showCountDialog by remember { mutableStateOf(false) }
    var editingCount by remember { mutableStateOf<CountEntity?>(null) }
    var showLotDialog by remember { mutableStateOf(false) }
    var editingLot by remember { mutableStateOf<LotEntity?>(null) }
    var showColorDialog by remember { mutableStateOf(false) }
    var editingColor by remember { mutableStateOf<ConeColorEntity?>(null) }
    var showComboDialog by remember { mutableStateOf(false) }
    var editingCombo by remember { mutableStateOf<ColorCombinationEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    s.libraryTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(color = IndNavy, fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 2
                )
                IndustrialButton(
                    text = s.add,
                    onClick = {
                        when (activeTab) {
                            0 -> { editingProfile = null; showProfileDialog = true }
                            1 -> { editingCount = null; showCountDialog = true }
                            2 -> { editingLot = null; showLotDialog = true }
                            3 -> { editingColor = null; showColorDialog = true }
                        }
                    },
                    style = IndButtonStyle.NAVY,
                    icon = Icons.Default.Add,
                    chamfered = true,
                    height = 48.dp,
                    modifier = Modifier.testTag("library_add_fab")
                )
            }

            IndustrialTabBar(labels = tabs, selectedIndex = activeTab, onSelect = { activeTab = it })

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (activeTab) {
                    0 -> {
                        if (profiles.isEmpty()) item { EmptyLibCard(s.emptyProfilesLib) }
                        items(profiles, key = { it.id }) { p ->
                            IndustrialPanel(accentColor = IndNavy) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ConeTipColorSwatch(colors = p.colors, width = 56.dp, height = 26.dp, cornerRadius = 1.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${p.countLabel} • ${p.lotLabel}", style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                                            Text(p.colorDisplay, style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                                        }
                                        IconButton(onClick = { editingProfile = p; showProfileDialog = true }) { Icon(Icons.Default.Edit, s.edit, tint = IndNavy) }
                                        IconButton(onClick = {
                                            scope.launch {
                                                val refs = getProfileRefs(p.id)
                                                val msg = if (refs > 0) "($refs) ${s.deleteSnapshotWarning}" else "${p.summaryLabel}"
                                                pendingDelete = Triple(s.delete, msg) { onDeleteProfile(p.id) }
                                            }
                                        }) { Icon(Icons.Default.Delete, s.delete, tint = IndRed) }
                                    }
                                    ConeTipColorLegend(colors = p.colors, showSplitPercent = true, showHex = true)
                                }
                            }
                        }
                    }

                    1 -> {
                        if (counts.isEmpty()) item { EmptyLibCard(s.emptyCountsLib) }
                        items(counts, key = { it.id }) { c ->
                            SimpleLibRow(c.label, s.edit, s.delete, { editingCount = c; showCountDialog = true }) {
                                scope.launch {
                                    val refs = getCountRefs(c.label)
                                    val msg = if (refs > 0) "($refs) ${s.deleteSnapshotWarning}" else c.label
                                    pendingDelete = Triple(s.delete, msg) { onDeleteCount(c.id) }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (lots.isEmpty()) item { EmptyLibCard(s.emptyLotsLib) }
                        items(lots, key = { it.id }) { l ->
                            SimpleLibRow(l.label, s.edit, s.delete, { editingLot = l; showLotDialog = true }) {
                                scope.launch {
                                    val refs = getLotRefs(l.label)
                                    val msg = if (refs > 0) "($refs) ${s.deleteSnapshotWarning}" else l.label
                                    pendingDelete = Triple(s.delete, msg) { onDeleteLot(l.id) }
                                }
                            }
                        }
                    }

                    3 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeaderLabel("${s.singleColorsHeader} (${colors.size})", modifier = Modifier.weight(1f))
                                IndustrialButton(
                                    text = s.newComboBtn,
                                    onClick = { editingCombo = null; showComboDialog = true },
                                    style = IndButtonStyle.STEEL,
                                    icon = Icons.Default.Add,
                                    height = 48.dp
                                )
                            }
                        }
                        items(colors, key = { it.id }) { col ->
                            IndustrialPanel(borderColor = IndBorderDark) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(parseHexColor(col.hex), industrialBoxShape(1.dp))
                                            .border(1.dp, IndCharcoal.copy(alpha = 0.55f), industrialBoxShape(1.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(col.name, style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                                        Text("${col.hex} • ${ColorSpec.hexToRgbString(col.hex)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndTextMuted))
                                    }
                                    IconButton(onClick = { editingColor = col; showColorDialog = true }) { Icon(Icons.Default.Edit, s.edit, tint = IndNavy) }
                                    IconButton(onClick = {
                                        pendingDelete = Triple(s.delete, "${col.name} — ${s.deleteSnapshotWarning}") { onDeleteColor(col.id) }
                                    }) { Icon(Icons.Default.Delete, s.delete, tint = IndRed) }
                                }
                            }
                        }
                        if (combinations.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(4.dp))
                                SectionHeaderLabel("${s.savedCombosHeader} (${combinations.size})")
                            }
                            items(combinations, key = { it.id }) { combo ->
                                IndustrialPanel(accentColor = IndNavy) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            ConeTipColorSwatch(colors = combo.colors, width = 62.dp, height = 26.dp, cornerRadius = 1.dp)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(combo.name, style = MaterialTheme.typography.titleSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                                                Text(ColorSpec.splitPercentLabel(combo.colors.size), style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                                            }
                                            IconButton(onClick = { editingCombo = combo; showComboDialog = true }) { Icon(Icons.Default.Edit, s.edit, tint = IndNavy) }
                                            IconButton(onClick = {
                                                pendingDelete = Triple(s.delete, combo.name) { onDeleteCombination(combo.id) }
                                            }) { Icon(Icons.Default.Delete, s.delete, tint = IndRed) }
                                        }
                                        ConeTipColorLegend(colors = combo.colors, showHex = true)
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

    if (showCountDialog) {
        SimpleLabelDialog(
            title = if (editingCount == null) s.addCountTitle else s.editCountTitle,
            label = s.countFieldLabel,
            initialValue = editingCount?.label.orEmpty(),
            saveLabel = s.save,
            cancelLabel = s.cancel,
            onDismiss = { showCountDialog = false },
            onSave = { onSaveCount(it, editingCount?.id); showCountDialog = false }
        )
    }

    if (showLotDialog) {
        SimpleLabelDialog(
            title = if (editingLot == null) s.addLotTitle else s.editLotTitle,
            label = s.lotFieldLabel,
            initialValue = editingLot?.label.orEmpty(),
            saveLabel = s.save,
            cancelLabel = s.cancel,
            onDismiss = { showLotDialog = false },
            onSave = { onSaveLot(it, editingLot?.id); showLotDialog = false }
        )
    }

    if (showColorDialog) {
        ColorPickerDialog(
            title = if (editingColor == null) s.addColorTitle else s.editColorTitle,
            initialName = editingColor?.name.orEmpty(),
            initialHex = editingColor?.hex ?: "#48677F",
            onDismiss = { showColorDialog = false },
            onSave = { name, hex -> onSaveColor(name, hex, editingColor?.id); showColorDialog = false }
        )
    }

    if (showComboDialog) {
        MultiColorBuilderDialog(
            title = if (editingCombo == null) s.createComboTitle else s.editComboTitle,
            availableColors = colors,
            initialName = editingCombo?.name.orEmpty(),
            initialSelected = editingCombo?.colors.orEmpty(),
            onAddCustomColor = { name, hex -> onSaveColor(name, hex, null) },
            onDismiss = { showComboDialog = false },
            onSave = { name, selected -> onSaveCombination(name, selected, editingCombo?.id); showComboDialog = false }
        )
    }

    if (showProfileDialog) {
        ProfileEditorDialog(
            counts = counts,
            lots = lots,
            colors = colors,
            combinations = combinations,
            existing = editingProfile,
            onAddCustomColor = { name, hex -> onSaveColor(name, hex, null) },
            onDismiss = { showProfileDialog = false },
            onSave = { c, l, selected -> onSaveProfile(c, l, selected, editingProfile?.id); showProfileDialog = false }
        )
    }

    pendingDelete?.let { (title, message, action) ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(title, color = IndRed, fontWeight = FontWeight.Bold) },
            text = { Text(message, color = IndCharcoal) },
            confirmButton = { IndustrialButton(s.delete, { action(); pendingDelete = null }, style = IndButtonStyle.RED, height = 48.dp) },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(s.cancel, color = IndTextMuted) } }
        )
    }
}

@Composable
private fun EmptyLibCard(message: String) {
    IndustrialPanel(borderColor = IndBorderDark) {
        Text(message, modifier = Modifier.padding(18.dp), color = IndTextMuted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SimpleLibRow(label: String, editDesc: String, deleteDesc: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    IndustrialPanel(borderColor = IndBorderDark) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, editDesc, tint = IndNavy) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, deleteDesc, tint = IndRed) }
        }
    }
}

@Composable
private fun SimpleLabelDialog(
    title: String,
    label: String,
    initialValue: String,
    saveLabel: String,
    cancelLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = industrialBoxShape(2.dp),
        containerColor = IndIvoryBright,
        title = { Text(title, color = IndNavy, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                shape = industrialBoxShape(2.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = IndNavy, unfocusedBorderColor = IndBorderDark)
            )
        },
        confirmButton = {
            IndustrialButton(saveLabel, { onSave(value.trim()) }, enabled = value.trim().isNotEmpty(), style = IndButtonStyle.NAVY, height = 48.dp)
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(cancelLabel, color = IndTextMuted) } }
    )
}

@Composable
private fun MultiColorBuilderDialog(
    title: String,
    availableColors: List<ConeColorEntity>,
    initialName: String,
    initialSelected: List<ConeColorItem>,
    onAddCustomColor: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, List<ConeColorItem>) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember(initialName) { mutableStateOf(initialName) }
    val selected = remember { mutableStateListOf<ConeColorItem>().apply { addAll(initialSelected) } }
    var showInlinePalette by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = industrialBoxShape(2.dp),
        containerColor = IndIvoryBright,
        title = { Text(title, color = IndNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.comboNameLabel) },
                    placeholder = { Text(s.autoNamedHint) },
                    singleLine = true,
                    shape = industrialBoxShape(2.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                ColorSequenceEditor(
                    selected = selected,
                    availableColors = availableColors,
                    onOpenPalette = { showInlinePalette = true }
                )
            }
        },
        confirmButton = {
            IndustrialButton(s.saveComboBtn, { onSave(name.trim(), selected.toList()) }, enabled = selected.isNotEmpty(), style = IndButtonStyle.NAVY, height = 48.dp)
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = IndTextMuted) } }
    )

    if (showInlinePalette) {
        ColorPickerDialog(
            title = s.addColorTitle,
            onDismiss = { showInlinePalette = false },
            onSave = { colorName, hex ->
                onAddCustomColor(colorName, hex)
                selected.add(ConeColorItem("custom_${System.currentTimeMillis()}", colorName, hex))
                showInlinePalette = false
            }
        )
    }
}

@Composable
private fun ProfileEditorDialog(
    counts: List<CountEntity>,
    lots: List<LotEntity>,
    colors: List<ConeColorEntity>,
    combinations: List<ColorCombinationEntity>,
    existing: ProductionProfileEntity?,
    onAddCustomColor: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String, List<ConeColorItem>) -> Unit
) {
    val s = LocalAppStrings.current
    var countText by remember(existing?.id) { mutableStateOf(existing?.countLabel.orEmpty()) }
    var lotText by remember(existing?.id) { mutableStateOf(existing?.lotLabel.orEmpty()) }
    val selectedColors = remember(existing?.id) { mutableStateListOf<ConeColorItem>().apply { addAll(existing?.colors.orEmpty()) } }
    var showInlinePalette by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = industrialBoxShape(2.dp),
        containerColor = IndIvoryBright,
        title = { Text(if (existing == null) s.newProfileTitle else s.editProfileTitle, color = IndNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it },
                    label = { Text(s.countFieldLabel) },
                    singleLine = true,
                    shape = industrialBoxShape(2.dp),
                    modifier = Modifier.fillMaxWidth().testTag("profile_count_input")
                )
                if (counts.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        counts.forEach { c ->
                            Surface(
                                onClick = { countText = c.label },
                                color = if (countText == c.label) IndSteelTint else IndIvory,
                                shape = industrialBoxShape(2.dp),
                                border = BorderStroke(1.dp, if (countText == c.label) IndNavy else IndBorderDark)
                            ) { Text(c.label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = IndCharcoal, fontSize = 12.sp) }
                        }
                    }
                }
                OutlinedTextField(
                    value = lotText,
                    onValueChange = { lotText = it },
                    label = { Text(s.lotFieldLabel) },
                    singleLine = true,
                    shape = industrialBoxShape(2.dp),
                    modifier = Modifier.fillMaxWidth().testTag("profile_lot_input")
                )
                if (lots.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        lots.forEach { l ->
                            Surface(
                                onClick = { lotText = l.label },
                                color = if (lotText == l.label) IndSteelTint else IndIvory,
                                shape = industrialBoxShape(2.dp),
                                border = BorderStroke(1.dp, if (lotText == l.label) IndNavy else IndBorderDark)
                            ) { Text(l.label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = IndCharcoal, fontSize = 12.sp) }
                        }
                    }
                }
                if (combinations.isNotEmpty()) {
                    Text(s.quickApplyCombo, style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        combinations.forEach { combo ->
                            Surface(
                                onClick = { selectedColors.clear(); selectedColors.addAll(combo.colors) },
                                color = IndIvory,
                                shape = industrialBoxShape(2.dp),
                                border = BorderStroke(1.dp, IndBorderDark)
                            ) {
                                Row(modifier = Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ConeTipColorSwatch(colors = combo.colors, width = 32.dp, height = 14.dp, cornerRadius = 1.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(combo.name, fontSize = 11.sp, color = IndCharcoal)
                                }
                            }
                        }
                    }
                }
                ColorSequenceEditor(
                    selected = selectedColors,
                    availableColors = colors,
                    onOpenPalette = { showInlinePalette = true }
                )
            }
        },
        confirmButton = {
            IndustrialButton(
                text = s.saveProfileBtn,
                onClick = { onSave(countText.trim(), lotText.trim(), selectedColors.toList()) },
                enabled = countText.trim().isNotEmpty() && lotText.trim().isNotEmpty() && selectedColors.isNotEmpty(),
                style = IndButtonStyle.NAVY,
                height = 48.dp,
                modifier = Modifier.testTag("save_profile_button")
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = IndTextMuted) } }
    )

    if (showInlinePalette) {
        ColorPickerDialog(
            title = s.addColorTitle,
            onDismiss = { showInlinePalette = false },
            onSave = { name, hex ->
                onAddCustomColor(name, hex)
                selectedColors.add(ConeColorItem("custom_${System.currentTimeMillis()}", name, hex))
                showInlinePalette = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSequenceEditor(
    selected: MutableList<ConeColorItem>,
    availableColors: List<ConeColorEntity>,
    onOpenPalette: (() -> Unit)? = null
) {
    val s = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(s.colorSeqHeader, style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ConeTipColorSwatch(colors = selected, width = 92.dp, height = 30.dp, cornerRadius = 1.dp)
            Text(
                if (selected.isEmpty()) s.noneSelected else "${selected.size} • ${ColorSpec.splitPercentLabel(selected.size)}",
                style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f)
            )
        }
        if (onOpenPalette != null) {
            IndustrialButton(
                text = if (s.isBangla) "কালার প্যালেট থেকে নতুন রঙ" else "Pick Any Color from Palette",
                onClick = onOpenPalette,
                style = IndButtonStyle.STEEL,
                icon = Icons.Default.Add,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth().testTag("profile_open_palette_button")
            )
        }
        if (selected.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                selected.forEachIndexed { idx, item ->
                    Surface(color = IndIvory, shape = industrialBoxShape(1.dp), border = BorderStroke(1.dp, IndBorderDark)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(16.dp).background(parseHexColor(item.hex), industrialBoxShape(1.dp)).border(0.6.dp, Color.Gray, industrialBoxShape(1.dp)))
                            Spacer(Modifier.width(8.dp))
                            Text("${idx + 1}. ${item.name}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal))
                            IconButton(
                                onClick = { if (idx > 0) { val t = selected[idx - 1]; selected[idx - 1] = selected[idx]; selected[idx] = t } },
                                enabled = idx > 0
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(18.dp)) }
                            IconButton(
                                onClick = { if (idx < selected.lastIndex) { val t = selected[idx + 1]; selected[idx + 1] = selected[idx]; selected[idx] = t } },
                                enabled = idx < selected.lastIndex
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { selected.removeAt(idx) }) { Icon(Icons.Default.Close, s.delete, tint = IndRed, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            availableColors.forEach { col ->
                Surface(
                    shape = industrialBoxShape(2.dp),
                    color = IndIvoryBright,
                    border = BorderStroke(1.dp, IndBorderDark),
                    modifier = Modifier.clickable { selected.add(ConeColorItem(col.id, col.name, col.hex)) }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(13.dp).background(parseHexColor(col.hex), industrialBoxShape(1.dp)).border(0.6.dp, Color.Gray, industrialBoxShape(1.dp)))
                        Spacer(Modifier.width(5.dp))
                        Text(col.name, fontSize = 11.5.sp, color = IndCharcoal)
                    }
                }
            }
        }
    }
}
