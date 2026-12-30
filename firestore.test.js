const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write projects or ideas", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ideas").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "Startup",
      description: "App de productividad",
      colorIndex: 0,
      iconKey: "rocket",
      totalMinutesSpent: 0,
      lastActivityAt: new Date(Date.now() - 1000),
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update projects and ideas matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "Fluid OS",
      description: "Organizador inteligente de ideas y enfoque diario",
      colorIndex: 1,
      iconKey: "bolt",
      totalMinutesSpent: 0,
      lastActivityAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ideas").doc("idea_1").set({
      userId: ALICE_UID,
      title: "Diseñar flujo de captura rápida",
      rawText: "Hacer una barra rápida para escribir ideas sin perder el foco",
      aiSummary: "Prototipar barra inferior con análisis instantáneo",
      projectId: "proj_1",
      projectName: "Fluid OS",
      priorityLevel: "HIGH",
      priorityScore: 84,
      estimatedMinutes: 25,
      focusMinutesLogged: 0,
      completed: false,
      aiPending: false,
      tags: ["ux", "ia"],
      reminderText: "Revisar hoy por la tarde",
      reminderAtMillis: 0,
      reminderEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ideas").doc("idea_1").update({
      completed: true,
      completedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      totalMinutesSpent: 25,
      lastActivityAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rejects ghost fields, @DocumentId id injection, cross-user access, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_bad").set({
      id: "proj_bad",
      userId: ALICE_UID,
      name: "Bad",
      description: "Contains forbidden id field",
      colorIndex: 0,
      iconKey: "bolt",
      totalMinutesSpent: 0,
      lastActivityAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_future").set({
      userId: ALICE_UID,
      name: "Future",
      description: "Tampered timestamp",
      colorIndex: 0,
      iconKey: "bolt",
      totalMinutesSpent: 0,
      lastActivityAt: now,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ideas").get());
});

test("Allows full long idea titles up to 1200 chars and rejects > 1200 chars", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const longTitle = "implementar orb en el app, que me muestre un gráfico abajo de la pestaña principal completo donde se visualice orb, punto de entrada, stop loss, take profit y pueda con un botón a darle a ejecutar. q este gráfico únicamente este visible cuando el orb se forma y durante las 2 horas posteriores, luego de eso se oculta. Este gráfico es solo para ejecutar entrada más rápida del orb. lo demás sigue igual";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ideas").doc("idea_long").set({
      userId: ALICE_UID,
      title: longTitle,
      rawText: longTitle,
      aiSummary: "Resumen de la idea larga",
      projectId: "proj_1",
      projectName: "Simplefx App",
      priorityLevel: "HIGH",
      priorityScore: 80,
      estimatedMinutes: 60,
      focusMinutesLogged: 0,
      completed: false,
      aiPending: false,
      tags: ["orb", "trading"],
      reminderText: "",
      reminderAtMillis: 0,
      reminderEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ideas").doc("idea_too_long").set({
      userId: ALICE_UID,
      title: "a".repeat(1201),
      rawText: "texto válido",
      aiSummary: "",
      projectId: "",
      projectName: "General",
      priorityLevel: "MEDIUM",
      priorityScore: 50,
      estimatedMinutes: 25,
      focusMinutesLogged: 0,
      completed: false,
      aiPending: false,
      tags: [],
      reminderText: "",
      reminderAtMillis: 0,
      reminderEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can CRUD Fit, Habits, and DCA collections while blocking cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_workouts").doc("w_1").set({
      userId: ALICE_UID,
      name: "Fuerza tren superior",
      muscleGroup: "Upper",
      durationMinutes: 45,
      calories: 320,
      dateKey: "2026-12-27",
      completed: true,
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_fasts").doc("f_1").set({
      userId: ALICE_UID,
      startMillis: Date.now() - 3600000,
      endMillis: 0,
      targetHours: 16,
      active: true,
      dateKey: "2026-12-27",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_water").doc("2026-12-27").set({
      userId: ALICE_UID,
      dateKey: "2026-12-27",
      mlConsumed: 1500,
      goalMl: 2500,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("h_1").set({
      userId: ALICE_UID,
      name: "Leer 20 min",
      colorIndex: 1,
      iconKey: "check",
      targetPerWeek: 7,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habit_logs").doc("h_1_2026-12-27").set({
      userId: ALICE_UID,
      habitId: "h_1",
      dateKey: "2026-12-27",
      completed: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dca_holdings").doc("btc_1").set({
      userId: ALICE_UID,
      symbol: "BTC",
      name: "Bitcoin",
      coingeckoId: "bitcoin",
      quantity: 0.0425,
      avgBuyPriceUsd: 81400.0,
      colorHex: "#F7931A",
      isSampleData: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dca_goals").doc("g_1").set({
      userId: ALICE_UID,
      title: "DCA BTC Semanal",
      period: "WEEKLY",
      targetUsd: 100,
      currentUsd: 100,
      achieved: true,
      isSampleData: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fit_workouts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dca_holdings").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dca_goals").get());
});


