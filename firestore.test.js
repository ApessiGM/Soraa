const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";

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

function samplePlaylist(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Nocna jazda",
    description: "Ulubione elektroniczne brzmienia",
    coverKey: "hero",
    trackCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function sampleTrack(uid, trackId, extra = {}) {
  return {
    userId: uid,
    trackId,
    title: "Midnight Pulse",
    artist: "SynthWave PL",
    genre: "Electronic",
    durationSec: 215,
    artworkUrl: "https://example.com/art.jpg",
    streamUrl: "https://api.audius.co/v1/tracks/abc12/stream",
    allowDownload: true,
    createdAt: new Date(Date.now() - 3000),
    ...extra,
  };
}

test("Unauthenticated users cannot read or write playlists or liked tracks", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("likedTracks").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set(samplePlaylist(ALICE_UID))
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("likedTracks").doc("t1").set(sampleTrack(ALICE_UID, "t1"))
  );
});

test("Owner can create, list, partially update, and delete playlist", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const plRef = alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1");

  // Empty list query must succeed (no existing() check in allow list)
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("playlists").get());

  // Valid create
  await assertSucceeds(plRef.set(samplePlaylist(ALICE_UID)));

  // Reject extra @DocumentId 'id' or unknown ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_bad").set(
      samplePlaylist(ALICE_UID, { id: "pl_bad" })
    )
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_ghost").set(
      samplePlaylist(ALICE_UID, { isAdmin: true })
    )
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_future").set(
      samplePlaylist(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Valid partial update
  await assertSucceeds(
    plRef.update({
      name: "Wieczorne brzmienia",
      trackCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt or userId change
  await assertFails(
    plRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    plRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds
  await assertSucceeds(plRef.delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  const alicePl = alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1");
  await assertSucceeds(alicePl.set(samplePlaylist(ALICE_UID)));
  await assertSucceeds(
    alicePl.collection("tracks").doc("tr_1").set(sampleTrack(ALICE_UID, "tr_1", { playlistId: "pl_1" }))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("likedTracks").doc("tr_1").set(sampleTrack(ALICE_UID, "tr_1"))
  );

  // Bob denied everywhere
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").delete());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").collection("tracks").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("likedTracks").get());
});

test("Playlist track creation enforces parent existence, schema, and owner isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tracksRef = alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_missing").collection("tracks");

  // Parent missing -> denied
  await assertFails(tracksRef.doc("tr_1").set(sampleTrack(ALICE_UID, "tr_1", { playlistId: "pl_missing" })));

  // Create parent playlist
  const plRef = alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_ok");
  await assertSucceeds(plRef.set(samplePlaylist(ALICE_UID)));

  // Empty tracks list succeeds
  await assertSucceeds(plRef.collection("tracks").get());

  // Valid track add
  await assertSucceeds(
    plRef.collection("tracks").doc("tr_1").set(sampleTrack(ALICE_UID, "tr_1", { playlistId: "pl_ok" }))
  );

  // Mismatched trackId fails
  await assertFails(
    plRef.collection("tracks").doc("tr_2").set(sampleTrack(ALICE_UID, "other_id", { playlistId: "pl_ok" }))
  );

  // Mismatched playlistId fails
  await assertFails(
    plRef.collection("tracks").doc("tr_3").set(sampleTrack(ALICE_UID, "tr_3", { playlistId: "pl_other" }))
  );

  // Delete succeeds
  await assertSucceeds(plRef.collection("tracks").doc("tr_1").delete());
});

test("Liked tracks create, list, order, delete and validation bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const likedCol = alice.collection("users").doc(ALICE_UID).collection("likedTracks");

  await assertSucceeds(likedCol.get());
  await assertSucceeds(likedCol.doc("trk99").set(sampleTrack(ALICE_UID, "trk99")));

  // Invalid oversized title rejected
  await assertFails(
    likedCol.doc("trk_big").set(sampleTrack(ALICE_UID, "trk_big", { title: "a".repeat(250) }))
  );

  // Invalid update blocked
  await assertFails(likedCol.doc("trk99").update({ title: "Edited" }));

  // Delete allowed
  await assertSucceeds(likedCol.doc("trk99").delete());
});
