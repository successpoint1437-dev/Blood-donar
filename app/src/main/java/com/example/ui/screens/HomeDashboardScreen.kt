package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.BloodCompatibility
import com.example.data.BloodRequest
import com.example.data.DonorListing
import com.example.data.HospitalLocation
import com.example.data.ResponseStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.PriorityBadge
import com.example.ui.components.RequestStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.UrgentAmberContainer

@Composable
fun HomeDashboardScreen(
    userProfile: UserProfile?,
    donorsState: UiState<List<DonorListing>>,
    requestsState: UiState<List<BloodRequest>>,
    hospitalsState: UiState<List<HospitalLocation>>,
    onEmergencyRequest: () -> Unit,
    onSearchDonors: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenDonorDashboard: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    onRespondToRequest: (BloodRequest, ResponseStatus) -> Unit
) {
    var selectedBloodFilter by remember { mutableStateOf("All") }

    val donors = (donorsState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val hospitals = (hospitalsState as? UiState.Success)?.data.orEmpty()
    val openRequests = requests.filter { it.status == "OPEN" || it.status == "MATCHED" }
    val filteredRequests = if (selectedBloodFilter == "All") {
        requests.filter { it.status != "FLAGGED" }
    } else {
        requests.filter { it.status != "FLAGGED" && it.bloodGroup == selectedBloodFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, ${userProfile?.fullName?.substringBefore(" ")?.ifBlank { "Friend" } ?: "LifeSaver"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${userProfile?.roleEnum?.label ?: "Member"} • ${userProfile?.area ?: "Bengaluru"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BloodGroupBadge(
                    bloodGroup = userProfile?.bloodGroup ?: "O+",
                    size = 48.dp,
                    inverted = true
                )
            }
        }

        // Hero Emergency Banner with Generated Artwork
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onEmergencyRequest)
                    .testTag("home_emergency_banner")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_home_banner),
                    contentDescription = "Emergency blood request banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.fillMaxWidth(0.76f)) {
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "EMERGENCY DISPATCH",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Need Blood Urgently?",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Alert compatible nearby donors in seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Button(
                        onClick = onEmergencyRequest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = CrimsonPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("home_request_blood_button")
                    ) {
                        Icon(Icons.Filled.Emergency, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Request Blood Now", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Quick Stats Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Active Donors",
                    value = donors.count { it.available }.toString(),
                    icon = Icons.Filled.People,
                    tint = AvailableGreen,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Open Needs",
                    value = openRequests.size.toString(),
                    icon = Icons.Filled.Bloodtype,
                    tint = CrimsonPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Blood Banks",
                    value = hospitals.count { it.hasBloodBank }.toString(),
                    icon = Icons.Filled.LocalHospital,
                    tint = ClinicalBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Actions Grid
        item {
            SectionHeader(title = "Quick Actions")
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard("Search", Icons.Filled.Search, CrimsonPrimary, onSearchDonors, Modifier.weight(1f), "qa_search")
                QuickActionCard("Donor Hub", Icons.Filled.VolunteerActivism, AvailableGreen, onOpenDonorDashboard, Modifier.weight(1f), "qa_donor")
                QuickActionCard("Map View", Icons.Filled.Map, ClinicalBlue, onOpenMap, Modifier.weight(1f), "qa_map")
                QuickActionCard("History", Icons.Filled.History, UrgentAmber, onOpenHistory, Modifier.weight(1f), "qa_history")
            }
        }

        // AI Assistant Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAiAssistant)
                    .testTag("home_ai_assistant_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ClinicalBlue.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ClinicalBlue.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = "AI Assistant", tint = ClinicalBlue, modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ask LifeSaver AI Assistant", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Donation steps, compatibility guide & recovery tips",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Optional Admin shortcut chip when Admin role selected
        if (userProfile?.roleEnum == com.example.data.UserRole.ADMIN) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdminDashboard)
                        .testTag("home_admin_shortcut"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CrimsonContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = CrimsonPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Admin Dashboard Active", style = MaterialTheme.typography.titleSmall, color = CrimsonPrimary)
                            Text("Tap to verify donors, review flagged requests & view analytics.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Blood Group Filter Strip + Emergency Requests
        item {
            SectionHeader(title = "Recent Emergency Requests", actionLabel = "Blood Guide", onActionClick = onOpenAbout)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + BloodCompatibility.ALL_GROUPS).forEach { bg ->
                    FilterChip(
                        selected = selectedBloodFilter == bg,
                        onClick = { selectedBloodFilter = bg },
                        label = { Text(bg) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        when (requestsState) {
            is UiState.Loading -> item { LoadingStateBox("Loading emergency requests...") }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Filled.Warning, "Unable to load requests", requestsState.message)
            }
            is UiState.Success -> {
                if (filteredRequests.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Filled.Bloodtype,
                            "No matching requests",
                            "Try switching the blood group filter or post an emergency request."
                        )
                    }
                } else {
                    items(filteredRequests, key = { it.id }) { req ->
                        BloodRequestCard(
                            request = req,
                            onAccept = { onRespondToRequest(req, ResponseStatus.ACCEPTED) },
                            onDecline = { onRespondToRequest(req, ResponseStatus.DECLINED) }
                        )
                    }
                }
            }
            else -> Unit
        }

        item { MedicalDisclaimerBanner() }
    }
}

@Composable
fun BloodRequestCard(
    request: BloodRequest,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("request_card_${request.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(
            1.dp,
            if (request.suspiciousFlag) UrgentAmber.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BloodGroupBadge(bloodGroup = request.bloodGroup, size = 48.dp, inverted = request.priority == "CRITICAL")
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PriorityBadge(request.priorityEnum)
                        RequestStatusPill(request.statusEnum)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${request.patientLabel} • ${request.unitsNeeded} unit(s)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${request.hospitalName}, ${request.hospitalArea}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (request.notes.isNotBlank()) {
                Text(
                    text = request.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (request.suspiciousFlag) {
                Surface(color = UrgentAmberContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "AI Review Flag: ${request.aiAssessment}",
                        color = UrgentAmber,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (request.status == "OPEN") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("accept_request_${request.id}")
                    ) {
                        Text("I Can Donate")
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = onDecline,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("decline_request_${request.id}")
                    ) {
                        Text("Decline")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
