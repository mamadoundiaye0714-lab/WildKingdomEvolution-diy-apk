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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "AlphaHunter",
    activeSpeciesId: "african_lion",
    activeEcosystemId: "african_savanna",
    lifeStage: "ADULT",
    generation: 1,
    xp: 250,
    dominanceRating: 1200,
    strengthBonus: 5,
    speedBonus: 4,
    enduranceBonus: 3,
    huntingBonus: 6,
    arenaWins: 2,
    battleRoyaleWins: 1,
    clanName: "SunPride",
    createdAt: now,
    updatedAt: now,
  };
}

function validFamilyPayload(uid, now) {
  return {
    userId: uid,
    name: "Nala",
    speciesId: "african_lion",
    role: "PARTNER",
    lifeStage: "ADULT",
    geneticTrait: "Swift Pounce",
    generation: 1,
    skillLevel: 25,
    healthPercent: 100,
    createdAt: now,
    updatedAt: now,
  };
}

function validLeaderboardPayload(uid, now) {
  return {
    userId: uid,
    displayName: "AlphaHunter",
    speciesId: "african_lion",
    clanName: "SunPride",
    dominanceRating: 1200,
    arenaWins: 2,
    battleRoyaleWins: 1,
    generation: 1,
    visibility: "PUBLIC",
    createdAt: now,
    updatedAt: now,
  };
}

function validRoomPayload(uid, now, publicRoom = true) {
  return {
    hostId: uid,
    hostName: "AlphaHunter",
    roomName: "Savanna Alpha Pack",
    mode: "OPEN_WORLD",
    ecosystemId: "african_savanna",
    inviteCode: publicRoom ? "" : "WILD77",
    publicRoom,
    status: "WAITING",
    playerCount: 1,
    maxPlayers: 12,
    memberUids: [uid],
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Unauthenticated access is denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("leaderboard_entries").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("multiplayer_rooms").where("publicRoom", "==", true).get());
});

test("User profile & family subcollection: owner create/read/update succeed; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 400,
      strengthBonus: 8,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & immutable createdAt tampering fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or write Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ xp: 9999, updatedAt: new Date(Date.now() - 500) }));

  // Family subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").doc("fam_1").set(validFamilyPayload(ALICE_UID, now))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family_members").doc("fam_1").update({
      skillLevel: 40,
      lifeStage: "ADULT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("family_members").get()
  );
});

test("Leaderboard entries: public filtered query succeeds, unfiltered fails, cross-user write fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).set(validLeaderboardPayload(ALICE_UID, now))
  );

  // Filtered query matches allow list rule
  await assertSucceeds(
    bobDb.collection("leaderboard_entries").where("visibility", "==", "PUBLIC").get()
  );

  // Unfiltered list query fails
  await assertFails(bobDb.collection("leaderboard_entries").get());

  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(ALICE_UID).set(validLeaderboardPayload(ALICE_UID, now))
  );
});

test("Multiplayer rooms: public list, member join, terminal lock, and private isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("multiplayer_rooms").doc("room_pub_1").set(validRoomPayload(ALICE_UID, now, true))
  );
  await assertSucceeds(
    aliceDb.collection("multiplayer_rooms").doc("room_priv_1").set(validRoomPayload(ALICE_UID, now, false))
  );

  // Bob can list public rooms and join public room
  await assertSucceeds(
    bobDb.collection("multiplayer_rooms").where("publicRoom", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("multiplayer_rooms").doc("room_pub_1").update({
      playerCount: 2,
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read Alice's private room
  await assertFails(bobDb.collection("multiplayer_rooms").doc("room_priv_1").get());

  // Unfiltered rooms query fails
  await assertFails(bobDb.collection("multiplayer_rooms").get());

  // Host finishes room -> terminal state prevents further updates
  await assertSucceeds(
    aliceDb.collection("multiplayer_rooms").doc("room_pub_1").update({
      status: "FINISHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("multiplayer_rooms").doc("room_pub_1").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
