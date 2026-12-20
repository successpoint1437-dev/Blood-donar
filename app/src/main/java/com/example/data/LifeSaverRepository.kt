package com.example.data

import android.content.Context
import com.example.R
import com.example.core.BloodCompatibility
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LifeSaverRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    fun currentUserEmail(): String = auth.currentUser?.email.orEmpty()
    fun currentUserDisplayName(): String = auth.currentUser?.displayName.orEmpty()
    fun isServerAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == "abhishekgundala01@gmail.com"
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeActiveDonors(): Flow<List<DonorListing>> = flow {
        val uid = requireUserId()
        val path = "donors"
        emitAll(
            db.collection("donors")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DonorListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeBloodRequests(): Flow<List<BloodRequest>> = flow {
        val uid = requireUserId()
        val path = "bloodRequests"
        emitAll(
            db.collection("bloodRequests")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<BloodRequest> { it.aiUrgencyScore }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeHospitals(): Flow<List<HospitalLocation>> = flow {
        val uid = requireUserId()
        val path = "hospitals"
        emitAll(
            db.collection("hospitals")
                .whereIn("hasBloodBank", listOf(true, false))
                .snapshots()
                .map { snap ->
                    snap.toObjects(HospitalLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(): Flow<List<UserNotification>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeDonationResponses(): Flow<List<DonationResponse>> = flow {
        val uid = requireUserId()
        val path = "donationResponses"
        val byOwner = db.collection("donationResponses")
            .whereEqualTo("ownerId", uid).snapshots()
            .map { it.toObjects(DonationResponse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val byDonor = db.collection("donationResponses")
            .whereEqualTo("donorId", uid).snapshots()
            .map { it.toObjects(DonationResponse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val byRequester = db.collection("donationResponses")
            .whereEqualTo("requesterId", uid).snapshots()
            .map { it.toObjects(DonationResponse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        emitAll(
            combine(byOwner, byDonor, byRequester) { a, b, c ->
                (a + b + c)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }.logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        if (!isServerAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users")
        )
    }

    suspend fun seedSampleData(): Result<Int> {
        return try {
            val uid = requireUserId()
            SampleDataSeeder.seedIfEmpty(db, uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed")
            Result.failure(e)
        }
    }

    suspend fun saveUserProfileAndDonor(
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
        existingProfile: UserProfile?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val coords = BloodCompatibility.approximateCoordsForArea(area)
            val safeName = fullName.trim().take(100)
            val safeMobile = mobile.trim().take(30)
            val safeCity = city.trim().ifBlank { BloodCompatibility.DEFAULT_CITY }.take(80)
            val safeArea = area.trim().ifBlank { "Central" }.take(100)

            val userRef = db.collection("users").document(uid)
            val existingSnap = existingProfile ?: userRef.get().await()
                .takeIf { it.exists() }
                ?.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            if (existingSnap == null) {
                val createMap = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "email" to (auth.currentUser?.email ?: "user@lifesaver.app").take(160),
                    "mobile" to safeMobile,
                    "bloodGroup" to bloodGroup,
                    "city" to safeCity,
                    "area" to safeArea,
                    "latitude" to coords.first,
                    "longitude" to coords.second,
                    "activeRole" to role.name,
                    "ageConfirmed" to ageConfirmed,
                    "available" to available,
                    "active" to active,
                    "verified" to false,
                    "shareContactConsent" to shareContactConsent,
                    "notifyEmergency" to true,
                    "notifyResponses" to true,
                    "notifyStatusUpdates" to true,
                    "notifyReminders" to true,
                    "totalDonations" to 0,
                    "lastDonationLabel" to "Not yet recorded",
                    "profileCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "fullName" to safeName,
                    "mobile" to safeMobile,
                    "bloodGroup" to bloodGroup,
                    "city" to safeCity,
                    "area" to safeArea,
                    "latitude" to coords.first,
                    "longitude" to coords.second,
                    "activeRole" to role.name,
                    "ageConfirmed" to ageConfirmed,
                    "available" to available,
                    "active" to active,
                    "shareContactConsent" to shareContactConsent,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(updateMap).await()
            }

            // Sync public-safe donor listing (phone stripped unless consent == true)
            val donorRef = db.collection("donors").document(uid)
            val donorSnap = donorRef.get().await()
            val phoneForDirectory = if (shareContactConsent) safeMobile else ""
            if (!donorSnap.exists()) {
                val donorCreate = mutableMapOf<String, Any?>(
                    "ownerId" to uid,
                    "fullName" to safeName,
                    "bloodGroup" to bloodGroup,
                    "city" to safeCity,
                    "area" to safeArea,
                    "latitude" to coords.first,
                    "longitude" to coords.second,
                    "available" to available,
                    "active" to active,
                    "verified" to false,
                    "ageConfirmed" to ageConfirmed,
                    "shareContactConsent" to shareContactConsent,
                    "contactPhone" to phoneForDirectory,
                    "totalDonations" to (existingSnap?.totalDonations ?: 0),
                    "lastDonationLabel" to (existingSnap?.lastDonationLabel ?: "Ready to donate"),
                    "sampleData" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                donorRef.set(donorCreate.filterValues { it != null }).await()
            } else {
                donorRef.update(
                    mapOf(
                        "fullName" to safeName,
                        "bloodGroup" to bloodGroup,
                        "city" to safeCity,
                        "area" to safeArea,
                        "latitude" to coords.first,
                        "longitude" to coords.second,
                        "available" to available,
                        "active" to active,
                        "ageConfirmed" to ageConfirmed,
                        "shareContactConsent" to shareContactConsent,
                        "contactPhone" to phoneForDirectory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRole(role: UserRole): Result<Unit> = updateUserFields(mapOf("activeRole" to role.name))

    suspend fun updateAvailability(available: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val donorRef = db.collection("donors").document(uid)
            if (donorRef.get().await().exists()) {
                donorRef.update(mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/availability")
            Result.failure(e)
        }
    }

    suspend fun updateDonorActive(active: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf("active" to active, "available" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val donorRef = db.collection("donors").document(uid)
            if (donorRef.get().await().exists()) {
                donorRef.update(
                    mapOf("active" to active, "available" to active, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/active")
            Result.failure(e)
        }
    }

    suspend fun updateContactConsent(consent: Boolean, phone: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf("shareContactConsent" to consent, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val donorRef = db.collection("donors").document(uid)
            if (donorRef.get().await().exists()) {
                donorRef.update(
                    mapOf(
                        "shareContactConsent" to consent,
                        "contactPhone" to (if (consent) phone.trim().take(30) else ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/consent")
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPrefs(
        emergency: Boolean,
        responses: Boolean,
        statusUpdates: Boolean,
        reminders: Boolean
    ): Result<Unit> = updateUserFields(
        mapOf(
            "notifyEmergency" to emergency,
            "notifyResponses" to responses,
            "notifyStatusUpdates" to statusUpdates,
            "notifyReminders" to reminders
        )
    )

    private suspend fun updateUserFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val payload = fields.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createBloodRequest(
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
        assessment: AiRequestAssessment?
    ): Result<String> {
        var path = "bloodRequests"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("bloodRequests").document()
            path = docRef.path
            val safeUnits = unitsNeeded.coerceIn(1, 20)
            val defaultScore = when (priority) {
                RequestPriority.CRITICAL -> 92
                RequestPriority.URGENT -> 75
                RequestPriority.STANDARD -> 48
            }
            val payload = mapOf(
                "requesterId" to uid,
                "patientLabel" to patientLabel.trim().take(80),
                "bloodGroup" to bloodGroup,
                "unitsNeeded" to safeUnits,
                "hospitalName" to hospitalName.trim().take(120),
                "hospitalArea" to hospitalArea.trim().take(120),
                "city" to city.trim().ifBlank { BloodCompatibility.DEFAULT_CITY }.take(80),
                "latitude" to latitude,
                "longitude" to longitude,
                "contactNumber" to contactNumber.trim().take(30),
                "priority" to (assessment?.recommendedPriority?.takeIf { it in listOf("CRITICAL", "URGENT", "STANDARD") } ?: priority.name),
                "notes" to notes.trim().take(500),
                "status" to if (assessment?.suspiciousFlag == true) "FLAGGED" else "OPEN",
                "visibility" to "PUBLIC",
                "aiUrgencyScore" to (assessment?.urgencyScore?.coerceIn(0, 100) ?: defaultScore),
                "aiAssessment" to (assessment?.summary ?: "Submitted without AI screening.").take(500),
                "suspiciousFlag" to (assessment?.suspiciousFlag ?: false),
                "sampleData" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            // Create local user inbox confirmation notification
            pushNotification(
                title = "Emergency Request Posted ($bloodGroup)",
                body = "${safeUnits} unit(s) requested at ${hospitalName.trim()} for ${patientLabel.trim()}.",
                category = NotificationCategory.EMERGENCY,
                relatedRequestId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToBloodRequest(
        request: BloodRequest,
        donorName: String,
        status: ResponseStatus,
        note: String = ""
    ): Result<Unit> {
        var path = "donationResponses"
        return try {
            val uid = requireUserId()
            val respRef = db.collection("donationResponses").document()
            path = respRef.path
            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
            val payload = mapOf(
                "requestId" to request.id,
                "requesterId" to request.requesterId,
                "donorId" to uid,
                "donorName" to donorName.ifBlank { "LifeSaver Donor" }.take(100),
                "ownerId" to uid,
                "bloodGroup" to request.bloodGroup,
                "hospitalName" to request.hospitalName.take(120),
                "patientLabel" to request.patientLabel.take(80),
                "units" to request.unitsNeeded.coerceIn(1, 20),
                "status" to status.name,
                "responseNote" to note.trim().take(300),
                "dateLabel" to dateStr,
                "sampleData" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            respRef.set(payload).await()

            if (status == ResponseStatus.ACCEPTED && request.status == "OPEN") {
                db.collection("bloodRequests").document(request.id).update(
                    mapOf("status" to "MATCHED", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }

            pushNotification(
                title = if (status == ResponseStatus.ACCEPTED) "You Accepted a Blood Request" else "Request Declined",
                body = "${request.bloodGroup} at ${request.hospitalName} (${request.patientLabel}).",
                category = NotificationCategory.RESPONSE,
                relatedRequestId = request.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectDonorRequest(
        donor: DonorListing,
        requesterName: String,
        bloodGroup: String,
        hospitalName: String
    ): Result<Unit> {
        var path = "donationResponses"
        return try {
            val uid = requireUserId()
            val ref = db.collection("donationResponses").document()
            path = ref.path
            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
            ref.set(
                mapOf(
                    "requestId" to "direct_${donor.id}",
                    "requesterId" to uid,
                    "donorId" to donor.id,
                    "donorName" to donor.fullName.take(100),
                    "ownerId" to uid,
                    "bloodGroup" to bloodGroup,
                    "hospitalName" to hospitalName.ifBlank { "Local Hospital" }.take(120),
                    "patientLabel" to "Requested by ${requesterName.ifBlank { "Member" }}".take(80),
                    "units" to 1,
                    "status" to "PENDING",
                    "responseNote" to "Direct donation request sent via LifeSaver.",
                    "dateLabel" to dateStr,
                    "sampleData" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            pushNotification(
                title = "Donation Request Sent",
                body = "Invited ${donor.fullName} ($bloodGroup) in ${donor.area} to coordinate.",
                category = NotificationCategory.STATUS
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markDonationCompleted(response: DonationResponse, currentTotalDonations: Int): Result<Unit> {
        return try {
            val uid = requireUserId()
            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
            db.collection("donationResponses").document(response.id).update(
                mapOf(
                    "status" to "COMPLETED",
                    "dateLabel" to dateStr,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val newTotal = (currentTotalDonations + 1).coerceAtMost(500)
            db.collection("users").document(uid).update(
                mapOf(
                    "totalDonations" to newTotal,
                    "lastDonationLabel" to dateStr,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val donorRef = db.collection("donors").document(uid)
            if (donorRef.get().await().exists()) {
                donorRef.update(
                    mapOf(
                        "totalDonations" to newTotal,
                        "lastDonationLabel" to dateStr,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            pushNotification(
                title = "Thank You for Donating!",
                body = "Donation at ${response.hospitalName} marked completed. Rest well and hydrate!",
                category = NotificationCategory.REMINDER
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "donationResponses/${response.id}")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    suspend fun pushNotification(
        title: String,
        body: String,
        category: NotificationCategory,
        relatedRequestId: String = ""
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            db.collection("users").document(uid).collection("notifications").document()
                .set(
                    mapOf(
                        "title" to title.take(120),
                        "body" to body.take(400),
                        "category" to category.name,
                        "read" to false,
                        "relatedRequestId" to relatedRequestId.take(128),
                        "timeLabel" to timeLabel,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    // --- Admin Moderation Actions ---
    suspend fun adminSetDonorVerified(donorId: String, verified: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("donors").document(donorId).update(
                mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "donors/$donorId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateRequestStatus(requestId: String, status: RequestStatus): Result<Unit> {
        return try {
            requireUserId()
            db.collection("bloodRequests").document(requestId).update(
                mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bloodRequests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun deleteBloodRequest(requestId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("bloodRequests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "bloodRequests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun submitSupportMessage(
        senderName: String,
        subject: String,
        message: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("supportMessages").document().set(
                mapOf(
                    "userId" to uid,
                    "senderName" to senderName.trim().take(100),
                    "senderEmail" to (auth.currentUser?.email ?: "member@lifesaver.app").take(160),
                    "subject" to subject.trim().take(120),
                    "message" to message.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "supportMessages")
            Result.failure(e)
        }
    }
}
