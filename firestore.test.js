const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sasak_01";
const BOB_UID = "bob_sasak_02";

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

test("Unauthenticated users cannot read or write any SALINGO data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauthorized",
      activePathwayId: "ngeno_ngene",
      selectedPathwayIds: ["ngeno_ngene"],
      currentStreak: 0,
      longestStreak: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("pathwayProgress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("learningHistory").get()
  );
});

test("Authenticated owner can create and partially update UserProfile; shadow & immutable attacks fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create matching Kotlin payload (no `id` field, optional lastActivityDate omitted)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Lalu Arya",
      activePathwayId: "ngeno_ngene",
      selectedPathwayIds: ["ngeno_ngene"],
      currentStreak: 0,
      longestStreak: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activePathwayId: "basa_sasak_alus",
      selectedPathwayIds: ["ngeno_ngene", "basa_sasak_alus"],
      currentStreak: 2,
      longestStreak: 2,
      lastActivityDate: "2026-12-02",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid streak invariant (longestStreak < currentStreak)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentStreak: 10,
      longestStreak: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Edit",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's profile, progress, or history", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Baiq Sari",
      activePathwayId: "meno_mene",
      selectedPathwayIds: ["meno_mene"],
      currentStreak: 1,
      longestStreak: 1,
      createdAt: now,
      updatedAt: now,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("pathwayProgress")
      .doc("meno_mene")
      .set({
        userId: BOB_UID,
        pathwayId: "meno_mene",
        completedLevelIds: ["L1"],
        unlockedLevelNumber: 2,
        completedUnitIds: [],
        totalCompletedSessions: 1,
        createdAt: now,
        updatedAt: now,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hijacked" })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("pathwayProgress").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("pathwayProgress")
      .doc("meno_mene")
      .get()
  );
  await assertFails(aliceDb.collection("users").get());
});

test("PathwayProgress CRUD and empty subcollection listing work for owner; invalid IDs/bounds fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list must succeed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pathwayProgress").get()
  );

  // Valid create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pathwayProgress")
      .doc("ngeno_ngene")
      .set({
        userId: ALICE_UID,
        pathwayId: "ngeno_ngene",
        completedLevelIds: ["L1"],
        unlockedLevelNumber: 2,
        completedUnitIds: [],
        totalCompletedSessions: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pathwayProgress")
      .doc("ngeno_ngene")
      .update({
        completedLevelIds: ["L1", "L2"],
        unlockedLevelNumber: 3,
        totalCompletedSessions: 2,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject out-of-range unlockedLevelNumber (> 48)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pathwayProgress")
      .doc("ngeno_ngene")
      .update({
        unlockedLevelNumber: 99,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject extra `id` field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pathwayProgress")
      .doc("kuto_kute")
      .set({
        id: "kuto_kute",
        userId: ALICE_UID,
        pathwayId: "kuto_kute",
        completedLevelIds: [],
        unlockedLevelNumber: 1,
        completedUnitIds: [],
        totalCompletedSessions: 0,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("LearningHistory append-only create & list succeed for owner; updates are forbidden", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("learningHistory").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learningHistory")
      .doc("hist_001")
      .set({
        userId: ALICE_UID,
        pathwayId: "ngeno_ngene",
        levelId: "L1",
        unitId: "U1",
        lessonTitle: "Sapaan Sehari-hari",
        correctCount: 9,
        totalCount: 10,
        activityDate: "2026-12-02",
        createdAt: created,
      })
  );

  // Append-only: update must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learningHistory")
      .doc("hist_001")
      .update({
        correctCount: 10,
      })
  );

  // Invalid score (correctCount > totalCount) must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learningHistory")
      .doc("hist_002")
      .set({
        userId: ALICE_UID,
        pathwayId: "ngeno_ngene",
        levelId: "L2",
        unitId: "U1",
        lessonTitle: "Perkenalan Diri",
        correctCount: 12,
        totalCount: 10,
        activityDate: "2026-12-02",
        createdAt: created,
      })
  );
});
