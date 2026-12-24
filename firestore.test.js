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
