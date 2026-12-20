package com.example.data

import com.example.core.BloodCompatibility
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object SampleDataSeeder {

    suspend fun seedIfEmpty(db: FirebaseFirestore, uid: String): Result<Int> {
        return try {
            val hospitalsSnap = db.collection("hospitals")
                .whereIn("hasBloodBank", listOf(true, false))
                .limit(1)
                .get()
                .await()
            val donorsSnap = db.collection("donors")
                .whereEqualTo("active", true)
                .limit(1)
                .get()
                .await()

            var written = 0
            val batch = db.batch()

            if (hospitalsSnap.isEmpty) {
                val hospitals = listOf(
                    Triple("sample_hosp_1", "St. Martha's Trauma Center", Triple("MG Road", 12.9739, 77.5880)) to "080-22275081",
                    Triple("sample_hosp_2", "Manipal Hospital", Triple("Indiranagar", 12.9592, 77.6480)) to "080-25024444",
                    Triple("sample_hosp_3", "Victoria Blood Bank", Triple("Jayanagar", 12.9634, 77.5740)) to "104",
                    Triple("sample_hosp_4", "Apollo Specialty Hospital", Triple("Koramangala", 12.9317, 77.6147)) to "080-26304050",
                    Triple("sample_hosp_5", "Aster CMI Blood Center", Triple("Hebbal", 13.0545, 77.5917)) to "080-43420100"
                )
                for ((info, phone) in hospitals) {
                    val (docId, name, loc) = info
                    val (area, lat, lng) = loc
                    batch.set(
                        db.collection("hospitals").document(docId),
                        mapOf(
                            "name" to name,
                            "area" to area,
                            "city" to BloodCompatibility.DEFAULT_CITY,
                            "latitude" to lat,
                            "longitude" to lng,
                            "helpline" to phone,
                            "hasBloodBank" to true,
                            "sampleData" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    written++
                }
            }

            if (donorsSnap.isEmpty) {
                data class SeedDonor(
                    val docId: String,
                    val name: String,
                    val group: String,
                    val area: String,
                    val lat: Double,
                    val lng: Double,
                    val available: Boolean,
                    val verified: Boolean,
                    val consent: Boolean,
                    val phone: String,
                    val count: Int,
                    val last: String
                )
                val donors = listOf(
                    SeedDonor("sample_donor_1", "Aarav Nair", "O-", "Indiranagar", 12.9784, 77.6408, true, true, true, "+91 98450 11223", 6, "Jul 2026"),
                    SeedDonor("sample_donor_2", "Priya Kulkarni", "A+", "Koramangala", 12.9352, 77.6245, true, true, true, "+91 98450 22334", 4, "Aug 2026"),
                    SeedDonor("sample_donor_3", "Rohan Deshmukh", "B+", "MG Road", 12.9756, 77.6066, true, false, false, "", 2, "May 2026"),
                    SeedDonor("sample_donor_4", "Sneha Reddy", "AB+", "Jayanagar", 12.9250, 77.5938, true, true, true, "+91 98450 44556", 5, "Sep 2026"),
                    SeedDonor("sample_donor_5", "Vikram Menon", "O+", "HSR Layout", 12.9121, 77.6446, true, true, false, "", 8, "Jun 2026"),
                    SeedDonor("sample_donor_6", "Ananya Iyer", "A-", "Malleshwaram", 13.0031, 77.5643, false, true, true, "+91 98450 66778", 3, "Nov 2026"),
                    SeedDonor("sample_donor_7", "Karthik Rao", "B-", "Hebbal", 13.0358, 77.5970, true, false, true, "+91 98450 77889", 1, "Mar 2026"),
                    SeedDonor("sample_donor_8", "Meera Joshi", "AB-", "Whitefield", 12.9698, 77.7499, true, true, true, "+91 98450 88990", 4, "Apr 2026")
                )
                for (d in donors) {
                    val map = mutableMapOf<String, Any?>(
                        "ownerId" to uid,
                        "fullName" to d.name,
                        "bloodGroup" to d.group,
                        "city" to BloodCompatibility.DEFAULT_CITY,
                        "area" to d.area,
                        "latitude" to d.lat,
                        "longitude" to d.lng,
                        "available" to d.available,
                        "active" to true,
                        "verified" to false, // Client creates unverified per rules; admin can verify
                        "ageConfirmed" to true,
                        "shareContactConsent" to d.consent,
                        "totalDonations" to d.count,
                        "lastDonationLabel" to d.last,
                        "sampleData" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (d.consent && d.phone.isNotBlank()) {
                        map["contactPhone"] = d.phone
                    }
                    batch.set(db.collection("donors").document(d.docId), map.filterValues { it != null })
                    written++
                }
            }

            val reqSnap = db.collection("bloodRequests")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(1)
                .get()
                .await()

            if (reqSnap.isEmpty) {
                val sampleRequests = listOf(
                    mapOf(
                        "id" to "sample_req_1",
                        "patientLabel" to "Patient R.M.",
                        "bloodGroup" to "O-",
                        "unitsNeeded" to 2,
                        "hospitalName" to "Manipal Hospital",
                        "hospitalArea" to "Indiranagar",
                        "latitude" to 12.9592,
                        "longitude" to 77.6480,
                        "contactNumber" to "+91 99001 12233",
                        "priority" to "CRITICAL",
                        "notes" to "Trauma ICU surgery scheduled within 4 hours. Please coordinate at Blood Bank Desk B.",
                        "status" to "OPEN",
                        "aiUrgencyScore" to 94,
                        "aiAssessment" to "High priority due to universal O- demand and immediate surgical timeline.",
                        "suspiciousFlag" to false
                    ),
                    mapOf(
                        "id" to "sample_req_2",
                        "patientLabel" to "Patient S.K.",
                        "bloodGroup" to "A+",
                        "unitsNeeded" to 1,
                        "hospitalName" to "Apollo Specialty Hospital",
                        "hospitalArea" to "Koramangala",
                        "latitude" to 12.9317,
                        "longitude" to 77.6147,
                        "contactNumber" to "+91 99002 33445",
                        "priority" to "URGENT",
                        "notes" to "Post-operative support needed by tomorrow morning.",
                        "status" to "OPEN",
                        "aiUrgencyScore" to 78,
                        "aiAssessment" to "Urgent single-unit request at verified specialty center.",
                        "suspiciousFlag" to false
                    ),
                    mapOf(
                        "id" to "sample_req_3",
                        "patientLabel" to "Patient D.P.",
                        "bloodGroup" to "B+",
                        "unitsNeeded" to 3,
                        "hospitalName" to "St. Martha's Trauma Center",
                        "hospitalArea" to "MG Road",
                        "latitude" to 12.9739,
                        "longitude" to 77.5880,
                        "contactNumber" to "+91 99003 55667",
                        "priority" to "STANDARD",
                        "notes" to "Scheduled transfusion later this week.",
                        "status" to "MATCHED",
                        "aiUrgencyScore" to 52,
                        "aiAssessment" to "Standard scheduled transfusion; donor coordination active.",
                        "suspiciousFlag" to false
                    ),
                    mapOf(
                        "id" to "sample_req_4",
                        "patientLabel" to "Patient U.T.",
                        "bloodGroup" to "O-",
                        "unitsNeeded" to 8,
                        "hospitalName" to "Unknown Clinic",
                        "hospitalArea" to "MG Road",
                        "latitude" to 12.9756,
                        "longitude" to 77.6066,
                        "contactNumber" to "+91 90000 00000",
                        "priority" to "CRITICAL",
                        "notes" to "Urgent send immediately repeated message.",
                        "status" to "FLAGGED",
                        "aiUrgencyScore" to 80,
                        "aiAssessment" to "Flagged for admin review: unusually high unit request with generic hospital details.",
                        "suspiciousFlag" to true
                    )
                )
                for (r in sampleRequests) {
                    val docId = r["id"] as String
                    val payload = HashMap<String, Any>(r)
                    payload.remove("id")
                    payload["requesterId"] = uid
                    payload["city"] = BloodCompatibility.DEFAULT_CITY
                    payload["visibility"] = "PUBLIC"
                    payload["sampleData"] = true
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    payload["updatedAt"] = FieldValue.serverTimestamp()
                    batch.set(db.collection("bloodRequests").document(docId), payload)
                    written++
                }
            }

            // Sample donation history & notifications for the signed-in user
            val notifSnap = db.collection("users").document(uid)
                .collection("notifications").limit(1).get().await()
            if (notifSnap.isEmpty) {
                val notifs = listOf(
                    Triple("sample_n1", "Critical O- Request Nearby", "Manipal Hospital, Indiranagar needs 2 units of O- blood.") to "EMERGENCY",
                    Triple("sample_n2", "Donor Accepted Match", "Aarav Nair accepted request for Patient D.P. at St. Martha's.") to "RESPONSE",
                    Triple("sample_n3", "Eligibility Reminder", "Remember: whole blood donation interval is typically 90+ days. Confirm with a doctor.") to "REMINDER"
                )
                for ((info, cat) in notifs) {
                    val (docId, title, body) = info
                    batch.set(
                        db.collection("users").document(uid).collection("notifications").document(docId),
                        mapOf(
                            "title" to title,
                            "body" to body,
                            "category" to cat,
                            "read" to false,
                            "relatedRequestId" to "sample_req_1",
                            "timeLabel" to "Today",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    written++
                }
            }

            val respSnap = db.collection("donationResponses")
                .whereEqualTo("ownerId", uid)
                .limit(1)
                .get()
                .await()
            if (respSnap.isEmpty) {
                val sampleResp = mapOf(
                    "requestId" to "sample_req_3",
                    "requesterId" to uid,
                    "donorId" to uid,
                    "donorName" to "Aarav Nair",
                    "ownerId" to uid,
                    "bloodGroup" to "B+",
                    "hospitalName" to "St. Martha's Trauma Center",
                    "patientLabel" to "Patient D.P.",
                    "units" to 1,
                    "status" to "COMPLETED",
                    "responseNote" to "Completed smoothly at blood bank desk.",
                    "dateLabel" to "Oct 14, 2026",
                    "sampleData" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("donationResponses").document("sample_resp_1"), sampleResp)
                written++
            }

            if (written > 0) {
                batch.commit().await()
            }
            Result.success(written)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedSampleData")
            Result.failure(e)
        }
    }
}
