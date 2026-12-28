package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.LocalAppStrings
import com.example.performance.EffectivePerformanceTier
import com.example.performance.LocalPerformanceTier
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndSilverGrey
import com.example.ui.theme.IndSteelBlue
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val IntroBgGradient = Brush.radialGradient(
    colors = listOf(Color(0xFF1A293B), Color(0xFF0C141E), Color(0xFF060A0F)),
    radius = 1200f
)

private val NotchAnglesCosSin = FloatArray(36 * 2).also { arr ->
    for (i in 0 until 36) {
        val a = (i * (360f / 36f)) * (PI / 180.0)
        arr[i * 2] = cos(a).toFloat()
        arr[i * 2 + 1] = sin(a).toFloat()
    }
}

private val SpokeAnglesCosSin = FloatArray(6 * 4).also { arr ->
    for (i in 0 until 6) {
        val a = (i * 60.0) * (PI / 180.0)
        val ribA = a + (30.0 * PI / 180.0)
        arr[i * 4] = cos(a).toFloat()
        arr[i * 4 + 1] = sin(a).toFloat()
        arr[i * 4 + 2] = cos(ribA).toFloat()
        arr[i * 4 + 3] = sin(ribA).toFloat()
    }
}

/**
 * Offline cinematic 4-scene opening animation (~4.2s):
 * - Respects system reduced-motion preferences & PerformanceTier (POWER_SAVING uses fast static crest reveal,
 *   BALANCED disables floating dust motes & heavy background grid lines).
 * - Pauses automatically on Lifecycle.ON_PAUSE so zero frames burn battery while backgrounded.
 */
