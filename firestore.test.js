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
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("selfAttendance").doc("state").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("selfAttendance").doc("state").set({
      userId: ALICE_UID,
      title: "HACKED",
      targetPercent: 80,
      daysJson: "[]",
      quotasJson: "{}",
      salaryRulesJson: "{}",
      salaryAdjustmentsJson: "[]",
      hideInsights: false,
      dayCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Self Attendance backup: unauthenticated deny, owner create/update/read/delete, validation & immutability", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const validPayload = {
    userId: ALICE_UID,
    title: "TATA STEEL",
    targetPercent: 81,
    daysJson: JSON.stringify([{ date: "2026-12-14", status: "P", ot: 2.0, shift: "G" }]),
    quotasJson: JSON.stringify({ privileged: 12, casual: 12, sick: 10, other: 5 }),
    salaryRulesJson: JSON.stringify({ payType: "MONTHLY", basePay: 18000.0, otHourlyRate: 100.0 }),
    salaryAdjustmentsJson: "[]",
    hideInsights: false,
    dayCount: 1,
    createdAt: created,
    updatedAt: created,
  };

  // Unauthenticated read & write denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("selfAttendance").doc("state").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("selfAttendance").doc("state").set(validPayload)
  );

  // Owner create succeeds (mirrors Kotlin backupToCloud)
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("selfAttendance").doc("state");
  await assertSucceeds(docRef.set(validPayload));

  // Owner read succeeds (mirrors Kotlin restoreFromCloud)
  await assertSucceeds(docRef.get());

  // Owner partial update preserving userId & createdAt succeeds
  await assertSucceeds(
    docRef.update({
      title: "TATA STEEL PLANT",
      targetPercent: 85,
      daysJson: JSON.stringify([
        { date: "2026-12-14", status: "P", ot: 2.0, shift: "G" },
        { date: "2026-12-15", status: "H" },
      ]),
      dayCount: 2,
      hideInsights: true,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt on update
  await assertFails(
    docRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject invalid targetPercent out of bounds
  await assertFails(
    docRef.update({
      targetPercent: 150,
      updatedAt: updated,
    })
  );

  // Reject unexpected extra key
  await assertFails(
    docRef.update({
      extraField: "not-allowed",
      updatedAt: updated,
    })
  );

  // Owner delete succeeds
  await assertSucceeds(docRef.delete());
});

test("Notes backup: unauthenticated deny, cross-user deny, owner CRUD, validation & immutability", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const validPayload = {
    userId: ALICE_UID,
    notesJson: JSON.stringify([{ id: "n1", title: "Shopping", content: "Milk, Eggs", isPinned: true }]),
    noteCount: 1,
    createdAt: created,
    updatedAt: created,
  };

  // Unauthenticated read & write denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notesBackup").doc("state").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notesBackup").doc("state").set(validPayload)
  );

  // Owner create & read succeed
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("notesBackup").doc("state");
  await assertSucceeds(docRef.set(validPayload));
  await assertSucceeds(docRef.get());

  // Cross-user Bob read & write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notesBackup").doc("state").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notesBackup").doc("state").update({
      notesJson: "[]",
      noteCount: 0,
      updatedAt: updated,
    })
  );

  // Owner partial update preserving userId & createdAt succeeds
  await assertSucceeds(
    docRef.update({
      notesJson: JSON.stringify([
        { id: "n1", title: "Shopping", content: "Milk, Eggs, Bread", isPinned: true },
        { id: "n2", title: "Ideas", content: "Budget plan", isPinned: false },
      ]),
      noteCount: 2,
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt on update
  await assertFails(
    docRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject negative noteCount
  await assertFails(
    docRef.update({
      noteCount: -1,
      updatedAt: updated,
    })
  );

  // Reject unexpected extra key
  await assertFails(
    docRef.update({
      extraKey: "nope",
      updatedAt: updated,
    })
  );

  // Owner delete succeeds
  await assertSucceeds(docRef.delete());
});

test("Recently Deleted backup: unauth deny, cross-user deny, owner CRUD, immutability & validation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const validTrash = {
    userId: ALICE_UID,
    itemsJson: JSON.stringify([{ id: "t1", type: "EXPENSE", title: "Tea", subtitle: "Cash", payloadJson: "{}", deletedAtMs: Date.now() }]),
    itemCount: 1,
    createdAt: created,
    updatedAt: created,
  };

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("recentlyDeleted").doc("state").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("recentlyDeleted").doc("state").set(validTrash));

  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("recentlyDeleted").doc("state");
  await assertSucceeds(docRef.set(validTrash));
  await assertSucceeds(docRef.get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recentlyDeleted").doc("state").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("recentlyDeleted").doc("state").update({
      itemsJson: "[]",
      itemCount: 0,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    docRef.update({
      itemsJson: "[]",
      itemCount: 0,
      updatedAt: updated,
    })
  );

  await assertFails(docRef.update({ itemCount: -1, updatedAt: updated }));
  await assertFails(docRef.update({ createdAt: updated, updatedAt: updated }));
  await assertFails(docRef.update({ extra: true, updatedAt: updated }));
  await assertSucceeds(docRef.delete());
});

