package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ColorSpec
import com.example.domain.LocalAppStrings
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndTextMuted

private val QUICK_SWATCHES = listOf(
    // Neutrals & Classics
    "#FFFFFF", "#E2E8F0", "#94A3B8", "#475569", "#252B32", "#000000",
    // Reds, Pinks & Corals
    "#FEE2E2", "#F87171", "#DC2626", "#991B1B", "#EC4899", "#BE185D",
    // Oranges, Golds & Yellows
    "#FFEDD5", "#FB923C", "#EA580C", "#C39442", "#EAB308", "#FEF08A",
    // Greens & Teals
    "#DCFCE7", "#4ADE80", "#16A34A", "#34785A", "#14B8A6", "#0F766E",
    // Cyans, Blues & Navies
    "#E0F2FE", "#38BDF8", "#0284C7", "#2563EB", "#48677F", "#172638",
    // Purples, Magentas & Browns
    "#F3E8FF", "#A855F7", "#7C3AED", "#581C87", "#A16207", "#78350F"
)

private val HUE_SPECTRUM_COLORS = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    initialName: String = "",
    initialHex: String = "#48677F",
    title: String = "Add Custom Cone Tip Color",
    onDismiss: () -> Unit,
    onSave: (name: String, hex: String) -> Unit
) {
    val s = LocalAppStrings.current
    val startHex = remember(initialHex) { ColorSpec.normalizeHex(initialHex) }
    val initialHsv = remember(startHex) {
        FloatArray(3).also { hsv ->
            val r = startHex.substring(1, 3).toInt(16)
            val g = startHex.substring(3, 5).toInt(16)
            val b = startHex.substring(5, 7).toInt(16)
            AndroidColor.RGBToHSV(r, g, b, hsv)
        }
    }

    var name by remember(initialName) { mutableStateOf(initialName) }
    var hue by remember(startHex) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(startHex) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(startHex) { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(startHex) { mutableStateOf(startHex) }
    var showRgbSliders by remember { mutableStateOf(false) }

    val colorInt = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
    val red = AndroidColor.red(colorInt)
    val green = AndroidColor.green(colorInt)
    val blue = AndroidColor.blue(colorInt)
    val currentHex = ColorSpec.rgbToHex(red, green, blue)
    val previewColor = Color(red, green, blue)
    val isHexValid = ColorSpec.isValidHex(hexInput)

    fun applyHex(hex: String) {
        val norm = ColorSpec.normalizeHex(hex)
        val r = norm.substring(1, 3).toInt(16)
        val g = norm.substring(3, 5).toInt(16)
        val b = norm.substring(5, 7).toInt(16)
        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(r, g, b, hsv)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        hexInput = norm
    }

    fun applyRgb(r: Int, g: Int, b: Int) {
        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255), hsv)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        hexInput = ColorSpec.rgbToHex(r, g, b)
    }

    fun syncHexFromHsv(h: Float, sv: Float, v: Float) {
        val c = AndroidColor.HSVToColor(floatArrayOf(h, sv, v))
        hexInput = ColorSpec.rgbToHex(AndroidColor.red(c), AndroidColor.green(c), AndroidColor.blue(c))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = industrialBoxShape(2.dp),
        containerColor = IndIvoryBright,
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(color = IndNavy, fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.colorNameLabel) },
                    singleLine = true,
                    shape = industrialBoxShape(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndNavy,
                        unfocusedBorderColor = IndBorderDark,
                        focusedContainerColor = IndIvory,
                        unfocusedContainerColor = IndIvory
                    )
                )

                // Live Selected Color Preview + HEX / RGB Readout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, IndBorderDark, industrialBoxShape(2.dp))
                        .background(IndIvory)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(previewColor, industrialBoxShape(1.dp))
                            .border(1.5.dp, IndCharcoal.copy(alpha = 0.7f), industrialBoxShape(1.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            currentHex,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = IndCharcoal
                            )
                        )
                        Text(
                            "RGB($red, $green, $blue)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = IbmPlexMonoFamily,
                                color = IndTextMuted
                            )
                        )
                        Text(
                            "HSV(${hue.toInt()}°, ${(sat * 100).toInt()}%, ${(value * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = IbmPlexMonoFamily,
                                color = IndTextMuted,
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                // Full-Spectrum 2D Color Palette (Saturation x Value)
                Text(
                    text = if (s.isBangla) "কালার প্যালেট (যে কোনো রঙ নির্বাচন করুন)" else "Full Color Palette (tap or drag)",
                    style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold)
                )
                SaturationValuePaletteBox(
                    hue = hue,
                    saturation = sat,
                    value = value,
                    onPick = { newSat, newVal ->
                        sat = newSat
                        value = newVal
                        syncHexFromHsv(hue, newSat, newVal)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .testTag("color_spectrum_box")
                )

                // Full Rainbow Hue Bar
                HueSpectrumBar(
                    hue = hue,
                    onHueChange = { newHue ->
                        hue = newHue
                        syncHexFromHsv(newHue, sat, value)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .testTag("color_hue_bar")
                )

                // Quick Preset Swatches (36 curated colors covering full spectrum)
                Text(
                    s.quickSwatchesLabel,
                    style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_SWATCHES.forEach { swatchHex ->
                        val selected = currentHex.equals(swatchHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(parseHexColor(swatchHex), industrialBoxShape(1.dp))
                                .border(
                                    BorderStroke(
                                        if (selected) 2.5.dp else 1.dp,
                                        if (selected) IndNavy else IndBorderDark
                                    ),
                                    industrialBoxShape(1.dp)
                                )
                                .clickable { applyHex(swatchHex) }
                        )
                    }
                }

                // Exact HEX Input + Toggleable RGB Fine Sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val cleaned = raw.uppercase().filter { it == '#' || it in "0123456789ABCDEF" }.take(7)
                            hexInput = cleaned
                            if (ColorSpec.isValidHex(cleaned)) {
                                applyHex(cleaned)
                            }
                        },
                        label = { Text(s.hexCodeLabel) },
                        isError = !isHexValid && hexInput.isNotEmpty(),
                        singleLine = true,
                        shape = industrialBoxShape(2.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = IbmPlexMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showRgbSliders = !showRgbSliders }) {
                        Text(
                            if (showRgbSliders) "RGB ▲" else "RGB ▼",
                            color = IndNavy,
                            fontWeight = FontWeight.Bold,
                            fontFamily = IbmPlexMonoFamily,
                            fontSize = 12.sp
                        )
                    }
                }

                if (showRgbSliders) {
                    RgbSliderRow("R", red, Color(0xFFC63D3D)) { v -> applyRgb(v, green, blue) }
                    RgbSliderRow("G", green, Color(0xFF34785A)) { v -> applyRgb(red, v, blue) }
                    RgbSliderRow("B", blue, Color(0xFF48677F)) { v -> applyRgb(red, green, v) }
                }
            }
        },
        confirmButton = {
            IndustrialButton(
                text = s.saveColorBtn,
                onClick = { onSave(name.trim(), currentHex) },
                enabled = name.trim().isNotEmpty(),
                style = IndButtonStyle.NAVY,
                height = 48.dp,
                modifier = Modifier.testTag("save_color_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = IndTextMuted)
            }
        }
    )
}

