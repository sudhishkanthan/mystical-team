const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sudhish_001";
const ADMIN_EMAIL = "sudhishkenth@gmail.com";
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

// --- 1. Unauthenticated Rejections ---

test("Unauthenticated user: cannot read or write user profiles, bookmarks, or articles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(unauthDb.collection("articles").get());
});

// --- 2. User Profile Isolation & PII Blanket Test ---

test("Authenticated user: can create and read own profile, cannot read another user's profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Chronos",
      email: "alice@example.com",
      titleBadge: "Explorer",
      avatarUrl: "https://example.com/avatar.png",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user PII read must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

// --- 3. User Bookmarks Isolation & Query Alignment ---

test("Authenticated user: can create, query, and delete own bookmarks, cannot read another user's bookmarks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("dyatlov_pass")
      .set({
        articleId: "dyatlov_pass",
        userId: ALICE_UID,
        title: "The Dyatlov Pass Incident",
        category: "Paranormal",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .where("userId", "==", ALICE_UID)
      .get()
  );

  // Cross-user bookmark access must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("dyatlov_pass")
      .get()
  );
});

// --- 4. Admin Article Access & Email Spoofing Test (sudhishkenth@gmail.com) ---

test("Verified Admin (sudhishkenth@gmail.com): can create, update, and delete articles", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const now = new Date();

  await assertSucceeds(
    adminDb.collection("articles").doc("black_knight").set({
      title: "The Black Knight Satellite",
      excerpt: "Orbital telemetry mystery",
      content: "Full paranormal investigation content...",
      author: "Admin",
      authorEmail: ADMIN_EMAIL,
      authorId: ADMIN_UID,
      authorAvatar: "https://example.com/admin.png",
      publishDate: "Just now",
      readTime: "6 min read",
      category: "Paranormal",
      imageUrl: "https://example.com/hero.png",
      isFeatured: true,
      isRecentDiscovery: true,
      isTopic: false,
      visibility: "published",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular authenticated user can read published article
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb
      .collection("articles")
      .where("visibility", "==", "published")
      .get()
  );

  // Regular authenticated user cannot update or delete article
  await assertFails(
    aliceDb.collection("articles").doc("black_knight").delete()
  );

  // Verified Admin can delete article
  await assertSucceeds(
    adminDb.collection("articles").doc("black_knight").delete()
  );
});

test("Email Spoofing Test: unverified sudhishkenth@gmail.com or non-admin email cannot create articles", async () => {
  const spoofAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const now = new Date();

  await assertFails(
    spoofAdminDb.collection("articles").doc("spoof_post").set({
      title: "Spoofed Post",
      excerpt: "Spoof excerpt",
      content: "Spoof content",
      author: "Admin",
      authorEmail: ADMIN_EMAIL,
      authorId: ADMIN_UID,
      authorAvatar: "https://example.com/admin.png",
      publishDate: "Just now",
      readTime: "5 min read",
      category: "Paranormal",
      imageUrl: "https://example.com/hero.png",
      isFeatured: false,
      isRecentDiscovery: true,
      isTopic: false,
      visibility: "published",
      createdAt: now,
      updatedAt: now,
    })
  );

  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertFails(
    bobDb.collection("articles").doc("bob_post").set({
      title: "Bob Post",
      excerpt: "Bob excerpt",
      content: "Bob content",
      author: "Bob",
      authorEmail: ADMIN_EMAIL,
      authorId: BOB_UID,
      authorAvatar: "https://example.com/bob.png",
      publishDate: "Just now",
      readTime: "5 min read",
      category: "History",
      imageUrl: "https://example.com/hero.png",
      isFeatured: false,
      isRecentDiscovery: true,
      isTopic: false,
      visibility: "published",
      createdAt: now,
      updatedAt: now,
    })
  );
});
