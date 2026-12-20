package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    DONOR("Donor"),
    REQUESTER("Requester"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: REQUESTER
    }
}

enum class RequestPriority(val label: String) {
    CRITICAL("Critical"),
    URGENT("Urgent"),
    STANDARD("Standard");

    companion object {
        fun fromRaw(raw: String): RequestPriority =
            entries.firstOrNull { it.name == raw } ?: URGENT
    }
}

enum class RequestStatus(val label: String) {
    OPEN("Open"),
    MATCHED("Matched"),
    FULFILLED("Fulfilled"),
    CANCELLED("Cancelled"),
    FLAGGED("Flagged");

    companion object {
        fun fromRaw(raw: String): RequestStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ResponseStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    DECLINED("Declined"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): ResponseStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class NotificationCategory(val label: String) {
    EMERGENCY("Emergency"),
    RESPONSE("Donor Response"),
    STATUS("Status Update"),
    REMINDER("Reminder");

    companion object {
        fun fromRaw(raw: String): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: STATUS
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val mobile: String = "",
    val bloodGroup: String = "O+",
    val city: String = "Bengaluru",
    val area: String = "Indiranagar",
    val latitude: Double = 12.9784,
    val longitude: Double = 77.6408,
    val activeRole: String = "DONOR",
    val ageConfirmed: Boolean = true,
    val available: Boolean = true,
    val active: Boolean = true,
    val verified: Boolean = false,
    val shareContactConsent: Boolean = false,
    val notifyEmergency: Boolean = true,
    val notifyResponses: Boolean = true,
    val notifyStatusUpdates: Boolean = true,
    val notifyReminders: Boolean = true,
    val totalDonations: Int = 0,
    val lastDonationLabel: String = "Not yet recorded",
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(activeRole)
}

@Keep
@IgnoreExtraProperties
data class DonorListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val fullName: String = "",
    val bloodGroup: String = "O+",
    val city: String = "Bengaluru",
    val area: String = "",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val available: Boolean = true,
    val active: Boolean = true,
    val verified: Boolean = false,
    val ageConfirmed: Boolean = true,
    val shareContactConsent: Boolean = false,
    val contactPhone: String = "",
    val totalDonations: Int = 0,
    val lastDonationLabel: String = "Ready to donate",
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodRequest(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val patientLabel: String = "",
    val bloodGroup: String = "O+",
    val unitsNeeded: Int = 1,
    val hospitalName: String = "",
    val hospitalArea: String = "",
    val city: String = "Bengaluru",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val contactNumber: String = "",
    val priority: String = "URGENT",
    val notes: String = "",
    val status: String = "OPEN",
    val visibility: String = "PUBLIC",
    val aiUrgencyScore: Int = 60,
    val aiAssessment: String = "",
    val suspiciousFlag: Boolean = false,
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val priorityEnum: RequestPriority get() = RequestPriority.fromRaw(priority)
    val statusEnum: RequestStatus get() = RequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class DonationResponse(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val requesterId: String = "",
    val donorId: String = "",
    val donorName: String = "",
    val ownerId: String = "",
    val bloodGroup: String = "O+",
    val hospitalName: String = "",
    val patientLabel: String = "",
    val units: Int = 1,
    val status: String = "PENDING",
    val responseNote: String = "",
    val dateLabel: String = "",
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ResponseStatus get() = ResponseStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class HospitalLocation(
    @DocumentId val id: String = "",
    val name: String = "",
    val area: String = "",
    val city: String = "Bengaluru",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val helpline: String = "108",
    val hasBloodBank: Boolean = true,
    val sampleData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "STATUS",
    val read: Boolean = false,
    val relatedRequestId: String = "",
    val timeLabel: String = "Just now",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val categoryEnum: NotificationCategory get() = NotificationCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val subject: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiRequestAssessment(
    val urgencyScore: Int,
    val recommendedPriority: String,
    val suspiciousFlag: Boolean,
    val duplicateRiskReason: String,
    val summary: String
)

data class ChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val timestampLabel: String = ""
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
