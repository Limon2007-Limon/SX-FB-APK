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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "limonff908070@gmail.com";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("appConfig").doc("global").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").get()
  );
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

test("Signed-in user can create and read own profile without privilege escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      blocked: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cannot create profile with blocked = true
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      blocked: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cannot update own blocked flag or createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Allowed partial profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Users cannot read other users PII profiles or workspace settings", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      blocked: false,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(BOB_UID).collection("workspace").doc("settings").set({
      userId: BOB_UID,
      activeUrl: "https://m.facebook.com/reg/",
      userAgentMode: "ANDROID",
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("workspace").doc("settings").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("workspace").get()
  );
});

test("User can save and read own workspace settings with schema checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").set({
      userId: ALICE_UID,
      activeUrl: "https://m.facebook.com/reg/",
      userAgentMode: "DESKTOP",
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").get()
  );

  // Reject invalid enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").update({
      userAgentMode: "INVALID_UA",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject javascript: URL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").update({
      activeUrl: "javascript:alert(1)",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workspace").doc("settings").update({
      activeUrl: "https://m.facebook.com/reg/",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Verified admin can write appConfig and manage users; unverified email spoofing fails", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const past = new Date(Date.now() - 2000);
  const configPayload = {
    defaultFbUrl: "https://m.facebook.com/reg/",
    defaultLtdUrl: "https://limited.facebook.com/reg/",
    noticeMessage: "Welcome",
    maintenanceMode: false,
    maintenanceMessage: "",
    proxyFeatureEnabled: true,
    customUrlFeatureEnabled: true,
    numbersFeatureEnabled: true,
    appDownloadUrl: "https://example.com/sx-fb-latest.apk",
    appLatestVersion: "1.0.0",
    updatedAt: past,
  };

  // Spoofed unverified admin email MUST fail
  await assertFails(spoofDb.collection("appConfig").doc("global").set(configPayload));
  // Regular user write MUST fail
  await assertFails(aliceDb.collection("appConfig").doc("global").set(configPayload));
  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("appConfig").doc("global").set(configPayload));
  // Signed-in regular user can read global config
  await assertSucceeds(aliceDb.collection("appConfig").doc("global").get());

  // Invalid download URL scheme must fail
  await assertFails(
    adminDb.collection("appConfig").doc("global").update({
      appDownloadUrl: "javascript:alert(1)",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Empty download URL allowed (clears link)
  await assertSucceeds(
    adminDb.collection("appConfig").doc("global").update({
      appDownloadUrl: "",
      appLatestVersion: "1.0.1",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow/ghost field must fail even for admin
  await assertFails(
    adminDb.collection("appConfig").doc("global").set({
      ...configPayload,
      ghostField: true,
    })
  );

  // Admin can list and update user blocked status
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      blocked: false,
      createdAt: past,
      updatedAt: past,
    });
  });
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Spoof cannot read users list
  await assertFails(spoofDb.collection("users").get());
});

test("Verified admin phone number can manage appConfig and users; other phones denied", async () => {
  const adminPhoneDb = testEnv.authenticatedContext("admin_phone_uid", {
    phone_number: "+8801735136559",
  }).firestore();
  const otherPhoneDb = testEnv.authenticatedContext("other_phone_uid", {
    phone_number: "+8801800000000",
  }).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminPhoneDb.collection("appConfig").doc("global").set({
      defaultFbUrl: "https://m.facebook.com/reg/",
      defaultLtdUrl: "https://limited.facebook.com/reg/",
      maintenanceMode: false,
      updatedAt: past,
    })
  );
  await assertSucceeds(adminPhoneDb.collection("users").get());

  await assertFails(
    otherPhoneDb.collection("appConfig").doc("global").set({
      defaultFbUrl: "https://m.facebook.com/reg/",
      defaultLtdUrl: "https://limited.facebook.com/reg/",
      maintenanceMode: true,
      updatedAt: past,
    })
  );
  await assertFails(otherPhoneDb.collection("users").get());
});
