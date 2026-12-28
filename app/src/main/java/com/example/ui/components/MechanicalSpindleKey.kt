package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.performance.EffectivePerformanceTier
import com.example.performance.LocalPerformanceTier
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

// Hoisted zero-allocation shared visual primitives across all 528 spindle keys.
private val KeyOuterShape = RoundedCornerShape(1.5.dp)
private val KeyFaceShape = RoundedCornerShape(1.dp)
private val KeyShadowBg = KeyIvoryShadow.copy(alpha = 0.4f)
private val KeyRedHighlight = SignalCrimsonHighlight.copy(alpha = 0.6f)
private val IvoryFaceBrush = Brush.verticalGradient(listOf(KeyIvoryTop, KeyIvoryFace))
private val RedFaceBrush = Brush.verticalGradient(listOf(IndRedBright, IndRed))

/**
 * High-performance square/rectangular vintage mechanical typewriter spindle key.
 * Eliminates per-key spring & color Animatables (2,640 fewer Animatables across 528 spindles),
 * hoists shared shapes/brushes, and uses pure GPU graphicsLayer translation for instant 60/90/120Hz feedback.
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
    val tier = LocalPerformanceTier.current
    val enablePressFeedback = tier != EffectivePerformanceTier.POWER_SAVING
    val interactionSource = if (enablePressFeedback) remember { MutableInteractionSource() } else null
    val isPressed = if (interactionSource != null) {
        val pressed by interactionSource.collectIsPressedAsState()
        pressed
    } else {
        false
    }

    val faceBrush = if (isProblem) RedFaceBrush else IvoryFaceBrush
    val lipColor = if (isProblem) IndRedLip else KeyIvoryLip
    val textColor = if (isProblem) Color.White else KeyIvoryText
    val borderColor = if (isProblem) IndRedLip else KeyIvoryBorder
    val highlightColor = if (isProblem) KeyRedHighlight else KeyIvoryHighlight
    val labelText = remember(spindleNumber) { spindleNumber.toString() }
    val descText = remember(spindleNumber, isProblem) {
        if (isProblem) {
            "Spindle $spindleNumber, problem found. Tap to remove."
        } else {
            "Spindle $spindleNumber, normal. Tap to mark problem."
        }
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(KeyOuterShape)
            .background(KeyShadowBg)
            .semantics {
                selected = isProblem
                contentDescription = descText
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
                .background(lipColor, KeyOuterShape)
        )

        // Movable beveled square-box keycap face (GPU-only translation on press, zero relayout)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 0.7.dp,
                    end = 0.7.dp,
                    top = 0.5.dp,
                    bottom = 3.dp
                )
                .graphicsLayer {
                    if (isPressed) {
                        translationY = 2.dp.toPx()
                    }
                }
                .background(brush = faceBrush, shape = KeyFaceShape)
                .border(width = 0.9.dp, color = borderColor, shape = KeyFaceShape),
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
                text = labelText,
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
