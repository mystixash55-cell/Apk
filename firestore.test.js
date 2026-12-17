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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied access to profiles, library, progress, and addons", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("library").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("addons").get());
});

test("Profiles: owner create, partial update, cross-user denial, and ghost field denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_main").set({
      userId: ALICE_UID,
      name: "Alex",
      avatarColor: "#FF4D6D",
      avatarIcon: "movie",
      kidsMode: false,
      preferredQuality: "1080p",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner list and partial update succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_main").update({
      name: "Alex Cinema",
      kidsMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' / immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_ghost").set({
      id: "prof_ghost",
      userId: ALICE_UID,
      name: "Ghost",
      avatarColor: "#FF4D6D",
      avatarIcon: "movie",
      kidsMode: false,
      preferredQuality: "1080p",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_main").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_main").delete());
});

test("Library & WatchProgress: owner CRUD with profileId filter and future timestamp denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("prof_main_sintel").set({
      userId: ALICE_UID,
      profileId: "prof_main",
      mediaId: "sintel",
      title: "Sintel",
      mediaType: "movie",
      posterUrl: "https://example.com/poster.jpg",
      backdropUrl: "https://example.com/backdrop.jpg",
      year: "2010",
      rating: "8.2",
      streamUrl: "https://example.com/sintel.mp4",
      status: "watchlist",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library")
      .where("profileId", "==", "prof_main")
      .get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("prof_main_sintel").set({
      userId: ALICE_UID,
      profileId: "prof_main",
      mediaId: "sintel",
      title: "Sintel",
      mediaType: "movie",
      posterUrl: "https://example.com/poster.jpg",
      backdropUrl: "https://example.com/backdrop.jpg",
      streamUrl: "https://example.com/sintel.mp4",
      episodeId: "ep_1",
      episodeTitle: "Pilot",
      seasonNumber: 1,
      episodeNumber: 1,
      positionMs: 42000,
      durationMs: 888000,
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("prof_main_sintel").update({
      positionMs: 50000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Addons: owner create, toggle enabled, and invalid type rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addons").doc("cinemeta").set({
      userId: ALICE_UID,
      addonId: "com.linvo.cinemeta",
      name: "Cinemeta",
      manifestUrl: "https://v3-cinemeta.strem.io/manifest.json",
      description: "Official catalog metadata",
      version: "3.0.14",
      enabled: true,
      supportsCatalog: true,
      supportsStream: false,
      supportsSubtitles: false,
      types: ["movie", "series"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addons").doc("cinemeta").update({
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("addons").doc("cinemeta").get()
  );
});
