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

test("Unauthenticated users cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and update profile; cross-user access and extra fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      darkMode: true,
      accentColor: "VIOLET",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Silva",
      accentColor: "INDIGO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Habits CRUD enforces schema, ownership, and rejects @DocumentId id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const habitRef = aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1");
  await assertSucceeds(
    habitRef.set({
      userId: ALICE_UID,
      name: "Estudar Kotlin",
      description: "Praticar Compose",
      category: "ESTUDOS",
      scheduledTime: "08:00",
      frequency: "DAILY",
      daysOfWeek: [1, 2, 3, 4, 5],
      goalTarget: 20,
      reminderEnabled: true,
      paused: false,
      completedDates: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    habitRef.update({
      completedDates: ["2026-12-12"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_bad").set({
      id: "habit_bad",
      userId: ALICE_UID,
      name: "Bad",
      category: "ESTUDOS",
      scheduledTime: "08:00",
      frequency: "DAILY",
      daysOfWeek: [1],
      goalTarget: 10,
      reminderEnabled: false,
      paused: false,
      completedDates: [],
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Routine, Focus, Sleep, and ScreenTime logs validate bounds and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routineBlocks").doc("blk_1").set({
      userId: ALICE_UID,
      title: "Treino",
      category: "EXERCICIOS",
      date: "2026-12-12",
      startTime: "07:00",
      endTime: "08:00",
      completed: false,
      reminderEnabled: true,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("foc_1").set({
      userId: ALICE_UID,
      activityType: "ESTUDAR",
      label: "Revisão",
      level: "INICIANTE",
      durationMinutes: 25,
      breakMinutes: 5,
      date: "2026-12-12",
      completedAtEpoch: 1797138000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("2026-12-12").set({
      userId: ALICE_UID,
      date: "2026-12-12",
      bedtime: "23:00",
      wakeTime: "07:00",
      fallAsleepMinutes: 15,
      durationMinutes: 465,
      quality: 4,
      awakenings: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("screenTimeLogs").doc("2026-12-12").set({
      userId: ALICE_UID,
      date: "2026-12-12",
      totalMinutes: 140,
      studyTimeMinutes: 15,
      phoneFreeMinutes: 60,
      source: "MANUAL",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("2026-12-13").set({
      userId: ALICE_UID,
      date: "2026-12-13",
      bedtime: "23:00",
      wakeTime: "07:00",
      fallAsleepMinutes: 15,
      durationMinutes: 465,
      quality: 4,
      awakenings: 0,
      createdAt: future,
      updatedAt: future,
    })
  );
});
