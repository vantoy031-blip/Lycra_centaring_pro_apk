package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndAmberDark
import com.example.ui.theme.IndAmberLip
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndGreen
import com.example.ui.theme.IndGreenLip
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndIvoryDark
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndNavyLight
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndRedLip
import com.example.ui.theme.IndSilverGrey
import com.example.ui.theme.IndSteelBlue
import com.example.ui.theme.IndSteelTint
import com.example.ui.theme.IndTextMuted
import kotlin.math.cos
import kotlin.math.sin

fun industrialBoxShape(corner: Dp = 2.dp): Shape = RoundedCornerShape(corner)
fun industrialChamferShape(cut: Dp = 6.dp): Shape = CutCornerShape(cut)

enum class IndButtonStyle(
    val faceTop: Color,
    val faceBottom: Color,
    val lip: Color,
    val border: Color,
    val content: Color
) {
    NAVY(IndNavyLight, IndNavy, IndNavyDeep, IndNavyDeep, IndIvoryBright),
    STEEL(Color(0xFF567994), IndSteelBlue, Color(0xFF2D4557), Color(0xFF2D4557), Color.White),
    GREEN(Color(0xFF3E8B69), IndGreen, IndGreenLip, IndGreenLip, Color.White),
    AMBER(Color(0xFFD2A350), IndAmber, IndAmberLip, IndAmberLip, IndNavyDeep),
    RED(Color(0xFFD74848), IndRed, IndRedLip, IndRedLip, Color.White),
    CHARCOAL(Color(0xFF353D47), IndCharcoal, Color(0xFF161A1E), Color(0xFF161A1E), IndIvoryBright),
    IVORY(IndIvoryBright, IndIvoryDark, IndBorderDark, IndBorderDark, IndCharcoal)
}

/**
 * Primary square/rectangular or chamfered industrial machine control button
 * with subtle 3D depth, beveled top edge, and realistic spring depression.
 */
@Composable
fun IndustrialButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IndButtonStyle = IndButtonStyle.NAVY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    chamfered: Boolean = false,
    height: Dp = 50.dp
) {
    val shape = if (chamfered) industrialChamferShape(7.dp) else industrialBoxShape(2.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "ind_btn_press"
    )

    val faceTop = if (enabled) style.faceTop else IndSilverGrey
    val faceBottom = if (enabled) style.faceBottom else IndIvoryDark
    val lip = if (enabled) style.lip else IndBorderDark
    val border = if (enabled) style.border else ClassicHairline
    val content = if (enabled) style.content else IndTextMuted

    Box(
        modifier = modifier
            .heightIn(min = height)
            .height(height)
            .clip(shape)
            .background(lip)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = (3.5.dp - pressOffset).coerceAtLeast(1.dp))
                .offset { IntOffset(0, pressOffset.roundToPx()) }
                .clip(shape)
                .background(Brush.verticalGradient(listOf(faceTop, faceBottom)))
                .border(1.dp, border, shape)
                .drawWithContent {
                    drawContent()
                    drawLine(
                        color = Color.White.copy(alpha = if (enabled) 0.28f else 0.1f),
                        start = Offset(0f, 1.dp.toPx() / 2f),
                        end = Offset(size.width, 1.dp.toPx() / 2f),
                        strokeWidth = 1.dp.toPx()
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = content,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Classic industrial framed panel (sharp square or chamfered quadrilateral corners)
 * with optional top accent stripe. Zero excessive shadows or pill rounding.
 */
@Composable
fun IndustrialPanel(
    modifier: Modifier = Modifier,
    chamfered: Boolean = false,
    accentColor: Color? = null,
    backgroundColor: Color = IndIvoryBright,
    borderColor: Color = IndBorderDark.copy(alpha = 0.7f),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = if (chamfered) industrialChamferShape(8.dp) else industrialBoxShape(2.dp)
    Surface(
        color = backgroundColor,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (accentColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(accentColor)
                )
            }
            content()
        }
    }
}

/**
 * Square/chamfered industrial segmented tab bar — zero pill rounding.
 */
@Composable
fun IndustrialTabBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, IndNavy, industrialBoxShape(2.dp))
            .background(IndIvoryBright),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            if (idx > 0) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(42.dp)
                        .background(if (selected || idx - 1 == selectedIndex) IndNavy else ClassicHairline)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .background(if (selected) IndNavy else IndIvoryBright)
                    .clickable(role = Role.Tab) { onSelect(idx) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (selected) IndIvoryBright else IndCharcoal,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selected) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(2.dp)
                                .background(IndAmber)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Rectangular mechanical filter chip (NO pill rounding, >= 48.dp accessible height).
 */
@Composable
fun IndustrialFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = industrialBoxShape(2.dp)
    Surface(
        onClick = onClick,
        color = if (selected) IndNavy else IndIvoryBright,
        shape = shape,
        border = BorderStroke(1.dp, if (selected) IndNavy else IndBorderDark),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) IndIvoryBright else IndCharcoal,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

/**
 * Crisp rectangular badge indicator (NO pills/circles).
 */
@Composable
fun IndustrialBadge(
    text: String,
    backgroundColor: Color = IndSteelTint,
    contentColor: Color = IndNavy,
    borderColor: Color = contentColor.copy(alpha = 0.45f),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(backgroundColor, industrialBoxShape(1.dp))
            .border(1.dp, borderColor, industrialBoxShape(1.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

/**
 * Compact recognizable textile Lycra wheel metallic emblem for dashboard header & About screen.
 */
@Composable
fun LycraWheelEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f

        // Outer steel flange
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(IndAmber, IndAmberDark, IndNavyDeep),
                center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                radius = r * 1.2f
            ),
            radius = r * 0.96f
        )
        // Inner machined bobbin groove
        drawCircle(color = IndNavy, radius = r * 0.78f)
        drawCircle(color = IndSilverGrey, radius = r * 0.72f, style = Stroke(width = r * 0.08f))
        // 6 textile wheel lightening holes
        for (i in 0 until 6) {
            val angle = Math.toRadians(i * 60.0)
            val hx = cx + cos(angle).toFloat() * (r * 0.46f)
            val hy = cy + sin(angle).toFloat() * (r * 0.46f)
            drawCircle(color = IndNavyDeep, radius = r * 0.13f, center = Offset(hx, hy))
            drawCircle(color = IndAmber.copy(alpha = 0.75f), radius = r * 0.13f, center = Offset(hx, hy), style = Stroke(width = r * 0.03f))
        }
        // Spindle bore hub
        drawCircle(color = IndAmber, radius = r * 0.22f)
        drawCircle(color = IndNavyDeep, radius = r * 0.10f)
    }
}
