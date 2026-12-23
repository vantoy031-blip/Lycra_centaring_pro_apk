package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SessionWithProblems
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.SpindleSpec
import com.example.ui.AppScreen
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicBlueTint
import com.example.ui.theme.ClassicCanvas
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicMuted
import com.example.ui.theme.ClassicSlate
import com.example.ui.theme.ClassicSurface
import com.example.ui.theme.ClassicSurfaceAlt
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald

@Composable
fun HomeScreen(
    machineInput: String,
    sessions: List<SessionWithProblems>,
    onMachineInputChange: (String) -> Unit,
    onStartInspection: (String) -> Unit,
    onResumeSession: (String) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val distinctMachines = remember(sessions) {
        sessions.map { it.session.machineNumber }.distinct()
    }
    val activeSession = remember(sessions) {
        sessions.firstOrNull {
            InspectionStatus.fromStored(it.session.status) == InspectionStatus.IN_PROGRESS
        }
    }
    val totalProblemsRecorded = remember(sessions) {
        sessions.sumOf { it.problemCount }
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
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Classic Clean Framed Hero Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, ClassicHairline, RoundedCornerShape(12.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ring_machine_hero),
                    contentDescription = "Lycra ring spinning machine frame",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ClassicInk.copy(alpha = 0.25f),
                                    ClassicInk.copy(alpha = 0.84f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "528 SPINDLES  •  SIDE A 1–264  |  SIDE B 265–528",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ClassicBlue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.app_title_upper),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 1.2.sp
                        )
                    )
                    Text(
                        text = "One-Touch Ring Machine Centering Inspection",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    )
                }
            }

            // Start New Inspection Card
            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PrecisionManufacturing,
                            contentDescription = null,
                            tint = ClassicBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SectionHeaderLabel("Start New Inspection")
                    }

                    OutlinedTextField(
                        value = machineInput,
                        onValueChange = onMachineInputChange,
                        label = { Text("ENTER MACHINE NUMBER") },
                        placeholder = { Text("e.g. 01, 14, RM-22", color = ClassicMuted) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("machine_number_input"),
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = IbmPlexMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = ClassicInk
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = { onStartInspection(machineInput) }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ClassicBlue,
                            unfocusedBorderColor = ClassicHairline,
                            focusedLabelColor = ClassicBlue,
                            unfocusedLabelColor = ClassicSlate,
                            cursorColor = ClassicBlue,
                            focusedContainerColor = ClassicCanvas,
                            unfocusedContainerColor = ClassicCanvas
                        )
                    )

                    if (distinctMachines.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent:",
                                style = MaterialTheme.typography.labelSmall.copy(color = ClassicMuted)
                            )
                            distinctMachines.take(8).forEach { mc ->
                                Surface(
                                    onClick = { onMachineInputChange(mc) },
                                    shape = RoundedCornerShape(5.dp),
                                    color = ClassicBlueTint,
                                    border = BorderStroke(1.dp, ClassicBlue.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .testTag("recent_machine_chip_$mc")
                                        .padding(vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#$mc",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = ClassicBlue,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onStartInspection(machineInput) },
                        enabled = machineInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_inspection_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClassicBlue,
                            contentColor = Color.White,
                            disabledContainerColor = ClassicSurfaceAlt,
                            disabledContentColor = ClassicMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "START CENTERING CHECK",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = BarlowCondensedFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        )
                    }
                }
            }

            // Resume Active Inspection Banner
            activeSession?.let { active ->
                Surface(
                    onClick = { onResumeSession(active.session.id) },
                    color = SignalAmberContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_active_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "M/C #${active.session.machineNumber}",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = BarlowCondensedFamily,
                                        color = ClassicInk
                                    )
                                )
                                StatusBadge(InspectionStatus.IN_PROGRESS)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Updated ${DateTimeUtil.formatDateTime(active.session.updatedAtMs)}  •  ${active.problemCount} Problem(s)",
                                style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Resume inspection",
                            tint = SignalAmber
                        )
                    }
                }
            }

            // Clean Classic Summary KPI Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeMetricCard(
                    label = "MACHINES",
                    value = "${distinctMachines.size}",
                    accent = ClassicBlue,
                    modifier = Modifier.weight(1f)
                )
                HomeMetricCard(
                    label = "SESSIONS",
                    value = "${sessions.size}",
                    accent = SignalEmerald,
                    modifier = Modifier.weight(1f)
                )
                HomeMetricCard(
                    label = "PROBLEMS",
                    value = "$totalProblemsRecorded",
                    accent = if (totalProblemsRecorded > 0) SignalCrimson else SignalEmerald,
                    modifier = Modifier.weight(1f)
                )
                HomeMetricCard(
                    label = "SPINDLES",
                    value = "${SpindleSpec.TOTAL_SPINDLES}",
                    accent = ClassicInk,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick Access Section Tiles
            SectionHeaderLabel("Quick Access")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeActionTile(
                        title = "View Previous Reports",
                        subtitle = "${sessions.size} saved report(s)",
                        icon = Icons.Default.Assessment,
                        accent = ClassicBlue,
                        onClick = { onNavigate(AppScreen.Reports()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_reports_tile")
                    )
                    HomeActionTile(
                        title = "Machine History",
                        subtitle = "${distinctMachines.size} machine(s)",
                        icon = Icons.Default.History,
                        accent = SignalAmber,
                        onClick = { onNavigate(AppScreen.History) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_history_tile")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeActionTile(
                        title = "Settings & Backup",
                        subtitle = "Sound, vibrate, JSON",
                        icon = Icons.Default.Settings,
                        accent = SignalEmerald,
                        onClick = { onNavigate(AppScreen.Settings) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_settings_tile")
                    )
                    HomeActionTile(
                        title = "About Developer",
                        subtitle = "Inaya's Home Software",
                        icon = Icons.Default.Info,
                        accent = ClassicBlue,
                        onClick = { onNavigate(AppScreen.About) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_about_tile")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            DeveloperCreditButton(compact = true)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HomeMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ClassicSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ClassicHairline),
        shadowElevation = 0.5.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = IbmPlexMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontSize = 20.sp
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = ClassicMuted,
                    fontSize = 9.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = ClassicSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ClassicHairline),
        shadowElevation = 0.5.dp,
        modifier = modifier.height(86.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ClassicInk,
                        fontSize = 13.5.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = ClassicSlate,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
