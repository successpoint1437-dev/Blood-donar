package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BloodCompatibility
import com.example.ui.components.LifeSaverSubTopBar
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.CrimsonPrimary

@Composable
fun AboutUsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { LifeSaverSubTopBar(title = "About LifeSaver", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Our Mission", style = MaterialTheme.typography.headlineSmall, color = CrimsonPrimary)
                    Text(
                        "LifeSaver connects patients and families experiencing medical emergencies with nearby, compatible, and consenting blood donors. Built with a privacy-first design, real-time cloud synchronization, OpenStreetMap discovery, and responsible AI assistance.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Blood Group Compatibility Chart", style = MaterialTheme.typography.titleLarge)
                    Text("General reference for red blood cell compatibility:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BloodCompatibility.ALL_GROUPS.forEachIndexed { idx, group ->
                        val donors = BloodCompatibility.compatibleDonorsFor(group).joinToString(", ")
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(group, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CrimsonPrimary)
                            Text("Can receive: $donors", style = MaterialTheme.typography.bodySmall)
                        }
                        if (idx < BloodCompatibility.ALL_GROUPS.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Privacy & Safety Commitments", style = MaterialTheme.typography.titleLarge)
                    Text("• Donor phone numbers are hidden unless explicitly consented.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Map markers use generalized neighborhood coordinates.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Patients are listed with initials/labels instead of sensitive medical details.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Donors may pause availability or deactivate profiles at any time.", style = MaterialTheme.typography.bodyMedium)
                }
            }

            MedicalDisclaimerBanner()
        }
    }
}
