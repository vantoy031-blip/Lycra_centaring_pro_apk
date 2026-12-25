package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndRed
import com.example.ui.theme.IndRedBright
import com.example.ui.theme.IndRedLip
import com.example.ui.theme.KeyIvoryBorder
import com.example.ui.theme.KeyIvoryFace
import com.example.ui.theme.KeyIvoryHighlight
import com.example.ui.theme.KeyIvoryLip
import com.example.ui.theme.KeyIvoryShadow
import com.example.ui.theme.KeyIvoryText
import com.example.ui.theme.KeyIvoryTop
import com.example.ui.theme.SignalCrimsonHighlight

/**
 * Compact square/rectangular vintage mechanical typewriter spindle key.
 * Warm ivory face on brushed silver-grey tray; Industrial Red (#C63D3D) with white numbering when marked.
 */
@Composable
fun MechanicalSpindleKey(
    spindleNumber: Int,
    isProblem: Boolean,
    height: Dp,
    fontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 2.5.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "key_press"
    )

    val topFaceColor by animateColorAsState(
        targetValue = if (isProblem) IndRedBright else KeyIvoryTop,
        label = "key_top_color"
    )
    val bottomFaceColor by animateColorAsState(
        targetValue = if (isProblem) IndRed else KeyIvoryFace,
        label = "key_bottom_color"
    )
    val lipColor by animateColorAsState(
        targetValue = if (isProblem) IndRedLip else KeyIvoryLip,
        label = "key_lip_color"
    )
    val textColor by animateColorAsState(
        targetValue = if (isProblem) Color.White else KeyIvoryText,
        label = "key_text_color"
    )
    val borderColor = if (isProblem) IndRedLip else KeyIvoryBorder
    val highlightColor = if (isProblem) SignalCrimsonHighlight.copy(alpha = 0.6f) else KeyIvoryHighlight

    val outerShape = RoundedCornerShape(1.5.dp)
    val faceShape = RoundedCornerShape(1.dp)

    Box(
        modifier = modifier
            .height(height)
            .clip(outerShape)
            .background(KeyIvoryShadow.copy(alpha = 0.4f))
            .semantics {
                selected = isProblem
                contentDescription = if (isProblem) {
                    "Spindle $spindleNumber, problem found. Tap to remove."
                } else {
                    "Spindle $spindleNumber, normal. Tap to mark problem."
                }
            }
            .testTag("spindle_key_$spindleNumber")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        // Solid lower mechanical 3D bevel lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 0.5.dp)
                .background(lipColor, outerShape)
        )

        // Movable beveled square-box keycap face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 0.7.dp,
                    end = 0.7.dp,
                    top = 0.5.dp,
                    bottom = (3.dp - pressOffset).coerceAtLeast(1.dp)
                )
                .offset { IntOffset(0, pressOffset.roundToPx()) }
                .background(
                    brush = Brush.verticalGradient(listOf(topFaceColor, bottomFaceColor)),
                    shape = faceShape
                )
                .border(width = 0.9.dp, color = borderColor, shape = faceShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 1.dp)
                    .height(1.dp)
                    .background(highlightColor)
            )

            Text(
                text = spindleNumber.toString(),
                color = textColor,
                fontFamily = IbmPlexMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = (fontSize.value + 1f).sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
