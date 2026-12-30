const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Globally unique @glider.top handle: two users cannot claim the same email", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice claims mdsumon@glider.top
  await assertSucceeds(
    aliceDb.collection("handles").doc("mdsumon").set({
      ownerUid: ALICE_UID,
      username: "mdsumon",
      gliderEmail: "mdsumon@glider.top",
      displayName: "Md Sumon",
      avatarColorHex: 0xFF0B63F6,
      createdAt: now,
    })
  );

  // Bob CANNOT overwrite or claim mdsumon@glider.top!
  await assertFails(
    bobDb.collection("handles").doc("mdsumon").set({
      ownerUid: BOB_UID,
      username: "mdsumon",
      gliderEmail: "mdsumon@glider.top",
      displayName: "Fake Sumon",
      avatarColorHex: 0xFF00897B,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot delete or update Alice's handle
  await assertFails(bobDb.collection("handles").doc("mdsumon").update({ displayName: "Hacked" }));
  await assertFails(bobDb.collection("handles").doc("mdsumon").delete());

  // Alice can update her own displayName
  await assertSucceeds(aliceDb.collection("handles").doc("mdsumon").update({ displayName: "Sumon Official" }));

  // Bob CAN claim a different username
  await assertSucceeds(
    bobDb.collection("handles").doc("rahim_dev").set({
      ownerUid: BOB_UID,
      username: "rahim_dev",
      gliderEmail: "rahim_dev@glider.top",
      displayName: "Rahim Dev",
      avatarColorHex: 0xFF00897B,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Handles list scraping blocked; owner-filtered query succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("handles").doc("alice_one").set({
      ownerUid: ALICE_UID,
      username: "alice_one",
      gliderEmail: "alice_one@glider.top",
      displayName: "Alice",
      avatarColorHex: 0xFF0B63F6,
      createdAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(aliceDb.collection("handles").where("ownerUid", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("handles").get());
});

test("Cross-user real-time OTP mail delivery works while inbox stays strictly private", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Bob sends a real-time 6-digit OTP email into Alice's Glider Mail Inbox
  await assertSucceeds(
    bobDb.collection("mail").doc("msg_otp_001").set({
      recipientUid: ALICE_UID,
      senderUid: BOB_UID,
      recipientEmail: "mdsumon@glider.top",
      senderName: "Glider Game Zone",
      senderEmail: "verify@gamezone.glider.top",
      senderColorHex: 0xFF0B63F6,
      subject: "Your verification code for Glider Game Zone is 482910",
      body: "Use code 482910 within 10 minutes.",
      category: "OTP",
      otpCode: "482910",
      appId: "game_zone",
      appName: "Glider Game Zone",
      read: false,
      starred: false,
      createdAt: now,
    })
  );

  // Bob CANNOT read Alice's inbox or that email after sending
  await assertFails(bobDb.collection("mail").doc("msg_otp_001").get());
  await assertFails(bobDb.collection("mail").where("recipientUid", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("mail").get());

  // Alice CAN read her real-time inbox, mark read, star, and delete
  await assertSucceeds(aliceDb.collection("mail").where("recipientUid", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("mail").doc("msg_otp_001").update({ read: true, starred: true }));
  await assertFails(aliceDb.collection("mail").doc("msg_otp_001").update({ subject: "Tampered" }));
  await assertSucceeds(aliceDb.collection("mail").doc("msg_otp_001").delete());
});

test("Hashed OTP challenge enforces terminal state lock & prevents third-party reads", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_999").firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    bobDb.collection("otpChallenges").doc("chal_001").set({
      ownerUid: ALICE_UID,
      requesterUid: BOB_UID,
      targetEmail: "mdsumon@glider.top",
      appId: "game_zone",
      appName: "Glider Game Zone",
      codeHash: "a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6",
      expiresAtMillis: Date.now() + 600000,
      used: false,
      createdAt: now,
    })
  );

  // Third party cannot inspect OTP challenge
  await assertFails(charlieDb.collection("otpChallenges").doc("chal_001").get());

  // Requester can read challenge hash & mark used once verified
  await assertSucceeds(bobDb.collection("otpChallenges").doc("chal_001").get());
  await assertSucceeds(bobDb.collection("otpChallenges").doc("chal_001").update({ used: true }));

  // Terminal state lock: cannot reuse or flip back to false
  await assertFails(bobDb.collection("otpChallenges").doc("chal_001").update({ used: false }));

  // Owner can list their verified OTP challenges for Security stats
  await assertSucceeds(aliceDb.collection("otpChallenges").where("ownerUid", "==", ALICE_UID).get());
});

test("Connected apps are isolated per userId and block shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("connectedApps").doc("alice_game_zone").set({
      userId: ALICE_UID,
      appId: "game_zone",
      grantedScopesCsv: "glider_id,profile",
      connectedAt: now,
      lastLaunchedAt: now,
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("connectedApps").doc("alice_tube").set({
      userId: ALICE_UID,
      appId: "glider_tube",
      grantedScopesCsv: "glider_id",
      isAdmin: true,
      connectedAt: now,
    })
  );

  // Bob cannot read or delete Alice's connected app
  await assertFails(bobDb.collection("connectedApps").doc("alice_game_zone").get());
  await assertFails(bobDb.collection("connectedApps").doc("alice_game_zone").delete());

  // Alice can update lastLaunchedAt and delete/revoke
  await assertSucceeds(
    aliceDb.collection("connectedApps").doc("alice_game_zone").update({
      lastLaunchedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("connectedApps").doc("alice_game_zone").delete());
});

test("Developer apps and hashed API tokens are isolated per ownerUid", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("devApps").doc("app_ludo01").set({
      appId: "app_ludo01",
      ownerUid: ALICE_UID,
      name: "My Ludo Game",
      tokenPrefix: "gld_live_abcd12…",
      tokenHash: "YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXoxMjM0NTY=",
      active: true,
      accentColorHex: 0xFF0B63F6,
      otpSentCount: 0,
      createdAt: now,
    })
  );

  // Bob cannot read, list, update, or delete Alice's developer app or token hash
  await assertFails(bobDb.collection("devApps").doc("app_ludo01").get());
  await assertFails(bobDb.collection("devApps").where("ownerUid", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("devApps").doc("app_ludo01").update({ active: false }));
  await assertFails(bobDb.collection("devApps").doc("app_ludo01").delete());

  // Shadow fields and starting otpSentCount != 0 are blocked
  await assertFails(
    aliceDb.collection("devApps").doc("app_bad").set({
      appId: "app_bad",
      ownerUid: ALICE_UID,
      name: "Bad App",
      tokenPrefix: "gld_live_bad123…",
      tokenHash: "YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXoxMjM0NTY=",
      active: true,
      accentColorHex: 0xFF0B63F6,
      otpSentCount: 5,
      rawToken: "should_not_exist",
      createdAt: now,
    })
  );

  // Alice can list, rotate token, pause, increment otpSentCount, and delete
  await assertSucceeds(aliceDb.collection("devApps").where("ownerUid", "==", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("devApps").doc("app_ludo01").update({
      active: false,
      otpSentCount: 1,
      tokenPrefix: "gld_live_wxyz99…",
      tokenHash: "OTg3NjU0MzIxMGFiY2RlZmdoaWprbG1ub3BxcnN0dXY=",
      lastUsedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("devApps").doc("app_ludo01").delete());
});

test("Unauthenticated requests are denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("handles").doc("mdsumon").get());
  await assertFails(unauthDb.collection("mail").get());
  await assertFails(unauthDb.collection("otpChallenges").doc("chal_001").get());
  await assertFails(unauthDb.collection("connectedApps").get());
  await assertFails(unauthDb.collection("devApps").get());
});
