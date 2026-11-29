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
const ADMIN_EMAIL = "yetigiusz@gmail.com";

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

function sensor(id, authorId = ALICE_UID) {
  return {
    id,
    name: "MAP Sensor 3 Bar",
    category: "MAP_SENSOR",
    authorNick: "Tester",
    authorId,
    createdAt: new Date(),
    updatedAt: new Date(),
  };
}

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
}

function userDb(uid) {
  return testEnv.authenticatedContext(uid, { email: `${uid}@example.com`, email_verified: true }).firestore();
}

async function seedSensor(id) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("sensors").doc(id).set(sensor(id));
  });
}

// --- /sensors: reading ---

test("Unauthenticated user: cannot read sensors", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("sensors").get());
});

test("Signed-in user: can read sensors", async () => {
  await seedSensor("sensor_1");
  const bob = userDb(BOB_UID);
  await assertSucceeds(bob.collection("sensors").get());
  await assertSucceeds(bob.collection("sensors").doc("sensor_1").get());
});

// --- /sensors: only the administrator writes ---

test("Unauthenticated user: cannot write sensor", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("sensors").doc("sensor_1").set(sensor("sensor_1")));
});

test("Regular user: cannot create a sensor directly (must go through moderation)", async () => {
  const alice = userDb(ALICE_UID);
  await assertFails(alice.collection("sensors").doc("sensor_alice_1").set(sensor("sensor_alice_1")));
});

test("Regular user: cannot edit any sensor, including own", async () => {
  await seedSensor("sensor_edit");
  const alice = userDb(ALICE_UID);
  await assertFails(alice.collection("sensors").doc("sensor_edit").update({ name: "Hacked" }));
  await assertFails(alice.collection("sensors").doc("sensor_edit").update({ rating: 1, ratingVotesCount: 999 }));
});

test("Regular user: cannot delete any sensor, including own", async () => {
  await seedSensor("sensor_del");
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  await assertFails(alice.collection("sensors").doc("sensor_del").delete());
  await assertFails(bob.collection("sensors").doc("sensor_del").delete());
});

test("Administrator: can create, edit and delete sensors", async () => {
  const admin = adminDb();
  await assertSucceeds(admin.collection("sensors").doc("sensor_admin").set(sensor("sensor_admin", ADMIN_UID)));
  await assertSucceeds(admin.collection("sensors").doc("sensor_admin").update({ name: "Renamed" }));
  await assertSucceeds(admin.collection("sensors").doc("sensor_admin").delete());
});

test("Admin e-mail without verification is not treated as administrator", async () => {
  const fake = testEnv
    .authenticatedContext("fake_admin", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(fake.collection("sensors").doc("sensor_fake").set(sensor("sensor_fake", "fake_admin")));
});

test("Someone else's e-mail is not treated as administrator", async () => {
  const other = testEnv
    .authenticatedContext("other", { email: "yetigiusz@gmail.com.evil.com", email_verified: true })
    .firestore();
  await assertFails(other.collection("sensors").doc("sensor_x").set(sensor("sensor_x", "other")));
});

// --- /moderation_requests ---

function request(id, requesterId, type = "ADD") {
  return {
    id,
    type,
    status: "PENDING",
    requesterId,
    requesterNick: "Tester",
    createdAt: new Date(),
  };
}

test("Regular user: can submit a proposal in own name", async () => {
  const alice = userDb(ALICE_UID);
  await assertSucceeds(alice.collection("moderation_requests").doc("req_1").set(request("req_1", ALICE_UID)));
});

test("Regular user: cannot submit a proposal in someone else's name", async () => {
  const bob = userDb(BOB_UID);
  await assertFails(bob.collection("moderation_requests").doc("req_2").set(request("req_2", ALICE_UID)));
});

test("Regular user: cannot submit an already approved proposal", async () => {
  const alice = userDb(ALICE_UID);
  const req = { ...request("req_3", ALICE_UID), status: "APPROVED" };
  await assertFails(alice.collection("moderation_requests").doc("req_3").set(req));
});

test("Regular user: cannot approve own proposal", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("moderation_requests").doc("req_4").set(request("req_4", ALICE_UID));
  });
  const alice = userDb(ALICE_UID);
  await assertFails(alice.collection("moderation_requests").doc("req_4").update({ status: "APPROVED" }));
});

test("Regular user: sees only own proposals", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("moderation_requests").doc("req_a").set(request("req_a", ALICE_UID));
  });
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  await assertSucceeds(alice.collection("moderation_requests").doc("req_a").get());
  await assertFails(bob.collection("moderation_requests").doc("req_a").get());
  await assertSucceeds(alice.collection("moderation_requests").where("requesterId", "==", ALICE_UID).get());
  await assertFails(bob.collection("moderation_requests").get());
});

test("Administrator: can approve and delete proposals", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("moderation_requests").doc("req_5").set(request("req_5", ALICE_UID));
  });
  const admin = adminDb();
  await assertSucceeds(admin.collection("moderation_requests").get());
  await assertSucceeds(admin.collection("moderation_requests").doc("req_5").update({ status: "APPROVED" }));
  await assertSucceeds(admin.collection("moderation_requests").doc("req_5").delete());
});

// --- /app_config ---

test("Regular user: cannot write app_config", async () => {
  const alice = userDb(ALICE_UID);
  await assertFails(alice.collection("app_config").doc("main").set({ latestVersion: "99.0" }));
});

test("Administrator: can write app_config", async () => {
  const admin = adminDb();
  await assertSucceeds(admin.collection("app_config").doc("main").set({ latestVersion: "4.2" }));
});

// --- /users ---

test("Regular user: can write own profile but not someone else's", async () => {
  const alice = userDb(ALICE_UID);
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set({ nick: "Alice" }));
  await assertFails(alice.collection("users").doc(BOB_UID).set({ nick: "NotBob" }));
});

// --- anything else is denied ---

test("Unknown collections are denied", async () => {
  const alice = userDb(ALICE_UID);
  await assertFails(alice.collection("random").doc("x").set({ a: 1 }));
  await assertFails(adminDb().collection("random").doc("x").set({ a: 1 }));
});
