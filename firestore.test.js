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

test("Unauthenticated users cannot read or write projects or series", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Unauthorized",
      mode: "PROMPT",
      visualMode: "MODE_2D",
      aspectRatio: "9:16",
      totalDurationSec: 15,
      scenes: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("series").get());
});

test("Owner can create, list, partially update, and delete project with Kotlin-aligned payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("projects");

  await assertSucceeds(
    col.doc("proj_1").set({
      userId: ALICE_UID,
      title: "মেঘের দেশে অভিযান",
      mode: "PROMPT",
      visualMode: "MODE_2D",
      style: "কার্টুন",
      language: "বাংলা",
      aspectRatio: "9:16",
      totalDurationSec: 15,
      prompt: "একটি রোবট ও শিশুর বন্ধুত্ব",
      bgMusicPreset: "calm",
      bgMusicVolume: 0.25,
      voiceVolume: 1.0,
      subtitleSizeSp: 18,
      summary: "ধারাবাহিক সারাংশ",
      scenes: [{ title: "দৃশ্য ১", narration: "শুরু", durationSec: 5.0 }],
      timeline: { snapToGrid: true, characterClips: [] },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Subcollection list query without resource.data checks works on empty & populated
  await assertSucceeds(col.get());

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    col.doc("proj_1").update({
      title: "মেঘের দেশে অভিযান (আপডেট)",
      visualMode: "MODE_3D",
      updatedAt: updated,
    })
  );

  // Reject ghost field injection
  await assertFails(
    col.doc("proj_1").update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    col.doc("proj_1").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    col.doc("proj_2").set({
      userId: ALICE_UID,
      title: "Future TS",
      mode: "PROMPT",
      visualMode: "MODE_2D",
      aspectRatio: "9:16",
      totalDurationSec: 15,
      scenes: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject @DocumentId `id` field inside write map
  await assertFails(
    col.doc("proj_3").set({
      id: "proj_3",
      userId: ALICE_UID,
      title: "Extra ID",
      mode: "PROMPT",
      visualMode: "MODE_2D",
      aspectRatio: "9:16",
      totalDurationSec: 15,
      scenes: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(col.doc("proj_1").delete());
});

test("Cross-user access to projects and series is denied", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("projects").doc("bob_p").set({
      userId: BOB_UID,
      title: "Bob Private",
      mode: "PROMPT",
      visualMode: "MODE_2D",
      aspectRatio: "16:9",
      totalDurationSec: 30,
      scenes: [],
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("users").doc(BOB_UID).collection("series").doc("bob_s").set({
      userId: BOB_UID,
      title: "Bob Series",
      genre: "রহস্য",
      premise: "গল্প",
      episodeCount: 3,
      characters: [],
      episodes: [],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_p").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("series").doc("bob_s").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("series").doc("bob_s").update({ title: "Hijack" }));
});

test("Owner can create and update drama series with Character Bible", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const seriesRef = aliceDb.collection("users").doc(ALICE_UID).collection("series").doc("series_1");

  await assertSucceeds(
    seriesRef.set({
      userId: ALICE_UID,
      title: "কুয়াশার রাত",
      genre: "রহস্য",
      premise: "পুরোনো বাড়ির রহস্য",
      episodeCount: 3,
      visualStyle: "সিনেমাটিক",
      characters: [{ name: "আরিফ", role: "মূল চরিত্র" }],
      episodes: [{ episodeNumber: 1, title: "প্রথম রাত", outline: "শুরু" }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    seriesRef.update({
      title: "কুয়াশার রাত - সিজন ১",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject spoofed userId on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("series").doc("series_bad").set({
      userId: BOB_UID,
      title: "Spoof",
      genre: "রহস্য",
      premise: "গল্প",
      episodeCount: 2,
      characters: [],
      episodes: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
