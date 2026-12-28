package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.JoyMessageEntity
import com.example.domain.DateTimeUtil
import com.example.domain.JoyAssistantEngine
import com.example.domain.LocalAppStrings
import com.example.ui.components.IndButtonStyle
import com.example.ui.components.IndustrialBadge
import com.example.ui.components.IndustrialButton
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.industrialBoxShape
import com.example.ui.components.industrialChamferShape
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberTint
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndGreenTint
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted

@Composable
fun JoyScreen(
    messages: List<JoyMessageEntity>,
    onSendQuestion: (String) -> Unit,
    onClearConversation: () -> Unit,
    onOpenReport: (JoyAssistantEngine.JoyReportFilter) -> Unit,
    isThinking: Boolean = false,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val v3 = s.v3
    var input by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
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
                .widthIn(max = 780.dp)
        ) {
            // Classic Industrial Header Banner for JOY
            Surface(
                color = IndNavyDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(IndAmber, industrialChamferShape(6.dp))
                                .border(1.5.dp, IndIvoryBright.copy(alpha = 0.7f), industrialChamferShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = v3.joyTitle,
                                tint = IndNavyDeep,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = v3.joyTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = IndIvoryBright,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                                IndustrialBadge(
                                    text = v3.joyOfflineBadge,
                                    backgroundColor = IndGreen,
                                    contentColor = IndIvoryBright,
                                    borderColor = IndIvoryBright.copy(alpha = 0.35f)
                                )
                            }
                            Text(
                                text = v3.joySubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = IndIvoryBright.copy(alpha = 0.78f),
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier.testTag("joy_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = v3.joyClearBtn,
                                    tint = IndAmber
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(IndAmber)
                    )
                }
            }

            // Conversation list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    IndustrialPanel(
                        chamfered = true,
                        accentColor = IndAmber,
                        backgroundColor = IndAmberTint,
                        borderColor = IndAmberDark.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = v3.joyWelcomeTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = IndNavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = v3.joyWelcomeBody,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = IndCharcoal,
                                    lineHeight = 19.sp
                                )
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    if (msg.isUser) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                color = IndNavy,
                                shape = industrialChamferShape(6.dp),
                                border = BorderStroke(1.dp, IndNavyDeep),
                                modifier = Modifier.widthIn(max = 320.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = IndIvoryBright,
                                            lineHeight = 20.sp
                                        )
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = DateTimeUtil.formatTime(msg.timestampMs),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = IbmPlexMonoFamily,
                                            color = IndIvoryBright.copy(alpha = 0.65f),
                                            fontSize = 9.5.sp
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        val ctx = remember(msg.contextJson) {
                            JoyAssistantEngine.JoyQueryContext.fromJson(msg.contextJson)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            IndustrialPanel(
                                chamfered = true,
                                accentColor = if (msg.isVerified) IndGreen else IndRed,
                                backgroundColor = IndIvoryBright,
                                borderColor = if (msg.isVerified) IndBorderDark else IndRed.copy(alpha = 0.65f),
                                modifier = Modifier.widthIn(max = 340.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (msg.isVerified) Icons.Default.CheckCircle else Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = if (msg.isVerified) IndGreen else IndRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (msg.isVerified) v3.joyVerifiedBadge else v3.joyWarningBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (msg.isVerified) IndGreen else IndRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            text = DateTimeUtil.formatTime(msg.timestampMs),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = IbmPlexMonoFamily,
                                                color = IndTextMuted,
                                                fontSize = 9.5.sp
                                            )
                                        )
                                    }

                                    Text(
                                        text = msg.text.replace("**", ""),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = IndCharcoal,
                                            lineHeight = 20.sp
                                        )
                                    )

                                    if (msg.hasReportShortcut) {
                                        IndustrialButton(
                                            text = if (msg.reportFilterLabel.isNotBlank()) {
                                                "${v3.joyViewReportBtn} (${msg.reportFilterLabel.take(22)})"
                                            } else v3.joyViewReportBtn,
                                            onClick = {
                                                onOpenReport(
                                                    JoyAssistantEngine.JoyReportFilter(
                                                        domain = if (ctx.lastDomain == JoyAssistantEngine.Domain.CENTERING.name ||
                                                            ctx.lastDomain == JoyAssistantEngine.Domain.COMBINED.name
                                                        ) JoyAssistantEngine.Domain.CENTERING else JoyAssistantEngine.Domain.PRODUCTION,
                                                        count = ctx.lastCount,
                                                        lot = ctx.lastLot,
                                                        colorIdentityKey = ctx.lastColorIdentityKey,
                                                        machineFilter = ctx.lastMachine,
                                                        sideFilter = ctx.lastSide,
                                                        centeringReportType = ctx.lastCenteringReportType?.let { raw ->
                                                            runCatching { com.example.domain.CenteringAnalysisEngine.CenteringReportType.valueOf(raw) }.getOrNull()
                                                        },
                                                        startDate = ctx.lastStartDate,
                                                        endDate = ctx.lastEndDate,
                                                        label = msg.reportFilterLabel
                                                    )
                                                )
                                            },
                                            style = IndButtonStyle.STEEL,
                                            icon = Icons.Default.Assessment,
                                            height = 48.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Question Chips (rectangular industrial style, >= 48.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IndIvory)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                v3.joyQuickPrompts.forEach { prompt ->
                    Surface(
                        onClick = { onSendQuestion(prompt) },
                        color = IndSteelTint,
                        shape = industrialBoxShape(2.dp),
                        border = BorderStroke(1.dp, IndNavy.copy(alpha = 0.45f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = IndNavy,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isThinking) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndSteelTint)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = IndNavy,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (s.isBangla) "জয় হিসাব বিশ্লেষণ করছে…" else "JOY is analyzing saved records…",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = IndNavy,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            // Bottom Input Bar
            Surface(
                color = IndIvoryBright,
                border = BorderStroke(1.dp, IndBorderDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text(v3.joyInputHint, color = IndTextMuted) },
                        singleLine = true,
                        shape = industrialBoxShape(2.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (input.isNotBlank()) {
                                    onSendQuestion(input)
                                    input = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndNavy,
                            unfocusedBorderColor = IndBorderDark,
                            focusedContainerColor = IndIvory,
                            unfocusedContainerColor = IndIvory
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("joy_input_field")
                    )
                    IndustrialButton(
                        text = v3.joySendBtn,
                        onClick = {
                            if (input.isNotBlank()) {
                                onSendQuestion(input)
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank(),
                        style = IndButtonStyle.GREEN,
                        icon = Icons.AutoMirrored.Filled.Send,
                        chamfered = true,
                        height = 50.dp,
                        modifier = Modifier.testTag("joy_send_button")
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = industrialBoxShape(2.dp),
            containerColor = IndIvoryBright,
            title = { Text(v3.joyClearConfirmTitle, color = IndNavy, fontWeight = FontWeight.Bold) },
            text = { Text(v3.joyClearConfirmBody, color = IndCharcoal) },
            confirmButton = {
                IndustrialButton(
                    text = s.clear,
                    onClick = {
                        onClearConversation()
                        showClearDialog = false
                    },
                    style = IndButtonStyle.RED,
                    height = 48.dp
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(s.cancel, color = IndTextMuted)
                }
            }
        )
    }
}
