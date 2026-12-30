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
const SUPER_ADMIN_UID = "pPuwa4ddeROXcGY4fcx2fssNed62";
const SUPER_ADMIN_UID_2 = "mbcaBlboyrhgTgRKBB7YzvyOenj2";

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

function ts(offsetMs = -2000) {
  return new Date(Date.now() + offsetMs);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("questions").where("visibility", "==", "org").get());
  await assertFails(db.collection("vaultFiles").where("visibility", "==", "org").get());
  await assertFails(db.collection("customSets").where("visibility", "==", "org").get());
  await assertFails(db.collection("vocabDecks").where("visibility", "==", "org").get());
  await assertFails(db.collection("admins").doc(ALICE_UID).get());
});

test("User profile: owner can create/read/update own profile; cross-user blocked; PII protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Rahman",
      email: "alice@example.com",
      streakDays: 1,
      totalMcqSolved: 0,
      themeMode: "LIGHT",
      createdAt: ts(-5000),
      updatedAt: ts(-2000),
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakDays: 2,
      totalMcqSolved: 20,
      themeMode: "SEPIA",
      updatedAt: ts(-1000),
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "super_admin",
      updatedAt: ts(-1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakDays: 3,
      updatedAt: ts(60000),
    })
  );

  // Cross-user read/update blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ streakDays: 99, updatedAt: ts(-1000) }));

  // Super admin can read user profile
  await assertSucceeds(superDb.collection("users").doc(ALICE_UID).get());
});

test("RBAC: only super_admin can write admins; admin can manage org questions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();
  const superDb2 = testEnv.authenticatedContext(SUPER_ADMIN_UID_2).firestore();

  // Member cannot self-promote
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      targetUid: ALICE_UID,
      role: "admin",
      grantedBy: ALICE_UID,
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  // Super admin promotes ADMIN_UID
  await assertSucceeds(
    superDb.collection("admins").doc(ADMIN_UID).set({
      targetUid: ADMIN_UID,
      role: "admin",
      grantedBy: SUPER_ADMIN_UID,
      note: "Studio editor",
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  // Second super admin UID can read admins list
  await assertSucceeds(superDb2.collection("admins").get());

  // Admin can create org question (NO `id` field)
  await assertSucceeds(
    adminDb.collection("questions").doc("q_1").set({
      text: "Which word is a noun?",
      optionA: "Run",
      optionB: "Wisdom",
      optionC: "Quickly",
      optionD: "Bright",
      correctIndex: 1,
      explanation: "Wisdom is an abstract noun.",
      subject: "ENGLISH",
      topic: "Noun",
      dayNumber: 1,
      source: "DU",
      difficulty: "EASY",
      tags: ["noun", "grammar"],
      visibility: "org",
      createdBy: ADMIN_UID,
      fingerprint: "which_word_is_a_noun",
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  // Reject ghost `id` field
  await assertFails(
    adminDb.collection("questions").doc("q_bad").set({
      id: "q_bad",
      text: "Bad question",
      optionA: "A",
      optionB: "B",
      optionC: "C",
      optionD: "D",
      correctIndex: 0,
      subject: "ENGLISH",
      dayNumber: 1,
      visibility: "org",
      createdBy: ADMIN_UID,
      fingerprint: "bad_question",
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  // Member CANNOT create org question
  await assertFails(
    aliceDb.collection("questions").doc("q_hack").set({
      text: "Hack",
      optionA: "A",
      optionB: "B",
      optionC: "C",
      optionD: "D",
      correctIndex: 0,
      subject: "GK",
      dayNumber: 1,
      visibility: "org",
      createdBy: ALICE_UID,
      fingerprint: "hack",
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  // Member CAN create private question and query both org and own private
  await assertSucceeds(
    aliceDb.collection("questions").doc("q_priv_1").set({
      text: "Personal practice Q",
      optionA: "A",
      optionB: "B",
      optionC: "C",
      optionD: "D",
      correctIndex: 2,
      subject: "BANGLA",
      dayNumber: 1,
      visibility: "private",
      createdBy: ALICE_UID,
      fingerprint: "personal_practice_q",
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  await assertSucceeds(aliceDb.collection("questions").where("visibility", "==", "org").get());
  await assertSucceeds(aliceDb.collection("questions").where("createdBy", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("questions").get()); // Unfiltered query rejected
});

test("User subcollections: activeSessions, examHistory, weakTopics, questionNotes, vocabProgress, dailyProgress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // activeSessions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activeSessions").doc("sess_1").set({
      title: "Day 1 Practice",
      mode: "PRACTICE",
      orderMode: "ORIGINAL",
      dayNumber: 1,
      subject: "ENGLISH",
      currentIndex: 0,
      totalQuestions: 20,
      answeredCount: 3,
      positiveMark: 1,
      negativeMark: 0.25,
      startedAtMillis: Date.now() - 10000,
      deadlineMillis: Date.now() + 600000,
      questionIdsJson: "[]",
      answersJson: "{}",
      flaggedJson: "[]",
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("activeSessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activeSessions").get());

  // examHistory (immutable once created)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examHistory").doc("hist_1").set({
      title: "Model Test 1",
      mode: "EXAM",
      orderMode: "SHUFFLE",
      subject: "MIXED",
      dayNumber: 19,
      totalQuestions: 20,
      correctCount: 16,
      wrongCount: 4,
      skippedCount: 0,
      score: 15.0,
      maxScore: 20.0,
      positiveMark: 1.0,
      negativeMark: 0.25,
      elapsedSeconds: 500,
      englishCorrect: 6,
      englishTotal: 7,
      banglaCorrect: 5,
      banglaTotal: 7,
      gkCorrect: 5,
      gkTotal: 6,
      createdAt: ts(-2000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("examHistory").doc("hist_1").update({ score: 20.0 })
  );

  // weakTopics
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weakTopics").doc("q_1").set({
      questionId: "q_1",
      questionText: "Which word is a noun?",
      subject: "ENGLISH",
      topic: "Noun",
      dayNumber: 1,
      intervalDays: 1,
      mistakeCount: 1,
      nextReviewMillis: Date.now() + 86400000,
      mastered: false,
      createdAt: ts(-2000),
      updatedAt: ts(-2000),
    })
  );

  // vocabProgress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocabProgress").doc("v_1").set({
      entryId: "v_1",
      dayNumber: 1,
      mastered: true,
      bookmarked: false,
      reviewCount: 2,
      updatedAt: ts(-2000),
    })
  );

  // dailyProgress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyProgress").doc("day_1").set({
      dayNumber: 1,
      qbSolved: 40,
      mtSolved: 20,
      vocabReviewed: 15,
      updatedAt: ts(-2000),
    })
  );

  // Cross-user blocked on subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("examHistory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("weakTopics").get());
});
