package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSettings
import com.example.domain.DateTimeUtil
import com.example.domain.KeyDensity
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicBlueTint
import com.example.ui.theme.ClassicCanvas
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicMuted
import com.example.ui.theme.ClassicSlate
import com.example.ui.theme.ClassicSurface
import com.example.ui.theme.ClassicSurfaceAlt
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settings: UserSettings,
    sessionCount: Int,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleConfirmClear: (Boolean) -> Unit,
    onToggleAutoLandscape: (Boolean) -> Unit,
    onChangeDensity: (KeyDensity) -> Unit,
    onTestSound: () -> Unit,
    onTestVibration: () -> Unit,
    onBuildBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = onBuildBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Cannot open destination file")
                }
            }.onSuccess {
                onMessage("Backup exported successfully.")
            }.onFailure {
                onMessage("Export failed: ${it.localizedMessage}")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("Cannot read selected file")
                }
            }.onSuccess { rawJson ->
                onImportBackupJson(rawJson)
            }.onFailure {
                onMessage("Could not read backup file.")
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderLabel("Feedback & Controls")

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow(
                        icon = Icons.Default.VolumeUp,
                        title = "Mechanical Typewriter Sound",
                        subtitle = "Play crisp synthesized click on every spindle tap",
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSound,
                        testTag = "setting_sound_switch"
                    )
                    OutlinedButton(
                        onClick = onTestSound,
                        border = BorderStroke(1.dp, ClassicBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Test Typewriter Click Sound", color = ClassicBlue)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ClassicHairline)
                    )

                    SettingsToggleRow(
                        icon = Icons.Default.Vibration,
                        title = "Haptic Vibration Feedback",
                        subtitle = "Short tactile pulse on every spindle tap (if supported)",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onToggleVibration,
                        testTag = "setting_vibration_switch"
                    )
                    OutlinedButton(
                        onClick = onTestVibration,
                        border = BorderStroke(1.dp, ClassicBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Test Vibration Pulse", color = ClassicBlue)
                    }
                }
            }

            SectionHeaderLabel("Inspection Workspace")

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow(
                        icon = Icons.Default.ScreenRotation,
                        title = "Auto Landscape Orientation",
                        subtitle = "Automatically switch to landscape when inspecting",
                        checked = settings.autoLandscape,
                        onCheckedChange = onToggleAutoLandscape,
                        testTag = "setting_landscape_switch"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ClassicHairline)
                    )
                    SettingsToggleRow(
                        icon = Icons.Default.Warning,
                        title = "Confirm Before Clearing Red Key",
                        subtitle = "Off = instant toggle with quick UNDO pill",
                        checked = settings.confirmBeforeClear,
                        onCheckedChange = onToggleConfirmClear,
                        testTag = "setting_confirm_clear_switch"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ClassicHairline)
                    )
                    Column {
                        Text(
                            text = "Spindle Key Size Density",
                            style = MaterialTheme.typography.titleMedium.copy(color = ClassicInk)
                        )
                        Text(
                            text = "Compact shows the most spindles at once on phone screens",
                            style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            KeyDensity.entries.forEachIndexed { idx, preset ->
                                SegmentedButton(
                                    selected = settings.keyDensity == preset,
                                    onClick = { onChangeDensity(preset) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = KeyDensity.entries.size
                                    ),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = ClassicBlueTint,
                                        activeContentColor = ClassicBlue,
                                        inactiveContainerColor = ClassicSurface,
                                        inactiveContentColor = ClassicSlate
                                    )
                                ) {
                                    Text(preset.label, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            SectionHeaderLabel("Data Backup & Restore")

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = SignalEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Persistent Local Database Active",
                                style = MaterialTheme.typography.titleMedium.copy(color = SignalEmerald)
                            )
                            Text(
                                text = "$sessionCount session(s) stored safely offline (sync-ready schema v1)",
                                style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val name = "lycra_centering_backup_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.json"
                                exportLauncher.launch(name)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_backup_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClassicBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("EXPORT JSON", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_backup_button"),
                            border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Upload, null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("IMPORT JSON", color = SignalAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Export saves a portable JSON snapshot of every machine and spindle record. Import merges safely without deleting existing newer sessions.",
                        style = MaterialTheme.typography.labelSmall.copy(color = ClassicMuted)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ClassicBlue,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = ClassicInk)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ClassicBlue,
                uncheckedThumbColor = ClassicSlate,
                uncheckedTrackColor = ClassicSurfaceAlt
            )
        )
    }
}
