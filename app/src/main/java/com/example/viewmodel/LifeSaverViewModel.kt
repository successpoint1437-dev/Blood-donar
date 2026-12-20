package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.BloodCompatibility
import com.example.data.AiRequestAssessment
import com.example.data.BloodRequest
import com.example.data.DonationResponse
import com.example.data.DonorListing
import com.example.data.HospitalLocation
import com.example.data.LifeSaverRepository
import com.example.data.RequestPriority
import com.example.data.RequestStatus
import com.example.data.ResponseStatus
import com.example.data.UiState
import com.example.data.UserNotification
import com.example.data.UserProfile
import com.example.data.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LifeSaverViewModel(
    private val repository: LifeSaverRepository
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile().toUiState("Unable to load user profile.")

    val donorsState: StateFlow<UiState<List<DonorListing>>> =
        repository.observeActiveDonors().toUiState("Unable to load donors.")

    val requestsState: StateFlow<UiState<List<BloodRequest>>> =
        repository.observeBloodRequests().toUiState("Unable to load blood requests.")

    val hospitalsState: StateFlow<UiState<List<HospitalLocation>>> =
        repository.observeHospitals().toUiState("Unable to load hospitals.")

    val notificationsState: StateFlow<UiState<List<UserNotification>>> =
        repository.observeNotifications().toUiState("Unable to load notifications.")

    val responsesState: StateFlow<UiState<List<DonationResponse>>> =
        repository.observeDonationResponses().toUiState("Unable to load donation history.")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsersForAdmin().toUiState("Unable to load user directory.")

    private val _userLocation = MutableStateFlow(
        Pair(BloodCompatibility.DEFAULT_LAT, BloodCompatibility.DEFAULT_LNG)
    )
    val userLocation: StateFlow<Pair<Double, Double>> = _userLocation.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var seededOnce = false

    val isServerAdmin: Boolean get() = repository.isServerAdmin()
    val currentUserEmail: String get() = repository.currentUserEmail()
    val currentUserDisplayName: String get() = repository.currentUserDisplayName()

    init {
        ensureSampleDataSeeded()
    }

    fun updateUserLocation(lat: Double, lng: Double) {
        _userLocation.value = Pair(lat, lng)
    }

    fun ensureSampleDataSeeded() {
        if (seededOnce) return
        seededOnce = true
        viewModelScope.launch {
            repository.seedSampleData()
        }
    }

    fun reseedSampleData() {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.seedSampleData()
            _isSaving.value = false
            res.onSuccess { count ->
                val msg = if (count > 0) "Loaded $count sample records." else "Sample data is already loaded."
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to load sample data.")
            }
        }
    }

    fun saveProfile(
        fullName: String,
        mobile: String,
        bloodGroup: String,
        city: String,
        area: String,
        role: UserRole,
        ageConfirmed: Boolean,
        available: Boolean,
        active: Boolean,
        shareContactConsent: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val existing = (userProfileState.value as? UiState.Success)?.data
            val res = repository.saveUserProfileAndDonor(
                fullName = fullName,
                mobile = mobile,
                bloodGroup = bloodGroup,
                city = city,
                area = area,
                role = role,
                ageConfirmed = ageConfirmed,
                available = available,
                active = active,
                shareContactConsent = shareContactConsent,
                existingProfile = existing
            )
            _isSaving.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Profile saved successfully.")
                onComplete()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not save profile.")
            }
        }
    }

    fun switchRole(role: UserRole) {
        viewModelScope.launch {
            val res = repository.updateRole(role)
            res.onSuccess { _snackbarEvents.tryEmit("Switched to ${role.label} view.") }
                .onFailure { _snackbarEvents.tryEmit("Failed to switch role.") }
        }
    }

    fun setAvailability(available: Boolean) {
        viewModelScope.launch {
            val res = repository.updateAvailability(available)
            res.onSuccess {
                _snackbarEvents.tryEmit(if (available) "You are now available to donate." else "Availability paused.")
            }.onFailure { _snackbarEvents.tryEmit("Failed to update availability.") }
        }
    }

    fun setDonorActive(active: Boolean) {
        viewModelScope.launch {
            val res = repository.updateDonorActive(active)
            res.onSuccess {
                _snackbarEvents.tryEmit(
                    if (active) "Donor profile reactivated." else "Donor profile deactivated and hidden from searches."
                )
            }.onFailure { _snackbarEvents.tryEmit("Failed to update profile visibility.") }
        }
    }

    fun setContactConsent(consent: Boolean, phone: String) {
        viewModelScope.launch {
            val res = repository.updateContactConsent(consent, phone)
            res.onSuccess {
                _snackbarEvents.tryEmit(
                    if (consent) "Contact sharing enabled for matched requests." else "Contact number hidden from directory."
                )
            }.onFailure { _snackbarEvents.tryEmit("Could not update privacy consent.") }
        }
    }

    fun saveNotificationPrefs(
        emergency: Boolean,
        responses: Boolean,
        statusUpdates: Boolean,
        reminders: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateNotificationPrefs(emergency, responses, statusUpdates, reminders)
            res.onSuccess { _snackbarEvents.tryEmit("Notification preferences updated.") }
                .onFailure { _snackbarEvents.tryEmit("Failed to update notification settings.") }
        }
    }

    fun submitBloodRequest(
        patientLabel: String,
        bloodGroup: String,
        unitsNeeded: Int,
        hospitalName: String,
        hospitalArea: String,
        city: String,
        latitude: Double,
        longitude: Double,
        contactNumber: String,
        priority: RequestPriority,
        notes: String,
        assessment: AiRequestAssessment?,
        onSubmitted: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.createBloodRequest(
                patientLabel, bloodGroup, unitsNeeded, hospitalName, hospitalArea, city,
                latitude, longitude, contactNumber, priority, notes, assessment
            )
            _isSaving.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(
                    if (assessment?.suspiciousFlag == true) {
                        "Request submitted and flagged for admin review."
                    } else {
                        "Emergency blood request published!"
                    }
                )
                onSubmitted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to publish request.")
            }
        }
    }

    fun respondToRequest(request: BloodRequest, status: ResponseStatus, note: String = "") {
        val donorName = (userProfileState.value as? UiState.Success)?.data?.fullName
            ?.ifBlank { currentUserDisplayName } ?: "LifeSaver Donor"
        viewModelScope.launch {
            val res = repository.respondToBloodRequest(request, donorName, status, note)
            res.onSuccess {
                _snackbarEvents.tryEmit(
                    if (status == ResponseStatus.ACCEPTED) "Accepted! Coordinate directly with ${request.hospitalName}."
                    else "Request declined."
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not save response.")
            }
        }
    }

    fun sendDirectDonorRequest(donor: DonorListing, bloodGroup: String, hospitalName: String) {
        val requesterName = (userProfileState.value as? UiState.Success)?.data?.fullName
            ?.ifBlank { currentUserDisplayName } ?: "Requester"
        viewModelScope.launch {
            val res = repository.sendDirectDonorRequest(donor, requesterName, bloodGroup, hospitalName)
            res.onSuccess {
                _snackbarEvents.tryEmit("Donation request sent to ${donor.fullName}.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to send request.")
            }
        }
    }

    fun markCompleted(response: DonationResponse) {
        val currentTotal = (userProfileState.value as? UiState.Success)?.data?.totalDonations ?: 0
        viewModelScope.launch {
            val res = repository.markDonationCompleted(response, currentTotal)
            res.onSuccess {
                _snackbarEvents.tryEmit("Donation marked completed. Thank you for saving a life!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not update donation status.")
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun adminVerifyDonor(donorId: String, verified: Boolean) {
        viewModelScope.launch {
            val res = repository.adminSetDonorVerified(donorId, verified)
            res.onSuccess {
                _snackbarEvents.tryEmit(if (verified) "Donor verified." else "Verification removed.")
            }.onFailure {
                _snackbarEvents.tryEmit("Admin permission required to modify donor verification.")
            }
        }
    }

    fun adminSetRequestStatus(requestId: String, status: RequestStatus) {
        viewModelScope.launch {
            val res = repository.adminUpdateRequestStatus(requestId, status)
            res.onSuccess { _snackbarEvents.tryEmit("Request updated to ${status.label}.") }
                .onFailure { _snackbarEvents.tryEmit("Admin permission required to update this request.") }
        }
    }

    fun deleteRequest(requestId: String) {
        viewModelScope.launch {
            val res = repository.deleteBloodRequest(requestId)
            res.onSuccess { _snackbarEvents.tryEmit("Request removed.") }
                .onFailure { _snackbarEvents.tryEmit("Permission denied to delete this request.") }
        }
    }

    fun sendSupportMessage(subject: String, message: String, onSuccess: () -> Unit) {
        val name = (userProfileState.value as? UiState.Success)?.data?.fullName
            ?.ifBlank { currentUserDisplayName } ?: "LifeSaver Member"
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.submitSupportMessage(name, subject, message)
            _isSaving.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Support inquiry sent. Thank you!")
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not send message.")
            }
        }
    }
}
