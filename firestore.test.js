const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_bangi_123";
const BOB_UID = "bob_other_456";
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

test("Unauthenticated users cannot read or write any BattOps collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/branches`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/riderProfiles`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/jobs`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/branches/bangi`).set({
      userId: ALICE_UID,
      branchName: "BANGI",
      reportDate: "2026-12-18",
      reportMonthLabel: "DECEMBER 2026",
      batteriesSold: 0,
      warrantyCount: 0,
      freeWarrantyCount: 0,
      jumpstartCount: 0,
      troubleshootCount: 0,
      chargingCount: 0,
      secondHandCount: 0,
      totalBatterySalesNote: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's branches and riders", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}/branches/bangi`).set({
      userId: ALICE_UID,
      branchName: "BANGI",
      reportDate: "2026-12-18",
      reportMonthLabel: "DECEMBER 2026",
      batteriesSold: 10,
      warrantyCount: 0,
      freeWarrantyCount: 0,
      jumpstartCount: 0,
      troubleshootCount: 0,
      chargingCount: 0,
      secondHandCount: 0,
      totalBatterySalesNote: 10,
      createdAt: past,
      updatedAt: past,
    });
    await ctx.firestore().doc(`users/${ALICE_UID}/riderProfiles/rider_li`).set({
      userId: ALICE_UID,
      branchId: "bangi",
      name: "LI",
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/branches`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/riderProfiles`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/branches/bangi`).delete());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/riderProfiles/rider_li`).update({
      name: "HIJACK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage multiple branches, rider profiles, optional stock prices, and synced jobs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Create two branches
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/branches/bangi`).set({
      userId: ALICE_UID,
      branchName: "BANGI",
      reportDate: "2026-12-18",
      reportMonthLabel: "DECEMBER 2026",
      batteriesSold: 109,
      warrantyCount: 4,
      freeWarrantyCount: 4,
      jumpstartCount: 1,
      troubleshootCount: 7,
      chargingCount: 0,
      secondHandCount: 1,
      totalBatterySalesNote: 110,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/branches/kajang`).set({
      userId: ALICE_UID,
      branchName: "KAJANG",
      reportDate: "2026-12-18",
      reportMonthLabel: "DECEMBER 2026",
      batteriesSold: 0,
      warrantyCount: 0,
      freeWarrantyCount: 0,
      jumpstartCount: 0,
      troubleshootCount: 0,
      chargingCount: 0,
      secondHandCount: 0,
      totalBatterySalesNote: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Rider profile CRUD
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/riderProfiles/prof_li`).set({
      userId: ALICE_UID,
      branchId: "bangi",
      name: "LI",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/riderProfiles/prof_li`).update({
      name: "ALI",
      updatedAt: updated,
    })
  );

  // Stock item WITHOUT unitPriceRm (left empty for manual entry)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/stockItems/stk_1`).set({
      userId: ALICE_UID,
      branchId: "bangi",
      groupName: "NS40ZL",
      groupOrder: 1,
      variantName: "AMARON GO",
      quantity: 2,
      warrantyQty: 0,
      displayDetail: "",
      lowStockThreshold: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Stock item WITH optional unitPriceRm
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/stockItems/stk_2`).set({
      userId: ALICE_UID,
      branchId: "bangi",
      groupName: "NS60L",
      groupOrder: 2,
      variantName: "CENTURY MAX",
      quantity: 5,
      warrantyQty: 1,
      unitPriceRm: 255.5,
      lowStockThreshold: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Negative unitPriceRm must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/stockItems/stk_2`).update({
      unitPriceRm: -5,
      updatedAt: updated,
    })
  );

  // Synced job with branchId, riderProfileId, stockItemId
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/jobs/job_1`).set({
      userId: ALICE_UID,
      branchId: "bangi",
      date: "2026-12-18",
      batterySize: "NS40ZL",
      brandModel: "AMARON GO",
      jobType: "BATTERY",
      quantity: 1,
      riderName: "ALI",
      riderProfileId: "prof_li",
      stockItemId: "stk_1",
      amountRm: 240,
      discountRm: 20,
      extraRm: 15,
      otherExtraRm: 10,
      customerPlate: "VAB 1234",
      customerName: "Ahmad Faiz",
      customerPhone: "012-3456789",
      note: "Synced sale with RM 20 trade-in discount",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Negative discountRm, extraRm, or over-length customerPlate must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/jobs/job_1`).update({
      discountRm: -10,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/jobs/job_1`).update({
      extraRm: -5,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/jobs/job_1`).update({
      customerPlate: "X".repeat(35),
      updatedAt: updated,
    })
  );

  // Immutable movement log creation succeeds, update fails
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/stockMovements/mov_1`).set({
      userId: ALICE_UID,
      branchId: "bangi",
      stockItemId: "stk_1",
      groupName: "NS40ZL",
      variantName: "AMARON GO",
      movementType: "STOCK_OUT",
      quantityDelta: -1,
      referenceNo: "JOB",
      note: "Battery sale by ALI",
      date: "2026-12-18",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/stockMovements/mov_1`).update({
      quantityDelta: 1,
      updatedAt: updated,
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/riderProfiles/prof_li`).delete());
});
