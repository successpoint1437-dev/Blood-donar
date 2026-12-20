package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.BloodCompatibility
import com.example.data.AiRequestAssessment
import com.example.data.BloodRequest
import com.example.data.HospitalLocation
import com.example.data.RequestPriority
import com.example.data.UiState
import com.example.ui.components.LifeSaverSubTopBar
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.ClinicalBlue
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.UrgentAmberContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyRequestScreen(
    defaultContact: String,
    hospitals: List<HospitalLocation>,
    existingRequests: List<BloodRequest>,
    assessmentState: UiState<AiRequestAssessment>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onRunAiScreen: (
        patientLabel: String,
        bloodGroup: String,
        units: Int,
        hospitalName: String,
        hospitalArea: String,
        priority: String,
        notes: String,
        existingSummary: String
    ) -> Unit,
    onResetAiScreen: () -> Unit,
    onSubmitRequest: (
        patientLabel: String,
        bloodGroup: String,
        units: Int,
        hospitalName: String,
        hospitalArea: String,
        city: String,
        lat: Double,
        lng: Double,
        contact: String,
        priority: RequestPriority,
        notes: String,
        assessment: AiRequestAssessment?
    ) -> Unit
) {
    var patientLabel by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("O-") }
    var unitsText by remember { mutableStateOf("2") }
    var hospitalName by remember { mutableStateOf(hospitals.firstOrNull()?.name ?: "") }
    var hospitalArea by remember { mutableStateOf(hospitals.firstOrNull()?.area ?: "Indiranagar") }
    var contact by remember { mutableStateOf(defaultContact) }
    var priority by remember { mutableStateOf(RequestPriority.CRITICAL) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun validate(): Boolean {
        val units = unitsText.toIntOrNull()
        validationError = when {
            patientLabel.trim().length < 2 -> "Enter patient initials or a short reference label (avoid full sensitive info)."
            units == null || units !in 1..20 -> "Units requested must be between 1 and 20."
            hospitalName.trim().length < 2 -> "Please enter or choose the hospital name."
            hospitalArea.trim().isBlank() -> "Please enter the hospital area."
            contact.trim().length < 7 -> "Please provide a valid contact phone number."
            else -> null
        }
        return validationError == null
    }

    Scaffold(
        topBar = { LifeSaverSubTopBar(title = "Emergency Blood Request", onBack = onBack) },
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
            MedicalDisclaimerBanner()

            OutlinedTextField(
                value = patientLabel,
                onValueChange = { patientLabel = it },
                label = { Text("Patient Reference / Initials *") },
                placeholder = { Text("e.g., Patient A.K. (privacy-safe)") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("req_patient_input")
            )

            Text("Required Blood Group *", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BloodCompatibility.ALL_GROUPS.forEach { group ->
                    FilterChip(
                        selected = bloodGroup == group,
                        onClick = { bloodGroup = group },
                        label = { Text(group) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("req_blood_$group")
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Units Needed *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.45f).testTag("req_units_input")
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Contact Phone *") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(0.55f).testTag("req_contact_input")
                )
            }

            if (hospitals.isNotEmpty()) {
                Text("Quick Select Hospital", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    hospitals.take(4).forEach { hosp ->
                        FilterChip(
                            selected = hospitalName == hosp.name,
                            onClick = {
                                hospitalName = hosp.name
                                hospitalArea = hosp.area
                            },
                            label = { Text(hosp.name.substringBefore(" Hospital").substringBefore(" Trauma")) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = hospitalName,
                onValueChange = { hospitalName = it },
                label = { Text("Hospital Name *") },
                leadingIcon = { Icon(Icons.Filled.LocalHospital, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("req_hospital_input")
            )

            OutlinedTextField(
                value = hospitalArea,
                onValueChange = { hospitalArea = it },
                label = { Text("Hospital Area / Location *") },
                leadingIcon = { Icon(Icons.Filled.Place, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("req_area_input")
            )

            Text("Emergency Priority *", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RequestPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = when (p) {
                                RequestPriority.CRITICAL -> CrimsonPrimary
                                RequestPriority.URGENT -> UrgentAmber
                                RequestPriority.STANDARD -> ClinicalBlue
                            },
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).testTag("req_priority_${p.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Additional Information (Ward / Desk)") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("req_notes_input")
            )

            if (validationError != null) {
                Text(validationError.orEmpty(), color = CrimsonPrimary, style = MaterialTheme.typography.bodySmall)
            }

            if (assessmentState is UiState.Error) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = UrgentAmberContainer),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = assessmentState.message,
                        color = UrgentAmber,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    if (validate()) {
                        val summary = existingRequests.take(5).joinToString("; ") {
                            "${it.bloodGroup} ${it.unitsNeeded}u at ${it.hospitalName} (${it.patientLabel})"
                        }
                        onRunAiScreen(
                            patientLabel, bloodGroup, unitsText.toIntOrNull() ?: 1,
                            hospitalName, hospitalArea, priority.name, notes, summary
                        )
                    }
                },
                enabled = assessmentState !is UiState.Loading && !isSaving,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ClinicalBlue),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("req_ai_screen_button")
            ) {
                if (assessmentState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ClinicalBlue, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Running AI Urgency & Duplicate Check...", color = ClinicalBlue)
                } else {
                    Icon(Icons.Filled.SmartToy, contentDescription = null, tint = ClinicalBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Priority & Duplicate Check", color = ClinicalBlue)
                }
            }

            Button(
                onClick = {
                    if (validate()) {
                        val matchedHosp = hospitals.firstOrNull { it.name.equals(hospitalName.trim(), ignoreCase = true) }
                        val coords = if (matchedHosp != null) Pair(matchedHosp.latitude, matchedHosp.longitude)
                        else BloodCompatibility.approximateCoordsForArea(hospitalArea)
                        onSubmitRequest(
                            patientLabel, bloodGroup, unitsText.toIntOrNull() ?: 1,
                            hospitalName, hospitalArea, BloodCompatibility.DEFAULT_CITY,
                            coords.first, coords.second, contact, priority, notes,
                            (assessmentState as? UiState.Success)?.data
                        )
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("req_submit_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publishing Request...")
                } else {
                    Icon(Icons.Filled.Emergency, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Emergency Request")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (assessmentState is UiState.Success) {
        val assessment = assessmentState.data
        AlertDialog(
            onDismissRequest = onResetAiScreen,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.SmartToy, contentDescription = null, tint = ClinicalBlue)
                    Text("AI Triage Assessment")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (assessment.suspiciousFlag) UrgentAmberContainer else AvailableGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (assessment.suspiciousFlag) "Review Flagged: ${assessment.duplicateRiskReason}"
                            else "Urgency Score: ${assessment.urgencyScore}/100 • Priority: ${assessment.recommendedPriority}",
                            color = if (assessment.suspiciousFlag) UrgentAmber else AvailableGreen,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(assessment.summary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Note: Clinicians and blood banks always confirm final compatibility and eligibility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val matchedHosp = hospitals.firstOrNull { it.name.equals(hospitalName.trim(), ignoreCase = true) }
                        val coords = if (matchedHosp != null) Pair(matchedHosp.latitude, matchedHosp.longitude)
                        else BloodCompatibility.approximateCoordsForArea(hospitalArea)
                        onSubmitRequest(
                            patientLabel, bloodGroup, unitsText.toIntOrNull() ?: 1,
                            hospitalName, hospitalArea, BloodCompatibility.DEFAULT_CITY,
                            coords.first, coords.second, contact, priority, notes, assessment
                        )
                        onResetAiScreen()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Text("Publish Request")
                }
            },
            dismissButton = {
                TextButton(onClick = onResetAiScreen) { Text("Edit Form") }
            }
        )
    }
}
