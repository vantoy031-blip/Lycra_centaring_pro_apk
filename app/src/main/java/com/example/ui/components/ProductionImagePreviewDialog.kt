package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.LocalAppStrings
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndBorderDark
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndSilverGrey

data class BitmapPreviewState(
    val isGenerating: Boolean = false,
    val bitmap: Bitmap? = null,
    val title: String = "Report Image Preview",
    val subtitle: String = ""
)

@Composable
fun ProductionImagePreviewDialog(
    state: BitmapPreviewState,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    if (!state.isGenerating && state.bitmap == null) return

    val s = LocalAppStrings.current
    var scale by remember(state.bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(state.bitmap) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = IndIvoryBright,
            shape = industrialBoxShape(2.dp),
            border = BorderStroke(1.5.dp, IndNavy),
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Navy industrial header plate
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndNavy)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = IndIvoryBright,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (state.subtitle.isNotBlank()) {
                            Text(
                                text = state.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(color = IndSilverGrey)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_prod_preview_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = s.close, tint = IndIvoryBright)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(IndAmber)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(IndNavyDeep)
                        .pointerInput(state.bitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                offset = if (newScale > 1f) offset + pan else Offset.Zero
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isGenerating) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = IndAmber)
                            Spacer(Modifier.height(10.dp))
                            Text(s.renderingImage, color = IndIvoryBright)
                        }
                    } else {
                        state.bitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = state.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offset.x,
                                        translationY = offset.y
                                    )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(IndBorderDark)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndIvoryBright)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndustrialButton(
                        text = s.savePngBtn,
                        onClick = onSave,
                        style = IndButtonStyle.NAVY,
                        icon = Icons.Default.Download,
                        enabled = state.bitmap != null,
                        chamfered = true,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_prod_image_button")
                    )
                    IndustrialButton(
                        text = s.share,
                        onClick = onShare,
                        style = IndButtonStyle.STEEL,
                        icon = Icons.Default.Share,
                        enabled = state.bitmap != null,
                        chamfered = true,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_prod_image_button")
                    )
                }
            }
        }
    }
}
