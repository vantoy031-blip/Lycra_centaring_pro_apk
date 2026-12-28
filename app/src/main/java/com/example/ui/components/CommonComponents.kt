package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.InspectionStatus
import com.example.domain.LocalAppStrings
import com.example.domain.SpindleSpec
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicKeybed
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberTint
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndGreenTint
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndRed
import com.example.ui.theme.RailRivet
import com.example.ui.theme.RailSteelInner
import com.example.ui.theme.RailSteelOuter
import com.example.ui.util.ExternalActions

@Composable
fun DeveloperCreditButton(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    IndustrialButton(
        text = s.developerButtonText,
        onClick = { ExternalActions.openDeveloperFacebook(context) },
        style = IndButtonStyle.STEEL,
        icon = if (compact) Icons.Default.Code else Icons.AutoMirrored.Filled.OpenInNew,
        chamfered = true,
        height = if (compact) 48.dp else 52.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("developer_credit_button")
    )
}

@Composable
fun StatusBadge(status: InspectionStatus, modifier: Modifier = Modifier) {
    val s = LocalAppStrings.current
    val isCompleted = status == InspectionStatus.COMPLETED
    val bg = if (isCompleted) IndGreenTint else IndAmberTint
    val fg = if (isCompleted) IndGreen else IndAmberDark
    IndustrialBadge(
        text = if (isCompleted) s.completed else s.inProgress,
        backgroundColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

/**
 * Heavy industrial steel & brass center dividing rail separating Side A (1..264) and Side B (265..528).
 */
@Composable
fun CenterMachineDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(12.dp)
            .background(RailSteelOuter)
            .border(width = 0.8.dp, color = IndNavy),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(2.5.dp)
                .background(RailSteelInner)
        )
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(6) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(RailRivet, industrialBoxShape(0.dp))
                        .border(0.6.dp, IndCharcoal, industrialBoxShape(0.dp))
                )
            }
        }
    }
}

/**
 * 528-spindle visual diagram preview: 12 cols × 23 rows accommodates Side A (262) & Side B (266).
 */
@Composable
fun MiniSpindleMapCanvas(
    problemSet: Set<Int>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(118.dp)
            .background(ClassicKeybed, industrialBoxShape(1.dp))
            .border(1.dp, ClassicHairline, industrialBoxShape(1.dp))
            .padding(6.dp)
    ) {
        val centerGap = 14f
        val halfWidth = (size.width - centerGap) / 2f
        val cols = 12
        val rows = 23
        val gap = 1.8f
        val cellW = (halfWidth - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows

        // Center steel divider bar with amber core
        drawRect(
            color = IndCharcoal,
            topLeft = Offset(halfWidth + 4f, 0f),
            size = Size(centerGap - 8f, size.height)
        )
        drawRect(
            color = IndAmber,
            topLeft = Offset(halfWidth + centerGap / 2f - 1f, 0f),
            size = Size(2f, size.height)
        )

        // Side A (1..262)
        for (i in 0 until SpindleSpec.SIDE_A_TOTAL) {
            val sp = SpindleSpec.SIDE_A_START + i
            val r = i / cols
            val c = i % cols
            val x = c * (cellW + gap)
            val y = r * (cellH + gap)
            drawRect(
                color = if (problemSet.contains(sp)) IndRed else IndIvoryBright,
                topLeft = Offset(x, y),
                size = Size(cellW, cellH)
            )
        }

        // Side B (263..528)
        val bStartX = halfWidth + centerGap
        for (i in 0 until SpindleSpec.SIDE_B_TOTAL) {
            val sp = SpindleSpec.SIDE_B_START + i
            val r = i / cols
            val c = i % cols
            val x = bStartX + c * (cellW + gap)
            val y = r * (cellH + gap)
            drawRect(
                color = if (problemSet.contains(sp)) IndRed else IndIvoryBright,
                topLeft = Offset(x, y),
                size = Size(cellW, cellH)
            )
        }
    }
}

@Composable
fun SectionHeaderLabel(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .background(IndAmber)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = IndNavy,
                fontSize = 14.sp
            )
        )
    }
}
