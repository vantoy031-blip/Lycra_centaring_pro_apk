package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ProductionEntryEntity
import com.example.data.local.ProductionProfileEntity
import com.example.data.local.SessionWithProblems
import com.example.domain.DateTimeUtil
import com.example.domain.InspectionStatus
import com.example.domain.LocalAppStrings
import com.example.report.ProductionSummaryHelper
import com.example.ui.AppScreen
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialBadge
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.LycraWheelEmblem
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StatusBadge
import com.example.ui.components.industrialBoxShape
import com.example.ui.components.industrialChamferShape
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberTint
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndSilverGrey
import com.example.ui.theme.IndSteelBlue
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted

@Composable
fun HomeScreen(
    machineInput: String,
    sessions: List<SessionWithProblems>,
    productionEntries: List<ProductionEntryEntity>,
    productionProfiles: List<ProductionProfileEntity>,
    onMachineInputChange: (String) -> Unit,
    onStartInspection: (String) -> Unit,
    onResumeSession: (String) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val distinctMachines = remember(sessions) { sessions.map { it.session.machineNumber }.distinct() }
    val activeSession = remember(sessions) {
        sessions.firstOrNull { InspectionStatus.fromStored(it.session.status) == InspectionStatus.IN_PROGRESS }
    }
    val totalProblemsRecorded = remember(sessions) { sessions.sumOf { it.problemCount } }
    val prodTotals = remember(productionEntries) { ProductionSummaryHelper.overall(productionEntries) }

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
            // Classic Industrial Deep Navy Framed Header Plaque
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .background(IndNavyDeep, industrialChamferShape(8.dp))
                    .border(1.5.dp, IndAmber, industrialChamferShape(8.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ring_machine_hero),
                    contentDescription = s.appTitleUpper,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.28f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(IndNavyDeep.copy(alpha = 0.94f), IndNavy.copy(alpha = 0.72f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LycraWheelEmblem(size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IndustrialBadge(
                                    text = s.versionTag,
                                    backgroundColor = IndAmber,
                                    contentColor = IndNavyDeep,
                                    borderColor = IndAmberDark
                                )
                                Text(
                                    text = s.sideRangeTag,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = IndSilverGrey,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = s.appTitleUpper,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    color = IndIvoryBright,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(IndAmber.copy(alpha = 0.55f))
                    )
                    Text(
                        text = s.heroTagline,
                        style = MaterialTheme.typography.bodySmall.copy(color = IndSilverGrey),
                        maxLines = 2
                    )
                }
            }

            // Primary Cone-to-Bag Industrial Action Plate
            Surface(
                onClick = { onNavigate(AppScreen.ConeToBag) },
                color = IndGreen,
                shape = industrialChamferShape(7.dp),
                border = BorderStroke(1.5.dp, IndNavyDeep.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_cone_to_bag_cta")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(IndIvoryBright.copy(alpha = 0.16f), industrialBoxShape(2.dp))
                            .border(1.dp, IndIvoryBright.copy(alpha = 0.4f), industrialBoxShape(2.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Calculate, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.coneToBagBannerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        )
                        Text(
                            text = "${s.coneToBagBannerSub}  •  ${productionProfiles.size}",
                            style = MaterialTheme.typography.bodySmall.copy(color = IndIvoryBright.copy(alpha = 0.9f))
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White)
                }
            }

            // Start Centering Inspection Mechanical Panel
            IndustrialPanel(accentColor = IndNavy) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PrecisionManufacturing, null, tint = IndNavy, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        SectionHeaderLabel(s.startCenteringTitle)
                    }

                    OutlinedTextField(
                        value = machineInput,
                        onValueChange = onMachineInputChange,
                        label = { Text(s.machineNumberLabel) },
                        placeholder = { Text(s.machineNumberPlaceholder, color = IndTextMuted) },
                        singleLine = true,
                        shape = industrialBoxShape(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("machine_number_input"),
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = IbmPlexMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = IndCharcoal
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(onGo = { onStartInspection(machineInput) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndNavy,
                            unfocusedBorderColor = IndBorderDark,
                            focusedLabelColor = IndNavy,
                            focusedContainerColor = IndIvory,
                            unfocusedContainerColor = IndIvory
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
                            Text(s.recentLabel, style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                            distinctMachines.take(8).forEach { mc ->
                                Surface(
                                    onClick = { onMachineInputChange(mc) },
                                    shape = industrialBoxShape(2.dp),
                                    color = IndSteelTint,
                                    border = BorderStroke(1.dp, IndSteelBlue.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("recent_machine_chip_$mc")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#$mc",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = IbmPlexMonoFamily,
                                                color = IndNavy,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IndustrialButton(
                        text = s.startCenteringBtn,
                        onClick = { onStartInspection(machineInput) },
                        enabled = machineInput.isNotBlank(),
                        style = IndButtonStyle.NAVY,
                        icon = Icons.Default.PlayArrow,
                        height = 52.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_inspection_button")
                    )
                }
            }

            // Resume Active Session Bar
            activeSession?.let { active ->
                Surface(
                    onClick = { onResumeSession(active.session.id) },
                    color = IndAmberTint,
                    shape = industrialBoxShape(2.dp),
                    border = BorderStroke(1.5.dp, IndAmberDark),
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "M/C #${active.session.machineNumber}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = IbmPlexMonoFamily,
                                        color = IndCharcoal
                                    )
                                )
                                StatusBadge(InspectionStatus.IN_PROGRESS)
                            }
                            Text(
                                text = "${s.resumeActiveHint} • ${DateTimeUtil.formatDateTime(active.session.updatedAtMs)} • ${active.problemCount}",
                                style = MaterialTheme.typography.bodySmall.copy(color = IndCharcoal)
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = IndAmberDark)
                    }
                }
            }

            // Visually Separated CENTERING STATISTICS
            SectionHeaderLabel(s.centeringStatsHeader)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IndStatCard(s.statMachines, "${distinctMachines.size}", IndNavy, Modifier.weight(1f))
                IndStatCard(s.statSessions, "${sessions.size}", IndSteelBlue, Modifier.weight(1f))
                IndStatCard(s.statProblems, "$totalProblemsRecorded", if (totalProblemsRecorded > 0) IndRed else IndGreen, Modifier.weight(1f))
            }

            // Visually Separated PRODUCTION STATISTICS
            SectionHeaderLabel(s.productionStatsHeader)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IndStatCard(s.statEntries, "${prodTotals.entryCount}", IndCharcoal, Modifier.weight(1f))
                IndStatCard(s.statTotalCones, "${prodTotals.totalCones}", IndGreen, Modifier.weight(1f))
                IndStatCard(s.statCombinedBags, "${prodTotals.combinedCompleteBags}", IndAmberDark, Modifier.weight(1f))
            }

            // Classic Industrial Chamfered Module Grid
            SectionHeaderLabel(s.modulesHeader)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndModuleTile(s.navConeToBag, s.tileConeToBagSub, Icons.Default.Calculate, IndGreen, { onNavigate(AppScreen.ConeToBag) }, Modifier.weight(1f).testTag("home_cone_tile"))
                    IndModuleTile(s.navProdHistory, "${productionEntries.size} • ${s.tileProdHistorySub}", Icons.Default.Inventory2, IndSteelBlue, { onNavigate(AppScreen.ProductionHistory) }, Modifier.weight(1f).testTag("home_prod_history_tile"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndModuleTile(s.navLibrary, "${productionProfiles.size} • ${s.tileLibrarySub}", Icons.Default.Palette, IndAmberDark, { onNavigate(AppScreen.Library(0)) }, Modifier.weight(1f).testTag("home_library_tile"))
                    IndModuleTile(s.navProdReports, s.tileProdReportsSub, Icons.Default.BarChart, IndNavy, { onNavigate(AppScreen.ProductionReports()) }, Modifier.weight(1f).testTag("home_prod_reports_tile"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndModuleTile(s.navCenteringReports, "${sessions.size} • ${s.tileCenteringReportsSub}", Icons.Default.Assessment, IndRed, { onNavigate(AppScreen.Reports()) }, Modifier.weight(1f).testTag("home_reports_tile"))
                    IndModuleTile(s.navCenteringHistory, "${distinctMachines.size} • ${s.tileCenteringHistorySub}", Icons.Default.History, IndAmberDark, { onNavigate(AppScreen.History) }, Modifier.weight(1f).testTag("home_history_tile"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndModuleTile(s.navSettings, s.tileSettingsSub, Icons.Default.Settings, IndCharcoal, { onNavigate(AppScreen.Settings) }, Modifier.weight(1f).testTag("home_settings_tile"))
                    IndModuleTile(s.navAbout, s.tileAboutSub, Icons.Default.Info, IndSteelBlue, { onNavigate(AppScreen.About) }, Modifier.weight(1f).testTag("home_about_tile"))
                }
            }

            Spacer(Modifier.height(4.dp))
            DeveloperCreditButton(compact = true)
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun IndStatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    IndustrialPanel(
        chamfered = true,
        accentColor = accent,
        borderColor = IndBorderDark,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = IbmPlexMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontSize = 22.sp
                ),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = IndCharcoal,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IndModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = IndIvoryBright,
        shape = industrialChamferShape(6.dp),
        border = BorderStroke(1.dp, IndBorderDark),
        modifier = modifier.heightIn(min = 82.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(accent))
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(6.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted, fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
