const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_123";
const BOB = "bob_456";
const CHARLIE = "charlie_789";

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

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users cannot read or write profiles, leaderboard, or matches", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("leaderboard").limit(20).get());
  await assertFails(unauth.collection("matches").where("playerUids", "array-contains", ALICE).get());
});

test("User profile create, partial update, cross-user denial, and ELO anti-tamper", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t0 = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      username: "AliceTR",
      usernameLower: "alicetr",
      avatarId: "avatar_walnut_pawn",
      elo: 1200,
      wins: 0,
      losses: 0,
      streak: 0,
      weeklyDelta: 0,
      league: "Gümüş",
      achievements: [],
      boardThemeId: "WALNUT_IVORY",
      uiThemeMode: "LIGHT",
      pawnStyleId: "CLASSIC_TURNED",
      wallStyleId: "WALNUT_BRASS",
      soundEnabled: true,
      publicProfileVisible: true,
      allowFriendInvites: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Bob cannot read Alice's private user doc
  await assertFails(bobDb.collection("users").doc(ALICE).get());

  // Valid ELO delta after one ranked win
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      elo: 1216,
      wins: 1,
      streak: 1,
      weeklyDelta: 16,
      updatedAt: pastDate(1000),
    })
  );

  // Tampered huge ELO jump rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      elo: 2500,
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      bio: "Hack",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Leaderboard enforces query limit <= 50 and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t0 = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE).set({
      userId: ALICE,
      username: "AliceTR",
      avatarId: "avatar_walnut_pawn",
      elo: 1200,
      weeklyDelta: 0,
      wins: 0,
      losses: 0,
      streak: 0,
      league: "Gümüş",
      updatedAt: t0,
    })
  );

  await assertSucceeds(bobDb.collection("leaderboard").orderBy("elo", "desc").limit(25).get());
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE).update({ elo: 1210, updatedAt: pastDate(500) }));
});

test("Online match enforces participant isolation, turn order, monotonic moveNumber, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const t0 = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").set({
      playerUids: [ALICE, BOB],
      playerNames: ["AliceTR", "BobTR"],
      playerElos: [1200, 1200],
      playerCount: 2,
      ranked: true,
      allowUndo: false,
      turnTimeSec: 60,
      status: "active",
      currentTurnIndex: 0,
      moveNumber: 0,
      moves: [],
      resignedUids: [],
      undoStatus: "none",
      lastHeartbeatMs: { [ALICE]: Date.now() },
      eloProcessed: false,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Outsider cannot read or list
  await assertFails(charlieDb.collection("matches").doc("match_1").get());
  await assertFails(aliceDb.collection("matches").get());
  await assertSucceeds(bobDb.collection("matches").where("playerUids", "array-contains", BOB).get());

  // Wrong player (Bob) cannot play turn 0
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      moves: ["M:e8"],
      moveNumber: 1,
      currentTurnIndex: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Alice plays move 1
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").update({
      moves: ["M:e2"],
      moveNumber: 1,
      currentTurnIndex: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Duplicate moveNumber rejected
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      moves: ["M:e2"],
      moveNumber: 1,
      currentTurnIndex: 0,
      updatedAt: pastDate(500),
    })
  );

  // Ranked undo attempt rejected
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      undoStatus: "pending",
      undoRequesterUid: BOB,
      updatedAt: pastDate(500),
    })
  );

  // Bob wins / finishes match, then subsequent move rejected (terminal lock)
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      moves: ["M:e2", "M:e8"],
      moveNumber: 2,
      currentTurnIndex: 0,
      status: "finished",
      winnerUid: BOB,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("matches").doc("match_1").update({
      moves: ["M:e2", "M:e8", "M:e3"],
      moveNumber: 3,
      currentTurnIndex: 1,
      updatedAt: pastDate(100),
    })
  );
});

test("Private rooms enforce valid room codes, host permissions, and member queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t0 = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("AB12CD").set({
      roomCode: "AB12CD",
      hostUid: ALICE,
      playerCount: 2,
      ranked: false,
      allowUndo: true,
      turnTimeSec: 60,
      status: "waiting",
      memberUids: [ALICE],
      memberNames: { [ALICE]: "AliceTR" },
      memberReady: { [ALICE]: true },
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Bad code fails
  await assertFails(
    aliceDb.collection("rooms").doc("bad").set({
      roomCode: "bad",
      hostUid: ALICE,
      playerCount: 2,
      ranked: false,
      allowUndo: true,
      turnTimeSec: 60,
      status: "waiting",
      memberUids: [ALICE],
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Bob joins with valid code
  await assertSucceeds(
    bobDb.collection("rooms").doc("AB12CD").update({
      memberUids: [ALICE, BOB],
      memberNames: { [ALICE]: "AliceTR", [BOB]: "BobTR" },
      memberReady: { [ALICE]: true, [BOB]: false },
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot alter host settings
  await assertFails(
    bobDb.collection("rooms").doc("AB12CD").update({
      turnTimeSec: 15,
      updatedAt: pastDate(300),
    })
  );
});
