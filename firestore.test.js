const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const ts = () => new Date(Date.now() - 1000);

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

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

async function seedAdmin() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ enabled: true });
  });
}

async function seedSong(songId, isPublished = true) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("songs").doc(songId).set({
      title: "Midnight Resonance",
      artistId: "artist_1",
      artistName: "Composer",
      albumId: "album_1",
      albumTitle: "Nocturnes",
      genre: "Ambient",
      coverImageUrl: "https://example.com/cover.jpg",
      durationMs: 210000,
      lyrics: "[00:01.00] First line",
      isPublished,
      isFeatured: true,
      downloadAllowed: true,
      playbackMode: "BACKEND",
      availableQualities: ["HIGH"],
      playCount: 10,
      playsToday: 2,
      playsWeek: 5,
      playsMonth: 10,
      createdAt: new Date(),
      updatedAt: new Date(),
    });
  });
}

test("Unauthenticated user cannot read songs or users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("songs").where("isPublished", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User can create own USER profile but cannot self-assign ADMIN role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Attempt privilege escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ADMIN",
      notificationsEnabled: true,
      preferredAudioQuality: "HIGH",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Valid USER creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      notificationsEnabled: true,
      preferredAudioQuality: "HIGH",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Attempt ghost field shadow update or role escalation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: ts(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ghostField: "hack",
      updatedAt: ts(),
    })
  );
});

test("PII Isolation: Bob cannot read Alice profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      notificationsEnabled: true,
      preferredAudioQuality: "HIGH",
      createdAt: new Date(),
      updatedAt: new Date(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Listeners can read published songs, cannot read drafts, cannot read private songSources, and cannot modify playCount", async () => {
  await seedAdmin();
  await seedSong("song_pub", true);
  await seedSong("song_draft", false);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("songSources").doc("song_pub").set({
      songId: "song_pub",
      driveFileId: "1A2B3C4D5E6F7G8H",
      updatedAt: new Date(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("songs").where("isPublished", "==", true).get());
  await assertFails(aliceDb.collection("songs").get()); // unfiltered list denied
  await assertFails(aliceDb.collection("songs").doc("song_draft").get());
  await assertFails(aliceDb.collection("songSources").doc("song_pub").get());
  await assertFails(aliceDb.collection("songs").doc("song_pub").update({ playCount: 9999 }));
});

test("Admin via custom claim or /admins registry can manage songs and songSources", async () => {
  await seedAdmin();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertSucceeds(
    adminDb.collection("songs").doc("song_new").set({
      title: "Solaris",
      artistId: "artist_1",
      artistName: "Composer",
      genre: "Electronic",
      coverImageUrl: "https://example.com/cover.jpg",
      durationMs: 185000,
      lyrics: "",
      isPublished: true,
      isFeatured: false,
      downloadAllowed: true,
      playbackMode: "BACKEND",
      availableQualities: ["HIGH"],
      playCount: 0,
      playsToday: 0,
      playsWeek: 0,
      playsMonth: 0,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    adminDb.collection("songSources").doc("song_new").set({
      songId: "song_new",
      driveFileId: "1DriveFileIdAbcDef",
      updatedAt: ts(),
    })
  );
});

test("Playlists, favourites, playHistory, and append-only playEvents enforce ownership and integrity", async () => {
  await seedSong("song_1", true);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("playlists").doc("pl_1").set({
      userId: ALICE_UID,
      name: "Night Focus",
      coverImageUrl: "",
      songIds: ["song_1"],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertFails(bobDb.collection("playlists").doc("pl_1").get());
  await assertFails(bobDb.collection("playlists").where("userId", "==", ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("favourites").doc(ALICE_UID).set({
      userId: ALICE_UID,
      songIds: ["song_1"],
      updatedAt: ts(),
    })
  );
  await assertFails(bobDb.collection("favourites").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("playEvents").doc("evt_1").set({
      userId: ALICE_UID,
      songId: "song_1",
      playedAt: ts(),
    })
  );
  await assertFails(aliceDb.collection("playEvents").doc("evt_1").update({ songId: "song_2" }));
  await assertFails(aliceDb.collection("playEvents").doc("evt_1").delete());
  await assertFails(
    aliceDb.collection("playEvents").doc("evt_fake").set({
      userId: ALICE_UID,
      songId: "nonexistent_song",
      playedAt: ts(),
    })
  );
});
