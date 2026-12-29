const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const past = () => new Date(Date.now() - 5000);
const future = () => new Date(Date.now() + 60000);

test("Unauthenticated user denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("memories").get());
  await assertFails(db.collection("users").doc(ALICE).collection("documents").get());
});

test("User profile create, update, immutable createdAt, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      displayName: "Roshni",
      stream: "Computer Engineering",
      semester: "Semester 4",
      preferredLanguage: "hinglish",
      knowledgeLevel: "intermediate",
      onboardingCompleted: true,
      studyStreak: 5,
      lastActiveDate: "2026-12-29",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ displayName: "Bob" }));

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      studyStreak: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      studyStreak: 7,
      updatedAt: future(),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Conversations & messages CRUD and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  const convRef = aliceDb.collection("users").doc(ALICE).collection("conversations").doc("conv_1");
  await assertSucceeds(
    convRef.set({
      title: "Operating Modes of 8086",
      personaId: "campus_assistant",
      summary: "",
      messageCount: 1,
      lastMessagePreview: "Explain 8086 modes",
      attachedDocIds: ["doc_1"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Empty & populated subcollection list allowed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("conversations").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("conversations").get()
  );

  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      role: "assistant",
      content: "## 8086 Modes\n| Feature | Min | Max |",
      personaId: "campus_assistant",
      provider: "gemini",
      modelName: "gemini-4-hydrogen",
      citations: ["Page 12"],
      feedback: "none",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    msgRef.update({ feedback: "up", updatedAt: new Date(Date.now() - 500) })
  );

  // Reject role tampering
  await assertFails(
    msgRef.update({ role: "user", updatedAt: new Date(Date.now() - 500) })
  );

  // Reject extra `id` field
  await assertFails(
    convRef.collection("messages").doc("msg_2").set({
      id: "msg_2",
      role: "user",
      content: "Hi",
      personaId: "campus_assistant",
      provider: "gemini",
      modelName: "gemini-4-hydrogen",
      citations: [],
      feedback: "none",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Memories, Documents, Study Tasks, Subjects, Quizzes, Flashcards, Activity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("memories").doc("mem_1").set({
      category: "goal",
      fact: "Preparing for DBMS and Computer Architecture exams",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).collection("memories").doc("mem_1").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("documents").doc("doc_1").set({
      fileName: "Computer Architecture.pdf",
      fileSizeBytes: 5452595,
      pageCount: 48,
      chunkCount: 92,
      status: "ready",
      summary: "Covers 8086/8088, memory organization, addressing modes.",
      importantQuestions: "",
      revisionNotes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("subjects").doc("sub_1").set({
      name: "Computer Architecture",
      code: "CS302",
      targetHours: 24,
      completedHours: 14,
      examDateMillis: Date.now() + 86400000 * 14,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("studyTasks").doc("task_1").set({
      title: "Revise 8086 addressing modes",
      subjectName: "Computer Architecture",
      category: "study",
      completed: false,
      scheduledDate: "2026-12-29",
      durationMinutes: 45,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("quizSets").doc("quiz_1").set({
      title: "8086 MCQ Set",
      sourceLabel: "Computer Architecture.pdf",
      questionCount: 1,
      bestScore: 0,
      attempts: 0,
      questions: [
        {
          question: "Which bus controller is used in Maximum Mode?",
          options: ["8288", "8255", "8259", "8237"],
          correctIndex: 0,
          explanation: "8288 generates control signals in maximum mode.",
        },
      ],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("flashcardDecks").doc("deck_1").set({
      title: "8086 Key Concepts",
      sourceLabel: "Computer Architecture.pdf",
      cardCount: 1,
      masteredCount: 0,
      cards: [{ front: "ALE Signal", back: "Address Latch Enable", confidence: "new" }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("activity").doc("act_1").set({
      title: "Asked a question from DBMS notes",
      type: "pdf",
      targetRoute: "pdf_qa",
      targetId: "doc_1",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
