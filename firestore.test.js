const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_organizer_1";
const ADMIN_EMAIL = "unknownofficia1l.com@gmail.com";
const PLAYER_A_UID = "player_alpha_1";
const PLAYER_B_UID = "player_bravo_2";
const DELEGATED_ADMIN_UID = "admin_mod_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied on all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tournaments").get());
  await assertFails(unauthDb.collection("announcements").get());
  await assertFails(unauthDb.collection("users").doc(PLAYER_A_UID).get());
  await assertFails(
    unauthDb.collection("registrations").doc("t1__alpha").set({
      userId: PLAYER_A_UID,
    })
  );
});

test("User profile isolation and privilege-escalation prevention", async () => {
  const playerADb = testEnv.authenticatedContext(PLAYER_A_UID, { email: "alpha@example.com", email_verified: true }).firestore();
  const playerBDb = testEnv.authenticatedContext(PLAYER_B_UID, { email: "bravo@example.com", email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    playerADb.collection("users").doc(PLAYER_A_UID).set({
      userId: PLAYER_A_UID,
      email: "alpha@example.com",
      displayName: "AlphaCaptain",
      mobileNumber: "9876543210",
      mlbbUserId: "12345678 (2021)",
      address: "Manila Arena",
      defaultTeamName: "Alpha Squad",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Player A cannot inject an admin/role field or @DocumentId id field
  await assertFails(
    playerADb.collection("users").doc(PLAYER_A_UID).update({
      role: "admin",
      updatedAt: pastTime(1000),
    })
  );

  // Player A cannot self-register into administrators collection
  await assertFails(
    playerADb.collection("administrators").doc(PLAYER_A_UID).set({
      uid: PLAYER_A_UID,
      email: "alpha@example.com",
      displayName: "Hacker",
      assignedBy: PLAYER_A_UID,
      createdAt: now,
    })
  );

  // Player B cannot read or list Player A's PII profile
  await assertFails(playerBDb.collection("users").doc(PLAYER_A_UID).get());
  await assertFails(playerBDb.collection("users").get());

  // Valid partial update by owner succeeds
  await assertSucceeds(
    playerADb.collection("users").doc(PLAYER_A_UID).update({
      displayName: "AlphaLeader",
      updatedAt: pastTime(1000),
    })
  );
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const now = pastTime();
  await assertFails(
    spoofedAdminDb.collection("tournaments").doc("tourn_spoof").set({
      name: "Spoof Cup",
      gameName: "Mobile Legends: Bang Bang",
      bannerData: "preset_hero_1",
      tournamentDate: "Dec 20, 2026",
      registrationDeadline: "Dec 19, 2026",
      matchFormat: "5 VS 5",
      maxSlots: 16,
      availableSlots: 16,
      entryFee: 200,
      prizePool: "₹10,000",
      rules: "Standard 5v5 tournament rules apply.",
      status: "Registration Open",
      featured: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Bootstrap admin and delegated admin can manage tournaments, announcements, and payment config", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastTime();

  // Bootstrap admin assigns delegated admin
  await assertSucceeds(
    adminDb.collection("administrators").doc(DELEGATED_ADMIN_UID).set({
      uid: DELEGATED_ADMIN_UID,
      email: "mod@lembaoffial.com",
      displayName: "Moderator",
      assignedBy: ADMIN_UID,
      createdAt: now,
    })
  );

  const modDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, {
    email: "mod@lembaoffial.com",
    email_verified: true,
  }).firestore();

  // Delegated admin creates MLBB 5v5 tournament
  await assertSucceeds(
    modDb.collection("tournaments").doc("mlbb_winter_1").set({
      name: "LEMBAOFFIAL Winter Series",
      gameName: "Mobile Legends: Bang Bang",
      bannerData: "preset_hero_1",
      tournamentDate: "Dec 28, 2026",
      registrationDeadline: "Dec 26, 2026",
      matchFormat: "5 VS 5",
      maxSlots: 16,
      availableSlots: 16,
      entryFee: 250,
      prizePool: "₹25,000",
      rules: "5v5 Draft Pick. No cheats. Punctual check-in.",
      status: "Registration Open",
      featured: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject non-MLBB or non-5v5 tournament even for admin
  await assertFails(
    modDb.collection("tournaments").doc("bad_game").set({
      name: "Invalid Game Cup",
      gameName: "Other Game",
      bannerData: "preset_hero_1",
      tournamentDate: "Dec 28, 2026",
      registrationDeadline: "Dec 26, 2026",
      matchFormat: "5 VS 5",
      maxSlots: 16,
      availableSlots: 16,
      entryFee: 250,
      prizePool: "₹25,000",
      rules: "Standard rules apply.",
      status: "Registration Open",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Delegated admin configures UPI payment & announcement
  await assertSucceeds(
    modDb.collection("payment_config").doc("default").set({
      upiId: "lembaoffial@upi",
      payeeName: "LEMBAOFFIAL Esports",
      qrImageData: "",
      instructions: "Pay entry fee and upload screenshot with UTR.",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    modDb.collection("announcements").doc("ann_1").set({
      title: "Winter Series Open",
      message: "Registrations are live for 16 MLBB squads.",
      priority: "Urgent",
      pinned: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Atomic team registration + payment proof submission, duplicate prevention, and admin verification", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const playerADb = testEnv.authenticatedContext(PLAYER_A_UID, { email: "alpha@example.com", email_verified: true }).firestore();
  const playerBDb = testEnv.authenticatedContext(PLAYER_B_UID, { email: "bravo@example.com", email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    adminDb.collection("tournaments").doc("mlbb_open_1").set({
      name: "LEMBAOFFIAL Open",
      gameName: "Mobile Legends: Bang Bang",
      bannerData: "preset_hero_2",
      tournamentDate: "Jan 10, 2027",
      registrationDeadline: "Jan 08, 2027",
      matchFormat: "5 VS 5",
      maxSlots: 8,
      availableSlots: 8,
      entryFee: 300,
      prizePool: "₹15,000",
      rules: "Official MLBB 5v5 tournament rules.",
      status: "Registration Open",
      featured: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Player A submits atomic batch: team + deterministic registration + payment + slot reserve
  const regId = "mlbb_open_1__crimson_titans";
  const batch = playerADb.batch();
  batch.set(playerADb.collection("teams").doc("team_crimson"), {
    ownerUid: PLAYER_A_UID,
    teamName: "Crimson Titans",
    leaderName: "Rohan",
    mobileNumber: "9988776655",
    mlbbUserId: "55443322 (3011)",
    address: "Imphal, Manipur",
    members: ["Rohan", "Kiran", "Dev", "Sanjay", "Arjun"],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(playerADb.collection("registrations").doc(regId), {
    userId: PLAYER_A_UID,
    tournamentId: "mlbb_open_1",
    tournamentName: "LEMBAOFFIAL Open",
    teamId: "team_crimson",
    teamName: "Crimson Titans",
    registrationCode: "LMB-847291",
    leaderName: "Rohan",
    mobileNumber: "9988776655",
    mlbbUserId: "55443322 (3011)",
    address: "Imphal, Manipur",
    members: ["Rohan", "Kiran", "Dev", "Sanjay", "Arjun"],
    registrationStatus: "Pending",
    paymentStatus: "Pending",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(playerADb.collection("payments").doc("pay_crimson_1"), {
    userId: PLAYER_A_UID,
    registrationId: regId,
    tournamentId: "mlbb_open_1",
    tournamentName: "LEMBAOFFIAL Open",
    teamName: "Crimson Titans",
    amount: 300,
    upiIdUsed: "lembaoffial@upi",
    transactionRef: "UTR4455667788",
    screenshotData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
    status: "Pending",
    createdAt: now,
    updatedAt: now,
  });
  batch.update(playerADb.collection("tournaments").doc("mlbb_open_1"), {
    availableSlots: 7,
    updatedAt: pastTime(1000),
  });
  await assertSucceeds(batch.commit());

  // Duplicate team registration for same tournament is rejected
  await assertFails(
    playerBDb.collection("registrations").doc(regId).set({
      userId: PLAYER_B_UID,
      tournamentId: "mlbb_open_1",
      tournamentName: "LEMBAOFFIAL Open",
      teamId: "team_dup",
      teamName: "Crimson Titans",
      registrationCode: "LMB-999999",
      leaderName: "Bob",
      mobileNumber: "9111222333",
      mlbbUserId: "998877 (1001)",
      address: "Delhi",
      members: ["Bob", "P2", "P3", "P4", "P5"],
      registrationStatus: "Pending",
      paymentStatus: "Pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Player A cannot self-verify their own payment or approve registration
  await assertFails(
    playerADb.collection("payments").doc("pay_crimson_1").update({
      status: "Verified",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    playerADb.collection("registrations").doc(regId).update({
      registrationStatus: "Approved",
      updatedAt: pastTime(500),
    })
  );

  // Scoped list queries succeed for owner and fail unfiltered
  await assertSucceeds(
    playerADb.collection("registrations").where("userId", "==", PLAYER_A_UID).get()
  );
  await assertFails(playerADb.collection("registrations").get());
  await assertSucceeds(
    playerADb.collection("payments").where("userId", "==", PLAYER_A_UID).get()
  );
  await assertFails(playerADb.collection("payments").get());

  // Admin can list all registrations and payments and verify/approve them
  await assertSucceeds(adminDb.collection("registrations").get());
  await assertSucceeds(adminDb.collection("payments").get());
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_crimson_1").update({
      status: "Verified",
      reviewedBy: ADMIN_UID,
      reviewNote: "UTR verified",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("registrations").doc(regId).update({
      registrationStatus: "Approved",
      paymentStatus: "Verified",
      updatedAt: pastTime(500),
    })
  );
});

test("Leaderboard and Completed Tournament Results are readable by players, writable only by admins", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const playerADb = testEnv.authenticatedContext(PLAYER_A_UID, { email: "alpha@example.com", email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    adminDb.collection("leaderboards").doc("lb_1").set({
      tournamentId: "mlbb_open_1",
      tournamentName: "LEMBAOFFIAL Open",
      teamName: "Crimson Titans",
      teamLogoKey: "phoenix",
      position: 1,
      points: 30,
      wins: 10,
      losses: 1,
      totalMatches: 11,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("tournament_results").doc("mlbb_open_1").set({
      tournamentId: "mlbb_open_1",
      tournamentName: "LEMBAOFFIAL Open",
      bannerData: "preset_champion",
      winnerTeam: "Crimson Titans",
      runnerUpTeam: "Obsidian Vipers",
      finalResultSummary: "Grand Finals BO5: Crimson Titans won 3-1",
      prizePool: "₹15,000",
      tournamentDate: "Jan 10, 2027",
      updatedAt: now,
    })
  );

  await assertSucceeds(playerADb.collection("leaderboards").get());
  await assertSucceeds(playerADb.collection("tournament_results").get());

  await assertFails(
    playerADb.collection("leaderboards").doc("lb_1").update({
      points: 999,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    playerADb.collection("tournament_results").doc("mlbb_open_1").update({
      winnerTeam: "Fake Winner",
      updatedAt: pastTime(500),
    })
  );
});
