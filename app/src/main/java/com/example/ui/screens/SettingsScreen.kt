package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BackupScope
import com.example.data.preferences.UserSettings
import com.example.domain.AppLanguage
import com.example.domain.DateTimeUtil
import com.example.domain.KeyDensity
import androidx.compose.material.icons.filled.Speed
import com.example.domain.LocalAppStrings
import com.example.performance.EffectivePerformanceTier
import com.example.performance.PerformanceMode
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialFilterChip
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.IndustrialTabBar
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.industrialBoxShape
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndSilverGrey
import com.example.ui.theme.IndSteelBlue
import com.example.ui.theme.IndTextMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    settings: UserSettings,
    sessionCount: Int,
    productionEntryCount: Int,
    profileCount: Int,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleIntro: (Boolean) -> Unit,
    onReplayIntro: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleConfirmClear: (Boolean) -> Unit,
    onToggleAutoLandscape: (Boolean) -> Unit,
    onChangeDensity: (KeyDensity) -> Unit,
    onTestSound: () -> Unit,
    onTestVibration: () -> Unit,
    onBuildBackupJson: suspend (BackupScope) -> String,
    onImportBackupJson: (rawJson: String, overwriteExisting: Boolean) -> Unit,
    onMessage: (String) -> Unit,
    displayRefreshHz: Float = 60f,
    effectiveTier: EffectivePerformanceTier = EffectivePerformanceTier.HIGH,
    observedFps: Int = 0,
    onChangePerformanceMode: (PerformanceMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedBackupScope by remember { mutableStateOf(BackupScope.FULL) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = onBuildBackupJson(selectedBackupScope)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Cannot open destination file")
                }
            }.onSuccess { onMessage(s.msgBackupExported) }
                .onFailure { onMessage("Error: ${it.localizedMessage}") }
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
            }.onSuccess { pendingImportJson = it }
                .onFailure { onMessage(s.msgBackupReadError) }
        }
    }

    val scopeLabels = mapOf(
        BackupScope.FULL to s.scopeFull,
        BackupScope.CENTERING_ONLY to s.scopeCentering,
        BackupScope.PRODUCTION_ONLY to s.scopeProduction,
        BackupScope.PROFILES_ONLY to s.scopeProfiles,
        BackupScope.LIBRARIES_ONLY to s.scopeLibraries
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 740.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = s.settingsTitle,
                style = MaterialTheme.typography.headlineMedium.copy(color = IndNavy, fontWeight = FontWeight.Bold)
            )

            // Language & Opening Animation
            SectionHeaderLabel(s.langSectionHeader)
            IndustrialPanel(accentColor = IndNavy) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, null, tint = IndNavy, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.langSettingTitle, style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal))
                            Text(s.langSettingSub, style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                        }
                    }
                    IndustrialTabBar(
                        labels = listOf(AppLanguage.BANGLA.nativeLabel, AppLanguage.ENGLISH.nativeLabel),
                        selectedIndex = if (settings.language == AppLanguage.BANGLA) 0 else 1,
                        onSelect = { idx -> onSelectLanguage(if (idx == 0) AppLanguage.BANGLA else AppLanguage.ENGLISH) },
                        modifier = Modifier.testTag("language_selector_bar")
                    )

                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ClassicHairline))

                    SettingsToggleRow(
                        icon = Icons.Default.SlowMotionVideo,
                        title = s.introSettingTitle,
                        subtitle = s.introSettingSub,
                        checked = settings.introEnabled,
                        onCheckedChange = onToggleIntro,
                        testTag = "setting_intro_switch"
                    )
                    IndustrialButton(
                        text = s.replayIntroBtn,
                        onClick = onReplayIntro,
                        style = IndButtonStyle.STEEL,
                        icon = Icons.Default.PlayArrow,
                        chamfered = true,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth().testTag("replay_intro_button")
                    )
                }
            }

            // Feedback Controls
            SectionHeaderLabel(s.feedbackHeader)
            IndustrialPanel(accentColor = IndSteelBlue) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow(
                        icon = Icons.Default.VolumeUp,
                        title = s.soundSettingTitle,
                        subtitle = s.soundSettingSub,
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSound,
                        testTag = "setting_sound_switch"
                    )
                    IndustrialButton(
                        text = s.testSoundBtn,
                        onClick = onTestSound,
                        style = IndButtonStyle.IVORY,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ClassicHairline))

                    SettingsToggleRow(
                        icon = Icons.Default.Vibration,
                        title = s.vibrationSettingTitle,
                        subtitle = s.vibrationSettingSub,
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onToggleVibration,
                        testTag = "setting_vibration_switch"
                    )
                    IndustrialButton(
                        text = s.testVibrationBtn,
                        onClick = onTestVibration,
                        style = IndButtonStyle.IVORY,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Workspace Settings
            SectionHeaderLabel(s.workspaceHeader)
            IndustrialPanel(accentColor = IndCharcoal) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow(
                        icon = Icons.Default.ScreenRotation,
                        title = s.autoLandscapeTitle,
                        subtitle = s.autoLandscapeSub,
                        checked = settings.autoLandscape,
                        onCheckedChange = onToggleAutoLandscape,
                        testTag = "setting_landscape_switch"
                    )
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ClassicHairline))
                    SettingsToggleRow(
                        icon = Icons.Default.Warning,
                        title = s.confirmClearSettingTitle,
                        subtitle = s.confirmClearSettingSub,
                        checked = settings.confirmBeforeClear,
                        onCheckedChange = onToggleConfirmClear,
                        testTag = "setting_confirm_clear_switch"
                    )
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ClassicHairline))
                    Column {
                        Text(s.keyDensityTitle, style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal))
                        Text(s.keyDensitySub, style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
                        Spacer(Modifier.height(8.dp))
                        IndustrialTabBar(
                            labels = KeyDensity.entries.map { it.label },
                            selectedIndex = KeyDensity.entries.indexOf(settings.keyDensity).coerceAtLeast(0),
                            onSelect = { idx -> onChangeDensity(KeyDensity.entries[idx]) }
                        )
                    }
                }
            }

            // Performance & Display Refresh Rate
            SectionHeaderLabel(if (s.isBangla) "পারফরম্যান্স ও রিফ্রেশ রেট" else "PERFORMANCE & REFRESH RATE")
            IndustrialPanel(accentColor = IndNavy) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Speed, null, tint = IndNavy, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (s.isBangla) "অ্যাডাপ্টিভ রেন্ডারিং মোড" else "Adaptive Rendering Mode",
                                style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal)
                            )
                            val hzInt = displayRefreshHz.toInt()
                            val fpsLabel = if (observedFps > 0) " • ${observedFps} FPS" else ""
                            val tierLabel = when (effectiveTier) {
                                EffectivePerformanceTier.HIGH -> if (s.isBangla) "হাই" else "HIGH"
                                EffectivePerformanceTier.BALANCED -> if (s.isBangla) "ব্যালেন্সড" else "BALANCED"
                                EffectivePerformanceTier.POWER_SAVING -> if (s.isBangla) "সেভিং" else "POWER SAVE"
                            }
                            Text(
                                text = if (s.isBangla) {
                                    "ডিসপ্লে: সর্বোচ্চ ${hzInt}Hz • সক্রিয়: $tierLabel$fpsLabel"
                                } else {
                                    "Display: up to ${hzInt}Hz • Active: $tierLabel$fpsLabel"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted)
                            )
                        }
                    }
                    IndustrialTabBar(
                        labels = PerformanceMode.entries.map { if (s.isBangla) it.labelBn else it.labelEn },
                        selectedIndex = PerformanceMode.entries.indexOf(settings.performanceMode).coerceAtLeast(0),
                        onSelect = { idx -> onChangePerformanceMode(PerformanceMode.entries[idx]) },
                        modifier = Modifier.testTag("performance_mode_bar")
                    )
                    Text(
                        text = if (s.isBangla) {
                            "অটো মোডে আপনার মোবাইলের সর্বোচ্চ সমর্থিত রিফ্রেশ রেট (৬০/৯০/১২০Hz+) ব্যবহার করে এবং ফ্রেম ড্রপ হলে স্বয়ংক্রিয়ভাবে ব্যালেন্স করে।"
                        } else {
                            "Auto uses your device's highest supported refresh rate (60/90/120Hz+) and steps down automatically if frames drop."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted)
                    )
                }
            }

            // Scoped Backup & Restore
            SectionHeaderLabel(s.backupHeader)
            IndustrialPanel(accentColor = IndGreen) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = IndGreen, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(s.offlineDbTitle, style = MaterialTheme.typography.titleMedium.copy(color = IndGreen))
                            Text(
                                "${s.statSessions}: $sessionCount  •  ${s.statEntries}: $productionEntryCount  •  ${s.tabProfiles}: $profileCount",
                                style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted)
                            )
                        }
                    }

                    Text(s.exportScopeLabel, style = MaterialTheme.typography.labelMedium.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BackupScope.entries.forEach { scopeOption ->
                            IndustrialFilterChip(
                                label = scopeLabels[scopeOption] ?: scopeOption.label,
                                selected = selectedBackupScope == scopeOption,
                                onClick = { selectedBackupScope = scopeOption }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IndustrialButton(
                            text = s.exportJsonBtn,
                            onClick = {
                                val tag = selectedBackupScope.name.lowercase()
                                exportLauncher.launch("lycra_v2_${tag}_${DateTimeUtil.formatFileStamp(System.currentTimeMillis())}.json")
                            },
                            style = IndButtonStyle.NAVY,
                            icon = Icons.Default.Download,
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        )
                        IndustrialButton(
                            text = s.restoreJsonBtn,
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            style = IndButtonStyle.AMBER,
                            icon = Icons.Default.Upload,
                            modifier = Modifier.weight(1f).testTag("import_backup_button")
                        )
                    }
                    Text(s.backupHint, style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted))
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    pendingImportJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(s.restoreDialogTitle, color = IndNavy, fontWeight = FontWeight.Bold) },
            text = { Text(s.restoreDialogBody, color = IndCharcoal) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndustrialButton(
                        text = s.restoreOverwriteBtn,
                        onClick = { onImportBackupJson(rawJson, true); pendingImportJson = null },
                        style = IndButtonStyle.AMBER,
                        height = 48.dp
                    )
                    IndustrialButton(
                        text = s.restoreMergeBtn,
                        onClick = { onImportBackupJson(rawJson, false); pendingImportJson = null },
                        style = IndButtonStyle.NAVY,
                        height = 48.dp
                    )
                }
            },
            dismissButton = { TextButton(onClick = { pendingImportJson = null }) { Text(s.cancel, color = IndTextMuted) } }
        )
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
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = IndNavy, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IndNavy,
                uncheckedThumbColor = IndCharcoal,
                uncheckedTrackColor = IndSilverGrey
            )
        )
    }
}
