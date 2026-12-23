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

function validProfile(uid, ts) {
  return {
    userId: uid,
    businessName: "Apex Mobile Detailing",
    ownerName: "Alice Rivera",
    specialty: "Auto Detailing",
    paymentHandle: "Venmo: @apexdetail",
    defaultTaxPercent: 8.25,
    defaultHourlyRate: 95,
    phone: "555-0142",
    email: "alice@example.com",
    proPreviewEnabled: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDoc(uid, ts, overrides = {}) {
  return {
    userId: uid,
    docNumber: "QB-1001",
    docType: "QUOTE",
    status: "SENT",
    clientName: "Jordan Patel",
    clientEmail: "jordan@example.com",
    clientPhone: "555-0199",
    serviceTitle: "Full Interior Detail",
    lineItems: [
      { description: "Steam clean & extraction", quantity: 1, unitPrice: 180 },
      { description: "Leather conditioning", quantity: 1, unitPrice: 65 },
    ],
    subtotal: 245,
    taxPercent: 8.0,
    taxAmount: 19.6,
    discountAmount: 0,
    total: 264.6,
    estimatedCost: 28,
    depositPercent: 30,
    dueDays: 7,
    notes: "Thank you for supporting a local pro!",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validLead(uid, ts, overrides = {}) {
  return {
    userId: uid,
    clientName: "Morgan Lee",
    contactInfo: "555-0177",
    jobSummary: "Pressure wash 2-car driveway & walkway",
    estimatedValue: 220,
    stage: "NEW",
    followUpNote: "Call Friday morning",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTemplate(uid, ts, overrides = {}) {
  return {
    userId: uid,
    title: "Express Yard Cleanup",
    category: "Lawn & Outdoor",
    description: "Leaf blow, edge, and haul away up to 6 bags.",
    basePrice: 175,
    materialCost: 15,
    estimatedHours: 2.5,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any QuickBill collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(db.collection(`users/${ALICE_UID}/profile`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/documents`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/leads`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/templates`).get());

  await assertFails(
    db.doc(`users/${ALICE_UID}/profile/settings`).set(validProfile(ALICE_UID, ts))
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/documents/doc_1`).set(validDoc(ALICE_UID, ts))
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/leads/lead_1`).set(validLead(ALICE_UID, ts))
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/templates/tpl_1`).set(validTemplate(ALICE_UID, ts))
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/profile/settings`).set(validProfile(ALICE_UID, ts));
    await db.doc(`users/${ALICE_UID}/documents/doc_1`).set(validDoc(ALICE_UID, ts));
    await db.doc(`users/${ALICE_UID}/leads/lead_1`).set(validLead(ALICE_UID, ts));
    await db.doc(`users/${ALICE_UID}/templates/tpl_1`).set(validTemplate(ALICE_UID, ts));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/profile/settings`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/documents`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/documents/doc_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/documents/doc_1`).delete());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/leads`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/templates`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/documents/doc_2`).set(validDoc(BOB_UID, ts))
  );
});

test("Owner can manage profile, enforces schema bounds and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).set(validProfile(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/profile/settings`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      businessName: "Apex Pro Detailing",
      proPreviewEnabled: true,
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );
  // Reject createdAt mutation
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings2`).set(
      validProfile(ALICE_UID, new Date(Date.now() + 60000))
    )
  );
});

test("Quotes and Invoices: lifecycle, empty list, @DocumentId exclusion, and PAID lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Empty subcollection list must succeed
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/documents`).get());

  // Valid create (no `id` field)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/documents/doc_1`).set(validDoc(ALICE_UID, created))
  );

  // Reject storing `id` field inside document body
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/documents/doc_bad_id`)
      .set(validDoc(ALICE_UID, created, { id: "doc_bad_id" }))
  );

  // Convert QUOTE -> INVOICE and mark SENT
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      docType: "INVOICE",
      status: "SENT",
      updatedAt: updated,
    })
  );

  // Full edit while unpaid
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      total: 299.0,
      notes: "Includes tire shine bonus",
      updatedAt: updated,
    })
  );

  // Mark terminal PAID status
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      status: "PAID",
      updatedAt: updated,
    })
  );

  // Terminal PAID lock: further edits MUST fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      total: 1.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/documents/doc_1`).update({
      status: "DRAFT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Owner can still delete if needed
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/documents/doc_1`).delete());
});

test("Client Leads and Service Templates: CRUD and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Empty lists succeed
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/leads`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/templates`).get());

  // Leads CRUD
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/leads/lead_1`).set(validLead(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/leads/lead_1`).update({
      stage: "QUOTED",
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/leads/lead_1`).update({
      stage: "INVALID_STAGE",
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/leads/lead_1`).delete());

  // Templates CRUD
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/templates/tpl_1`).set(validTemplate(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/templates/tpl_1`).update({
      basePrice: 195,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/templates/tpl_bad`)
      .set(validTemplate(ALICE_UID, created, { basePrice: -5 }))
  );
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/templates/tpl_1`).delete());
});

test("Job Expenses: owner CRUD, tax fields, cross-user block, and amount bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const validExpense = (overrides = {}) => ({
    userId: ALICE_UID,
    title: "2x4 framing lumber & screws",
    vendor: "Home Depot",
    category: "MATERIALS",
    amount: 84.5,
    jobRef: "QB-1001",
    deductible: true,
    notes: "Receipt #88412",
    createdAt: created,
    updatedAt: created,
    ...overrides,
  });

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).set(validExpense())
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/expenses/exp_1`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).update({
      amount: 92.25,
      updatedAt: updated,
    })
  );
  // Reject non-positive amount or invalid category
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_bad_amt`).set(validExpense({ amount: 0 }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_bad_cat`).set(validExpense({ category: "CRYPTO" }))
  );
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).delete());
});

test("Mileage Log: owner CRUD, bounds, purpose enum, and cross-user block", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const validTrip = (overrides = {}) => ({
    userId: ALICE_UID,
    description: "Home Depot supply run to Oak St bath reno",
    purpose: "SUPPLY_RUN",
    miles: 18.4,
    ratePerMile: 0.7,
    jobRef: "QB-1001",
    notes: "Picked up vanity and P-trap",
    createdAt: created,
    updatedAt: created,
    ...overrides,
  });

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/mileage`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/mileage`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/mileage/trip_1`).set(validTrip())
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/mileage/trip_1`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/mileage/trip_1`).update({
      miles: 24.0,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mileage/trip_bad_miles`).set(validTrip({ miles: 0 }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/mileage/trip_bad_purpose`).set(validTrip({ purpose: "VACATION" }))
  );
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/mileage/trip_1`).delete());
});
