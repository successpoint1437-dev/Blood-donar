package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BloodCompatibility
import com.example.data.BloodRequest
import com.example.data.DonorListing
import com.example.data.RequestStatus
import com.example.data.UserProfile
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.LifeSaverSubTopBar
import com.example.ui.components.RequestStatusPill
import com.example.ui.components.StatTile
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.UrgentAmberContainer

@Composable
fun AdminDashboardScreen(
    isServerAdmin: Boolean,
    donors: List<DonorListing>,
    requests: List<BloodRequest>,
    users: List<UserProfile>,
    onBack: () -> Unit,
    onVerifyDonor: (String, Boolean) -> Unit,
    onUpdateRequestStatus: (String, RequestStatus) -> Unit,
    onDeleteRequest: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var requestToDelete by remember { mutableStateOf<BloodRequest?>(null) }
    val tabs = listOf("Analytics", "Donors", "Requests", "Users")

    val bloodCounts = remember(donors) {
        BloodCompatibility.ALL_GROUPS.associateWith { bg -> donors.count { it.bloodGroup == bg } }
    }
    val maxCount = (bloodCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)

    Scaffold(
        topBar = { LifeSaverSubTopBar(title = "Admin Dashboard", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!isServerAdmin) {
                Surface(color = UrgentAmberContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Demo Preview: Sign in with the project administrator email to apply permanent cross-user moderation changes.",
                        color = UrgentAmber,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = CrimsonPrimary
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("admin_tab_${title.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatTile("Donors", donors.size.toString(), Icons.Filled.People, AvailableGreen, Modifier.weight(1f))
                                StatTile("Verified", donors.count { it.verified }.toString(), Icons.Filled.Verified, ClinicalBlue, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatTile("Requests", requests.size.toString(), Icons.Filled.Bloodtype, CrimsonPrimary, Modifier.weight(1f))
                                StatTile("Flagged", requests.count { it.suspiciousFlag || it.status == "FLAGGED" }.toString(), Icons.Filled.Warning, UrgentAmber, Modifier.weight(1f))
                            }
                        }
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Blood Group Supply Distribution", style = MaterialTheme.typography.titleMedium)
                                    BloodCompatibility.ALL_GROUPS.forEach { bg ->
                                        val count = bloodCounts[bg] ?: 0
                                        val fraction = count.toFloat() / maxCount.toFloat()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(bg, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(34.dp))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(16.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(fraction.coerceAtLeast(if (count > 0) 0.08f else 0f))
                                                        .height(16.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(CrimsonPrimary)
                                                )
                                            }
                                            Text("$count", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(24.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        items(donors, key = { it.id }) { donor ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    BloodGroupBadge(bloodGroup = donor.bloodGroup, size = 44.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(donor.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            if (donor.verified) VerifiedBadge()
                                        }
                                        Text("${donor.area} • ${donor.totalDonations} donation(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(
                                        onClick = { onVerifyDonor(donor.id, !donor.verified) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(if (donor.verified) "Revoke" else "Verify")
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        items(requests, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (req.suspiciousFlag || req.status == "FLAGGED") UrgentAmber else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        BloodGroupBadge(bloodGroup = req.bloodGroup, size = 42.dp, inverted = req.suspiciousFlag)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${req.patientLabel} • ${req.unitsNeeded} unit(s)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text("${req.hospitalName} (${req.hospitalArea})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        RequestStatusPill(req.statusEnum)
                                    }
                                    if (req.aiAssessment.isNotBlank()) {
                                        Text("AI Note: ${req.aiAssessment}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (req.status == "FLAGGED") {
                                            Button(
                                                onClick = { onUpdateRequestStatus(req.id, RequestStatus.OPEN) },
                                                colors = ButtonDefaults.buttonColors(containerColor = AvailableGreen),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) { Text("Approve") }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onUpdateRequestStatus(req.id, RequestStatus.FLAGGED) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Flag")
                                            }
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(onClick = { requestToDelete = req }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove request", tint = CrimsonPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        if (users.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Text(
                                        "Private user records are protected and visible only to the verified administrator account.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(users, key = { it.id }) { u ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        BloodGroupBadge(bloodGroup = u.bloodGroup, size = 42.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(u.fullName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text("${u.email} • ${u.roleEnum.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (requestToDelete != null) {
        val target = requestToDelete!!
        AlertDialog(
            onDismissRequest = { requestToDelete = null },
            title = { Text("Remove Blood Request?") },
            text = { Text("Remove ${target.patientLabel} (${target.bloodGroup}) at ${target.hospitalName}? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRequest(target.id)
                        requestToDelete = null
                    }
                ) { Text("Remove", color = CrimsonPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { requestToDelete = null }) { Text("Cancel") }
            }
        )
    }
}
