const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "zxkmo64agrdJRBd7WIHF4ooa9P23";
const ALICE_UID = "alice_member_1";
const BOB_UID = "bob_member_2";
const ORG_ID = "cumilla_sheba";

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

async function seedMember(uid, role = "member", permissions = []) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const ts = new Date(Date.now() - 5000);
    await ctx.firestore().collection("users").doc(uid).set({
      uid,
      name: `User ${uid}`,
      email: `${uid}@example.com`,
      phone: "01700000000",
      organizationId: ORG_ID,
      role,
      permissions,
      status: "active",
      position: "সাধারণ সদস্য",
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("service_categories").where("organizationId", "==", ORG_ID).get());
  await assertFails(unauthDb.collection("notices").where("organizationId", "==", ORG_ID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Normal member registration enforces role=member and blocks privilege escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  // Self-assigning admin must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      email: "alice@example.com",
      phone: "01711111111",
      organizationId: ORG_ID,
      role: "admin",
      permissions: ["manage_finance"],
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid member creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Alice",
      email: "alice@example.com",
      phone: "01711111111",
      organizationId: ORG_ID,
      role: "member",
      permissions: [],
      status: "active",
      position: "সাধারণ সদস্য",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member cannot escalate own role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Super Admin UID can register as super_admin and assign admin permissions", async () => {
  await seedMember(ALICE_UID, "member", []);
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    superDb.collection("users").doc(SUPER_ADMIN_UID).set({
      uid: SUPER_ADMIN_UID,
      name: "Super Admin",
      email: "super@example.com",
      phone: "01800000000",
      organizationId: ORG_ID,
      role: "super_admin",
      permissions: ["manage_services", "manage_members", "manage_finance"],
      status: "active",
      position: "সুপার অ্যাডমিন",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    superDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      permissions: ["manage_notices"],
      status: "active",
      position: "প্রচার সম্পাদক",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Financial records and PII are strictly isolated from normal members", async () => {
  await seedMember(ALICE_UID, "member", []);
  await seedMember(BOB_UID, "member", []);
  const ts = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("contributions").doc("c_bob").set({
      memberUid: BOB_UID,
      memberName: "Bob",
      expectedAmount: 500,
      paidAmount: 500,
      dueAmount: 0,
      month: "ডিসেম্বর",
      paymentDate: "2026-12-01",
      paymentMethod: "নগদ",
      organizationId: ORG_ID,
      createdBy: SUPER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("donations").doc("d_1").set({
      donorName: "Donor",
      amount: 1000,
      purpose: "ত্রাণ",
      donationDate: "2026-12-01",
      paymentMethod: "বিকাশ",
      organizationId: ORG_ID,
      createdBy: SUPER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice cannot read Bob's user profile, donations, or Bob's contribution
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("donations").where("organizationId", "==", ORG_ID).get());
  await assertFails(aliceDb.collection("contributions").doc("c_bob").get());

  // Bob CAN list his own contributions with matching query
  await assertSucceeds(bobDb.collection("contributions").where("memberUid", "==", BOB_UID).get());
});

test("One-to-one messaging and notifications query alignment", async () => {
  await seedMember(ALICE_UID, "member", []);
  await seedMember(BOB_UID, "member", []);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext("charlie_outsider").firestore();
  const convId = [ALICE_UID, BOB_UID].sort().join("_");
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantUids: [ALICE_UID, BOB_UID].sort(),
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantPhotos: {},
      lastMessage: "সালাম",
      lastSenderUid: ALICE_UID,
      organizationId: ORG_ID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID].sort(),
      text: "সালাম",
      seen: false,
      createdAt: ts,
    })
  );

  // Bob can read messages and mark seen
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("m1").update({ seen: true })
  );

  // Outsider cannot read conversation or messages
  await assertFails(outsiderDb.collection("conversations").doc(convId).get());
  await assertFails(outsiderDb.collection("conversations").doc(convId).collection("messages").doc("m1").get());

  // Notifications query matching Kotlin
  await assertSucceeds(
    aliceDb.collection("notifications")
      .where("organizationId", "==", ORG_ID)
      .where("targetUid", "in", [ALICE_UID, "all_members"])
      .get()
  );
});