@Composable
fun LycraIntroOverlay(
    soundEnabled: Boolean,
    onPlayChime: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val perfTier = LocalPerformanceTier.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    val useStaticReveal = reduceMotion || perfTier == EffectivePerformanceTier.POWER_SAVING
    val isHighTier = perfTier == EffectivePerformanceTier.HIGH

    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val progress = remember { Animatable(0f) }
    var chimePlayed by remember { mutableStateOf(false) }

    LaunchedEffect(useStaticReveal, isResumed) {
        if (!isResumed) return@LaunchedEffect
        if (useStaticReveal) {
            progress.snapTo(0.76f)
            if (soundEnabled && !chimePlayed) {
                chimePlayed = true
                onPlayChime()
            }
            delay(if (reduceMotion) 1100L else 900L)
            onFinished()
        } else {
            val remaining = (1f - progress.value).coerceAtLeast(0f)
            val remainingMs = (remaining * 4200f).toInt().coerceAtLeast(16)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
            )
            onFinished()
        }
    }

    val p = progress.value
    val chimeReady = p >= 0.62f && soundEnabled && !useStaticReveal
    LaunchedEffect(chimeReady) {
        if (chimeReady && !chimePlayed) {
            chimePlayed = true
            onPlayChime()
        }
    }

    // Scene blend weights (0..1)
    val wheelAlpha = when {
        p < 0.08f -> p / 0.08f
        p < 0.56f -> 1f
        p < 0.72f -> 1f - ((p - 0.56f) / 0.16f)
        else -> 0f
    }.coerceIn(0f, 1f)

    val beamAlpha = when {
        p < 0.16f -> 0f
        p < 0.28f -> (p - 0.16f) / 0.12f
        p < 0.68f -> 1f
        p < 0.80f -> 1f - ((p - 0.68f) / 0.12f)
        else -> 0f
    }.coerceIn(0f, 1f)

    val beamSweep = ((p - 0.16f) / 0.48f).coerceIn(0f, 1f)

    val logoAlpha = when {
        p < 0.58f -> 0f
        p < 0.74f -> (p - 0.58f) / 0.16f
        p < 0.88f -> 1f
        else -> 1f - ((p - 0.88f) / 0.12f)
    }.coerceIn(0f, 1f)

    val overlayAlpha = if (p < 0.88f) 1f else (1f - ((p - 0.88f) / 0.12f)).coerceIn(0f, 1f)
    val wheelAngleDeg = (p * 540f) // Smooth 1.5 rotations

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(IntroBgGradient)
    ) {
        // Scene 1 & 2: Canvas industrial environment, Lycra wheel & volumetric torchlight beam
        if (!useStaticReveal) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val minDim = size.minDimension
                val wheelRadius = (minDim * 0.24f).coerceIn(78f, 175f)

                // Subtle machined background grid lines (HIGH tier only)
                if (isHighTier) {
                    val gridStep = 64f
                    val gridColor = Color(0xFF283A4E).copy(alpha = 0.20f)
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += gridStep
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += gridStep
                    }
                }

                // Ambient soft spotlight under wheel
                val beamTargetX = cx + (beamSweep - 0.5f) * wheelRadius * 2.2f
                val lightIntensity = if (beamAlpha > 0f) beamAlpha else 0.18f

                if (wheelAlpha > 0.01f) {
                    drawLycraTextileWheel(
                        cx = cx,
                        cy = cy,
                        radius = wheelRadius,
                        angleDeg = wheelAngleDeg,
                        alpha = wheelAlpha,
                        highlightX = beamTargetX,
                        highlightStrength = lightIntensity
                    )
                }

                // Volumetric Torchlight Cone sweeping from left side across the wheel
                if (beamAlpha > 0.01f) {
                    val origin = Offset(-size.width * 0.08f, cy - size.height * 0.24f)
                    val targetTop = Offset(beamTargetX - wheelRadius * 0.1f, cy - wheelRadius * 1.15f)
                    val targetBot = Offset(beamTargetX + wheelRadius * 0.45f, cy + wheelRadius * 1.2f)

                    val conePath = Path().apply {
                        moveTo(origin.x, origin.y)
                        lineTo(targetTop.x + size.width * 0.26f, targetTop.y)
                        lineTo(targetBot.x + size.width * 0.34f, targetBot.y)
                        close()
                    }
                    drawPath(
                        path = conePath,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFF4D6).copy(alpha = 0.26f * beamAlpha),
                                Color(0xFFF3DFAF).copy(alpha = 0.12f * beamAlpha),
                                Color.Transparent
                            ),
                            start = origin,
                            end = Offset(beamTargetX + wheelRadius, cy + wheelRadius * 0.6f)
                        )
                    )

                    // Soft radial surface glow where beam strikes the wheel
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF5D4).copy(alpha = 0.30f * beamAlpha),
                                IndAmber.copy(alpha = 0.10f * beamAlpha),
                                Color.Transparent
                            ),
                            center = Offset(beamTargetX, cy),
                            radius = wheelRadius * 1.55f
                        ),
                        radius = wheelRadius * 1.55f,
                        center = Offset(beamTargetX, cy)
                    )

                    // Subtle floating factory lint/dust motes inside the beam (HIGH tier only)
                    if (isHighTier) {
                        for (i in 0 until 10) {
                            val phase = (i * 0.618f) % 1f
                            val dx = origin.x + (beamTargetX + wheelRadius - origin.x) * (0.25f + phase * 0.72f)
                            val dy = cy + sin(p * 8f + i * 1.7f) * wheelRadius * (0.45f + (i % 3) * 0.22f)
                            drawCircle(
                                color = Color(0xFFFFF3CC).copy(alpha = (0.35f + (i % 4) * 0.1f) * beamAlpha),
                                radius = if (i % 3 == 0) 2.8f else 1.7f,
                                center = Offset(dx, dy)
                            )
                        }
                    }
                }
            }
        }

        // Scene 3: Metallic Industrial Logo Crest Reveal
        if (logoAlpha > 0.01f) {
            val scale = 0.92f + (logoAlpha * 0.08f)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        alpha = logoAlpha
                        scaleX = scale
                        scaleY = scale
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .background(IndNavyDeep.copy(alpha = 0.88f), industrialChamferShape(10.dp))
                        .border(1.5.dp, IndAmber, industrialChamferShape(10.dp))
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LycraWheelEmblem(size = 64.dp)
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .background(IndAmber, industrialBoxShape(1.dp))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "VERSION 03",
                                color = IndNavyDeep,
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 1.6.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "LYCRA CENTERING PRO",
                            color = IndIvoryBright,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp,
                            letterSpacing = 2.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .height(1.5.dp)
                                .background(Brush.horizontalGradient(listOf(Color.Transparent, IndAmber, Color.Transparent)))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = s.introTagline,
                            color = IndSilverGrey,
                            fontFamily = HindSiliguriFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = s.developerName,
                            color = IndAmber,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }
        }

        // Skip Intro Chamfered Control Button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
        ) {
            IndustrialButton(
                text = s.skipIntro,
                onClick = onFinished,
                style = IndButtonStyle.CHARCOAL,
                chamfered = true,
                height = 48.dp,
                modifier = Modifier.testTag("skip_intro_button")
            )
        }
    }
}