@Composable
private fun SaturationValuePaletteBox(
    hue: Float,
    saturation: Float,
    value: Float,
    onPick: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val hueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), 1f, 1f)))
    }
    Box(
        modifier = modifier
            .clip(industrialBoxShape(2.dp))
            .border(1.dp, IndCharcoal, industrialBoxShape(2.dp))
            .pointerInput(hue) {
                detectTapGestures { pos ->
                    val s = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onPick(s, v)
                }
            }
            .pointerInput(hue) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val pos = change.position
                    val s = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onPick(s, v)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Horizontal: White -> Pure Hue
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, hueColor)
                )
            )
            // Vertical: Transparent -> Black
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black)
                )
            )
            // High-contrast crosshair selector reticle
            val cx = saturation.coerceIn(0f, 1f) * size.width
            val cy = (1f - value.coerceIn(0f, 1f)) * size.height
            drawCircle(
                color = Color.Black,
                radius = 10.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = 8.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(industrialBoxShape(2.dp))
            .border(1.dp, IndCharcoal, industrialBoxShape(2.dp))
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val h = (pos.x / size.width.coerceAtLeast(1) * 360f).coerceIn(0f, 359.9f)
                    onHueChange(h)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val h = (change.position.x / size.width.coerceAtLeast(1) * 360f).coerceIn(0f, 359.9f)
                    onHueChange(h)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.horizontalGradient(colors = HUE_SPECTRUM_COLORS))
            val markerX = (hue.coerceIn(0f, 360f) / 360f) * size.width
            val thumbW = 8.dp.toPx()
            val left = (markerX - thumbW / 2f).coerceIn(0f, (size.width - thumbW).coerceAtLeast(0f))
            drawRect(
                color = Color.White,
                topLeft = Offset(left, 0f),
                size = Size(thumbW, size.height)
            )
            drawRect(
                color = Color.Black,
                topLeft = Offset(left, 0f),
                size = Size(thumbW, size.height),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}

@Composable
private fun RgbSliderRow(channel: String, value: Int, accent: Color, onChange: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            channel,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = IbmPlexMonoFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            ),
            modifier = Modifier.width(18.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier
                .weight(1f)
                .height(34.dp),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
        Text(
            value.toString().padStart(3, ' '),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = IbmPlexMonoFamily,
                color = IndCharcoal,
                fontSize = 11.sp
            ),
            modifier = Modifier.width(28.dp)
        )
    }
}
