package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    "#C63D3D", "#172638", "#252B32", "#48677F", "#34785A", "#C39442",
    "#DC2626", "#7C3AED", "#EAB308", "#2563EB", "#16A34A", "#F97316",
    "#EC4899", "#0D9488", "#92400E", "#64748B", "#FFFFFF", "#06B6D4"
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
    var name by remember(initialName) { mutableStateOf(initialName) }
    var hexInput by remember(startHex) { mutableStateOf(startHex) }
    var red by remember(startHex) { mutableIntStateOf(startHex.substring(1, 3).toInt(16)) }
    var green by remember(startHex) { mutableIntStateOf(startHex.substring(3, 5).toInt(16)) }
    var blue by remember(startHex) { mutableIntStateOf(startHex.substring(5, 7).toInt(16)) }

    val currentHex = ColorSpec.rgbToHex(red, green, blue)
    val previewColor = Color(red, green, blue)
    val isHexValid = ColorSpec.isValidHex(hexInput)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = industrialBoxShape(2.dp),
        containerColor = IndIvoryBright,
        title = { Text(title, style = MaterialTheme.typography.titleLarge.copy(color = IndNavy, fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.colorNameLabel) },
                    singleLine = true,
                    shape = industrialBoxShape(2.dp),
                    modifier = Modifier.fillMaxWidth().testTag("color_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndNavy,
                        unfocusedBorderColor = IndBorderDark,
                        focusedContainerColor = IndIvory,
                        unfocusedContainerColor = IndIvory
                    )
                )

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
                            .size(50.dp)
                            .background(previewColor, industrialBoxShape(1.dp))
                            .border(1.5.dp, IndCharcoal.copy(alpha = 0.6f), industrialBoxShape(1.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(currentHex, style = MaterialTheme.typography.titleMedium.copy(fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold, color = IndCharcoal))
                        Text("RGB($red, $green, $blue)", style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndTextMuted))
                    }
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().filter { it == '#' || it in "0123456789ABCDEF" }.take(7)
                        hexInput = cleaned
                        if (ColorSpec.isValidHex(cleaned)) {
                            val norm = ColorSpec.normalizeHex(cleaned)
                            red = norm.substring(1, 3).toInt(16)
                            green = norm.substring(3, 5).toInt(16)
                            blue = norm.substring(5, 7).toInt(16)
                        }
                    },
                    label = { Text(s.hexCodeLabel) },
                    isError = !isHexValid && hexInput.isNotEmpty(),
                    singleLine = true,
                    shape = industrialBoxShape(2.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth()
                )

                RgbSliderRow("R", red, Color(0xFFC63D3D)) { v -> red = v; hexInput = ColorSpec.rgbToHex(red, green, blue) }
                RgbSliderRow("G", green, Color(0xFF34785A)) { v -> green = v; hexInput = ColorSpec.rgbToHex(red, green, blue) }
                RgbSliderRow("B", blue, Color(0xFF48677F)) { v -> blue = v; hexInput = ColorSpec.rgbToHex(red, green, blue) }

                Text(s.quickSwatchesLabel, style = MaterialTheme.typography.labelSmall.copy(color = IndCharcoal, fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QUICK_SWATCHES.forEach { swatchHex ->
                        val selected = currentHex.equals(swatchHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(parseHexColor(swatchHex), industrialBoxShape(1.dp))
                                .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) IndNavy else IndBorderDark), industrialBoxShape(1.dp))
                                .clickable {
                                    hexInput = swatchHex
                                    red = swatchHex.substring(1, 3).toInt(16)
                                    green = swatchHex.substring(3, 5).toInt(16)
                                    blue = swatchHex.substring(5, 7).toInt(16)
                                }
                        )
                    }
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
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = IndTextMuted) } }
    )
}

@Composable
private fun RgbSliderRow(channel: String, value: Int, accent: Color, onChange: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(channel, style = MaterialTheme.typography.labelLarge.copy(fontFamily = IbmPlexMonoFamily, fontWeight = FontWeight.Bold, color = accent), modifier = Modifier.width(18.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f).height(34.dp),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
        Text(value.toString().padStart(3, ' '), style = MaterialTheme.typography.labelSmall.copy(fontFamily = IbmPlexMonoFamily, color = IndCharcoal, fontSize = 11.sp), modifier = Modifier.width(28.dp))
    }
}
