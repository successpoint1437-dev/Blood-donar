package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.NotificationHelper
import com.example.data.NotificationCategory
import com.example.data.UiState
import com.example.data.UserNotification
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.UrgentAmber

@Composable
fun NotificationsScreen(
    userProfile: UserProfile?,
    notificationsState: UiState<List<UserNotification>>,
    onMarkRead: (String) -> Unit,
    onSavePrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    var showPrefsDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Notifications", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Emergency alerts, donor updates & reminders",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showPrefsDialog = true },
                modifier = Modifier.testTag("notif_settings_button")
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "Notification settings", tint = CrimsonPrimary)
            }
        }

        when (notificationsState) {
            is UiState.Loading -> LoadingStateBox("Loading alerts...")
            is UiState.Error -> EmptyStateCard(
                Icons.Filled.Notifications, "Unable to load notifications", notificationsState.message,
                modifier = Modifier.padding(16.dp)
            )
            is UiState.Success -> {
                val list = notificationsState.data
                if (list.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            Icons.Filled.Notifications,
                            "All caught up!",
                            "New emergency blood requests and donor responses will appear here."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list, key = { it.id }) { notif ->
                            val (icon, tint) = when (notif.categoryEnum) {
                                NotificationCategory.EMERGENCY -> Icons.Filled.Emergency to CrimsonPrimary
                                NotificationCategory.RESPONSE -> Icons.Filled.VolunteerActivism to AvailableGreen
                                NotificationCategory.STATUS -> Icons.Filled.CheckCircle to ClinicalBlue
                                NotificationCategory.REMINDER -> Icons.Filled.Alarm to UrgentAmber
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!notif.read) onMarkRead(notif.id) }
                                    .testTag("notif_card_${notif.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.read) MaterialTheme.colorScheme.surface else CrimsonContainer.copy(alpha = 0.35f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                notif.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = if (notif.read) FontWeight.Medium else FontWeight.Bold
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(notif.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    if (showPrefsDialog) {
        var emergency by remember { mutableStateOf(userProfile?.notifyEmergency ?: true) }
        var responses by remember { mutableStateOf(userProfile?.notifyResponses ?: true) }
        var statusUpdates by remember { mutableStateOf(userProfile?.notifyStatusUpdates ?: true) }
        var reminders by remember { mutableStateOf(userProfile?.notifyReminders ?: true) }

        AlertDialog(
            onDismissRequest = { showPrefsDialog = false },
            title = { Text("Notification Consent & Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrefToggle("Emergency Blood Requests", emergency) { emergency = it }
                    PrefToggle("Donor Responses", responses) { responses = it }
                    PrefToggle("Request Status Updates", statusUpdates) { statusUpdates = it }
                    PrefToggle("Donation Reminders", reminders) { reminders = it }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                        TextButton(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Enable Android System Alerts", color = CrimsonPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSavePrefs(emergency, responses, statusUpdates, reminders)
                        showPrefsDialog = false
                    }
                ) { Text("Save", color = CrimsonPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showPrefsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PrefToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = CrimsonPrimary)
        )
    }
}
