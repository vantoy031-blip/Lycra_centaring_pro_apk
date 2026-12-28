package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SessionWithProblems
import com.example.data.preferences.UserSettings
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.KeyDensity
import com.example.domain.LocalAppStrings
import com.example.domain.SpindleSpec
import com.example.ui.LastActionUndo
import com.example.ui.components.CenterMachineDivider
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.MechanicalSpindleKey
import com.example.ui.components.industrialBoxShape
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndGreenTint
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndIvoryDark
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndRedTint
import com.example.ui.theme.IndSilverGrey
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted
import com.example.ui.util.ExternalActions
import com.example.ui.util.ExternalActions.findActivity

@Composable
fun InspectionScreen(
    data: SessionWithProblems?,
    settings: UserSettings,
    lastUndo: LastActionUndo?,
    onBack: () -> Unit,
    onMarkSpindle: (Int) -> Unit,
    onClearSpindle: (Int) -> Unit,
    onUndo: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onOpenReport: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onChangeDensity: (KeyDensity) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var landscapeLocked by remember(settings.autoLandscape) { mutableStateOf(settings.autoLandscape) }
    var pendingClearSpindle by remember { mutableStateOf<Int?>(null) }
    var densityMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(landscapeLocked) {
        ExternalActions.setLandscapePreferred(activity, landscapeLocked)
    }
    DisposableEffect(Unit) {
        onDispose {
            ExternalActions.setLandscapePreferred(activity, false)
        }
    }

    BackHandler(onBack = onBack)

    if (data == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IndIvory)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.machineNotFound, color = IndCharcoal)
                Spacer(modifier = Modifier.height(12.dp))
                IndustrialButton(
                    text = s.back,
                    onClick = onBack,
                    style = IndButtonStyle.NAVY,
                    chamfered = true
                )
            }
        }
        return
    }

    val session = data.session
    val problemSet = remember(data.problemSpindles) { data.problemSet }
    val sideAProbCount = remember(data.problemSpindles) { data.sideAProblems.size }
    val sideBProbCount = remember(data.problemSpindles) { data.sideBProblems.size }
    val totalProblems = problemSet.size
    val normalCount = SpindleSpec.TOTAL_SPINDLES - totalProblems
    val isCompleted = InspectionStatus.fromStored(session.status) == InspectionStatus.COMPLETED

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IndIvoryDark)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isPortrait = maxHeight > maxWidth
        val isCompactWidth = maxWidth < 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Classic Industrial Deep Navy Top Control Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IndNavy)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("inspect_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = s.back,
                            tint = IndIvoryBright
                        )
                    }

                    // Machine Number + Auto Timestamp (Read-only)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "M/C #${session.machineNumber}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = BarlowCondensedFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IndIvoryBright,
                                    fontSize = if (isCompactWidth) 19.sp else 21.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isCompleted) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = s.completed,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = IndIvoryBright,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier
                                        .background(IndGreen, industrialBoxShape(1.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "${DateTimeUtil.formatDate(session.startTimeMs)} • ${DateTimeUtil.formatTime(session.startTimeMs)} • ${DateTimeUtil.formatTime(session.updatedAtMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = IbmPlexMonoFamily,
                                color = IndSilverGrey,
                                fontSize = 9.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (lastUndo != null && lastUndo.sessionId == session.id) {
                        IconButton(
                            onClick = onUndo,
                            modifier = Modifier.testTag("inspect_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = s.undo,
                                tint = IndAmber
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { densityMenuOpen = true },
                            modifier = Modifier.testTag("inspect_density_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = s.keyDensityTitle,
                                tint = IndSilverGrey
                            )
                        }
                        DropdownMenu(
                            expanded = densityMenuOpen,
                            onDismissRequest = { densityMenuOpen = false }
                        ) {
                            KeyDensity.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (settings.keyDensity == preset) "✓ ${preset.label}" else preset.label
                                        )
                                    },
                                    onClick = {
                                        onChangeDensity(preset)
                                        densityMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onToggleSound(!settings.soundEnabled) },
                        modifier = Modifier.testTag("inspect_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = s.soundSettingTitle,
                            tint = if (settings.soundEnabled) IndAmber else IndSilverGrey.copy(alpha = 0.55f)
                        )
                    }

                    IconButton(
                        onClick = { landscapeLocked = !landscapeLocked },
                        modifier = Modifier.testTag("inspect_rotate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = s.autoLandscapeTitle,
                            tint = if (landscapeLocked) IndAmber else IndSilverGrey.copy(alpha = 0.55f)
                        )
                    }

                    IconButton(
                        onClick = { onToggleComplete(!isCompleted) },
                        modifier = Modifier.testTag("inspect_complete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = if (isCompleted) s.reopen else s.markDoneBtn,
                            tint = if (isCompleted) Color(0xFF56C995) else IndSilverGrey
                        )
                    }

                    IconButton(
                        onClick = onOpenReport,
                        modifier = Modifier.testTag("inspect_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = s.viewReport,
                            tint = IndIvoryBright
                        )
                    }
                }

                // Always-visible Live Counters Strip (rectangular brass-trimmed mechanical readouts)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndNavyDeep)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveStatChip(s.totalSpindlesLabel, "${SpindleSpec.TOTAL_SPINDLES}", IndIvoryBright)
                    LiveStatChip("A", "${SpindleSpec.SIDE_A_TOTAL}", IndSilverGrey)
                    LiveStatChip("B", "${SpindleSpec.SIDE_B_TOTAL}", IndSilverGrey)
                    LiveStatChip(
                        s.problemLabel,
                        "$totalProblems",
                        if (totalProblems > 0) Color(0xFFFF8F8F) else Color(0xFF6FE2AB),
                        alert = totalProblems > 0
                    )
                    LiveStatChip(s.normalLabel, "$normalCount", Color(0xFF6FE2AB))
                    LiveStatChip("A-P", "$sideAProbCount", if (sideAProbCount > 0) Color(0xFFFF8F8F) else IndSilverGrey)
                    LiveStatChip("B-P", "$sideBProbCount", if (sideBProbCount > 0) Color(0xFFFF8F8F) else IndSilverGrey)
                }

                if (isPortrait) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(IndAmber)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = null,
                            tint = IndNavyDeep,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.rotateHint,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = IndNavyDeep,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(IndAmber)
                    )
                }
            }

            // Symmetric Side Headers aligned with Center Machine Rail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IndSteelTint)
                    .height(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.sideALabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = IndNavy,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        )
                    )
                    Text(
                        text = "$sideAProbCount ${s.problemLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (sideAProbCount > 0) IndRed else IndGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .background(IndCharcoal)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.sideBLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = IndNavy,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        )
                    )
                    Text(
                        text = "$sideBProbCount ${s.problemLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (sideBProbCount > 0) IndRed else IndGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(IndBorderDark)
            )

            // Main Split 528-Spindle Workspace (262 left | center steel divider | 266 right)
            val currentProblemSet by androidx.compose.runtime.rememberUpdatedState(problemSet)
            val currentConfirmClear by androidx.compose.runtime.rememberUpdatedState(settings.confirmBeforeClear)
            val currentOnClear by androidx.compose.runtime.rememberUpdatedState(onClearSpindle)
            val currentOnMark by androidx.compose.runtime.rememberUpdatedState(onMarkSpindle)
            val stableSpindleTap = remember {
                { num: Int ->
                    if (currentProblemSet.contains(num)) {
                        if (currentConfirmClear) {
                            pendingClearSpindle = num
                        } else {
                            currentOnClear(num)
                        }
                    } else {
                        currentOnMark(num)
                    }
                }
            }
            val perfTier = com.example.performance.LocalPerformanceTier.current

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    SpindleSideGrid(
                        spindles = SpindleSpec.SIDE_A_SPINDLES,
                        problemSet = problemSet,
                        density = settings.keyDensity,
                        onSpindleTap = stableSpindleTap,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("side_a_grid")
                    )

                    CenterMachineDivider()

                    SpindleSideGrid(
                        spindles = SpindleSpec.SIDE_B_SPINDLES,
                        problemSet = problemSet,
                        density = settings.keyDensity,
                        onSpindleTap = stableSpindleTap,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("side_b_grid")
                    )
                }

                // Rectangular Mechanical Quick Undo Banner (zero pill rounding)
                androidx.compose.animation.AnimatedVisibility(
                    visible = lastUndo != null && lastUndo.sessionId == session.id,
                    enter = if (perfTier == com.example.performance.EffectivePerformanceTier.POWER_SAVING) {
                        androidx.compose.animation.EnterTransition.None
                    } else {
                        slideInVertically { it } + fadeIn()
                    },
                    exit = if (perfTier == com.example.performance.EffectivePerformanceTier.POWER_SAVING) {
                        androidx.compose.animation.ExitTransition.None
                    } else {
                        slideOutVertically { it } + fadeOut()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    lastUndo?.let { undo ->
                        Surface(
                            color = IndNavyDeep,
                            shape = industrialBoxShape(2.dp),
                            border = BorderStroke(
                                1.5.dp,
                                if (undo.wasAdded) IndRed else IndGreen
                            ),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${undo.spindleNumber} (${SpindleSpec.sideFor(undo.spindleNumber)}) — ${if (undo.wasAdded) s.problemLabel else s.normalLabel}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = IbmPlexMonoFamily,
                                        color = IndIvoryBright,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                IndustrialButton(
                                    text = s.undo,
                                    onClick = onUndo,
                                    style = IndButtonStyle.AMBER,
                                    height = 48.dp,
                                    modifier = Modifier.testTag("undo_pill_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingClearSpindle?.let { num ->
        AlertDialog(
            onDismissRequest = { pendingClearSpindle = null },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text("${s.confirmClearTitle} (#$num)", color = IndNavy, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "${s.confirmClearBody} (#$num • ${SpindleSpec.sideFor(num)})",
                    color = IndCharcoal
                )
            },
            confirmButton = {
                IndustrialButton(
                    text = s.clear,
                    onClick = {
                        onClearSpindle(num)
                        pendingClearSpindle = null
                    },
                    style = IndButtonStyle.RED,
                    height = 48.dp
                )
            },
            dismissButton = {
                IndustrialButton(
                    text = s.cancel,
                    onClick = { pendingClearSpindle = null },
                    style = IndButtonStyle.IVORY,
                    height = 48.dp
                )
            }
        )
    }
}

@Composable
private fun SpindleSideGrid(
    spindles: List<Int>,
    problemSet: Set<Int>,
    density: KeyDensity,
    onSpindleTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.background(IndIvoryDark)
    ) {
        val horizontalPadding = 5.dp
        val gap = 3.dp
        val availableWidth = (maxWidth - horizontalPadding * 2).coerceAtLeast(100.dp)
        val targetMinWidth = density.minKeyWidthDp.dp
        val columns = ((availableWidth + gap) / (targetMinWidth + gap))
            .toInt()
            .coerceIn(3, 12)

        val cellWidth = (availableWidth - gap * (columns - 1)) / columns
        val keyHeight = density.keyHeightDp.dp
        val fontSize = remember(cellWidth) {
            when {
                cellWidth < 38.dp -> 10.sp
                cellWidth < 46.dp -> 11.5.sp
                cellWidth < 56.dp -> 12.5.sp
                else -> 13.5.sp
            }
        }
        val contentPadding = remember {
            PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 5.dp,
                bottom = 68.dp
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            items(
                items = spindles,
                key = { it },
                contentType = { "spindle_key" }
            ) { spindleNumber ->
                val isProblem = problemSet.contains(spindleNumber)
                val onKeyClick = remember(spindleNumber, onSpindleTap) { { onSpindleTap(spindleNumber) } }
                MechanicalSpindleKey(
                    spindleNumber = spindleNumber,
                    isProblem = isProblem,
                    height = keyHeight,
                    fontSize = fontSize,
                    onClick = onKeyClick
                )
            }
        }
    }
}

@Composable
private fun LiveStatChip(
    label: String,
    value: String,
    valueColor: Color,
    alert: Boolean = false
) {
    Row(
        modifier = Modifier
            .background(
                if (alert) IndRed.copy(alpha = 0.25f) else IndNavy,
                industrialBoxShape(1.dp)
            )
            .border(
                width = 1.dp,
                color = if (alert) IndRed else IndAmberDark.copy(alpha = 0.5f),
                shape = industrialBoxShape(1.dp)
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = IndSilverGrey,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = IbmPlexMonoFamily,
                color = valueColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
