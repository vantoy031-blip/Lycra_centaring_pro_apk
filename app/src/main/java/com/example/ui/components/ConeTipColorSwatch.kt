package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.domain.ColorSpec
import com.example.domain.ConeColorItem
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicSlate
import com.example.ui.theme.ClassicSurfaceAlt
import com.example.ui.theme.IbmPlexMonoFamily

fun parseHexColor(hex: String): Color =
    runCatching { Color(ColorSpec.normalizeHex(hex).toColorInt()) }.getOrDefault(Color(0xFF64748B))

/**
 * Displays single or multiple Cone Tip Colors as EQUAL-WIDTH vertical splits
 * (e.g. 50/50 for 2, 33.33% for 3, 25% for 4, 20% for 5).
 * NEVER blends, overlaps, or hides any individual color.
 */
@Composable
fun ConeTipColorSwatch(
    colors: List<ConeColorItem>,
    modifier: Modifier = Modifier,
    width: Dp = 56.dp,
    height: Dp = 24.dp,
    cornerRadius: Dp = 5.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    Row(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(ClassicSurfaceAlt)
            .border(1.dp, Color(0xFF64748B).copy(alpha = 0.55f), shape)
    ) {
        if (colors.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ClassicSurfaceAlt)
            )
        } else {
            colors.forEachIndexed { idx, item ->
                if (idx > 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.9f))
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(parseHexColor(item.hex))
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConeTipColorLegend(
    colors: List<ConeColorItem>,
    modifier: Modifier = Modifier,
    showSplitPercent: Boolean = false,
    showHex: Boolean = false
) {
    if (colors.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        colors.forEach { item ->
            Surface(
                color = ClassicSurfaceAlt,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(0.8.dp, ClassicHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(item.hex))
                            .border(0.6.dp, Color(0xFF475569).copy(alpha = 0.5f), CircleShape)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ClassicInk,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        )
                    )
                    if (showHex) {
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = item.normalizedHex,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = IbmPlexMonoFamily,
                                color = ClassicSlate,
                                fontSize = 9.sp
                            )
                        )
                    }
                }
            }
        }
        if (showSplitPercent && colors.size > 1) {
            Text(
                text = ColorSpec.splitPercentLabel(colors.size),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = ClassicSlate,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(start = 2.dp)
            )
        }
    }
}
