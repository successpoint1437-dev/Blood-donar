package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.BloodCompatibility
import com.example.data.DonorListing
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.LifeSaverSubTopBar
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.AvailableGreenContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.TextMuted

@Composable
fun DonorProfileScreen(
    donor: DonorListing?,
    userLocation: Pair<Double, Double>,
    onBack: () -> Unit,
    onSendDirectRequest: (DonorListing, String) -> Unit
) {
    val context = LocalContext.current
    var hospitalNote by remember { mutableStateOf("City General Hospital") }

    Scaffold(
        topBar = { LifeSaverSubTopBar(title = "Donor Profile", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (donor == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Donor profile not found or deactivated.", style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        val distance = BloodCompatibility.formatDistance(
            BloodCompatibility.distanceKm(userLocation.first, userLocation.second, donor.latitude, donor.longitude)
        )
        val canDonateTo = BloodCompatibility.compatibleRecipientsFor(donor.bloodGroup).joinToString(", ")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BloodGroupBadge(bloodGroup = donor.bloodGroup, size = 76.dp, inverted = true)
                    Text(donor.fullName, style = MaterialTheme.typography.headlineSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (donor.verified) VerifiedBadge()
                        StatusPill(
                            label = if (donor.available) "Available" else "Unavailable",
                            containerColor = if (donor.available) AvailableGreenContainer else Color(0xFFECEEF1),
                            contentColor = if (donor.available) AvailableGreen else TextMuted
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${donor.area}, ${donor.city} • $distance", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Stats & Compatibility Reference
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = CrimsonPrimary)
                        Text("Donation Summary", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Total completed donations: ${donor.totalDonations}", style = MaterialTheme.typography.bodyMedium)
                    Text("Last recorded: ${donor.lastDonationLabel}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "General RBC compatibility (${donor.bloodGroup} can typically donate to): $canDonateTo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Consent-gated contact card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (donor.shareContactConsent && donor.contactPhone.isNotBlank()) {
                        Text("Contact Details (Shared with Consent)", style = MaterialTheme.typography.titleMedium)
                        Text(donor.contactPhone, style = MaterialTheme.typography.titleLarge, color = CrimsonPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${donor.contactPhone}")))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AvailableGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("donor_call_button")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call")
                            }
                            OutlinedButton(
                                onClick = {
                                    val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${donor.contactPhone}"))
                                    sms.putExtra("sms_body", "Urgent ${donor.bloodGroup} blood request via LifeSaver. Are you available to coordinate?")
                                    context.startActivity(sms)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("donor_sms_button")
                            ) {
                                Icon(Icons.Filled.Sms, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SMS")
                            }
                        }
                    } else {
                        Surface(color = CrimsonContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = CrimsonPrimary)
                                Text(
                                    "This donor has chosen to keep their phone number private. Send a donation request below to coordinate securely.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Send Donation Request
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Send Direct Donation Request", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = hospitalNote,
                        onValueChange = { hospitalNote = it },
                        label = { Text("Hospital Name & Area") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSendDirectRequest(donor, hospitalNote) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("donor_send_request_button")
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Donation Request")
                    }
                }
            }

            MedicalDisclaimerBanner()
        }
    }
}
