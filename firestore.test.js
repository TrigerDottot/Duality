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

function sampleProfile(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Alice Vance",
    activeMode: "HERO",
    archetype: "STOIC_COMMANDER",
    lastHeroPersonaId: "STOIC_COMMANDER",
    lastVillainPersonaId: "COLD_PRAGMATIST",
    intensity: 0.75,
    proUnlocked: false,
    planTier: "FREE",
    autoMoodSwitch: false,
    quietHoursStart: 22,
    quietHoursEnd: 7,
    streakDays: 3,
    checkInsCount: 5,
    createdAt: now,
    updatedAt: now,
  };
}

function samplePost(authorId) {
  const now = new Date(Date.now() - 1000);
  return {
    authorId,
    authorName: "Alice Vance",
    authorBadge: "PRO",
    quoteText: "Discipline outlasts motivation when the room goes quiet.",
    quoteAuthor: "Midnight Architect",
    category: "Focus",
    medium: "ORIGINAL",
    mode: "VILLAIN",
    templateStyle: "VILLAIN_OBSIDIAN",
    aiGenerated: true,
    personaTitle: "Midnight Architect",
    personaDescription: "Precision under pressure with architectural clarity.",
    personaStyle: "Sparse, surgical, relentless",
    visibility: "PUBLIC",
    likesCount: 0,
    commentsCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write profiles, custom personas, favorites, campaigns, or community posts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("custom_personas").get());
  await assertFails(unauthDb.collection("community_posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("community_posts").doc("post_1").set(samplePost(ALICE_UID)));
});

test("User profile: owner create, per-side persona updates, cross-user denial, and ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID)));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeMode: "VILLAIN",
      archetype: "custom_cp_1",
      lastVillainPersonaId: "custom_cp_1",
      proUnlocked: true,
      planTier: "ANNUAL",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack", updatedAt: new Date(Date.now() - 500) }));
});

test("Custom personas, favorites, custom quotes, and campaigns: owner isolation and schema checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_personas").doc("cp_1").set({
      userId: ALICE_UID,
      title: "Midnight Architect",
      mode: "VILLAIN",
      toneDescription: "Precision under solitude.",
      systemDirective: "Speak cleanly and challenge excuses directly.",
      signatureStyle: "Sparse, calculated",
      sampleQuote: "Silence the noise and lay the final brick.",
      defaultCategory: "Focus",
      intensity: 0.8,
      aiGenerated: true,
      clonedFromPostId: "post_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_personas").doc("cp_1").update({
      toneDescription: "Edited tone overview.",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("custom_personas").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_1").set({
      userId: ALICE_UID,
      quoteText: "Stay the course.",
      author: "Seneca",
      category: "Focus",
      mode: "HERO",
      archetype: "STOIC_COMMANDER",
      customRewritten: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1").set({
      userId: ALICE_UID,
      quoteId: "fav_1",
      quoteText: "Stay the course.",
      author: "Seneca",
      mode: "HERO",
      durationDays: 14,
      intervalHours: 6,
      weekdaysOnly: true,
      smartCalendarTrigger: true,
      smartHealthTrigger: true,
      active: true,
      completedCheckIns: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1").delete());
});

test("Community feed: filtered PUBLIC list query, AI post persona metadata, atomic like/comment batches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("community_posts").doc("post_1").set(samplePost(ALICE_UID)));
  await assertSucceeds(bobDb.collection("community_posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("community_posts").get());

  const likeBatch = bobDb.batch();
  const postRef = bobDb.collection("community_posts").doc("post_1");
  const likeRef = postRef.collection("likes").doc(BOB_UID);
  const ts = new Date(Date.now() - 500);
  likeBatch.set(likeRef, { userId: BOB_UID, createdAt: ts });
  likeBatch.update(postRef, { likesCount: 1, updatedAt: ts });
  await assertSucceeds(likeBatch.commit());

  await assertFails(postRef.update({ likesCount: 99, updatedAt: ts }));

  const commentBatch = bobDb.batch();
  const commentRef = postRef.collection("comments").doc("c_1");
  commentBatch.set(commentRef, {
    postId: "post_1",
    postVisibility: "PUBLIC",
    authorId: BOB_UID,
    authorName: "Bob",
    body: "Cloned this persona immediately.",
    mode: "VILLAIN",
    createdAt: new Date(Date.now() - 200),
  });
  commentBatch.update(postRef, { commentsCount: 1, updatedAt: new Date(Date.now() - 200) });
  await assertSucceeds(commentBatch.commit());

  await assertFails(bobDb.collection("community_posts").doc("post_1").delete());
  await assertSucceeds(aliceDb.collection("community_posts").doc("post_1").delete());
});
