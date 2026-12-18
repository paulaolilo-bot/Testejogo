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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Vex Hunter",
    gold: 250,
    shards: 10,
    selectedHeroId: "vex",
    selectedWeaponId: "jade_axe",
    selectedBiomeId: 1,
    highestUnlockedBiome: 1,
    hpLevel: 0,
    damageLevel: 0,
    armorLevel: 0,
    speedLevel: 0,
    critLevel: 0,
    magnetLevel: 0,
    unlockedHeroes: ["vex"],
    unlockedWeapons: ["jade_axe"],
    unlockedRelics: [],
    claimedAchievements: [],
    totalKills: 0,
    totalRuns: 0,
    bestWave: 0,
    soundEnabled: true,
    hapticsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRun(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    biomeId: 1,
    heroId: "vex",
    weaponId: "jade_axe",
    wavesCleared: 5,
    bossDefeated: true,
    victory: true,
    levelReached: 11,
    kills: 142,
    goldEarned: 320,
    shardsEarned: 15,
    durationSeconds: 245,
    evolvedSkills: ["jade_vortex"],
    createdAt: ts,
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

test("Unauthenticated user cannot read or write profiles or runs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_1").set(validRun(ALICE_UID))
  );
});

test("Owner can create, read, and partially update own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Progression update
  await assertSucceeds(
    profileRef.update({
      gold: 500,
      shards: 25,
      hpLevel: 2,
      highestUnlockedBiome: 2,
      selectedBiomeId: 2,
      totalKills: 142,
      totalRuns: 1,
      bestWave: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Settings update
  await assertSucceeds(
    profileRef.update({
      soundEnabled: false,
      hapticsEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access to profile and runs is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("runs").doc("run_1").set(validRun(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ gold: 9999, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("runs").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("runs").doc("run_1").get());
  await assertFails(aliceDb.collection("users").get());
});

test("Rejects ghost fields, immutable field tampering, future timestamps, and invalid biome bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Ghost field / @DocumentId id key rejected
  await assertFails(profileRef.set({ ...validProfile(ALICE_UID), id: ALICE_UID }));
  await assertFails(profileRef.set({ ...validProfile(ALICE_UID), isAdmin: true }));

  // Future timestamp rejected
  await assertFails(profileRef.set(validProfile(ALICE_UID, new Date(Date.now() + 60000))));

  // Selecting locked biome rejected
  await assertFails(
    profileRef.set({ ...validProfile(ALICE_UID), selectedBiomeId: 4, highestUnlockedBiome: 1 })
  );

  // Valid create then attempt immutable createdAt change
  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create and list immutable run records; updates to runs are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const runsCol = aliceDb.collection("users").doc(ALICE_UID).collection("runs");

  // List empty subcollection succeeds (mirrors observeRecentRuns query)
  await assertSucceeds(runsCol.orderBy("createdAt", "desc").limit(20).get());

  // Create valid run
  await assertSucceeds(runsCol.doc("run_001").set(validRun(ALICE_UID)));

  // List populated subcollection succeeds
  await assertSucceeds(runsCol.orderBy("createdAt", "desc").limit(20).get());

  // Terminal locking: updating a run record fails
  await assertFails(runsCol.doc("run_001").update({ goldEarned: 99999 }));

  // Forged userId fails
  await assertFails(runsCol.doc("run_002").set(validRun(BOB_UID)));
});
