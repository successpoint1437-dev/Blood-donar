package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BloodCompatibility
import com.example.data.DonorListing
import com.example.data.UiState
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.AvailableGreenContainer
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.ClinicalBlueContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.TextMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchDonorsScreen(
    donorsState: UiState<List<DonorListing>>,
    userLocation: Pair<Double, Double>,
    aiInsightState: UiState<Pair<List<String>, String>>,
    onAskAiSuggestions: (bloodGroup: String, query: String, count: Int, areas: List<String>) -> Unit,
    onSelectDonor: (DonorListing) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var targetBloodGroup by remember { mutableStateOf("O+") }
    var compatibleMode by remember { mutableStateOf(true) }
    var availableOnly by remember { mutableStateOf(true) }

    val allDonors = (donorsState as? UiState.Success)?.data.orEmpty()
    val filteredDonors = remember(allDonors, searchQuery, targetBloodGroup, compatibleMode, availableOnly, userLocation) {
        allDonors.filter { donor ->
            val bloodMatch = if (compatibleMode) {
                BloodCompatibility.isCompatible(donor.bloodGroup, targetBloodGroup)
            } else {
                donor.bloodGroup == targetBloodGroup
            }
            val availMatch = !availableOnly || donor.available
            val q = searchQuery.trim()
            val textMatch = q.isEmpty() ||
                donor.area.contains(q, ignoreCase = true) ||
                donor.city.contains(q, ignoreCase = true) ||
                donor.fullName.contains(q, ignoreCase = true) ||
                donor.bloodGroup.contains(q, ignoreCase = true)
            bloodMatch && availMatch && textMatch
        }.sortedBy { donor ->
            BloodCompatibility.distanceKm(userLocation.first, userLocation.second, donor.latitude, donor.longitude)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Find Compatible Donors", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = if (compatibleMode) {
                    "Showing donors compatible with $targetBloodGroup (${BloodCompatibility.compatibleDonorsFor(targetBloodGroup).joinToString(", ")})"
                } else "Showing exact $targetBloodGroup matches only",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by area, city, or name...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("search_donors_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BloodCompatibility.ALL_GROUPS.forEach { bg ->
                    FilterChip(
                        selected = targetBloodGroup == bg,
                        onClick = { targetBloodGroup = bg },
                        label = { Text(bg) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("search_blood_$bg")
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = compatibleMode,
                    onClick = { compatibleMode = !compatibleMode },
                    label = { Text("Smart Compatible") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClinicalBlueContainer,
                        selectedLabelColor = ClinicalBlue
                    )
                )
                FilterChip(
                    selected = availableOnly,
                    onClick = { availableOnly = !availableOnly },
                    label = { Text("Available Only") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AvailableGreenContainer,
                        selectedLabelColor = AvailableGreen
                    )
                )
            }
        }

        // AI Smart Search Suggestions
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ClinicalBlue.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.SmartToy, contentDescription = null, tint = ClinicalBlue, modifier = Modifier.size(18.dp))
                            Text("AI Smart Search & Recommendations", style = MaterialTheme.typography.titleSmall, color = ClinicalBlue)
                        }
                        OutlinedButton(
                            onClick = {
                                onAskAiSuggestions(
                                    targetBloodGroup,
                                    searchQuery,
                                    filteredDonors.size,
                                    allDonors.map { it.area }
                                )
                            },
                            enabled = aiInsightState !is UiState.Loading,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("search_ai_insight_button")
                        ) {
                            if (aiInsightState is UiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ClinicalBlue)
                            } else {
                                Text("Analyze", style = MaterialTheme.typography.labelMedium, color = ClinicalBlue)
                            }
                        }
                    }

                    when (aiInsightState) {
                        is UiState.Success -> {
                            val (chips, advice) = aiInsightState.data
                            if (advice.isNotBlank()) {
                                Text(advice, style = MaterialTheme.typography.bodySmall)
                            }
                            if (chips.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    chips.forEach { s ->
                                        AssistChip(
                                            onClick = {
                                                if (s in BloodCompatibility.ALL_GROUPS) targetBloodGroup = s
                                                else searchQuery = s
                                            },
                                            label = { Text(s, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                        is UiState.Error -> Text(aiInsightState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonPrimary)
                        else -> Text(
                            "Tap Analyze for AI-powered area suggestions and donor ranking tips.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        when (donorsState) {
            is UiState.Loading -> item { LoadingStateBox("Searching nearby donors...") }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Filled.Warning, "Search unavailable", donorsState.message)
            }
            is UiState.Success -> {
                if (filteredDonors.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Filled.Search,
                            "No matching donors found",
                            "Try enabling Smart Compatible, disabling Available Only, or clearing the area search."
                        )
                    }
                } else {
                    items(filteredDonors, key = { it.id }) { donor ->
                        val km = BloodCompatibility.distanceKm(
                            userLocation.first, userLocation.second, donor.latitude, donor.longitude
                        )
                        DonorSearchCard(donor = donor, distanceLabel = BloodCompatibility.formatDistance(km)) {
                            onSelectDonor(donor)
                        }
                    }
                }
            }
            else -> Unit
        }

        item { MedicalDisclaimerBanner() }
    }
}

@Composable
private fun DonorSearchCard(
    donor: DonorListing,
    distanceLabel: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("donor_card_${donor.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BloodGroupBadge(bloodGroup = donor.bloodGroup, size = 50.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(donor.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    if (donor.verified) VerifiedBadge()
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${donor.area} • $distanceLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        label = if (donor.available) "Available" else "Unavailable",
                        containerColor = if (donor.available) AvailableGreenContainer else Color(0xFFECEEF1),
                        contentColor = if (donor.available) AvailableGreen else TextMuted
                    )
                    Surface(
                        color = if (donor.shareContactConsent) ClinicalBlueContainer else Color(0xFFECEEF1),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (donor.shareContactConsent) Icons.Filled.Phone else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (donor.shareContactConsent) ClinicalBlue else TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (donor.shareContactConsent) "Contact Shared" else "Private",
                                color = if (donor.shareContactConsent) ClinicalBlue else TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}
