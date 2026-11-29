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

test("Unauthenticated user: denied read and write on all user subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        name: "Main 3x3",
        puzzleType: "CUBE_3X3",
        createdAt: past,
        updatedAt: past,
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("solves").get()
  );
});

test("Authenticated owner: valid Kotlin session, solve, and algProgress creates and partial updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // 1. Create session (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_main")
      .set({
        userId: ALICE_UID,
        name: "Main 3x3",
        puzzleType: "CUBE_3X3",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update on session
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_main")
      .update({
        name: "Speed 3x3",
        updatedAt: updated,
      })
  );

  // 2. Create solve linked to existing session
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("solves")
      .doc("solve_1")
      .set({
        userId: ALICE_UID,
        sessionId: "sess_main",
        puzzleType: "CUBE_3X3",
        rawTimeMs: 9840,
        penalty: "NONE",
        scramble: "R U2 F' L D2 R' B2 U L2 F' D R2 U2 B2 L' F2 U R' D2 F",
        splitsMs: [1800, 4200, 1700, 2140],
        note: "PLL Skip!",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update on solve (only penalty, note, updatedAt allowed)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("solves")
      .doc("solve_1")
      .update({
        penalty: "PLUS_TWO",
        note: "AUF +2",
        updatedAt: updated,
      })
  );

  // 3. Query solves by sessionId (mirrors Kotlin repository)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("solves")
      .where("sessionId", "==", "sess_main")
      .get()
  );

  // 4. Create & update algProgress
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("algProgress")
      .doc("pll_t")
      .set({
        userId: ALICE_UID,
        status: "LEARNING",
        practiceCount: 3,
        bestDrillMs: 1120,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("algProgress")
      .doc("pll_t")
      .update({
        status: "MASTERED",
        practiceCount: 4,
        bestDrillMs: 980,
        updatedAt: updated,
      })
  );
});

test("Security bounds: reject cross-user access, ghost fields, @DocumentId id field, future timestamp, and orphaned solves", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_main")
      .set({
        userId: ALICE_UID,
        name: "Main 3x3",
        puzzleType: "CUBE_3X3",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user read & write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_main")
      .update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_shadow")
      .set({
        userId: ALICE_UID,
        name: "Shadow",
        puzzleType: "CUBE_3X3",
        isAdmin: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject redundant @DocumentId `id` key
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_with_id")
      .set({
        id: "sess_with_id",
        userId: ALICE_UID,
        name: "Bad ID",
        puzzleType: "CUBE_3X3",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_future")
      .set({
        userId: ALICE_UID,
        name: "Future",
        puzzleType: "CUBE_3X3",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );

  // Reject orphaned solve referencing non-existent session
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("solves")
      .doc("solve_orphan")
      .set({
        userId: ALICE_UID,
        sessionId: "does_not_exist",
        puzzleType: "CUBE_3X3",
        rawTimeMs: 11200,
        penalty: "NONE",
        scramble: "R U R' U'",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject immutable rawTimeMs / createdAt mutation on solve
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("solves")
      .doc("solve_valid")
      .set({
        userId: ALICE_UID,
        sessionId: "sess_main",
        puzzleType: "CUBE_3X3",
        rawTimeMs: 10500,
        penalty: "NONE",
        scramble: "R U R' U'",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("solves")
      .doc("solve_valid")
      .update({
        rawTimeMs: 4200,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});
