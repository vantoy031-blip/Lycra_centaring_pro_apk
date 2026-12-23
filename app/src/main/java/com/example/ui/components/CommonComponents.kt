package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.InspectionStatus
import com.example.domain.SpindleSpec
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicBlueTint
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicKeybed
import com.example.ui.theme.RailRivet
import com.example.ui.theme.RailSteelInner
import com.example.ui.theme.RailSteelOuter
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberContainer
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldContainer
import com.example.ui.util.ExternalActions

@Composable
fun DeveloperCreditButton(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val context = LocalContext.current
    Surface(
        onClick = { ExternalActions.openDeveloperFacebook(context) },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("developer_credit_button"),
        shape = RoundedCornerShape(8.dp),
        color = ClassicBlueTint,
        border = BorderStroke(1.dp, ClassicBlue.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Code,
                contentDescription = null,
                tint = ClassicBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.developer_button_text),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = ClassicBlue,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open Facebook page",
                tint = ClassicBlue.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun StatusBadge(status: InspectionStatus, modifier: Modifier = Modifier) {
    val isCompleted = status == InspectionStatus.COMPLETED
    val bg = if (isCompleted) SignalEmeraldContainer else SignalAmberContainer
    val fg = if (isCompleted) SignalEmerald else SignalAmber
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(fg)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = fg,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        )
    }
}

/**
 * Classic brushed steel center divider rail separating Side A (1..264) and Side B (265..528).
 */
@Composable
fun CenterMachineDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(12.dp)
            .background(RailSteelOuter)
            .border(width = 0.5.dp, color = ClassicHairline),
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
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(0.6.dp, RailRivet, CircleShape)
                )
            }
        }
    }
}

/**
 * Symmetric 528-spindle visual diagram preview: 12 cols × 22 rows = exact 264 per side.
 */
@Composable
fun MiniSpindleMapCanvas(
    problemSet: Set<Int>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(114.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(ClassicKeybed)
            .border(1.dp, ClassicHairline, RoundedCornerShape(6.dp))
            .padding(6.dp)
    ) {
        val centerGap = 14f
        val halfWidth = (size.width - centerGap) / 2f
        val cols = 12
        val rows = 22
        val gap = 1.8f
        val cellW = (halfWidth - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows

        // Center divider bar
        drawRect(
            color = Color(0xFF475569),
            topLeft = Offset(halfWidth + 5f, 0f),
            size = Size(centerGap - 10f, size.height)
        )

        // Side A (1..264)
        for (i in 0 until SpindleSpec.SIDE_A_TOTAL) {
            val sp = SpindleSpec.SIDE_A_START + i
            val r = i / cols
            val c = i % cols
            val x = c * (cellW + gap)
            val y = r * (cellH + gap)
            drawRoundRect(
                color = if (problemSet.contains(sp)) SignalCrimson else Color.White,
                topLeft = Offset(x, y),
                size = Size(cellW, cellH),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
        }

        // Side B (265..528)
        val bStartX = halfWidth + centerGap
        for (i in 0 until SpindleSpec.SIDE_B_TOTAL) {
            val sp = SpindleSpec.SIDE_B_START + i
            val r = i / cols
            val c = i % cols
            val x = bStartX + c * (cellW + gap)
            val y = r * (cellH + gap)
            drawRoundRect(
                color = if (problemSet.contains(sp)) SignalCrimson else Color.White,
                topLeft = Offset(x, y),
                size = Size(cellW, cellH),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
        }
    }
}

@Composable
fun SectionHeaderLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = BarlowCondensedFamily,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            color = ClassicBlue
        ),
        modifier = modifier
    )
}
