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
const MOD_UID = "mod_789";
const ADMIN_UID = "admin_001";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    email: `${uid}@example.com`,
    phoneNumber: "",
    displayName: "Rahat",
    gender: "MALE",
    age: 22,
    dateOfBirth: "2004-05-10",
    country: "Bangladesh",
    avatarUrl: "",
    aboutMe: "Hello friends",
    preferredGender: "ALL",
    preferredLanguage: "Sobai",
    ownLanguage: "Bangla",
    audioEnabled: true,
    videoEnabled: true,
    freeNow: true,
    settingsCompleted: true,
    appLanguage: "EN",
    autoTranslationEnabled: true,
    notificationsEnabled: true,
    darkMode: false,
    showStatsPublicly: false,
    coinBalance: 0,
    coinExpiresAtMs: 0,
    freeVideoCallsLeft: 2,
    freeAudioCallsLeft: 2,
    dailyBonusVideoLeft: 1,
    dailyBonusAudioLeft: 1,
    lastBonusDate: "2026-12-12",
    streakDays: 1,
    subscriptionActive: false,
    subscriptionPlanDays: 0,
    subscriptionEndDateMs: 0,
    subscriptionCancelled: false,
    verified: false,
    verificationStatus: "NONE",
    topTalker: false,
    withdrawBalanceTaka: 0,
    lockedWithdrawBalanceTaka: 0,
    totalTalkMinutes: 0,
    totalGiftsReceived: 0,
    reportCount: 0,
    banLevel: 0,
    bannedUntilMs: 0,
    warningMessage: "",
    blockedUids: [],
    friendedUids: [],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPublicProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Rahat",
    age: 22,
    gender: "MALE",
    country: "Bangladesh",
    avatarUrl: "",
    aboutMe: "Hello friends",
    ownLanguage: "Bangla",
    preferredGender: "ALL",
    audioEnabled: true,
    videoEnabled: true,
    online: true,
    freeNow: true,
    verified: false,
    topTalker: false,
    showStatsPublicly: false,
    totalTalkMinutes: 0,
    totalGiftsReceived: 0,
    lastOnlineAt: now,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("public_profiles").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("Owner can create and partially update own user profile, but cannot self-verify or spoof age < 18", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Age < 18 rejected
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { age: 17 }))
  );

  // Self-verification on create rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID + "_v").set(validUserPayload(ALICE_UID + "_v", { verified: true }))
  );

  // Partial update of allowed fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      aboutMe: "Love learning languages!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update on verified or createdAt fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("PII Isolation: Bob cannot read or list Alice's private /users doc, but can read public_profiles", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
    await db.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertSucceeds(bobDb.collection("public_profiles").get());
});

test("Friendships and messages isolate access to members only", async () => {
  const friendshipId = `${ALICE_UID}_${BOB_UID}`;
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext("outsider_999").firestore();

  await assertSucceeds(
    aliceDb.collection("friendships").doc(friendshipId).set({
      memberUids: [ALICE_UID, BOB_UID],
      userAId: ALICE_UID,
      userBId: BOB_UID,
      userAName: "Alice",
      userBName: "Bob",
      userAAvatar: "",
      userBAvatar: "",
      userAVerified: false,
      userBVerified: false,
      userAFreeMsgCount: 0,
      userBFreeMsgCount: 0,
      status: "ACCEPTED",
      lastMessage: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("friendships").doc(friendshipId).collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      text: "Kemon acho?",
      translatedText: "How are you?",
      sourceLanguage: "Bangla",
      privatePhoto: false,
      createdAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("friendships").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("friendships").doc(friendshipId).collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    outsiderDb.collection("friendships").doc(friendshipId).get()
  );
  await assertFails(
    outsiderDb.collection("friendships").doc(friendshipId).collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
});

test("Role separation: Moderator sees reports/verifications, blocked from withdraw_requests & app_config", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(MOD_UID).set({
      userId: MOD_UID,
      email: "mod@kotha.app",
      role: "MODERATOR",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "owner@kotha.app",
      role: "MAIN_ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("withdraw_requests").doc("wd_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      amountTaka: 1500,
      method: "BKASH",
      accountDetail: "01700000000",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      reportedUserId: ALICE_UID,
      reportedUserName: "Alice",
      reason: "Bad words",
      source: "CHAT",
      reportedChatExcerpt: "sample line",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    });
  });

  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const mainAdminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const spoofedEmailDb = testEnv.authenticatedContext("spoof_1", {
    email: "jonaetkhan3179@gmail.com",
    email_verified: false,
  }).firestore();

  // Moderator can read reports, cannot read/update withdraw_requests or write app_config
  await assertSucceeds(modDb.collection("reports").get());
  await assertFails(modDb.collection("withdraw_requests").get());
  await assertFails(
    modDb.collection("withdraw_requests").doc("wd_1").update({ status: "APPROVED", updatedAt: now })
  );
  await assertFails(
    modDb.collection("app_config").doc("global").set({ maintenanceMode: true, updatedAt: now })
  );

  // Unverified spoofed owner email fails
  await assertFails(spoofedEmailDb.collection("withdraw_requests").get());

  // Main admin can read/update withdraw_requests and write app_config, and terminal MONEY_SENT locks
  await assertSucceeds(mainAdminDb.collection("withdraw_requests").get());
  await assertSucceeds(
    mainAdminDb.collection("withdraw_requests").doc("wd_1").update({
      status: "MONEY_SENT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    mainAdminDb.collection("withdraw_requests").doc("wd_1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Verified name immutability, AI partner replies, and gift/purchase rules", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { verified: true }));
    await db.collection("friendships").doc(`${ALICE_UID}_ai_partner_ananya`).set({
      memberUids: [ALICE_UID, "ai_partner_ananya"],
      userAId: ALICE_UID,
      userBId: "ai_partner_ananya",
      userAName: "Rahat",
      userBName: "Ananya (AI Partner)",
      userAAvatar: "",
      userBAvatar: "",
      userAVerified: true,
      userBVerified: true,
      userAFreeMsgCount: 0,
      userBFreeMsgCount: 0,
      status: "ACCEPTED",
      lastMessage: "",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Verified user cannot rename
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Different Name",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // AI partner reply message allowed inside Alice's friendship
  await assertSucceeds(
    aliceDb.collection("friendships").doc(`${ALICE_UID}_ai_partner_ananya`)
      .collection("messages").doc("ai_reply_1").set({
        senderId: "ai_partner_ananya",
        memberUids: [ALICE_UID, "ai_partner_ananya"],
        messageType: "TEXT",
        text: "Kemon acho?",
        translatedText: "How are you?",
        sourceLanguage: "Bangla",
        privatePhoto: false,
        createdAt: now,
      })
  );

  // Gift claim allowed only by receiver once
  await assertSucceeds(
    aliceDb.collection("gift_transactions").doc("gift_1").set({
      senderId: ALICE_UID,
      senderName: "Rahat",
      receiverId: BOB_UID,
      receiverName: "Bob",
      giftName: "Rose",
      coinCost: 5,
      receiverTaka: 2,
      ownerTaka: 3,
      claimedByReceiver: false,
      createdAt: now,
    })
  );
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(bobDb.collection("gift_transactions").doc("gift_1").update({ claimedByReceiver: true }));
  await assertFails(bobDb.collection("gift_transactions").doc("gift_1").update({ claimedByReceiver: true }));
});