/**
 * Draws a precision textile Lycra spinning feed wheel / bobbin flange pulley:
 * - Outer brass/steel grooved tension flange
 * - Inner machined cylinder with 6 radial lightening bores & ribs
 * - Twin elastic Lycra filament threads wrapping tangentially toward a ceramic guide eyelet
 * - Central hex-nut spindle bore hub
 */
private fun DrawScope.drawLycraTextileWheel(
    cx: Float,
    cy: Float,
    radius: Float,
    angleDeg: Float,
    alpha: Float,
    highlightX: Float,
    highlightStrength: Float
) {
    val center = Offset(cx, cy)

    // Subtle mounting bracket bar behind wheel
    drawRect(
        color = Color(0xFF1F2B38).copy(alpha = 0.85f * alpha),
        topLeft = Offset(cx - radius * 0.14f, cy - radius * 1.48f),
        size = Size(radius * 0.28f, radius * 2.96f)
    )

    // Tangential elastic Lycra yarn filament feeding through guide ring
    val threadColor = Color(0xFFF6F2E7).copy(alpha = (0.45f + 0.45f * highlightStrength) * alpha)
    val guidePos = Offset(cx + radius * 1.55f, cy + radius * 0.25f)
    val topTangent = Offset(cx + radius * 0.18f, cy - radius * 0.86f)
    val botTangent = Offset(cx + radius * 0.08f, cy + radius * 0.86f)
    drawLine(threadColor, Offset(cx - radius * 1.65f, cy - radius * 0.86f), topTangent, strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(threadColor, topTangent, guidePos, strokeWidth = 2.2f, cap = StrokeCap.Round)
    drawLine(threadColor.copy(alpha = threadColor.alpha * 0.65f), botTangent, Offset(cx + radius * 1.55f, cy + radius * 0.92f), strokeWidth = 1.6f)
    // Ceramic yarn guide eyelet
    drawCircle(color = IndSteelBlue.copy(alpha = alpha), radius = radius * 0.10f, center = guidePos)
    drawCircle(color = IndAmber.copy(alpha = alpha), radius = radius * 0.10f, center = guidePos, style = Stroke(width = 2.5f))
    drawCircle(color = IndNavyDeep.copy(alpha = alpha), radius = radius * 0.045f, center = guidePos)

    // Rotating precision flanged Lycra feed wheel
    rotate(degrees = angleDeg, pivot = center) {
        // Outer metallic flange rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF3E4C5C).copy(alpha = alpha),
                    Color(0xFF222D39).copy(alpha = alpha),
                    Color(0xFF101720).copy(alpha = alpha)
                ),
                center = Offset(highlightX.coerceIn(cx - radius, cx + radius), cy - radius * 0.25f),
                radius = radius * 1.4f
            ),
            radius = radius,
            center = center
        )

        // Brass/Gold outer flange chamfer ring
        drawCircle(
            color = IndAmber.copy(alpha = (0.45f + 0.55f * highlightStrength) * alpha),
            radius = radius * 0.96f,
            center = center,
            style = Stroke(width = radius * 0.05f)
        )

        // Fine machined knurled tension grooves around flange perimeter
        val r1 = radius * 0.88f
        val r2 = radius * 0.93f
        val notchColor = IndSilverGrey.copy(alpha = 0.42f * highlightStrength * alpha)
        for (i in 0 until 36) {
            val c = NotchAnglesCosSin[i * 2]
            val s = NotchAnglesCosSin[i * 2 + 1]
            drawLine(
                color = notchColor,
                start = Offset(cx + c * r1, cy + s * r1),
                end = Offset(cx + c * r2, cy + s * r2),
                strokeWidth = 2f
            )
        }

        // Inner recessed drum where Lycra filament wraps
        drawCircle(
            color = IndNavy.copy(alpha = alpha),
            radius = radius * 0.80f,
            center = center
        )
        // Wound Lycra yarn sheen band
        drawCircle(
            color = Color(0xFFEAE3D1).copy(alpha = (0.28f + 0.35f * highlightStrength) * alpha),
            radius = radius * 0.78f,
            center = center,
            style = Stroke(width = radius * 0.06f)
        )

        // Inner machined spoke plate
        drawCircle(
            color = Color(0xFF2B3948).copy(alpha = alpha),
            radius = radius * 0.68f,
            center = center
        )

        // 6 radial precision lightening holes & machined ribs
        val holeRingR = radius * 0.45f
        val holeR = radius * 0.145f
        val ribInner = radius * 0.25f
        val ribOuter = radius * 0.67f
        val holeShadowColor = Color(0xFF0A0F16).copy(alpha = alpha)
        val holeRimColor = IndAmber.copy(alpha = (0.35f + 0.55f * highlightStrength) * alpha)
        val ribColor = IndSilverGrey.copy(alpha = 0.35f * highlightStrength * alpha)
        for (i in 0 until 6) {
            val base = i * 4
            val hc = SpokeAnglesCosSin[base]
            val hs = SpokeAnglesCosSin[base + 1]
            val rc = SpokeAnglesCosSin[base + 2]
            val rs = SpokeAnglesCosSin[base + 3]
            val holeCenter = Offset(cx + hc * holeRingR, cy + hs * holeRingR)
            // Hole shadow
            drawCircle(color = holeShadowColor, radius = holeR, center = holeCenter)
            // Machined brass bevel rim
            drawCircle(color = holeRimColor, radius = holeR, center = holeCenter, style = Stroke(width = 2.6f))
            // Radial flange rib
            drawLine(
                color = ribColor,
                start = Offset(cx + rc * ribInner, cy + rs * ribInner),
                end = Offset(cx + rc * ribOuter, cy + rs * ribOuter),
                strokeWidth = 3f
            )
        }

        // Central metallic collar & hex spindle nut
        drawCircle(
            color = IndSilverGrey.copy(alpha = (0.55f + 0.45f * highlightStrength) * alpha),
            radius = radius * 0.24f,
            center = center
        )
        drawCircle(
            color = IndNavyDeep.copy(alpha = alpha),
            radius = radius * 0.20f,
            center = center,
            style = Stroke(width = 2f)
        )
        val hexPath = Path().apply {
            for (i in 0 until 6) {
                val a = (i * 60.0) * (PI / 180.0)
                val hx = cx + cos(a).toFloat() * (radius * 0.13f)
                val hy = cy + sin(a).toFloat() * (radius * 0.13f)
                if (i == 0) moveTo(hx, hy) else lineTo(hx, hy)
            }
            close()
        }
        drawPath(hexPath, color = IndAmber.copy(alpha = alpha))
        drawCircle(color = Color(0xFF0A0F16).copy(alpha = alpha), radius = radius * 0.055f, center = center)
    }

    // Specular metallic sheen arc sweeping smoothly across the wheel rim as torch passes
    if (highlightStrength > 0.1f) {
        drawArc(
            color = Color(0xFFFFF7DC).copy(alpha = 0.38f * highlightStrength * alpha),
            startAngle = -65f + (highlightX - cx) * 0.12f,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = Offset(cx - radius * 0.96f, cy - radius * 0.96f),
            size = Size(radius * 1.92f, radius * 1.92f),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )
    }
}
