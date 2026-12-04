const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated users cannot read or write user profiles, expenses, or budgets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const nowPast = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      currencyCode: "INR",
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
});

test("Authenticated owner can create and update user profile, expenses, and budgets mirroring Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Create user profile (Kotlin upsertUserProfile)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@gmail.com",
      displayName: "Alice Rahman",
      photoUrl: "https://example.com/photo.jpg",
      currencyCode: "INR",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update user profile keeping userId & createdAt intact
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice R.",
      currencyCode: "BDT",
      lastSyncedAt: updated,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Create synced expense (Kotlin backupToCloud)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .set({
        localId: 1,
        userId: ALICE_UID,
        amount: 250.0,
        currency: "INR",
        categoryId: "cat_groceries",
        subcategoryId: "Vegetables",
        description: "Fresh vegetables",
        expenseDate: "2026-12-03",
        expenseTime: "10:30",
        paymentMethod: "UPI",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject negative or zero expense amount
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_bad")
      .set({
        localId: 2,
        userId: ALICE_UID,
        amount: 0,
        currency: "INR",
        categoryId: "cat_groceries",
        description: "Zero",
        expenseDate: "2026-12-03",
        expenseTime: "10:30",
        paymentMethod: "Cash",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Create synced budget (Kotlin backupToCloud)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("bud_1")
      .set({
        localId: 1,
        userId: ALICE_UID,
        budgetType: "monthly",
        amount: 25000.0,
        periodStart: "2026-12-01",
        periodEnd: "2026-12-31",
        warningThreshold: 75,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollections (Kotlin restoreFromCloud)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's profile, expenses, or budgets", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      currencyCode: "INR",
      createdAt: created,
      updatedAt: created,
    });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .set({
        localId: 1,
        userId: ALICE_UID,
        amount: 100,
        currency: "INR",
        categoryId: "cat_food",
        description: "Lunch",
        expenseDate: "2026-12-03",
        expenseTime: "13:00",
        paymentMethod: "Cash",
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("budgets").doc("bud_x").set({
      localId: 9,
      userId: ALICE_UID,
      budgetType: "monthly",
      amount: 1000,
      periodStart: "2026-12-01",
      periodEnd: "2026-12-31",
      warningThreshold: 75,
      createdAt: created,
      updatedAt: created,
    })
  );
});
