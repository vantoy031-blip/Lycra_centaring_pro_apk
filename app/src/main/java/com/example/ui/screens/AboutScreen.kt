package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.SpindleSpec
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicCanvas
import com.example.ui.theme.ClassicHairline
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicMuted
import com.example.ui.theme.ClassicSlate
import com.example.ui.theme.ClassicSurface
import com.example.ui.theme.IbmPlexMonoFamily

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClassicCanvas),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_inaya_brand_mark),
                        contentDescription = "Inaya's Home Software logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, ClassicBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.app_title_upper),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = BarlowCondensedFamily,
                            color = ClassicInk,
                            letterSpacing = 1.sp
                        )
                    )
                    Text(
                        text = "Version 1.0  •  Industrial Spinning Inspection Suite",
                        style = MaterialTheme.typography.labelMedium.copy(color = ClassicBlue)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Purpose-built for textile spinning factories to perform fast, accurate, one-touch centering inspection on 528-spindle Lycra Ring Spinning Machines without paper notebooks.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = ClassicSlate),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    DeveloperCreditButton()

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Opens externally without disrupting saved inspection data.",
                        style = MaterialTheme.typography.labelSmall.copy(color = ClassicMuted),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Surface(
                color = ClassicSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClassicHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeaderLabel("Industrial Specification")
                    SpecRow(
                        icon = Icons.Default.PrecisionManufacturing,
                        title = "Machine Configuration",
                        value = "${SpindleSpec.TOTAL_SPINDLES} spindles  (Side A: 1–264 | Side B: 265–528)"
                    )
                    SpecRow(
                        icon = Icons.Default.TouchApp,
                        title = "One-Touch Recording",
                        value = "Mechanical typewriter click + haptic pulse + instant save"
                    )
                    SpecRow(
                        icon = Icons.Default.Storage,
                        title = "Offline Reliability",
                        value = "Room SQLite persistence with JSON backup export/import"
                    )
                }
            }

            Text(
                text = "© ${stringResource(R.string.developer_name)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = IbmPlexMonoFamily,
                    color = ClassicMuted,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SpecRow(
    icon: ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ClassicBlue,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = ClassicInk,
                    fontSize = 14.sp
                )
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(color = ClassicSlate)
            )
        }
    }
}
