const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_other_2";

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

test("Unauthenticated user cannot read or write products", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/products/prod_1`).set({
      userId: ALICE_UID,
      name: "Dunlop Tyre",
      sku: "DN-185",
      category: "TIRE",
      brand: "DUNLOP",
      unit: "পিস",
      sellingPrice: 6500,
      purchaseCost: 5200,
      openingStock: 10,
      currentStock: 10,
      minStock: 3,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, and partially update products; rejects @DocumentId id key and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).set({
      userId: ALICE_UID,
      name: "YOKOHAMA BlueEarth 195/65R15",
      sku: "YK-195-65",
      barcode: "8901234567890",
      category: "TIRE",
      brand: "YOKOHAMA",
      model: "BlueEarth",
      size: "195/65R15",
      unit: "পিস",
      dealerPrice: 7800,
      mrp: 8600,
      sellingPrice: 8300,
      purchaseCost: 7200,
      openingStock: 8,
      currentStock: 8,
      minStock: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List works cleanly
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/products`).get());

  // Cross-user read & write blocked
  await assertFails(bobDb.doc(`users/${ALICE_UID}/products/prod_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/products/prod_1`).update({ currentStock: 99, updatedAt: new Date(Date.now() - 1000) }));

  // Partial update allowed
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).update({
      currentStock: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).update({
      currentStock: 5,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_2`).set({
      id: "prod_2",
      userId: ALICE_UID,
      name: "Bad Product",
      sku: "BAD-1",
      category: "TIRE",
      brand: "DUNLOP",
      unit: "পিস",
      sellingPrice: 5000,
      purchaseCost: 4000,
      openingStock: 1,
      currentStock: 1,
      minStock: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Transactions are immutable against delete and audit logs are strictly append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_1`).set({
      userId: ALICE_UID,
      txType: "SALE",
      invoiceNo: "MTB-S-1001",
      challanNo: "MTB-C-1001",
      dateKey: "2026-12-25",
      epochMillis: Date.now() - 5000,
      partyName: "কাস্টমার রহিম",
      items: [{ productId: "prod_1", name: "YOKOHAMA Tyre", quantity: 2, unitPrice: 8300, unitCost: 7200, lineTotal: 16600 }],
      subtotal: 16600,
      discount: 600,
      totalAmount: 16000,
      paidAmount: 10000,
      dueAmount: 6000,
      cogsAmount: 14400,
      grossProfit: 1600,
      paymentMethod: "CASH",
      status: "PARTIAL",
      createdBy: ALICE_UID,
      createdByName: "MAISHA-ADMIN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Payment update allowed
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_1`).update({
      paidAmount: 16000,
      dueAmount: 0,
      status: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete blocked
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/transactions/tx_1`).delete());

  // Audit log append-only
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/auditLogs/log_1`).set({
      userId: ALICE_UID,
      action: "CREATE_SALE",
      module: "SALES",
      summary: "বিক্রয় ইনভয়েস MTB-S-1001 তৈরি হয়েছে",
      actorName: "MAISHA-ADMIN",
      dateKey: "2026-12-25",
      epochMillis: Date.now() - 2000,
      createdAt: ts,
    })
  );
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/auditLogs/log_1`).update({ summary: "Tampered" }));
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/auditLogs/log_1`).delete());
});
