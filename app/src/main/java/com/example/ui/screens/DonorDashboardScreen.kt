package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.BloodCompatibility
import com.example.data.BloodRequest
import com.example.data.ResponseStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LifeSaverSubTopBar
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.AvailableGreenContainer
import com.example.ui.theme.CrimsonPrimary

@Composable
fun DonorDashboardScreen(
    userProfile: UserProfile?,
    requestsState: UiState<List<BloodRequest>>,
    onBack: () -> Unit,
    onToggleAvailability: (Boolean) -> Unit,
    onToggleContactConsent: (Boolean) -> Unit,
    onEditProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onRespondToRequest: (BloodRequest, ResponseStatus) -> Unit
) {
    val myBlood = userProfile?.bloodGroup ?: "O+"
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val compatibleRequests = requests.filter {
        it.status == "OPEN" && BloodCompatibility.isCompatible(myBlood, it.bloodGroup)
    }

    Scaffold(
        topBar = { LifeSaverSubTopBar(title = "Donor Dashboard", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Donor Identity Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            BloodGroupBadge(bloodGroup = myBlood, size = 56.dp, inverted = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = userProfile?.fullName?.ifBlank { "Registered Donor" } ?: "Registered Donor",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    if (userProfile?.verified == true) VerifiedBadge()
                                }
                                Text(
                                    text = "${userProfile?.area ?: "Indiranagar"}, ${userProfile?.city ?: "Bengaluru"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${userProfile?.totalDonations ?: 0} completed donation(s) • Last: ${userProfile?.lastDonationLabel ?: "N/A"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onEditProfile,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("donor_edit_profile_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                Text("Edit Info")
                            }
                            OutlinedButton(
                                onClick = onOpenHistory,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("donor_open_history_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null)
                                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                Text("History")
                            }
                        }
                    }
                }
            }

            // Availability & Privacy Switches
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (userProfile?.available == true) AvailableGreenContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Available to Donate", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (userProfile?.available == true) "Visible to requesters needing compatible blood."
                                    else "Paused — you will not appear as currently available.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = userProfile?.available ?: false,
                                onCheckedChange = onToggleAvailability,
                                colors = SwitchDefaults.colors(checkedTrackColor = AvailableGreen),
                                modifier = Modifier.testTag("donor_availability_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = CrimsonPrimary)
                                Column {
                                    Text("Share Contact Consent", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Allow Call/SMS buttons on your donor profile.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = userProfile?.shareContactConsent ?: false,
                                onCheckedChange = onToggleContactConsent,
                                colors = SwitchDefaults.colors(checkedTrackColor = CrimsonPrimary),
                                modifier = Modifier.testTag("donor_consent_switch")
                            )
                        }
                    }
                }
            }

            item { MedicalDisclaimerBanner() }

            item {
                SectionHeader(
                    title = "Compatible Requests for $myBlood (${compatibleRequests.size})"
                )
            }

            if (compatibleRequests.isEmpty()) {
                item {
                    EmptyStateCard(
                        Icons.Filled.VolunteerActivism,
                        "No open compatible requests",
                        "You'll see nearby emergency requests matching $myBlood right here."
                    )
                }
            } else {
                items(compatibleRequests, key = { it.id }) { req ->
                    BloodRequestCard(
                        request = req,
                        onAccept = { onRespondToRequest(req, ResponseStatus.ACCEPTED) },
                        onDecline = { onRespondToRequest(req, ResponseStatus.DECLINED) }
                    )
                }
            }
        }
    }
}
