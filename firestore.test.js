const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const MERCHANT_UID = "merchant_uid_1";
const CUSTOMER_UID = "customer_uid_2";
const ATTACKER_UID = "attacker_uid_3";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("stores").where("active", "==", true).get());
  await assertFails(unauthDb.collection("memberships").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(MERCHANT_UID).set({
      userId: MERCHANT_UID,
      displayName: "Anon",
      preferredRole: "merchant",
      preferredLanguage: "ar",
      marketingOptIn: true,
      locationOptIn: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile isolation and strict schema enforcement", async () => {
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const attackerDb = testEnv.authenticatedContext(ATTACKER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    merchantDb.collection("users").doc(MERCHANT_UID).set({
      userId: MERCHANT_UID,
      displayName: "أحمد صاحب ركنة كافيه",
      preferredRole: "merchant",
      preferredLanguage: "ar",
      marketingOptIn: true,
      locationOptIn: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attacker cannot read or write merchant profile
  await assertFails(attackerDb.collection("users").doc(MERCHANT_UID).get());
  await assertFails(
    attackerDb.collection("users").doc(MERCHANT_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject Ghost Field (Shadow Update)
  await assertFails(
    merchantDb.collection("users").doc(MERCHANT_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Merchant store, branch, card, offer, membership & QR stamping flow", async () => {
  const merchantDb = testEnv.authenticatedContext(MERCHANT_UID).firestore();
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const attackerDb = testEnv.authenticatedContext(ATTACKER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Merchant creates store
  await assertSucceeds(
    merchantDb.collection("stores").doc("store_roknah").set({
      ownerId: MERCHANT_UID,
      nameAr: "ركنة كافيه",
      nameEn: "Roknah Cafe",
      category: "cafe",
      planTier: "growth",
      primaryColorHex: "#123524",
      accentColorHex: "#D4AF37",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Merchant creates branch with geofence
  await assertSucceeds(
    merchantDb.collection("branches").doc("branch_maadi").set({
      storeId: "store_roknah",
      ownerId: MERCHANT_UID,
      nameAr: "فرع المعادي",
      nameEn: "Maadi Branch",
      districtAr: "المعادي",
      districtEn: "Maadi",
      latitude: 29.9602,
      longitude: 31.2569,
      radiusMeters: 300,
      proximityMessageAr: "يا [اسم العميل]، إحنا قريبين منك، مستنيين زيارتك!",
      proximityMessageEn: "Hey [Customer], we're nearby, waiting for your visit!",
      active: true,
      visitsCount: 42,
      alertsSentCount: 19,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attacker cannot create a branch under Merchant's store
  await assertFails(
    attackerDb.collection("branches").doc("branch_fake").set({
      storeId: "store_roknah",
      ownerId: ATTACKER_UID,
      nameAr: "فرع مزيف",
      nameEn: "Fake Branch",
      districtAr: "المعادي",
      districtEn: "Maadi",
      latitude: 29.96,
      longitude: 31.25,
      radiusMeters: 300,
      proximityMessageAr: "رسالة",
      proximityMessageEn: "Msg",
      active: true,
      visitsCount: 0,
      alertsSentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Merchant creates loyalty card template
  await assertSucceeds(
    merchantDb.collection("loyalty_cards").doc("card_roknah").set({
      storeId: "store_roknah",
      ownerId: MERCHANT_UID,
      storeNameAr: "ركنة كافيه",
      storeNameEn: "Roknah Cafe",
      titleAr: "كارت الولاء الرقمي",
      titleEn: "Digital Loyalty Card",
      rewardTitleAr: "قهوة مجانية",
      rewardTitleEn: "Free Specialty Coffee",
      stampsRequired: 10,
      primaryColorHex: "#123524",
      accentColorHex: "#D4AF37",
      iconType: "coffee",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. Customer joins store (0 stamps required on customer self-join)
  await assertSucceeds(
    customerDb.collection("memberships").doc("mem_1").set({
      storeId: "store_roknah",
      cardId: "card_roknah",
      ownerId: MERCHANT_UID,
      customerId: CUSTOMER_UID,
      customerName: "أحمد",
      storeNameAr: "ركنة كافيه",
      storeNameEn: "Roknah Cafe",
      rewardTitleAr: "قهوة مجانية",
      rewardTitleEn: "Free Specialty Coffee",
      primaryColorHex: "#123524",
      accentColorHex: "#D4AF37",
      qrToken: "MONAASBA:mem_1",
      stampsCount: 0,
      stampsRequired: 10,
      rewardsEarned: 0,
      rewardsRedeemed: 0,
      notificationsEnabled: true,
      geofencingEnabled: true,
      joinedAt: now,
      lastVisitAt: now,
      updatedAt: now,
    })
  );

  // Customer CANNOT self-stamp!
  await assertFails(
    customerDb.collection("memberships").doc("mem_1").update({
      stampsCount: 9,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer CAN update their own notification/geofence opt-out preferences
  await assertSucceeds(
    customerDb.collection("memberships").doc("mem_1").update({
      notificationsEnabled: false,
      geofencingEnabled: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Merchant CAN scan QR and add a stamp!
  await assertSucceeds(
    merchantDb.collection("memberships").doc("mem_1").update({
      stampsCount: 1,
      lastVisitAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Merchant records stamp_event
  await assertSucceeds(
    merchantDb.collection("stamp_events").doc("evt_1").set({
      storeId: "store_roknah",
      ownerId: MERCHANT_UID,
      customerId: CUSTOMER_UID,
      membershipId: "mem_1",
      branchId: "branch_maadi",
      branchNameAr: "فرع المعادي",
      branchNameEn: "Maadi Branch",
      customerName: "أحمد",
      eventType: "stamp",
      delta: 1,
      note: "QR Scan Stamp",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Query alignment tests
  await assertSucceeds(merchantDb.collection("stores").where("ownerId", "==", MERCHANT_UID).get());
  await assertSucceeds(customerDb.collection("stores").where("active", "==", true).get());
  await assertSucceeds(customerDb.collection("memberships").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(merchantDb.collection("memberships").where("ownerId", "==", MERCHANT_UID).get());

  // Unfiltered list queries fail
  await assertFails(attackerDb.collection("memberships").get());
  await assertFails(attackerDb.collection("stamp_events").get());
});
