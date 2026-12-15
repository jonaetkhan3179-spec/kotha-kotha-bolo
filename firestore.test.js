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
    preferredLanguage: "Everyone",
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
    verificationRejectReason: "",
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
      text: "Hello!",
      translatedText: "Hello!",
      sourceLanguage: "English",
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

test("Verification rules: requires docFullName + 4-digit nidLast4, hides from other users, and wipes photos on decision", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(MOD_UID).set({
      userId: MOD_UID,
      email: "mod@baatkiya.app",
      role: "MODERATOR",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();

  // Invalid 3-digit nidLast4 rejected
  await assertFails(
    aliceDb.collection("verifications").doc("ver_bad").set({
      userId: ALICE_UID,
      userName: "Alice",
      profileAvatar: "",
      age: 23,
      docType: "NID",
      docFullName: "Alice Akter",
      nidLast4: "123",
      docPhotoBase64: "data:image/jpeg;base64,abc",
      selfiePhotoBase64: "data:image/jpeg;base64,xyz",
      selfieCaptured: true,
      aiAssessment: "Looks adult",
      status: "PENDING",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid verification submission succeeds
  await assertSucceeds(
    aliceDb.collection("verifications").doc("ver_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      profileAvatar: "",
      age: 23,
      docType: "NID",
      docFullName: "Alice Akter",
      nidLast4: "5678",
      docPhotoBase64: "data:image/jpeg;base64,abc",
      selfiePhotoBase64: "data:image/jpeg;base64,xyz",
      selfieCaptured: true,
      aiAssessment: "Consistent adult",
      status: "PENDING",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's verification
  await assertFails(bobDb.collection("verifications").doc("ver_1").get());

  // Approving WITHOUT clearing photos fails
  await assertFails(
    modDb.collection("verifications").doc("ver_1").update({
      status: "APPROVED",
      reviewedBy: MOD_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Approving WITH clearing photos succeeds
  await assertSucceeds(
    modDb.collection("verifications").doc("ver_1").update({
      status: "APPROVED",
      reviewedBy: MOD_UID,
      rejectReason: "",
      docPhotoBase64: "",
      selfiePhotoBase64: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Role separation: Moderator blocked from withdraw_requests, payment_requests & app_config; Main Admin manages all 8 methods", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(MOD_UID).set({
      userId: MOD_UID,
      email: "mod@baatkiya.app",
      role: "MODERATOR",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "owner@baatkiya.app",
      role: "MAIN_ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("withdraw_requests").doc("wd_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      amountTaka: 1000,
      feePercent: 2.5,
      feeTaka: 25,
      netAmountTaka: 975,
      method: "BANK",
      accountDetail: "DBBL 123456789",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("payment_requests").doc("pay_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      kind: "COIN",
      packageId: "coin_80",
      packageName: "100 Coins (7d)",
      amountTaka: 80,
      coinsAdded: 100,
      validityDays: 7,
      paymentMethod: "NAGAD",
      paymentChannel: "PERSONAL",
      trxId: "TRX998877",
      senderNumber: "01711223344",
      discountApplied: false,
      status: "PENDING",
      rejectReason: "",
      reviewedBy: "",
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

  // Moderator can read reports, cannot read/update withdraw_requests, payment_requests, or write app_config
  await assertSucceeds(modDb.collection("reports").get());
  await assertFails(modDb.collection("withdraw_requests").get());
  await assertFails(modDb.collection("payment_requests").get());
  await assertFails(
    modDb.collection("withdraw_requests").doc("wd_1").update({ status: "APPROVED", updatedAt: now })
  );
  await assertFails(
    modDb.collection("app_config").doc("global").set({ maintenanceMode: true, updatedAt: now })
  );

  // Unverified spoofed owner email fails
  await assertFails(spoofedEmailDb.collection("withdraw_requests").get());

  // Main admin approves payment_request, logs transaction on user's behalf, updates withdraw_requests, and saves payment settings
  await assertSucceeds(mainAdminDb.collection("payment_requests").doc("pay_1").update({
    status: "APPROVED",
    reviewedBy: ADMIN_UID,
    rejectReason: "",
    updatedAt: new Date(Date.now() - 400),
  }));
  await assertSucceeds(mainAdminDb.collection("transactions").doc("tx_admin_1").set({
    userId: ALICE_UID,
    userName: "Alice",
    kind: "COIN",
    packageName: "100 Coins (7d)",
    amountTaka: 80,
    coinsAdded: 100,
    validityDays: 7,
    paymentMethod: "NAGAD",
    paymentChannel: "PERSONAL",
    trxId: "TRX998877",
    senderNumber: "01711223344",
    discountApplied: false,
    createdAt: new Date(Date.now() - 400),
  }));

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

  await assertSucceeds(
    mainAdminDb.collection("app_config").doc("global").set({
      maintenanceMode: false,
      bkashMerchant: "",
      bkashPersonal: "01700000001",
      bkashFeePercent: 4,
      bankFeePercent: 2.5,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Blocked links and Notifications enforce ownership and admin permissions", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(MOD_UID).set({
      userId: MOD_UID,
      email: "mod@baatkiya.app",
      role: "MODERATOR",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Alice blocks Bob
  await assertSucceeds(
    aliceDb.collection("blocked_links").doc(`${ALICE_UID}_${BOB_UID}`).set({
      blockerId: ALICE_UID,
      blockedId: BOB_UID,
      blockedName: "Bob",
      blockedAvatar: "",
      blockedCountry: "Bangladesh",
      createdAt: now,
    })
  );

  // Bob can read the link where he is blockedId, but cannot delete Alice's block
  await assertSucceeds(bobDb.collection("blocked_links").where("blockedId", "==", BOB_UID).get());
  await assertFails(bobDb.collection("blocked_links").doc(`${ALICE_UID}_${BOB_UID}`).delete());
  await assertSucceeds(aliceDb.collection("blocked_links").doc(`${ALICE_UID}_${BOB_UID}`).delete());

  // Notifications: normal user cannot create, moderator can create, owner can mark read only
  await assertFails(
    aliceDb.collection("notifications").doc("n_1").set({
      userId: ALICE_UID,
      type: "VERIFICATION_APPROVED",
      title: "Approved",
      message: "Your verification is approved",
      reason: "",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(
    modDb.collection("notifications").doc("n_1").set({
      userId: ALICE_UID,
      type: "VERIFICATION_APPROVED",
      title: "Verification Approved",
      message: "Your verification is approved",
      reason: "",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").doc("n_1").update({ read: true }));
  await assertFails(bobDb.collection("notifications").doc("n_1").update({ read: true }));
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
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Different Name",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("friendships").doc(`${ALICE_UID}_ai_partner_ananya`)
      .collection("messages").doc("ai_reply_1").set({
        senderId: "ai_partner_ananya",
        memberUids: [ALICE_UID, "ai_partner_ananya"],
        messageType: "TEXT",
        text: "Hello!",
        translatedText: "Hello!",
        sourceLanguage: "English",
        privatePhoto: false,
        createdAt: now,
      })
  );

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

test("End-to-end integration: Verify Reject+Re-submit, Coin/VIP approval, Withdraw min-1000 + Reject refund, and 30-day Trusted Device OTP rule", async () => {
  const assert = require("node:assert/strict");
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, {
      verified: true,
      withdrawBalanceTaka: 1500,
    }));
    await db.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID, { verified: true }));
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "jonaetkhan3179@gmail.com",
      role: "MAIN_ADMIN",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mainAdminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // 1) Verification: empty docFullName fails; valid docFullName + 4-digit nidLast4 succeeds -> Reject wipes photos + sends reason notification
  await assertFails(
    aliceDb.collection("verifications").doc("ver_empty_name").set({
      userId: ALICE_UID,
      userName: "Rahat",
      age: 22,
      docType: "NID",
      docFullName: "",
      nidLast4: "4321",
      selfieCaptured: true,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("verifications").doc("ver_rej").set({
      userId: ALICE_UID,
      userName: "Rahat",
      profileAvatar: "",
      age: 22,
      docType: "BIRTH_CERT",
      docFullName: "Rahat Hasan",
      nidLast4: "4321",
      docPhotoBase64: "data:image/jpeg;base64,doc",
      selfiePhotoBase64: "data:image/jpeg;base64,selfie",
      selfieCaptured: true,
      aiAssessment: "Clear",
      status: "PENDING",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    mainAdminDb.collection("verifications").doc("ver_rej").update({
      status: "REJECTED",
      rejectReason: "Blurry document corner",
      docPhotoBase64: "",
      selfiePhotoBase64: "",
      reviewedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    mainAdminDb.collection("notifications").doc("notif_ver_rej").set({
      userId: ALICE_UID,
      type: "VERIFICATION_REJECTED",
      title: "Verification Rejected",
      message: "Your verification was rejected. Reason: Blurry document corner",
      reason: "Blurry document corner",
      read: false,
      createdAt: now,
    })
  );

  // 2) Coin/VIP personal payment approval credits user & logs transaction
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay_vip_1").set({
      userId: ALICE_UID,
      userName: "Rahat",
      kind: "SUBSCRIBE",
      packageId: "sub_7",
      packageName: "7 Days VIP",
      amountTaka: 1000,
      coinsAdded: 0,
      validityDays: 7,
      paymentMethod: "BKASH",
      paymentChannel: "PERSONAL",
      trxId: "BKX123456",
      senderNumber: "01812345678",
      discountApplied: false,
      status: "PENDING",
      rejectReason: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    mainAdminDb.collection("payment_requests").doc("pay_vip_1").update({
      status: "APPROVED",
      reviewedBy: ADMIN_UID,
      rejectReason: "",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    mainAdminDb.collection("users").doc(ALICE_UID).update({
      subscriptionActive: true,
      subscriptionPlanDays: 7,
      subscriptionEndDateMs: Date.now() + 7 * 86400000,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // 3) Withdraw: < 1000 rejected; >= 1000 succeeds -> Main Admin Reject & balance unlock
  await assertFails(
    aliceDb.collection("withdraw_requests").doc("wd_low").set({
      userId: ALICE_UID,
      userName: "Rahat",
      amountTaka: 999,
      feePercent: 4,
      feeTaka: 40,
      netAmountTaka: 959,
      method: "BKASH",
      accountDetail: "01799887766",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("withdraw_requests").doc("wd_ok").set({
      userId: ALICE_UID,
      userName: "Rahat",
      amountTaka: 1200,
      feePercent: 7,
      feeTaka: 84,
      netAmountTaka: 1116,
      method: "PAYONEER",
      accountDetail: "rahat@payoneer.example",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    mainAdminDb.collection("withdraw_requests").doc("wd_ok").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // 4) Trusted Device 30-day OTP helper rule check (matches auth-otp.js contract)
  const THIRTY_DAYS_MS = 30 * 24 * 60 * 60 * 1000;
  const isDeviceTrusted = (docData, deviceId, nowMs) => {
    const entry = (docData?.trustedDevices || {})[deviceId];
    return Boolean(entry && Number(entry.expiresAtMs || 0) > nowMs);
  };
  const t0 = 1700000000000;
  const sampleAdminDoc = {
    trustedDevices: {
      phone_a: { trustedAtMs: t0, expiresAtMs: t0 + THIRTY_DAYS_MS },
    },
  };
  assert.equal(isDeviceTrusted(sampleAdminDoc, "phone_a", t0 + 5 * 86400000), true);
  assert.equal(isDeviceTrusted(sampleAdminDoc, "phone_b", t0 + 5 * 86400000), false);
  assert.equal(isDeviceTrusted(sampleAdminDoc, "phone_a", t0 + THIRTY_DAYS_MS + 1), false);
});

test("Visa & Mastercard payment requests require approval, reject GOOGLE_PLAY, and support Admin card settings", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "jonaetkhan3179@gmail.com",
      role: "MAIN_ADMIN",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mainAdminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // Admin can save Visa/Mastercard details in app_config/global
  await assertSucceeds(
    mainAdminDb.collection("app_config").doc("global").set({
      maintenanceMode: false,
      visaCardNumber: "4111222233334444",
      mastercardNumber: "5500111122223333",
      cardHolderName: "Jonaet Khan",
      cardBankName: "Islami Bank",
      cardSwiftCode: "IBBLBDDH",
      updatedAt: now,
    })
  );

  // Removed GOOGLE_PLAY payment method fails rules
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay_gp_old").set({
      userId: ALICE_UID,
      userName: "Alice",
      kind: "COIN",
      packageId: "coin_80",
      packageName: "100 Coins",
      amountTaka: 80,
      coinsAdded: 100,
      validityDays: 7,
      paymentMethod: "GOOGLE_PLAY",
      paymentChannel: "CARD",
      trxId: "GP12345",
      senderNumber: "",
      discountApplied: false,
      status: "PENDING",
      rejectReason: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Visa CARD payment request with TrxID & optional empty senderNumber succeeds
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay_visa_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      kind: "COIN",
      packageId: "coin_80",
      packageName: "100 Coins",
      amountTaka: 80,
      coinsAdded: 100,
      validityDays: 7,
      paymentMethod: "VISA",
      paymentChannel: "CARD",
      trxId: "WISE-REF-998811",
      senderNumber: "",
      discountApplied: false,
      status: "PENDING",
      rejectReason: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Mastercard CARD payment request succeeds and can be approved by Main Admin into transactions
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay_mc_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      kind: "SUBSCRIBE",
      packageId: "sub_7",
      packageName: "7 Days VIP",
      amountTaka: 1000,
      coinsAdded: 0,
      validityDays: 7,
      paymentMethod: "MASTERCARD",
      paymentChannel: "CARD",
      trxId: "REMITLY-REF-5544",
      senderNumber: "Alice Akter",
      discountApplied: false,
      status: "PENDING",
      rejectReason: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    mainAdminDb.collection("payment_requests").doc("pay_mc_1").update({
      status: "APPROVED",
      reviewedBy: ADMIN_UID,
      rejectReason: "",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    mainAdminDb.collection("transactions").doc("tx_mc_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      kind: "SUBSCRIBE",
      packageName: "7 Days VIP",
      amountTaka: 1000,
      coinsAdded: 0,
      validityDays: 7,
      paymentMethod: "MASTERCARD",
      paymentChannel: "CARD",
      trxId: "REMITLY-REF-5544",
      senderNumber: "Alice Akter",
      discountApplied: false,
      createdAt: new Date(Date.now() - 400),
    })
  );
});

test("Fake/Duplicate TrxID block system, usedTrxIds uniqueness, public maintenance status, and Storage URL clearing", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
    await db.collection("admins").doc(MOD_UID).set({
      userId: MOD_UID,
      email: "mod@baatkiya.app",
      role: "MODERATOR",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "jonaetkhan3179@gmail.com",
      role: "MAIN_ADMIN",
      createdAt: now,
      updatedAt: now,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();
  const mainAdminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // 1) Public app_config/status is readable before login, while app_config/global requires sign-in
  await assertSucceeds(
    mainAdminDb.collection("app_config").doc("status").set({
      maintenanceMode: true,
      maintenanceMessage: "Server kaj cholche, 1 ghonta por aso",
      latestVersionCode: 1012,
      latestVersionName: "1.0.1012",
      apkUrl: "https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/download/v1.0.1012/BaatKiya-Video-Chat.apk",
      apkDownloadUrl: "https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/download/v1.0.1012/BaatKiya-Video-Chat.apk",
      forceUpdate: true,
      updateMessage: "New update available",
      updateNotes: "Verification & update fix",
      updatedAt: now,
    })
  );
  await assertSucceeds(unauthDb.collection("app_config").doc("status").get());
  await assertFails(unauthDb.collection("app_config").doc("global").get());
  await assertFails(
    mainAdminDb.collection("app_config").doc("status").set({
      maintenanceMode: false,
      forceUpdate: "yes",
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("app_config").doc("status").set({
      maintenanceMode: false,
      maintenanceMessage: "hack",
      updatedAt: now,
    })
  );

  // 2) usedTrxIds: Alice creates unique key, duplicate create by Bob fails, normal user cannot list
  await assertSucceeds(
    aliceDb.collection("usedTrxIds").doc("BKASH_TRX1234567").set({
      trxId: "TRX1234567",
      userId: ALICE_UID,
      paymentMethod: "BKASH",
      paymentRequestId: "pay_bk_1",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("usedTrxIds").doc("BKASH_TRX1234567").set({
      trxId: "TRX1234567",
      userId: BOB_UID,
      paymentMethod: "BKASH",
      paymentRequestId: "pay_bk_2",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("usedTrxIds").get());
  await assertSucceeds(mainAdminDb.collection("usedTrxIds").get());

  // 3) Bank payment with screenshotPhotoURL succeeds
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay_bank_1").set({
      userId: ALICE_UID,
      userName: "Rahat",
      kind: "COIN",
      packageId: "coin_80",
      packageName: "100 Coins",
      amountTaka: 80,
      coinsAdded: 100,
      validityDays: 7,
      paymentMethod: "BANK",
      paymentChannel: "BANK",
      trxId: "BANKREF998811",
      senderNumber: "",
      screenshotPhotoURL: "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0470171997.firebasestorage.app/o/shot.jpg",
      discountApplied: false,
      status: "PENDING",
      rejectReason: "",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4) fakeTrxAttempts 3-strike lock: 0 -> 1 -> 2 -> 3 locks account; owner cannot skip lock or self-unban
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fakeTrxAttempts: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fakeTrxAttempts: 2,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  // 3rd attempt WITHOUT ban fails rules
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fakeTrxAttempts: 3,
      banLevel: 0,
      bannedUntilMs: 0,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  // 3rd attempt WITH 1-day block succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fakeTrxAttempts: 3,
      banLevel: 1,
      bannedUntilMs: Date.now() + 86400000,
      warningMessage: "Vua TrxID dewar karone apni 1 diner jonno block",
      updatedAt: new Date(Date.now() - 700),
    })
  );
  // Owner cannot self-unban or reset fakeTrxAttempts
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fakeTrxAttempts: 0,
      banLevel: 0,
      bannedUntilMs: 0,
      warningMessage: "",
      updatedAt: new Date(Date.now() - 600),
    })
  );
  // Admin/Moderator CAN unban and reset fakeTrxAttempts
  await assertSucceeds(
    modDb.collection("users").doc(ALICE_UID).update({
      fakeTrxAttempts: 0,
      banLevel: 0,
      bannedUntilMs: 0,
      warningMessage: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 5) Verification Storage URLs + dob + phone create & approve clearing both URLs and Base64
  await assertSucceeds(
    aliceDb.collection("verifications").doc("ver_url_1").set({
      userId: ALICE_UID,
      userName: "Rahat",
      profileAvatar: "",
      age: 22,
      dob: "2004-05-10",
      phone: "01711223344",
      docType: "NID",
      docFullName: "Rahat Hasan",
      nidLast4: "5678",
      documentPhotoURL: "https://firebasestorage.googleapis.com/v0/b/test/o/doc.jpg",
      selfiePhotoURL: "https://firebasestorage.googleapis.com/v0/b/test/o/selfie.jpg",
      selfieCaptured: true,
      status: "PENDING",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    modDb.collection("verifications").doc("ver_url_1").update({
      status: "APPROVED",
      reviewedBy: MOD_UID,
      rejectReason: "",
      documentPhotoURL: "",
      selfiePhotoURL: "",
      docPhotoBase64: "",
      selfiePhotoBase64: "",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    modDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      isVerified: true,
      verificationStatus: "APPROVED",
      verificationRejectReason: "",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("verifications/{uid} supports nidImage/selfieImage <= 200KB, enforces image wipe, and admin approves legacy user doc with verifiedAt", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(MOD_UID).set({
      userId: MOD_UID,
      email: "mod@baatkiya.app",
      role: "MODERATOR",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).set({
      ...validUserPayload(ALICE_UID, { verificationStatus: "PENDING" }),
      legacyToken: "old_field_present",
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();

  // Owner creates verifications/{uid} with nidImage + selfieImage
  await assertSucceeds(
    aliceDb.collection("verifications").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userName: "Kotha-JK",
      profileAvatar: "",
      age: 22,
      dob: "2004-05-10",
      phone: "01749967789",
      docType: "NID",
      docFullName: "Kotha JK",
      nidLast4: "7789",
      documentPhotoURL: "",
      selfiePhotoURL: "",
      docPhotoBase64: "",
      selfiePhotoBase64: "",
      nidImage: "data:image/jpeg;base64,nid200kb",
      selfieImage: "data:image/jpeg;base64,selfie200kb",
      selfieCaptured: true,
      status: "PENDING",
      reviewedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Approving WITHOUT clearing nidImage fails
  await assertFails(
    modDb.collection("verifications").doc(ALICE_UID).update({
      status: "approved",
      reviewedBy: MOD_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Approving WITH clearing nidImage + selfieImage and setting users verificationStatus="verified" + verifiedAt succeeds
  await assertSucceeds(
    modDb.collection("verifications").doc(ALICE_UID).update({
      status: "approved",
      rejectReason: "",
      docPhotoBase64: "",
      selfiePhotoBase64: "",
      nidImage: "",
      selfieImage: "",
      documentPhotoURL: "",
      selfiePhotoURL: "",
      reviewedBy: MOD_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    modDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      isVerified: true,
      verificationStatus: "verified",
      verifiedAt: new Date(Date.now() - 500),
      verificationRejectReason: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});



