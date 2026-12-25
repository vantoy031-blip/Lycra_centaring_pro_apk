package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.LocalAppStrings
import com.example.ui.components.DeveloperCreditButton
import com.example.ui.components.IndustrialBadge
import com.example.ui.components.IndustrialPanel
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.industrialChamferShape
import com.example.ui.theme.IbmPlexMonoFamily
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndCharcoal
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndTextMuted

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val s = LocalAppStrings.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IndIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IndustrialPanel(chamfered = true, accentColor = IndAmber, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_inaya_brand_mark),
                        contentDescription = s.developerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .border(2.dp, IndAmber, industrialChamferShape(8.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    IndustrialBadge(text = s.versionTag, backgroundColor = IndAmber, contentColor = IndNavyDeep)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = s.appTitleUpper,
                        style = MaterialTheme.typography.displayMedium.copy(color = IndNavy, fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = s.aboutVersionLine,
                        style = MaterialTheme.typography.labelMedium.copy(color = IndTextMuted),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = s.aboutDescription,
                        style = MaterialTheme.typography.bodyMedium.copy(color = IndCharcoal),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    DeveloperCreditButton()
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = s.developerExternalHint,
                        style = MaterialTheme.typography.labelSmall.copy(color = IndTextMuted),
                        textAlign = TextAlign.Center
                    )
                }
            }

            IndustrialPanel(accentColor = IndNavy, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeaderLabel(s.industrialSpecHeader)
                    SpecRow(Icons.Default.PrecisionManufacturing, s.specMachineTitle, s.specMachineValue)
                    SpecRow(Icons.Default.Calculate, s.specConeTitle, s.specConeValue)
                    SpecRow(Icons.Default.TouchApp, s.specTouchTitle, s.specTouchValue)
                    SpecRow(Icons.Default.Storage, s.specOfflineTitle, s.specOfflineValue)
                }
            }

            Text(
                text = "© ${s.developerName}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = IbmPlexMonoFamily,
                    color = IndTextMuted,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SpecRow(icon: ImageVector, title: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(imageVector = icon, contentDescription = null, tint = IndNavy, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(color = IndCharcoal, fontSize = 14.sp))
            Text(text = value, style = MaterialTheme.typography.bodySmall.copy(color = IndTextMuted))
        }
    }
}
