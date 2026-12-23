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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SessionWithProblems
import com.example.data.preferences.UserSettings
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.KeyDensity
import com.example.domain.SpindleSpec
import com.example.ui.LastActionUndo
import com.example.ui.components.CenterMachineDivider
import com.example.ui.components.MechanicalSpindleKey
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicBlueTint
import com.example.ui.theme.ClassicCanvas
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicKeybed
import com.example.ui.theme.ClassicMuted
import com.example.ui.theme.ClassicSlate
import com.example.ui.theme.ClassicSurface
import com.example.ui.theme.ClassicSurfaceAlt
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalCrimsonContainer
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldContainer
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
                .background(ClassicCanvas)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Inspection session not found", color = ClassicInk)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back to Home") }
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
            .background(ClassicKeybed)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isPortrait = maxHeight > maxWidth
        val isCompactWidth = maxWidth < 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Fresh Clean Classic Top Header Bar
            Surface(
                color = ClassicSurface,
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                contentDescription = "Exit inspection",
                                tint = ClassicInk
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
                                        color = ClassicBlue,
                                        fontSize = if (isCompactWidth) 19.sp else 21.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isCompleted) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "DONE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = SignalEmerald,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier
                                            .background(SignalEmeraldContainer, RoundedCornerShape(3.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${DateTimeUtil.formatDate(session.startTimeMs)} • Start ${DateTimeUtil.formatTime(session.startTimeMs)} • Upd ${DateTimeUtil.formatTime(session.updatedAtMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = ClassicSlate,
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
                                    contentDescription = "Undo last spindle tap",
                                    tint = SignalAmber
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
                                    contentDescription = "Change key size density",
                                    tint = ClassicSlate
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
                                                text = if (settings.keyDensity == preset) "✓ ${preset.label} Keys" else preset.label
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
                                contentDescription = if (settings.soundEnabled) "Mute click sound" else "Enable click sound",
                                tint = if (settings.soundEnabled) ClassicBlue else ClassicMuted
                            )
                        }

                        IconButton(
                            onClick = { landscapeLocked = !landscapeLocked },
                            modifier = Modifier.testTag("inspect_rotate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ScreenRotation,
                                contentDescription = "Toggle landscape lock",
                                tint = if (landscapeLocked) ClassicBlue else ClassicMuted
                            )
                        }

                        IconButton(
                            onClick = { onToggleComplete(!isCompleted) },
                            modifier = Modifier.testTag("inspect_complete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = if (isCompleted) "Reopen inspection" else "Mark completed",
                                tint = if (isCompleted) SignalEmerald else ClassicSlate
                            )
                        }

                        IconButton(
                            onClick = onOpenReport,
                            modifier = Modifier.testTag("inspect_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Assessment,
                                contentDescription = "Open report and generate image",
                                tint = ClassicBlue
                            )
                        }
                    }

                    // Always-visible Live Inspection Counters strip (never clipped on compact screens)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveStatChip("TOT", "${SpindleSpec.TOTAL_SPINDLES}", ClassicInk)
                        LiveStatChip("A", "${SpindleSpec.SIDE_A_TOTAL}", ClassicSlate)
                        LiveStatChip("B", "${SpindleSpec.SIDE_B_TOTAL}", ClassicSlate)
                        LiveStatChip(
                            "PROB",
                            "$totalProblems",
                            if (totalProblems > 0) SignalCrimson else SignalEmerald,
                            highlight = totalProblems > 0
                        )
                        LiveStatChip("NORM", "$normalCount", SignalEmerald)
                        LiveStatChip("A-P", "$sideAProbCount", if (sideAProbCount > 0) SignalCrimson else ClassicSlate)
                        LiveStatChip("B-P", "$sideBProbCount", if (sideBProbCount > 0) SignalCrimson else ClassicSlate)
                    }

                    if (isPortrait) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SignalAmberContainer)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ScreenRotation,
                                contentDescription = null,
                                tint = SignalAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.rotate_hint),
                                style = MaterialTheme.typography.labelSmall.copy(color = SignalAmber),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ClassicHairline)
                    )
                }
            }

            // Symmetric Side Headers aligned with Center Machine Rail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClassicBlueTint)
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
                        text = "SIDE A  (1 – 264)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ClassicBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Text(
                        text = "$sideAProbCount PROB",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (sideAProbCount > 0) SignalCrimson else SignalEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .background(ClassicHairline)
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SIDE B  (265 – 528)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ClassicBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Text(
                        text = "$sideBProbCount PROB",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (sideBProbCount > 0) SignalCrimson else SignalEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ClassicHairline)
            )

            // Main Split 528-Spindle Workspace (264 left | divider | 264 right)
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
                        onSpindleTap = { num ->
                            if (problemSet.contains(num)) {
                                if (settings.confirmBeforeClear) {
                                    pendingClearSpindle = num
                                } else {
                                    onClearSpindle(num)
                                }
                            } else {
                                onMarkSpindle(num)
                            }
                        },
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
                        onSpindleTap = { num ->
                            if (problemSet.contains(num)) {
                                if (settings.confirmBeforeClear) {
                                    pendingClearSpindle = num
                                } else {
                                    onClearSpindle(num)
                                }
                            } else {
                                onMarkSpindle(num)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("side_b_grid")
                    )
                }

                // Classic Floating Quick Undo Pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = lastUndo != null && lastUndo.sessionId == session.id,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    lastUndo?.let { undo ->
                        Surface(
                            color = ClassicInk,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (undo.wasAdded) SignalCrimson else SignalEmerald
                            ),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (undo.wasAdded) {
                                        "Recorded #${undo.spindleNumber} (Side ${SpindleSpec.sideFor(undo.spindleNumber)})"
                                    } else {
                                        "Cleared #${undo.spindleNumber}"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = onUndo,
                                    modifier = Modifier.testTag("undo_pill_button")
                                ) {
                                    Text(
                                        text = "UNDO",
                                        color = Color(0xFFFCD34D),
                                        fontFamily = IbmPlexMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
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
            containerColor = ClassicSurface,
            title = { Text("Clear Spindle #$num?", color = ClassicInk) },
            text = {
                Text(
                    text = "Remove problem status for Side ${SpindleSpec.sideFor(num)} spindle #$num? This change saves immediately.",
                    color = ClassicSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearSpindle(num)
                        pendingClearSpindle = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalCrimson)
                ) {
                    Text("Remove Problem", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearSpindle = null }) {
                    Text("Keep Red", color = ClassicSlate)
                }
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
        modifier = modifier.background(ClassicKeybed)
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
        val fontSize = when {
            cellWidth < 38.dp -> 10.sp
            cellWidth < 46.dp -> 11.5.sp
            cellWidth < 56.dp -> 12.5.sp
            else -> 13.5.sp
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 5.dp,
                bottom = 60.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            items(
                items = spindles,
                key = { it }
            ) { spindleNumber ->
                MechanicalSpindleKey(
                    spindleNumber = spindleNumber,
                    isProblem = problemSet.contains(spindleNumber),
                    height = keyHeight,
                    fontSize = fontSize,
                    onClick = { onSpindleTap(spindleNumber) }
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
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (highlight) SignalCrimsonContainer else ClassicSurfaceAlt)
            .border(
                width = 1.dp,
                color = if (highlight) SignalCrimson.copy(alpha = 0.5f) else ClassicHairline,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = ClassicSlate,
                fontSize = 9.sp,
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
