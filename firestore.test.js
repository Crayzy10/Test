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

function validCharacterPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Lam Ngọc Kiếm Tôn",
    cultivatorClass: "KIEM_TU",
    gender: "NAM",
    currentMap: "TIEN_GIA",
    level: 1,
    exp: 0,
    expToNext: 100,
    linhThach: 50,
    sucManh: 0,
    khiVan: 0,
    hpUpgrades: 0,
    kiUpgrades: 0,
    atkUpgrades: 0,
    defUpgrades: 0,
    critUpgrades: 0,
    baseMaxHp: 500,
    baseMaxKi: 500,
    baseAtk: 20,
    baseCritPercent: 1,
    baseDef: 10,
    currentHp: 500,
    currentKi: 500,
    posX: 380,
    posY: 0,
    questStage: "NOT_ACCEPTED_1",
    boarsKilled: 0,
    houndsKilled: 0,
    bossKilled: 0,
    questMinimized: false,
    soundEnabled: true,
    musicEnabled: true,
    equippedItems: {
      VU_KHI: {
        id: "starter_sword",
        name: "Thanh Vân Mộc Kiếm",
        description: "Thanh kiếm nhập môn",
        slot: "VU_KHI",
        consumable: false,
        healHp: 0,
        healKi: 0,
        bonusHp: 0,
        bonusKi: 0,
        bonusAtk: 0,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 0,
        quantity: 1,
      },
    },
    bagItems: [
      {
        id: "potion_small",
        name: "Hồi Huyết Đan",
        description: "Khôi phục 150 Máu và 100 Linh Khí.",
        consumable: true,
        healHp: 150,
        healKi: 100,
        bonusHp: 0,
        bonusKi: 0,
        bonusAtk: 0,
        bonusCrit: 0,
        bonusDef: 0,
        bonusSmKvPercent: 0,
        quantity: 3,
      },
    ],
    skills: [
      {
        id: "k1",
        locked: false,
        level: 1,
        damagePercent: 140,
        masteryPercent: 0,
        unlockHint: "Chém kiếm khí xanh lá 140% Sức Đánh · Hồi 10s",
      },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user cannot read or write character save", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("characters").doc("main").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("characters").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("characters")
      .doc("main")
      .set(validCharacterPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, read, list, and update progress while class remains locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charRef = aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("main");

  await assertSucceeds(charRef.set(validCharacterPayload(ALICE_UID)));
  await assertSucceeds(charRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("characters").get());

  // Valid progress save update (without changing cultivatorClass, userId, or createdAt)
  await assertSucceeds(
    charRef.update({
      currentMap: "NUI_PHONG_CHAU",
      level: 3,
      exp: 45,
      sucManh: 1250,
      khiVan: 890,
      questStage: "KILL_HOUNDS_2",
      houndsKilled: 2,
      posX: 720.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner cannot change cultivatorClass after character creation and cannot delete character", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charRef = aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("main");

  await assertSucceeds(charRef.set(validCharacterPayload(ALICE_UID, { cultivatorClass: "KIEM_TU" })));

  // Attempting to switch class from KIEM_TU to MA_TU must fail
  await assertFails(
    charRef.update({
      cultivatorClass: "MA_TU",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Attempting to delete character to re-roll class must fail
  await assertFails(charRef.delete());
});

test("Cross-user read, list, create, and update are denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("characters")
      .doc("main")
      .set(validCharacterPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCharRef = aliceDb.collection("users").doc(BOB_UID).collection("characters").doc("main");

  await assertFails(bobCharRef.get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("characters").get());
  await assertFails(
    bobCharRef.update({
      sucManh: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("characters")
      .doc("hijack")
      .set(validCharacterPayload(ALICE_UID))
  );
});

test("Validation rejects ghost fields, invalid class, empty name, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const chars = aliceDb.collection("users").doc(ALICE_UID).collection("characters");

  // Ghost field
  await assertFails(
    chars.doc("bad1").set(validCharacterPayload(ALICE_UID, { isAdmin: true }))
  );

  // Invalid class
  await assertFails(
    chars.doc("bad2").set(validCharacterPayload(ALICE_UID, { cultivatorClass: "PHAP_SU" }))
  );

  // Empty name
  await assertFails(
    chars.doc("bad3").set(validCharacterPayload(ALICE_UID, { name: "" }))
  );

  // Future timestamp
  await assertFails(
    chars.doc("bad4").set(
      validCharacterPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 120000),
        updatedAt: new Date(Date.now() + 120000),
      })
    )
  );
});
