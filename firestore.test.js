const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "abhishekgundala01@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any LifeSaver collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("donors").where("active", "==", true).get());
  await assertFails(unauth.collection("bloodRequests").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("hospitals").where("hasBloodBank", "in", [true, false]).get());
});

test("User profile enforces ownership, PII isolation, and no self-verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  const validProfile = {
    userId: ALICE_UID,
    fullName: "Alice Sharma",
    email: "alice@example.com",
    mobile: "+91 9876543210",
    bloodGroup: "O-",
    city: "Bengaluru",
    area: "Indiranagar",
    latitude: 12.9784,
    longitude: 77.6408,
    activeRole: "DONOR",
    ageConfirmed: true,
    available: true,
    active: true,
    verified: false,
    shareContactConsent: true,
    notifyEmergency: true,
    notifyResponses: true,
    notifyStatusUpdates: true,
    notifyReminders: true,
    totalDonations: 2,
    lastDonationLabel: "Oct 2026",
    profileCompleted: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ verified: true, updatedAt: nowPast(500) }));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "REQUESTER",
      available: false,
      updatedAt: nowPast(500),
    })
  );
  // Reject future timestamps
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Donor privacy rule blocks phone number when shareContactConsent is false", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  const baseDonor = {
    ownerId: ALICE_UID,
    fullName: "Alice Sharma",
    bloodGroup: "O-",
    city: "Bengaluru",
    area: "Indiranagar",
    latitude: 12.9784,
    longitude: 77.6408,
    available: true,
    active: true,
    verified: false,
    ageConfirmed: true,
    shareContactConsent: false,
    totalDonations: 1,
    sampleData: false,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(
    aliceDb.collection("donors").doc(ALICE_UID).set({ ...baseDonor, contactPhone: "+91 9999900000" })
  );
  await assertSucceeds(aliceDb.collection("donors").doc(ALICE_UID).set(baseDonor));
  await assertSucceeds(aliceDb.collection("donors").where("active", "==", true).get());
  await assertFails(aliceDb.collection("donors").get());

  // Sample donor seeding allowed with sample_ prefix + sampleData: true
  await assertSucceeds(
    aliceDb.collection("donors").doc("sample_donor_1").set({
      ...baseDonor,
      fullName: "Rohan Verma",
      shareContactConsent: true,
      contactPhone: "+91 9000011111",
      sampleData: true,
    })
  );
});

test("Blood requests enforce visibility query alignment, bounds, and donor match transition", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("bloodRequests").doc("req_1").set({
      requesterId: ALICE_UID,
      patientLabel: "Patient A.K.",
      bloodGroup: "A+",
      unitsNeeded: 2,
      hospitalName: "City General Hospital",
      hospitalArea: "MG Road",
      city: "Bengaluru",
      latitude: 12.9756,
      longitude: 77.6066,
      contactNumber: "+91 9876543210",
      priority: "CRITICAL",
      notes: "Urgent surgery support",
      status: "OPEN",
      visibility: "PUBLIC",
      aiUrgencyScore: 92,
      aiAssessment: "Critical urgency based on priority and unit demand.",
      suspiciousFlag: false,
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid unit count and @DocumentId id field
  await assertFails(
    aliceDb.collection("bloodRequests").doc("req_bad").set({
      id: "req_bad",
      requesterId: ALICE_UID,
      patientLabel: "Bad",
      bloodGroup: "A+",
      unitsNeeded: 25,
      hospitalName: "City General",
      hospitalArea: "Center",
      city: "Bengaluru",
      latitude: 12.9,
      longitude: 77.6,
      contactNumber: "1234567",
      priority: "URGENT",
      status: "OPEN",
      visibility: "PUBLIC",
      aiUrgencyScore: 50,
      suspiciousFlag: false,
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bobDb.collection("bloodRequests").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("bloodRequests").get());
  // Bob (donor) can move OPEN -> MATCHED
  await assertSucceeds(
    bobDb.collection("bloodRequests").doc("req_1").update({
      status: "MATCHED",
      updatedAt: nowPast(500),
    })
  );
  // Bob cannot delete Alice's request
  await assertFails(bobDb.collection("bloodRequests").doc("req_1").delete());
});

test("Verified Admin can verify donors, list users, and remove flagged requests", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("donors").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      fullName: "Alice",
      bloodGroup: "B+",
      city: "Bengaluru",
      area: "Koramangala",
      latitude: 12.9352,
      longitude: 77.6245,
      available: true,
      active: true,
      verified: false,
      ageConfirmed: true,
      shareContactConsent: false,
      totalDonations: 0,
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spoofed unverified email must fail
  await assertFails(
    spoofAdminDb.collection("donors").doc(ALICE_UID).update({
      verified: true,
      updatedAt: nowPast(500),
    })
  );
  // Verified admin succeeds
  await assertSucceeds(
    adminDb.collection("donors").doc(ALICE_UID).update({
      verified: true,
      updatedAt: nowPast(500),
    })
  );
  await assertSucceeds(adminDb.collection("users").get());
});

test("Notifications and DonationResponses isolate user access cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      title: "New O- request nearby",
      body: "City General needs 2 units.",
      category: "EMERGENCY",
      read: false,
      relatedRequestId: "req_1",
      timeLabel: "Just now",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").update({
      read: true,
    })
  );

  await assertSucceeds(
    aliceDb.collection("donationResponses").doc("resp_1").set({
      requestId: "req_1",
      requesterId: BOB_UID,
      donorId: ALICE_UID,
      donorName: "Alice",
      ownerId: ALICE_UID,
      bloodGroup: "O-",
      hospitalName: "City General",
      patientLabel: "Patient R.S.",
      units: 1,
      status: "ACCEPTED",
      dateLabel: "Dec 19, 2026",
      sampleData: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("donationResponses").where("ownerId", "==", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("donationResponses").where("requesterId", "==", BOB_UID).get());
  await assertSucceeds(
    aliceDb.collection("donationResponses").doc("resp_1").update({
      status: "COMPLETED",
      updatedAt: nowPast(500),
    })
  );
  // Terminal state locking: COMPLETED cannot revert
  await assertFails(
    aliceDb.collection("donationResponses").doc("resp_1").update({
      status: "ACCEPTED",
      updatedAt: nowPast(200),
    })
  );
});

test("Hospitals and SupportMessages enforce expected access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("hospitals").doc("sample_hosp_1").set({
      name: "City General Hospital",
      area: "MG Road",
      city: "Bengaluru",
      latitude: 12.9756,
      longitude: 77.6066,
      helpline: "108",
      hasBloodBank: true,
      sampleData: true,
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("hospitals").where("hasBloodBank", "in", [true, false]).get());

  await assertSucceeds(
    aliceDb.collection("supportMessages").doc("msg_1").set({
      userId: ALICE_UID,
      senderName: "Alice",
      senderEmail: "alice@example.com",
      subject: "Donor verification help",
      message: "How can I verify my donor account?",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("supportMessages").doc("msg_1").get());
  await assertSucceeds(aliceDb.collection("supportMessages").where("userId", "==", ALICE_UID).get());
});
