package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.OperationLogEntity
import com.example.data.local.ProductionEntryEntity
import com.example.data.local.ProductionProfileEntity
import com.example.domain.ConeBagMath
import com.example.domain.DateTimeUtil
import com.example.domain.LocalAppStrings
import com.example.ui.components.ConeTipColorLegend
import com.example.ui.components.ConeTipColorSwatch
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.industrialBoxShape
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberTint
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndGreenTint
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted

@Composable
fun ConeToBagScreen(
    profiles: List<ProductionProfileEntity>,
    entries: List<ProductionEntryEntity>,
    selectedProfileId: String?,
    coneInput: String,
    entryNotes: String,
    nextUndoOp: OperationLogEntity?,
    nextRedoOp: OperationLogEntity?,
    onSelectProfile: (String) -> Unit,
    onConeInputChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSaveEntry: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenLibrary: (tab: Int) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val activeProfile = remember(profiles, selectedProfileId) {
        profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
    }
    val parsedCones = remember(coneInput) { ConeBagMath.parseWholeCones(coneInput) }
    val liveBreakdown = remember(parsedCones) { ConeBagMath.calculate(parsedCones ?: 0) }
    val recentEntries = remember(entries) { entries.take(5) }
    val todayKey = remember { DateTimeUtil.toDateKey(System.currentTimeMillis()) }
    val todayCones = remember(entries, todayKey) {
        entries.filter { it.entryDate == todayKey }.sumOf { it.totalCones.toLong() }
    }
    val (todayBags, todayRem) = remember(todayCones) { ConeBagMath.calculateLong(todayCones) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Square Undo / Redo Buttons
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Calculate, null, tint = IndNavy, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.coneScreenTitle, style = MaterialTheme.typography.headlineMedium.copy(color = IndNavy, fontWeight = FontWeight.Bold))
                    Text(s.coneRuleCaption, style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                }
                IconButton(onClick = onUndo, enabled = nextUndoOp != null, modifier = Modifier.testTag("prod_undo_button")) {
                    Icon(Icons.AutoMirrored.Filled.Undo, s.undo, tint = if (nextUndoOp != null) IndNavy else IndTextMuted.copy(alpha = 0.4f))
                }
                IconButton(onClick = onRedo, enabled = nextRedoOp != null, modifier = Modifier.testTag("prod_redo_button")) {
                    Icon(Icons.AutoMirrored.Filled.Redo, s.redo, tint = if (nextRedoOp != null) IndNavy else IndTextMuted.copy(alpha = 0.4f))
                }
            }

            // Today's combined total banner
            IndustrialPanel(accentColor = IndGreen, backgroundColor = IndGreenTint, borderColor = IndGreen.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.todayCombinedLabel, style = MaterialTheme.typography.labelSmall.copy(color = IndGreen, fontWeight = FontWeight.Bold))
                        Text(
                            "$todayCones ${s.conesUnit}  →  $todayBags ${s.bagsUnit} + $todayRem",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = IbmPlexMonoFamily,
                                color = IndCharcoal,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    IndustrialButton(
                        text = s.navHistoryShort,
                        onClick = onOpenHistory,
                        style = IndButtonStyle.GREEN,
                        icon = Icons.Default.History,
                        height = 48.dp
                    )
                }
            }

            // 1. Profile Selector
            IndustrialPanel(accentColor = IndNavy) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderLabel(s.step1Profile, modifier = Modifier.weight(1f))
                        IndustrialButton(
                            text = s.manage,
                            onClick = { onOpenLibrary(0) },
                            style = IndButtonStyle.IVORY,
                            icon = Icons.Default.Add,
                            height = 48.dp,
                            modifier = Modifier.testTag("manage_profiles_button")
                        )
                    }

                    if (profiles.isEmpty()) {
                        IndustrialPanel(backgroundColor = IndSteelTint, borderColor = IndNavy.copy(alpha = 0.35f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(s.noProfilesTitle, style = MaterialTheme.typography.titleMedium.copy(color = IndNavy))
                                Text(s.noProfilesBody, style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal))
                                IndustrialButton(
                                    text = s.createFirstProfileBtn,
                                    onClick = { onOpenLibrary(0) },
                                    style = IndButtonStyle.NAVY,
                                    icon = Icons.Default.Add,
                                    chamfered = true,
                                    modifier = Modifier.fillMaxWidth().testTag("create_first_profile_button")
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            profiles.forEach { profile ->
                                val isSelected = activeProfile?.id == profile.id
                                Surface(
                                    onClick = { onSelectProfile(profile.id) },
                                    color = if (isSelected) IndSteelTint else IndIvory,
                                    shape = industrialBoxShape(2.dp),
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) IndNavy else IndBorderDark),
                                    modifier = Modifier
                                        .widthIn(min = 148.dp, max = 220.dp)
                                        .testTag("profile_chip_${profile.countLabel}_${profile.lotLabel}")
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            ConeTipColorSwatch(colors = profile.colors, width = 46.dp, height = 18.dp, cornerRadius = 1.dp)
                                            Spacer(Modifier.weight(1f))
                                            if (isSelected) {
                                                Icon(Icons.Default.Check, null, tint = IndNavy, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            "${profile.countLabel} • ${profile.lotLabel}",
                                            style = MaterialTheme.typography.titleSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            profile.colorDisplay,
                                            style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        activeProfile?.let { ConeTipColorLegend(colors = it.colors, showSplitPercent = true) }
                    }
                }
            }

            // 2. Cone Entry & Live Calculation
            IndustrialPanel(accentColor = IndAmberDark) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderLabel(s.step2Cones)

                    OutlinedTextField(
                        value = coneInput,
                        onValueChange = onConeInputChange,
                        label = { Text(s.totalConesInputLabel) },
                        placeholder = { Text(s.conesInputPlaceholder, color = IndTextMuted) },
                        singleLine = true,
                        shape = industrialBoxShape(2.dp),
                        modifier = Modifier.fillMaxWidth().testTag("cone_quantity_input"),
                        textStyle = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = IbmPlexMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = IndCharcoal
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (activeProfile != null && parsedCones != null) onSaveEntry() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndNavy,
                            unfocusedBorderColor = IndBorderDark,
                            focusedLabelColor = IndNavy,
                            focusedContainerColor = IndIvory,
                            unfocusedContainerColor = IndIvory
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(24, 48, 72, 96, 120, 240).forEach { quick ->
                            IndustrialButton(
                                text = "+$quick",
                                onClick = {
                                    val next = ((parsedCones ?: 0) + quick).coerceAtMost(999_999)
                                    onConeInputChange(next.toString())
                                },
                                style = IndButtonStyle.IVORY,
                                height = 48.dp
                            )
                        }
                        if (coneInput.isNotEmpty()) {
                            IndustrialButton(
                                text = s.clear,
                                onClick = { onConeInputChange("") },
                                style = IndButtonStyle.AMBER,
                                height = 48.dp
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveIndCalcBox(s.kpiTotalCones, "${liveBreakdown.totalCones}", s.kpiWholeConesSub, IndIvory, IndCharcoal, Modifier.weight(1f))
                        LiveIndCalcBox(s.kpiCompleteBags, "${liveBreakdown.completeBags}", s.kpiBagsSub, IndSteelTint, IndNavy, Modifier.weight(1f))
                        LiveIndCalcBox(s.kpiRemaining, "${liveBreakdown.remainingCones}", s.kpiRemainingSub, IndAmberTint, IndAmberDark, Modifier.weight(1f))
                    }

                    OutlinedTextField(
                        value = entryNotes,
                        onValueChange = onNotesChange,
                        label = { Text(s.optionalNoteLabel) },
                        singleLine = true,
                        shape = industrialBoxShape(2.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndNavy,
                            unfocusedBorderColor = IndBorderDark,
                            focusedContainerColor = IndIvory,
                            unfocusedContainerColor = IndIvory
                        )
                    )

                    IndustrialButton(
                        text = s.saveProductionBtn,
                        onClick = onSaveEntry,
                        enabled = activeProfile != null && parsedCones != null,
                        style = IndButtonStyle.NAVY,
                        icon = Icons.Default.Save,
                        chamfered = true,
                        height = 54.dp,
                        modifier = Modifier.fillMaxWidth().testTag("save_production_button")
                    )
                    Text(s.keepProfileTip, style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                }
            }

            if (recentEntries.isNotEmpty()) {
                SectionHeaderLabel(s.latestEntriesHeader)
                recentEntries.forEach { entry ->
                    IndustrialPanel(backgroundColor = IndIvoryBright, borderColor = IndBorderDark) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ConeTipColorSwatch(colors = entry.colors, width = 44.dp, height = 24.dp, cornerRadius = 1.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.countSnapshot} • ${entry.lotSnapshot}", style = MaterialTheme.typography.titleSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                                Text("${entry.colorDisplay} • ${DateTimeUtil.formatTime(entry.entryTimeMs)}", style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${entry.totalCones} ${s.conesUnit}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMonoFamily, color = IndCharcoal, fontWeight = FontWeight.Bold))
                                Text("${entry.completeBags} ${s.bagsUnit} + ${entry.remainingCones}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndNavy, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LiveIndCalcBox(
    label: String,
    value: String,
    sub: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    IndustrialPanel(accentColor = fg, backgroundColor = bg, borderColor = fg.copy(alpha = 0.4f), modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.headlineLarge.copy(fontFamily = IbmPlexMonoFamily, color = fg, fontWeight = FontWeight.Bold, fontSize = 26.sp), maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted, fontSize = 9.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