test("Owner can CRUD new Fit routines, water entries, smoke-free, habits timeOfDay, and DCA transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_routine_logs").doc("2026-12-27").set({
      userId: ALICE_UID,
      dateKey: "2026-12-27",
      routineId: "routine_a",
      morningDone: true,
      afternoonDone: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_water_entries").doc("we_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-27",
      ml: 500,
      timeMillis: Date.now() - 10000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_smoke_config").doc("profile").set({
      userId: ALICE_UID,
      quitMillis: Date.now() - 86400000,
      cigsPerDay: 10,
      packPrice: 5.5,
      cigsPerPack: 20,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_smoke_days").doc("2026-12-27").set({
      userId: ALICE_UID,
      dateKey: "2026-12-27",
      status: "CLEAN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("h_morning").set({
      userId: ALICE_UID,
      name: "Meditar 10m",
      colorIndex: 2,
      iconKey: "check",
      targetPerWeek: 7,
      timeOfDay: "MORNING",
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dca_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      symbol: "BTC",
      name: "Bitcoin",
      coingeckoId: "bitcoin",
      exchange: "Binance",
      quantity: 0.01,
      priceUsd: 84000.0,
      feeUsd: 1.2,
      timestampMillis: Date.now() - 5000,
      isSampleData: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user reads and invalid status enum
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fit_routine_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fit_water_entries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fit_smoke_config").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dca_transactions").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("fit_smoke_days").doc("2026-12-28").set({
      userId: ALICE_UID,
      dateKey: "2026-12-28",
      status: "INVALID",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can CRUD user_settings/ecosystem while enforcing schema, immutability, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  const validSettings = {
    userId: ALICE_UID,
    defaultWaterGoalMl: 3000,
    waterQuickPresetsMl: [250, 500, 750],
    waterReminderEnabled: true,
    waterReminderIntervalHours: 2,
    waterReminderStartHour: 8,
    waterReminderEndHour: 22,
    routineReminderEnabled: true,
    routineMorningHour: 7,
    routineMorningMinute: 30,
    routineAfternoonHour: 17,
    routineAfternoonMinute: 30,
    habitSchedulesJson: JSON.stringify({ h_1: { days: [2, 3, 4], rem: true, h: 8, m: 0 } }),
    habitNotesJson: JSON.stringify({ "h_1_2026-12-27": "Muy buena sesión" }),
    dcaCurrency: "EUR",
    dcaPriceAlertsJson: JSON.stringify([{ id: "a1", symbol: "BTC", target: 90000, above: true, enabled: true, triggered: false }]),
    dcaDemoDataDismissed: true,
    appearanceMode: "dark",
    smartRemindersAutoSchedule: true,
    createdAt: now,
    updatedAt: now,
  };

  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("user_settings").doc("ecosystem");

  // Owner create, get, list, update
  await assertSucceeds(docRef.set(validSettings));
  await assertSucceeds(docRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("user_settings").get());
  await assertSucceeds(
    docRef.update({
      defaultWaterGoalMl: 2800,
      dcaCurrency: "MXN",
      appearanceMode: "auto",
      updatedAt: later,
    })
  );

  // Unauthenticated and cross-user denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("user_settings").doc("ecosystem").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("user_settings").doc("ecosystem").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("user_settings").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("user_settings").doc("ecosystem").update({
      dcaCurrency: "USD",
      updatedAt: later,
    })
  );

  // Invalid docId denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("user_settings").doc("other_doc").set(validSettings)
  );

  // Invalid enums denied
  await assertFails(docRef.update({ dcaCurrency: "GBP", updatedAt: later }));
  await assertFails(docRef.update({ appearanceMode: "neon", updatedAt: later }));

  // Immutable createdAt and userId denied
  await assertFails(docRef.update({ createdAt: later, updatedAt: later }));
  await assertFails(docRef.update({ userId: BOB_UID, updatedAt: later }));

  // Future timestamp denied
  await assertFails(docRef.update({ updatedAt: new Date(Date.now() + 60000) }));

  // Owner can delete
  await assertSucceeds(docRef.delete());
});



