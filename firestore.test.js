const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";
const MANGA_ID = "a1c7c817-4e59-43b7-9365-09675a149a6f";
const CHAPTER_ID = "b2d8d928-5f6a-44c8-8476-1a786b25ab70";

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

// --- LIBRARY SUBCOLLECTION TESTS ---

test("Unauthenticated user cannot read or write library or history", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("library").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("library").doc(MANGA_ID).set({
      userId: ALICE_UID,
      mangaId: MANGA_ID,
      title: "One Piece",
      coverUrl: "https://uploads.mangadex.org/covers/test.jpg",
      status: "ongoing",
      genres: ["Aksi", "Petualangan"],
      addedAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("history").get());
});

test("Authenticated owner: valid library create, update, list, get, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("library").doc(MANGA_ID);

  // Mirror Kotlin UserLibraryRepository.addToLibrary payload (no @DocumentId `id` field)
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      mangaId: MANGA_ID,
      title: "One Piece",
      coverUrl: "https://uploads.mangadex.org/covers/a1/cover.512.jpg",
      status: "ongoing",
      year: 1997,
      genres: ["Aksi", "Petualangan", "Fantasi"],
      addedAt: created,
      updatedAt: created,
    })
  );

  // List subcollection (mirrors observeLibrary)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("library").get());

  // Get single doc
  await assertSucceeds(docRef.get());

  // Partial update mutable metadata (preserves addedAt, userId, mangaId)
  await assertSucceeds(
    docRef.update({
      status: "completed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete favorite
  await assertSucceeds(docRef.delete());
});

test("Library rejects ghost fields, id field, future timestamp, invalid status, and immutable mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const libCol = aliceDb.collection("users").doc(ALICE_UID).collection("library");

  // Shadow/ghost field rejected
  await assertFails(
    libCol.doc("manga-ghost-1").set({
      userId: ALICE_UID,
      mangaId: "manga-ghost-1",
      title: "Ghost Manga",
      coverUrl: "",
      status: "ongoing",
      genres: ["Aksi"],
      addedAt: past,
      updatedAt: past,
      isAdmin: true,
    })
  );

  // `@DocumentId` key `id` forbidden in body
  await assertFails(
    libCol.doc("manga-id-2").set({
      id: "manga-id-2",
      userId: ALICE_UID,
      mangaId: "manga-id-2",
      title: "Extra ID",
      coverUrl: "",
      status: "ongoing",
      genres: [],
      addedAt: past,
      updatedAt: past,
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    libCol.doc("manga-future-3").set({
      userId: ALICE_UID,
      mangaId: "manga-future-3",
      title: "Future Manga",
      coverUrl: "",
      status: "ongoing",
      genres: [],
      addedAt: new Date(Date.now() + 60000),
      updatedAt: past,
    })
  );

  // Invalid status enum rejected
  await assertFails(
    libCol.doc("manga-status-4").set({
      userId: ALICE_UID,
      mangaId: "manga-status-4",
      title: "Bad Status",
      coverUrl: "",
      status: "ONGOING",
      genres: [],
      addedAt: past,
      updatedAt: past,
    })
  );

  // Create valid doc, then attempt immutable addedAt update -> must fail
  await assertSucceeds(
    libCol.doc(MANGA_ID).set({
      userId: ALICE_UID,
      mangaId: MANGA_ID,
      title: "Valid Manga",
      coverUrl: "",
      status: "ongoing",
      genres: ["Komedi"],
      addedAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    libCol.doc(MANGA_ID).update({
      addedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- READING HISTORY SUBCOLLECTION TESTS ---

test("Authenticated owner: valid reading history create, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("history").doc(MANGA_ID);

  // Mirror Kotlin UserLibraryRepository.saveReadingProgress create payload
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      mangaId: MANGA_ID,
      title: "Chainsaw Man",
      coverUrl: "https://uploads.mangadex.org/covers/csm/cover.512.jpg",
      lastChapterId: CHAPTER_ID,
      lastChapterNumber: "1",
      lastChapterTitle: "Anjing dan Gergaji",
      lastPageIndex: 5,
      totalPages: 48,
      readChapterIds: [CHAPTER_ID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection (mirrors observeHistory)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("history").get());

  // Mirror partial update payload (createdAt, userId, mangaId preserved)
  await assertSucceeds(
    docRef.update({
      title: "Chainsaw Man",
      coverUrl: "https://uploads.mangadex.org/covers/csm/cover.512.jpg",
      lastChapterId: CHAPTER_ID,
      lastChapterNumber: "2",
      lastChapterTitle: "Tiba di Tokyo",
      lastPageIndex: 12,
      totalPages: 24,
      readChapterIds: [CHAPTER_ID, "chapter-2-uuid"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(docRef.delete());
});

// --- CROSS-USER ISOLATION TESTS ---

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's library or history", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("library").doc(MANGA_ID).set({
      userId: ALICE_UID,
      mangaId: MANGA_ID,
      title: "Alice Favorite",
      coverUrl: "",
      status: "ongoing",
      genres: ["Fantasi"],
      addedAt: past,
      updatedAt: past,
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("history").doc(MANGA_ID).set({
      userId: ALICE_UID,
      mangaId: MANGA_ID,
      title: "Alice History",
      coverUrl: "",
      lastChapterId: CHAPTER_ID,
      lastChapterNumber: "10",
      lastChapterTitle: "",
      lastPageIndex: 3,
      totalPages: 20,
      readChapterIds: [CHAPTER_ID],
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceLib = bobDb.collection("users").doc(ALICE_UID).collection("library");
  const aliceHist = bobDb.collection("users").doc(ALICE_UID).collection("history");

  await assertFails(aliceLib.get());
  await assertFails(aliceLib.doc(MANGA_ID).get());
  await assertFails(aliceLib.doc(MANGA_ID).update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceLib.doc(MANGA_ID).delete());
  await assertFails(aliceHist.get());
  await assertFails(aliceHist.doc(MANGA_ID).get());
  await assertFails(aliceHist.doc(MANGA_ID).delete());

  // Spoofing another user's userId inside own collection must also fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("library").doc(MANGA_ID).set({
      userId: ALICE_UID,
      mangaId: MANGA_ID,
      title: "Spoofed",
      coverUrl: "",
      status: "ongoing",
      genres: [],
      addedAt: past,
      updatedAt: past,
    })
  );
});
