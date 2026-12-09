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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "kobitarahman751@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write user profile, activities, notifications, or admins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("activities").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      coins: 50,
      level: 1,
      quizzesCompleted: 0,
      gamesPlayed: 0,
      knifeRainBest: 0,
      ballBlastBest: 0,
      bubbleShooterBest: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: create and partial update UserProfile succeeds; ghost fields, self level-0 reset & immutable tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Player",
      email: "alice@example.com",
      coins: 100,
      level: 1,
      quizzesCompleted: 0,
      gamesPlayed: 0,
      knifeRainBest: 0,
      ballBlastBest: 0,
      bubbleShooterBest: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 150,
      quizzesCompleted: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      level: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tempBalance: 10,
      levelProgress: 25,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid tempBalance < 0 or levelProgress >= 100
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tempBalance: -5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      levelProgress: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject owner trying to reset own level down to 0
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      level: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject updating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field `isAdmin`
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject self-promotion into /admins/{uid}
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({ role: "admin" })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Daily Coin Limit: allow tracking up to 2000 on 2026-12-08
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 2150,
      dailyCoinsEarned: 2000,
      dailyCoinsDate: "2026-12-08",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject exceeding 2000 dailyCoinsEarned
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyCoinsEarned: 2010,
      dailyCoinsDate: "2026-12-08",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject earning any more coins or tempBalance on the same day once 2000 is reached
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 2200,
      dailyCoinsDate: "2026-12-08",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tempBalance: 20,
      dailyCoinsDate: "2026-12-08",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject lowering dailyCoinsEarned on the same date
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyCoinsEarned: 0,
      dailyCoinsDate: "2026-12-08",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Next day (after 12 AM reset): new dailyCoinsDate allows resetting dailyCoinsEarned and earning coins again
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 2200,
      dailyCoinsEarned: 50,
      dailyCoinsDate: "2026-12-09",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Verified Admin: can look up user by User ID, deduct coins, reset level to 0, and notify user", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 10000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      coins: 15000,
      level: 4,
      levelProgress: 40,
      tempBalance: 40,
      quizzesCompleted: 2,
      gamesPlayed: 3,
      knifeRainBest: 120,
      ballBlastBest: 250,
      bubbleShooterBest: 180,
      createdAt: past,
      updatedAt: past,
    });
  });

  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Admin looks up Bob by User ID
  const bobSnap = await assertSucceeds(
    verifiedAdminDb.collection("users").doc(BOB_UID).get()
  );
  if (!bobSnap.exists) {
    throw new Error("Expected Bob profile to exist");
  }

  // Admin deducts 10000 coins -> 5000 remaining
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(BOB_UID).update({
      coins: 5000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin cannot set negative coins
  await assertFails(
    verifiedAdminDb.collection("users").doc(BOB_UID).update({
      coins: -1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin resets Bob's level to 0
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(BOB_UID).update({
      level: 0,
      levelProgress: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin writes notification to Bob
  await assertSucceeds(
    verifiedAdminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("notifications")
      .doc("admin_notif_1")
      .set({
        userId: BOB_UID,
        title: "Coins Deducted",
        message: "10000 coins were deducted by Admin.",
        coinsDelta: 0,
        readFlag: false,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // After being reset to level 0, Bob can still perform normal profile updates (e.g. quizzesCompleted)
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      quizzesCompleted: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Email spoofing & non-admin isolation: unverified admin email or regular user cannot read/modify other user", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 10000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      coins: 300,
      level: 3,
      quizzesCompleted: 2,
      gamesPlayed: 3,
      knifeRainBest: 120,
      ballBlastBest: 250,
      bubbleShooterBest: 180,
      createdAt: past,
      updatedAt: past,
    });
  });

  // Spoof attack: matching email but email_verified = false must be denied
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofedAdminDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    spoofedAdminDb.collection("users").doc(BOB_UID).update({
      coins: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    spoofedAdminDb.collection("users").doc(BOB_UID).update({
      level: 0,
      levelProgress: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Regular user cannot read or modify Bob
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ coins: 9999 })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("activities").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("notifications")
      .doc("n_1")
      .get()
  );
});

test("Activities and Notifications subcollections: valid Kotlin payloads, queries, and readFlag updates succeed; extra id or updates to immutable logs fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activities").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_1")
      .set({
        userId: ALICE_UID,
        title: "Knowledge Quiz",
        category: "quiz",
        score: 8,
        maxScore: 10,
        coinsEarned: 50,
        createdAt: past,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_2")
      .set({
        id: "act_2",
        userId: ALICE_UID,
        title: "Technology Quiz",
        category: "quiz",
        score: 10,
        maxScore: 10,
        coinsEarned: 25,
        createdAt: past,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_1")
      .update({ coinsEarned: 500 })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set({
        userId: ALICE_UID,
        title: "Quiz Reward!",
        message: "You earned 50 coins in Knowledge Quiz.",
        coinsDelta: 50,
        readFlag: false,
        createdAt: past,
        updatedAt: past,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        readFlag: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        coinsDelta: 500,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});