test("AppState backup (settings, categories, recurring, notifications, AI memory, salted wipe password) & mediaBackup rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const validSalt = "0123456789abcdef0123456789abcdef";
  const validHash = "a".repeat(64);

  const validAppState = {
    userId: ALICE_UID,
    categoriesJson: "[]",
    recurringJson: "[]",
    notificationsJson: "[]",
    aiHistoryJson: "[]",
    aiLearnedFactsJson: "[]",
    aiRecentMood: "warm",
    settingsJson: JSON.stringify({ isSystemTheme: true, isDarkMode: true, language: "bn" }),
    wipePasswordSalt: validSalt,
    wipePasswordHash: validHash,
    createdAt: created,
    updatedAt: created,
  };

  const appStateRef = aliceDb.collection("users").doc(ALICE_UID).collection("appState").doc("state");
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("appState").doc("state").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("appState").doc("state").set(validAppState));

  // Reject half-credential (salt without hash)
  const { wipePasswordHash: _omittedHash, ...halfCredPayload } = validAppState;
  await assertFails(appStateRef.set(halfCredPayload));

  // Reject short/invalid hash length
  await assertFails(
    appStateRef.set({
      ...validAppState,
      wipePasswordHash: "too_short",
    })
  );

  await assertSucceeds(appStateRef.set(validAppState));
  await assertSucceeds(appStateRef.get());

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appState").doc("state").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appState").doc("state").delete());

  // Owner partial update works
  await assertSucceeds(
    appStateRef.update({
      settingsJson: JSON.stringify({ isSystemTheme: true, isDarkMode: false, language: "en" }),
      aiRecentMood: "cheerful",
      updatedAt: updated,
    })
  );

  // Reject mutating userId / createdAt / unknown key
  await assertFails(appStateRef.update({ userId: BOB_UID, updatedAt: updated }));
  await assertFails(appStateRef.update({ createdAt: updated, updatedAt: updated }));
  await assertFails(appStateRef.update({ rogue: "x", updatedAt: updated }));

  // Media backup tests
  const validMedia = {
    userId: ALICE_UID,
    relativeDir: "receipts",
    fileName: "receipt_1.jpg",
    mimeType: "image/jpeg",
    dataBase64: "AAAA",
    byteSize: 3,
    createdAt: created,
    updatedAt: created,
  };
  const mediaRef = aliceDb.collection("users").doc(ALICE_UID).collection("mediaBackup").doc("med_abc123");
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mediaBackup").doc("med_abc123").set(validMedia));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mediaBackup").doc("med_bad_dir").set({
      ...validMedia,
      relativeDir: "arbitrary_dir",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mediaBackup").doc("med_huge").set({
      ...validMedia,
      byteSize: 700000,
    })
  );
  await assertSucceeds(mediaRef.set(validMedia));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("mediaBackup").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mediaBackup").get());
  await assertSucceeds(mediaRef.delete());

  // Synced expense with optional photoPath & localCreatedAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_with_photo").set({
      localId: 11,
      userId: ALICE_UID,
      amount: 125.0,
      currency: "INR",
      categoryId: "cat_food",
      description: "Dinner",
      expenseDate: "2026-12-18",
      expenseTime: "20:00",
      paymentMethod: "UPI",
      photoPath: "/data/user/0/com.aistudio.bikashhisab.vmptwq/files/receipts/receipt_1.jpg",
      localCreatedAt: 1766000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Notes backup with optional customCategoriesJson succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notesBackup").doc("state").set({
      userId: ALICE_UID,
      notesJson: "[]",
      noteCount: 0,
      customCategoriesJson: JSON.stringify(["Dokan", "Medical"]),
      createdAt: created,
      updatedAt: created,
    })
  );
});



