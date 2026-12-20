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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.BloodCompatibility
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.LifeSaverSubTopBar
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegistrationScreen(
    existingProfile: UserProfile?,
    defaultName: String,
    defaultEmail: String,
    isSaving: Boolean,
    isEditMode: Boolean,
    onBack: (() -> Unit)?,
    onSubmit: (
        fullName: String,
        mobile: String,
        bloodGroup: String,
        city: String,
        area: String,
        role: UserRole,
        ageConfirmed: Boolean,
        available: Boolean,
        active: Boolean,
        shareContactConsent: Boolean
    ) -> Unit
) {
    var fullName by remember(existingProfile) {
        mutableStateOf(existingProfile?.fullName?.ifBlank { defaultName } ?: defaultName)
    }
    var mobile by remember(existingProfile) { mutableStateOf(existingProfile?.mobile ?: "") }
    var bloodGroup by remember(existingProfile) { mutableStateOf(existingProfile?.bloodGroup ?: "O+") }
    var city by remember(existingProfile) { mutableStateOf(existingProfile?.city ?: BloodCompatibility.DEFAULT_CITY) }
    var area by remember(existingProfile) { mutableStateOf(existingProfile?.area ?: "Indiranagar") }
    var role by remember(existingProfile) { mutableStateOf(existingProfile?.roleEnum ?: UserRole.DONOR) }
    var ageConfirmed by remember(existingProfile) { mutableStateOf(existingProfile?.ageConfirmed ?: true) }
    var available by remember(existingProfile) { mutableStateOf(existingProfile?.available ?: true) }
    var active by remember(existingProfile) { mutableStateOf(existingProfile?.active ?: true) }
    var shareConsent by remember(existingProfile) { mutableStateOf(existingProfile?.shareContactConsent ?: false) }

    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            if (onBack != null) {
                LifeSaverSubTopBar(
                    title = if (isEditMode) "Edit Profile" else "Complete Registration",
                    onBack = onBack
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEditMode) "Update your donor & account details" else "Welcome to LifeSaver",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Signed in as $defaultEmail. Your privacy choices are always in your control.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name *") },
                leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_full_name_input")
            )

            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it },
                label = { Text("Mobile Number *") },
                placeholder = { Text("+91 98765 43210") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("reg_mobile_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City *") },
                    leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_city_input")
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Area *") },
                    leadingIcon = { Icon(Icons.Filled.Place, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("reg_area_input")
                )
            }

            // Blood group picker
            Text("Blood Group *", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BloodCompatibility.ALL_GROUPS.forEach { group ->
                    val selected = bloodGroup == group
                    FilterChip(
                        selected = selected,
                        onClick = { bloodGroup = group },
                        label = { Text(group) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("reg_blood_$group")
                    )
                }
            }

            // Role selector (Demo switchable)
            Text("Account Role (Switchable for demo)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                UserRole.entries.forEach { item ->
                    FilterChip(
                        selected = role == item,
                        onClick = { role = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonContainer,
                            selectedLabelColor = CrimsonPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("reg_role_${item.name.lowercase()}")
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = ageConfirmed,
                            onCheckedChange = { ageConfirmed = it },
                            colors = CheckboxDefaults.colors(checkedColor = CrimsonPrimary)
                        )
                        Text(
                            "I confirm I am 18 years or older (donor eligibility must still be confirmed medically).",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = shareConsent,
                            onCheckedChange = { shareConsent = it },
                            colors = CheckboxDefaults.colors(checkedColor = CrimsonPrimary)
                        )
                        Text(
                            "I explicitly consent to sharing my mobile number with signed-in members during urgent matches.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Available to Donate", style = MaterialTheme.typography.titleSmall)
                            Text("Show me in nearby donor search results", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = available,
                            onCheckedChange = { available = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = CrimsonPrimary)
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = CrimsonPrimary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    when {
                        fullName.trim().length < 2 -> validationError = "Please enter your full name."
                        mobile.trim().length < 7 -> validationError = "Please enter a valid mobile number."
                        city.trim().isBlank() || area.trim().isBlank() -> validationError = "Please enter your city and area."
                        else -> {
                            validationError = null
                            onSubmit(
                                fullName, mobile, bloodGroup, city, area,
                                role, ageConfirmed, available, active, shareConsent
                            )
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("reg_submit_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text(if (isEditMode) "Save Profile Changes" else "Complete Registration & Enter App")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
