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

test("Unauthenticated and anonymous users cannot read songs or users", async () => {
  await seedSong("song_pub", true);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("songs").where("isPublished", "==", true).limit(100).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());

  const anonDb = testEnv
    .authenticatedContext("anon_clone_1", { firebase: { sign_in_provider: "anonymous" } })
    .firestore();
  await assertFails(anonDb.collection("songs").where("isPublished", "==", true).limit(100).get());
  await assertFails(anonDb.collection("songs").doc("song_pub").get());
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

test("Listeners can read bounded published songs, cannot dump unbounded collections, cannot read drafts or private songSources", async () => {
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
  await assertSucceeds(aliceDb.collection("songs").where("isPublished", "==", true).limit(100).get());
  await assertFails(aliceDb.collection("songs").where("isPublished", "==", true).get()); // unbounded dump denied
  await assertFails(aliceDb.collection("songs").where("isPublished", "==", true).limit(250).get()); // over cap denied
  await assertFails(aliceDb.collection("songs").limit(100).get()); // unfiltered list denied
  await assertFails(aliceDb.collection("songs").doc("song_draft").get());
  await assertFails(aliceDb.collection("songSources").doc("song_pub").get());
  await assertFails(aliceDb.collection("songs").doc("song_pub").update({ playCount: 9999 }));
});

test("Admin via custom claim, /admins registry, or creator email can manage songs and validates URLs & Drive IDs", async () => {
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

  // Unsafe URL rejected
  await assertFails(
    adminDb.collection("songs").doc("song_bad_url").set({
      title: "Bad URL",
      artistId: "artist_1",
      artistName: "Composer",
      genre: "Electronic",
      coverImageUrl: "javascript:alert(1)",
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

  // Invalid short/malformed Drive ID rejected
  await assertFails(
    adminDb.collection("songSources").doc("song_new").set({
      songId: "song_new",
      driveFileId: "bad id!",
      updatedAt: ts(),
    })
  );
});

test("Playlists (create, rename, batch add songs), favourites, playHistory, and append-only playEvents enforce ownership and integrity", async () => {
  await seedSong("song_1", true);
  await seedSong("song_2", true);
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

  // Rename & batch add songs succeed for owner
  await assertSucceeds(
    aliceDb.collection("playlists").doc("pl_1").update({
      name: "Late Night Vibes",
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("playlists").doc("pl_1").update({
      songIds: ["song_1", "song_2"],
      updatedAt: ts(),
    })
  );

  // Unsafe cover URL rejected on playlist update
  await assertFails(
    aliceDb.collection("playlists").doc("pl_1").update({
      coverImageUrl: "javascript:evil()",
      updatedAt: ts(),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("playlists").doc("pl_1").get());
  await assertFails(bobDb.collection("playlists").doc("pl_1").update({ name: "Hijacked", updatedAt: ts() }));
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
      durationMs: 30000,
      dayKey: "2026-11-22",
      songTitle: "Midnight Resonance",
      artistName: "Composer",
      userDisplayName: "Alice",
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

test("ListeningStats enforces per-user ownership for writes while allowing admin analytics reads", async () => {
  await seedAdmin();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  const validStats = {
    userId: ALICE_UID,
    displayName: "Alice",
    currentStreak: 4,
    longestStreak: 7,
    lastActiveDate: "2026-11-22",
    totalListenMs: 4200000,
    todayListenMs: 900000,
    todayDate: "2026-11-22",
    totalSongsPlayed: 28,
    activeDays: ["2026-11-19", "2026-11-20", "2026-11-21", "2026-11-22"],
    unlockedBadges: ["first_note", "streak_3", "listen_60m"],
    updatedAt: ts(),
  };

  await assertSucceeds(aliceDb.collection("listeningStats").doc(ALICE_UID).set(validStats));
  await assertSucceeds(aliceDb.collection("listeningStats").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("listeningStats").get());

  // Cross-user read & spoofed write blocked
  await assertFails(bobDb.collection("listeningStats").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("listeningStats").doc(ALICE_UID).update({ currentStreak: 999, updatedAt: ts() }));
  await assertFails(bobDb.collection("listeningStats").get());

  // Negative/tampered metrics rejected
  await assertFails(
    aliceDb.collection("listeningStats").doc(ALICE_UID).update({
      currentStreak: -5,
      updatedAt: ts(),
    })
  );
});

test("AppReleaseConfig allows admin writes with optional screenshotUrl, blocks unsafe URLs and listener writes", async () => {
  await seedAdmin();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  await assertSucceeds(
    adminDb.collection("appConfig").doc("release").set({
      latestVersionCode: 9,
      latestVersionName: "1.6.2",
      downloadUrl: "https://github.com/org/repo/releases/download/v1.6.2/resonance-release.apk",
      screenshotUrl: "https://lh3.googleusercontent.com/d/1AbCdEfGhIjKlMnOpQrStUv=w1000",
      releaseNotes: "Version & screenshot preview support",
      isMandatory: false,
      isActive: true,
      updatedAt: ts(),
    })
  );

  // Signed-in listeners can read release metadata, but cannot modify or list appConfig
  await assertSucceeds(aliceDb.collection("appConfig").doc("release").get());
  await assertFails(aliceDb.collection("appConfig").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("release").update({
      isActive: false,
      updatedAt: ts(),
    })
  );

  // Unsafe screenshot URL rejected
  await assertFails(
    adminDb.collection("appConfig").doc("release").set({
      latestVersionCode: 10,
      latestVersionName: "1.6.3",
      downloadUrl: "https://example.com/resonance-release.apk",
      screenshotUrl: "javascript:alert(1)",
      releaseNotes: "Bad screenshot",
      isMandatory: false,
      isActive: true,
      updatedAt: ts(),
    })
  );
});

test("Server-side admin check on /admins/{uid} allows admin self-get and blocks listeners, cross-reads, lists, and writes", async () => {
  await seedAdmin();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@example.com", email_verified: true }).firestore();
  const claimAdminDb = testEnv.authenticatedContext("claim_admin_1", { admin: true }).firestore();

  // Verified admins can check their own UID (even if no doc exists for claim-based admin)
  await assertSucceeds(adminDb.collection("admins").doc(ADMIN_UID).get());
  await assertSucceeds(claimAdminDb.collection("admins").doc("claim_admin_1").get());

  // Cross-admin reads, list queries, and all client writes are blocked
  await assertFails(adminDb.collection("admins").doc("claim_admin_1").get());
  await assertFails(adminDb.collection("admins").get());
  await assertFails(adminDb.collection("admins").doc(ADMIN_UID).set({ enabled: true }));

  // Regular listeners are denied even on their own UID
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ enabled: true }));
});


