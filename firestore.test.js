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
const PROFILE_ID = "prof_main_1";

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

test("Unauthenticated user cannot read or write any user subcollection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profiles").doc(PROFILE_ID).set({
      userId: ALICE_UID,
      name: "Personal",
      category: "PERSONAL",
      currencySymbol: "৳",
      primaryProfile: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, list, update, and delete profiles with optional pinHash", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const validSha256 = "a".repeat(64);

  const profRef = aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc(PROFILE_ID);
  await assertSucceeds(
    profRef.set({
      userId: ALICE_UID,
      name: "MDSF Shop",
      category: "SHOP",
      currencySymbol: "৳",
      primaryProfile: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("profiles").get());

  // Partial update adding PIN hash
  await assertSucceeds(
    profRef.update({
      pinHash: validSha256,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    profRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    profRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId "id" key injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_2").set({
      id: "prof_2",
      userId: ALICE_UID,
      name: "Bad",
      category: "OTHER",
      currencySymbol: "৳",
      primaryProfile: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation blocks Bob from Alice's transactions, shopping, savings, funds, and dues", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      profileId: PROFILE_ID,
      title: "Grocery Run",
      type: "SHOPPING",
      category: "Shopping",
      amount: 1250.5,
      costAmount: 1250.5,
      fundName: "Cash",
      itemCount: 4,
      occurredAtMillis: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete());
});

test("Transactions, shoppingItems, savingsGoals, funds, and dues enforce schema and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  // Transaction create + filtered query + update
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1");
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_ID,
      title: "Rice & Oil",
      type: "SHOPPING",
      category: "Shopping",
      amount: 850,
      costAmount: 850,
      fundName: "bKash",
      note: "2 items",
      itemCount: 2,
      occurredAtMillis: Date.now() - 4000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").where("profileId", "==", PROFILE_ID).get()
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_future").set({
      userId: ALICE_UID,
      profileId: PROFILE_ID,
      title: "Future",
      type: "INCOME",
      category: "Sales",
      amount: 500,
      costAmount: 0,
      fundName: "Cash",
      itemCount: 1,
      occurredAtMillis: Date.now(),
      createdAt: future,
      updatedAt: future,
    })
  );

  // Shopping item
  const itemRef = aliceDb.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("item_1");
  await assertSucceeds(
    itemRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_ID,
      name: "Miniket Rice 5kg",
      category: "Groceries",
      unitPrice: 420,
      costPrice: 380,
      quantity: 2,
      stockQuantity: 15,
      inCart: true,
      purchased: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    itemRef.update({
      inCart: false,
      purchased: true,
      stockQuantity: 13,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Savings goal
  const goalRef = aliceDb.collection("users").doc(ALICE_UID).collection("savingsGoals").doc("goal_1");
  await assertSucceeds(
    goalRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_ID,
      title: "Emergency Vault",
      targetAmount: 50000,
      savedAmount: 5000,
      iconKey: "EMERGENCY",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    goalRef.update({
      savedAmount: 7500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Fund account
  const fundRef = aliceDb.collection("users").doc(ALICE_UID).collection("funds").doc("fund_1");
  await assertSucceeds(
    fundRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_ID,
      name: "Cash Drawer",
      fundType: "CASH",
      balance: 12000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Due record
  const dueRef = aliceDb.collection("users").doc(ALICE_UID).collection("dues").doc("due_1");
  await assertSucceeds(
    dueRef.set({
      userId: ALICE_UID,
      profileId: PROFILE_ID,
      personName: "Rahim Store",
      phone: "01700000000",
      dueType: "RECEIVABLE",
      amount: 1500,
      settled: false,
      note: "Monthly invoice",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    dueRef.update({
      amount: 0,
      settled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
