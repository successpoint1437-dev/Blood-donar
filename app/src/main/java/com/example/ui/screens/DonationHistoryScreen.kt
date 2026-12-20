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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DonationResponse
import com.example.data.ResponseStatus
import com.example.data.UiState
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LifeSaverSubTopBar
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StatusPill
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.AvailableGreenContainer
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.ClinicalBlueContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.UrgentAmberContainer

@Composable
fun DonationHistoryScreen(
    responsesState: UiState<List<DonationResponse>>,
    onBack: () -> Unit,
    onMarkCompleted: (DonationResponse) -> Unit
) {
    Scaffold(
        topBar = { LifeSaverSubTopBar(title = "Donation History", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when (responsesState) {
            is UiState.Loading -> LoadingStateBox("Loading donation history...", Modifier.padding(padding))
            is UiState.Error -> EmptyStateCard(
                Icons.Filled.History, "Unable to load history", responsesState.message,
                modifier = Modifier.padding(padding).padding(16.dp)
            )
            is UiState.Success -> {
                val list = responsesState.data
                if (list.isEmpty()) {
                    Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                        EmptyStateCard(
                            Icons.Filled.History,
                            "No donation records yet",
                            "Accepted emergency requests and completed donations will appear in your timeline."
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(list, key = { it.id }) { resp ->
                            val (bg, fg) = when (resp.statusEnum) {
                                ResponseStatus.COMPLETED -> AvailableGreenContainer to AvailableGreen
                                ResponseStatus.ACCEPTED -> ClinicalBlueContainer to ClinicalBlue
                                ResponseStatus.PENDING -> UrgentAmberContainer to UrgentAmber
                                ResponseStatus.DECLINED -> Color(0xFFECEEF1) to TextMuted
                            }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        BloodGroupBadge(bloodGroup = resp.bloodGroup, size = 46.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(resp.hospitalName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                                StatusPill(resp.statusEnum.label, bg, fg)
                                            }
                                            Text(
                                                "${resp.patientLabel} • ${resp.units} unit(s) • ${resp.dateLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (resp.responseNote.isNotBlank()) {
                                        Text(resp.responseNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (resp.statusEnum == ResponseStatus.ACCEPTED) {
                                        Button(
                                            onClick = { onMarkCompleted(resp) },
                                            colors = ButtonDefaults.buttonColors(containerColor = AvailableGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mark_completed_${resp.id}")
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                            Text("Mark Donation Completed")
                                        }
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
}
