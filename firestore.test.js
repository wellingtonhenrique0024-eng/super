const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_123";
const BOB_UID = "bob_reseller_456";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("clients").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sources").doc("src_1").set({
      userId: ALICE_UID,
      name: "XUI Principal",
      sourceType: "xui_one",
      serverUrl: "http://xui.example.com:8080",
      username: "demo",
      password: "123",
      adminApiKey: "",
      m3uUrl: "",
      status: "active",
      channelCount: 0,
      movieCount: 0,
      seriesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner: UserProfile create, partial update, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Admin SuperPlay",
      email: "admin@superplay.app",
      role: "admin",
      activeSourceId: "",
      portalDownloadUrl: "https://superplay.app/download/superplay.apk",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeSourceId: "src_1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner: MediaSource create, list, update, delete, and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sources").doc("src_xui_1").set({
      userId: ALICE_UID,
      name: "Painel XUI.one Brasil",
      sourceType: "xui_one",
      serverUrl: "http://painel.superplay.tv:8080",
      username: "admin_line",
      password: "secret_pass",
      adminApiKey: "KEY_XYZ_123",
      m3uUrl: "",
      status: "active",
      channelCount: 420,
      movieCount: 1500,
      seriesCount: 300,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection works for owner, fails for other user
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sources").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sources").get());

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sources").doc("src_xui_1").update({
      channelCount: 450,
      status: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sources").doc("src_bad").set({
      id: "src_bad",
      userId: ALICE_UID,
      name: "Bad Source",
      sourceType: "m3u_url",
      serverUrl: "",
      username: "",
      password: "",
      adminApiKey: "",
      m3uUrl: "https://example.com/list.m3u",
      status: "pending",
      channelCount: 0,
      movieCount: 0,
      seriesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid sourceType
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sources").doc("src_bad2").set({
      userId: ALICE_UID,
      name: "Invalid Type",
      sourceType: "torrent",
      serverUrl: "",
      username: "",
      password: "",
      adminApiKey: "",
      m3uUrl: "",
      status: "pending",
      channelCount: 0,
      movieCount: 0,
      seriesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Owner: ClientLine & ResellerAccount CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resellers").doc("res_01").set({
      userId: ALICE_UID,
      username: "carlos_revenda",
      fullName: "Carlos Mendes",
      contact: "+55 11 99999-0000",
      credits: 50,
      activeClientsCount: 12,
      tier: "subreseller",
      status: "active",
      xuiMemberId: "104",
      notes: "Revenda SP",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("clients").doc("cli_01").set({
      userId: ALICE_UID,
      username: "joao_silva",
      password: "pass_987",
      fullName: "João Silva",
      contact: "+55 21 98888-1111",
      planName: "Mensal 2 Telas",
      maxConnections: 2,
      status: "active",
      resellerId: "res_01",
      resellerName: "Carlos Mendes",
      bouquets: "TV Aberta, Filmes 4K, Esportes",
      serverUrl: "http://painel.superplay.tv:8080",
      expiresAtEpochMs: Date.now() + 86400000 * 30,
      xuiLineId: "5021",
      notes: "Cliente VIP",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update for renewal & credit deduction
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("clients").doc("cli_01").update({
      status: "active",
      expiresAtEpochMs: Date.now() + 86400000 * 60,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("resellers").doc("res_01").update({
      credits: 49,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("resellers").doc("res_01").update({
      credits: 999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("clients").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("resellers").get());
});

test("Owner: FavoriteMedia create, list, delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_live_101").set({
      userId: ALICE_UID,
      streamId: "101",
      title: "Canal Esportes HD",
      mediaType: "live",
      streamUrl: "http://example.com/live/101.m3u8",
      posterUrl: "http://example.com/logo.png",
      category: "Esportes",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_live_101").delete());
});
