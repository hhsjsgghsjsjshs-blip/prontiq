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

test("Unauthenticated users cannot read or write user data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("habits").doc("h1").set({
      userId: ALICE_UID,
      name: "Ler 20 minutos",
      category: "READING",
      frequency: "DAILY",
      daysOfWeek: [1, 2, 3, 4, 5, 6, 7],
      reminderEnabled: false,
      paused: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and update profile, habits, routines, focus, sleep, and screen time", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      darkMode: false,
      accentKey: "LAVENDER",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      darkMode: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").set({
      userId: ALICE_UID,
      name: "Estudar Kotlin",
      description: "Praticar Compose",
      category: "STUDIES",
      frequency: "DAILY",
      daysOfWeek: [1, 2, 3, 4, 5],
      time: "08:00",
      goal: "1 hora",
      reminderEnabled: true,
      paused: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs").doc("hab_1_2026-12-13").set({
      userId: ALICE_UID,
      habitId: "hab_1",
      category: "STUDIES",
      dateKey: "2026-12-13",
      completed: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("rt_1").set({
      userId: ALICE_UID,
      title: "Treino matinal",
      category: "EXERCISE",
      dateKey: "2026-12-13",
      startTime: "07:00",
      endTime: "07:45",
      durationMinutes: 45,
      reminderEnabled: true,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focusSessions").doc("fc_1").set({
      userId: ALICE_UID,
      level: "BEGINNER",
      activityType: "STUDY",
      durationMinutes: 25,
      completed: true,
      dateKey: "2026-12-13",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("sl_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-13",
      bedtime: "23:00",
      wakeTime: "07:00",
      fallAsleepMinutes: 15,
      totalMinutes: 465,
      quality: 4,
      awakenings: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("screenTimeLogs").doc("sc_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-13",
      totalMinutes: 120,
      studyTimeMinutes: 15,
      phoneFreeMinutes: 0,
      entryType: "DAILY_MANUAL",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("habits").get());
});

test("Cross-user isolation and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").set({
      userId: ALICE_UID,
      name: "Meditar",
      category: "HEALTH",
      frequency: "DAILY",
      daysOfWeek: [1, 2, 3, 4, 5, 6, 7],
      reminderEnabled: false,
      paused: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or write Alice's data
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").delete());

  // Ghost field / @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_2").set({
      id: "hab_2",
      userId: ALICE_UID,
      name: "Extra id",
      category: "HEALTH",
      frequency: "DAILY",
      daysOfWeek: [1],
      reminderEnabled: false,
      paused: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_3").set({
      userId: ALICE_UID,
      name: "Future",
      category: "HEALTH",
      frequency: "DAILY",
      daysOfWeek: [1],
      reminderEnabled: false,
      paused: false,
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});
