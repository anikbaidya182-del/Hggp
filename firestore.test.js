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
const ADMIN_UID = "admin_uid_789";
const SPOOF_UID = "spoof_uid_999";
const ADMIN_EMAIL = "anikbaidy67@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function validOrderPayload(uid, email = "alice@gmail.com", offsetMs = 1000) {
  const ts = new Date(Date.now() - offsetMs);
  return {
    userId: uid,
    customerEmail: email,
    customerName: "Alice Rahman",
    projectType: "ANDROID_APP",
    appName: "ShopEase Pro",
    features: "Google Sign-In, Cart, bKash Payment, Admin Panel",
    amount: 5000,
    trxId: "BKX982341A",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write orders, settings, services, or admins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(
    unauthDb.collection("orders").doc("order_1").set(validOrderPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("settings").doc("bkash").get());
  await assertFails(unauthDb.collection("settings").doc("site").get());
  await assertFails(unauthDb.collection("services").where("active", "==", true).get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

test("Customer can create valid order, query own orders, and update pending details", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").set(validOrderPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );

  await assertFails(aliceDb.collection("orders").get());

  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      trxId: "BKX999999Z",
      amount: 5500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Security bounds: reject id field, self-approval, shadow fields, future timestamps, and invalid amounts", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true })
    .firestore();

  await assertFails(
    aliceDb.collection("orders").doc("order_bad_id").set({
      ...validOrderPayload(ALICE_UID),
      id: "order_bad_id",
    })
  );

  await assertFails(
    aliceDb.collection("orders").doc("order_pre_approved").set({
      ...validOrderPayload(ALICE_UID),
      status: "APPROVED",
    })
  );

  await assertFails(
    aliceDb.collection("orders").doc("order_spoof_user").set(validOrderPayload(BOB_UID))
  );

  await assertFails(
    aliceDb.collection("orders").doc("order_ghost").set({
      ...validOrderPayload(ALICE_UID),
      isVerified: true,
    })
  );

  await assertFails(
    aliceDb.collection("orders").doc("order_future").set({
      ...validOrderPayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  await assertFails(
    aliceDb.collection("orders").doc("order_zero_amount").set({
      ...validOrderPayload(ALICE_UID),
      amount: 0,
    })
  );
});

test("Cross-user isolation: Bob cannot read, update, or delete Alice's order", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("orders").doc("alice_order").set(validOrderPayload(ALICE_UID));
  });

  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true })
    .firestore();

  await assertFails(bobDb.collection("orders").doc("alice_order").get());
  await assertFails(bobDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(
    bobDb.collection("orders").doc("alice_order").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("orders").doc("alice_order").delete());
});

test("Customer cannot approve own order or modify order after terminal approval", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("orders").doc("order_lock").set(validOrderPayload(ALICE_UID))
  );

  await assertFails(
    aliceDb.collection("orders").doc("order_lock").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(
    adminDb.collection("orders").doc("order_lock").update({
      status: "APPROVED",
      adminNote: "Payment verified via bKash",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertFails(
    aliceDb.collection("orders").doc("order_lock").update({
      amount: 100,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(aliceDb.collection("orders").doc("order_lock").delete());
});

test("Admin verification, site control, service packages, and email spoofing defense", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("orders").doc("order_a").set(validOrderPayload(ALICE_UID));
  });

  // Spoofed email with email_verified = false MUST fail
  const spoofDb = testEnv
    .authenticatedContext(SPOOF_UID, { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertFails(spoofDb.collection("orders").get());
  await assertFails(
    spoofDb.collection("settings").doc("site").set({
      ordersOpen: false,
      updatedBy: SPOOF_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Verified admin succeeds in managing orders, bKash, site config, and service packages
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(adminDb.collection("orders").orderBy("createdAt", "desc").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("order_a").update({
      status: "REJECTED",
      adminNote: "Invalid TrxID",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertSucceeds(
    adminDb.collection("settings").doc("bkash").set({
      bkashNumber: "01700000000",
      accountType: "PERSONAL",
      instructions: "Send Money করে নিচে TrxID দিন",
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertSucceeds(
    adminDb.collection("settings").doc("site").set({
      ordersOpen: true,
      announcement: "২৪ ঘণ্টার মধ্যে প্রজেক্ট শুরু হবে",
      supportContact: "01700000000",
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  const pkgTs = new Date(Date.now() - 1000);
  await assertSucceeds(
    adminDb.collection("services").doc("pkg_1").set({
      title: "ই-কমার্স অ্যাপ",
      projectType: "ANDROID_APP",
      description: "লগইন, কার্ট, বিকাশ পেমেন্ট ও অ্যাডমিন প্যানেল",
      price: 8000,
      active: true,
      updatedBy: ADMIN_UID,
      createdAt: pkgTs,
      updatedAt: pkgTs,
    })
  );
  await assertSucceeds(
    adminDb.collection("services").doc("pkg_hidden").set({
      title: "ড্রাফট প্যাকেজ",
      projectType: "WEBSITE",
      description: "Internal draft",
      price: 5000,
      active: false,
      updatedBy: ADMIN_UID,
      createdAt: pkgTs,
      updatedAt: pkgTs,
    })
  );

  // Customer can read site config & active services, but cannot read hidden services or mutate anything
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true })
    .firestore();
  await assertSucceeds(aliceDb.collection("settings").doc("bkash").get());
  await assertSucceeds(aliceDb.collection("settings").doc("site").get());
  await assertSucceeds(aliceDb.collection("services").where("active", "==", true).get());
  await assertFails(aliceDb.collection("services").get());
  await assertFails(aliceDb.collection("services").doc("pkg_hidden").get());
  await assertFails(
    aliceDb.collection("settings").doc("site").update({
      ordersOpen: false,
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 50),
    })
  );
  await assertFails(
    aliceDb.collection("services").doc("pkg_1").update({
      price: 1,
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 50),
    })
  );
});
