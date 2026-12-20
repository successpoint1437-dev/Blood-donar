package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary

@Composable
fun UserProfileScreen(
    userProfile: UserProfile?,
    userEmail: String,
    isServerAdmin: Boolean,
    onEditProfile: () -> Unit,
    onSwitchRole: (UserRole) -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onToggleConsent: (Boolean) -> Unit,
    onOpenDonorDashboard: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenContact: () -> Unit,
    onSeedSampleData: () -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        BloodGroupBadge(bloodGroup = userProfile?.bloodGroup ?: "O+", size = 58.dp, inverted = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(userProfile?.fullName?.ifBlank { "LifeSaver Member" } ?: "LifeSaver Member", style = MaterialTheme.typography.titleLarge)
                                if (userProfile?.verified == true || isServerAdmin) VerifiedBadge()
                            }
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${userProfile?.area ?: "Indiranagar"}, ${userProfile?.city ?: "Bengaluru"} • ${userProfile?.totalDonations ?: 0} donation(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onEditProfile,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_edit_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Profile")
                    }
                }
            }
        }

        // Role Switcher for Demo
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active Role View (Demo Switcher)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = userProfile?.roleEnum == role,
                                onClick = { onSwitchRole(role) },
                                label = { Text(role.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.weight(1f).testTag("profile_role_${role.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Privacy & Deactivation Controls
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Privacy & Visibility", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share Contact Consent", style = MaterialTheme.typography.bodyMedium)
                            Text("Allow phone display on your donor listing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userProfile?.shareContactConsent ?: false,
                            onCheckedChange = onToggleConsent,
                            colors = SwitchDefaults.colors(checkedTrackColor = CrimsonPrimary),
                            modifier = Modifier.testTag("profile_consent_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Donor Profile Active", style = MaterialTheme.typography.bodyMedium)
                            Text("Turn off to deactivate & hide from donor search", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userProfile?.active ?: true,
                            onCheckedChange = onToggleActive,
                            colors = SwitchDefaults.colors(checkedTrackColor = AvailableGreen),
                            modifier = Modifier.testTag("profile_active_switch")
                        )
                    }
                }
            }
        }

        // Navigation Menu
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    ProfileRow("Donor Dashboard", Icons.Filled.VolunteerActivism, AvailableGreen, onOpenDonorDashboard, "menu_donor_dashboard")
                    ProfileRow("Donation History", Icons.Filled.History, ClinicalBlue, onOpenHistory, "menu_history")
                    ProfileRow("Admin Dashboard", Icons.Filled.AdminPanelSettings, CrimsonPrimary, onOpenAdminDashboard, "menu_admin_dashboard")
                    ProfileRow("AI Donation Assistant", Icons.Filled.SmartToy, ClinicalBlue, onOpenAiAssistant, "menu_ai_assistant")
                    ProfileRow("About LifeSaver & Blood Guide", Icons.Filled.Info, CrimsonPrimary, onOpenAbout, "menu_about")
                    ProfileRow("Contact Us & Helplines", Icons.Filled.ContactPhone, AvailableGreen, onOpenContact, "menu_contact")
                    ProfileRow("Reload Demo Sample Data", Icons.Filled.Dataset, Color(0xFFD97706), onSeedSampleData, "menu_seed_demo")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = CrimsonPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = CrimsonPrimary)
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ProfileRow(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit, tag: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
