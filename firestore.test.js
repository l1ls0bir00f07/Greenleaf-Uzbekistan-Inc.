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
const ADMIN_EMAIL = "l1ls0bir00f07@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
}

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").where("active", "==", true).get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("cart").get()
  );
});

test("User profile: owner create/update works, role self-escalation and cross-user PII read fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        fullName: "Alisher Karimov",
        email: "alice@example.com",
        phone: "+998 90 123 45 67",
        city: "Tashkent",
        address: "Amir Temur 15",
        savedAddresses: ["Amir Temur 15"],
        language: "ru",
        darkMode: "system",
        role: "customer",
        ordersCount: 0,
        totalSpentUzs: 0,
        acceptedTerms: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Self-escalation to admin on create must fail
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set({
        userId: BOB_UID,
        fullName: "Bob",
        email: "bob@example.com",
        phone: "+998 90 999 88 77",
        city: "Samarkand",
        address: "Registan 1",
        savedAddresses: [],
        language: "uz",
        darkMode: "dark",
        role: "admin",
        ordersCount: 0,
        totalSpentUzs: 0,
        acceptedTerms: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Shadow update adding ghost field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alisher K.",
      ghostField: true,
      updatedAt: pastDate(1000),
    })
  );

  // Role escalation on update must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alisher Karimov Updated",
      language: "uz",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user PII read fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Unfiltered list on users fails for non-admin
  await assertFails(bobDb.collection("users").get());
  // Owner-filtered query succeeds
  await assertSucceeds(
    aliceDb.collection("users").where("userId", "==", ALICE_UID).get()
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const now = pastDate(3000);

  await assertFails(
    spoofDb.collection("products").doc("prod_1").set({
      nameRu: "Крем",
      nameUz: "Krem",
      brand: "SEALUXE",
      categoryId: "skincare",
      descriptionRu: "Увлажняющий крем",
      descriptionUz: "Namlantiruvchi krem",
      priceUzs: 185000,
      originalPriceUzs: 220000,
      stock: 10,
      popularity: 95,
      imageKey: "img_cat_cosmetics",
      specs: ["Объём: 50 мл"],
      featuredTag: "bestseller",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Products, Categories & Brands: admin writes succeed, customer reads active items with aligned query, customer writes fail", async () => {
  const admDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    admDb.collection("categories").doc("skincare").set({
      nameRu: "Уход за кожей",
      nameUz: "Teri parvarishi",
      subtitleRu: "Сыворотки и кремы",
      subtitleUz: "Zardoblar va kremlar",
      imageKey: "img_cat_cosmetics",
      sortOrder: 1,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.collection("brands").doc("sealuxe").set({
      name: "SEALUXE",
      taglineRu: "Премиальный ботанический уход",
      taglineUz: "Premium botanik parvarish",
      active: true,
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.collection("products").doc("prod_sealuxe_1").set({
      nameRu: "Увлажняющая сыворотка SEALUXE",
      nameUz: "SEALUXE namlantiruvchi zardob",
      brand: "SEALUXE",
      categoryId: "skincare",
      descriptionRu: "Ботаническая формула для сияния кожи",
      descriptionUz: "Teri yorqinligi uchun botanik formula",
      priceUzs: 245000,
      originalPriceUzs: 290000,
      stock: 15,
      popularity: 98,
      imageKey: "img_hero_botanical",
      specs: ["Объём: 30 мл", "Тип кожи: Все типы"],
      featuredTag: "bestseller",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot create or edit product
  await assertFails(
    aliceDb.collection("products").doc("prod_hack").set({
      nameRu: "Hack",
      nameUz: "Hack",
      brand: "SEALUXE",
      categoryId: "skincare",
      descriptionRu: "x",
      descriptionUz: "x",
      priceUzs: 1000,
      originalPriceUzs: 1000,
      stock: 1,
      popularity: 1,
      imageKey: "img_hero_botanical",
      specs: [],
      featuredTag: "none",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer aligned query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("products").where("active", "==", true).get()
  );
  await assertFails(aliceDb.collection("products").get());

  // Admin can list all products
  await assertSucceeds(admDb.collection("products").get());

  // Product with extra @DocumentId 'id' key fails
  await assertFails(
    admDb.collection("products").doc("prod_bad_id").set({
      id: "prod_bad_id",
      nameRu: "Test",
      nameUz: "Test",
      brand: "SEALUXE",
      categoryId: "skincare",
      descriptionRu: "Desc",
      descriptionUz: "Desc",
      priceUzs: 50000,
      originalPriceUzs: 50000,
      stock: 5,
      popularity: 10,
      imageKey: "img_hero_botanical",
      specs: [],
      featuredTag: "none",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cart, Favorites, Notifications & Orders lifecycle with RBAC", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext().firestore();
  const now = pastDate(5000);

  // Cart CRUD
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("prod_1")
      .set({
        productId: "prod_1",
        nameRu: "Чай зелёный",
        nameUz: "Ko'k choy",
        brand: "NILRICH",
        priceUzs: 65000,
        originalPriceUzs: 80000,
        quantity: 2,
        imageKey: "img_cat_home_wellness",
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );

  // Favorites CRUD
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("prod_1")
      .set({
        productId: "prod_1",
        createdAt: now,
      })
  );

  // Order creation (must start in pending)
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_bad")
      .set({
        userId: ALICE_UID,
        orderNumber: "GL-2026-0001",
        customerName: "Alisher",
        customerPhone: "+998 90 123 45 67",
        city: "Tashkent",
        address: "Navoi 10",
        deliveryMethod: "delivery",
        pickupStore: "",
        paymentMethod: "cash",
        paymentStatus: "pending",
        comment: "",
        items: [{ productId: "prod_1", quantity: 2, priceUzs: 65000 }],
        subtotalUzs: 130000,
        deliveryFeeUzs: 0,
        totalUzs: 130000,
        status: "delivered",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("orders")
      .doc("ord_1")
      .set({
        userId: ALICE_UID,
        orderNumber: "GL-2026-0001",
        customerName: "Alisher",
        customerPhone: "+998 90 123 45 67",
        city: "Tashkent",
        address: "Navoi 10",
        deliveryMethod: "delivery",
        pickupStore: "",
        paymentMethod: "cash",
        paymentStatus: "pending",
        comment: "Call before delivery",
        items: [{ productId: "prod_1", quantity: 2, priceUzs: 65000 }],
        subtotalUzs: 130000,
        deliveryFeeUzs: 0,
        totalUzs: 130000,
        status: "pending",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Customer cannot confirm own order; only cancel while pending
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "confirmed",
      updatedAt: pastDate(1000),
    })
  );

  // Customer aligned query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("orders").get());

  // Admin updates order status and notifies customer
  await assertSucceeds(
    admDb.collection("orders").doc("ord_1").update({
      status: "confirmed",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    admDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set({
        userId: ALICE_UID,
        orderId: "ord_1",
        orderNumber: "GL-2026-0001",
        titleRu: "Заказ подтверждён",
        titleUz: "Buyurtma tasdiqlandi",
        bodyRu: "Ваш заказ GL-2026-0001 подтверждён.",
        bodyUz: "Sizning GL-2026-0001 buyurtmangiz tasdiqlandi.",
        status: "confirmed",
        read: false,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("RBAC strict hierarchy: SUPER_ADMIN immutable, ADMIN cannot promote/demote roles, structured addresses & terms saved cleanly", async () => {
  const superDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Super Admin creates own profile with super_admin role
  await assertSucceeds(
    superDb
      .collection("users")
      .doc(ADMIN_UID)
      .set({
        userId: ADMIN_UID,
        fullName: "Super Admin",
        email: ADMIN_EMAIL,
        phone: "+998901112233",
        city: "Ташкент",
        address: "ул. Амира Темура 10",
        savedAddresses: ["Дом: Ташкент, ул. Амира Темура 10"],
        savedAddressEntries: [
          {
            id: "addr_1",
            labelType: "home",
            customLabel: "",
            city: "Ташкент",
            fullAddress: "ул. Амира Темура 10",
            details: "кв 4",
            latitude: 41.3111,
            longitude: 69.2797,
            defaultAddress: true,
          },
        ],
        language: "ru",
        darkMode: "light",
        role: "super_admin",
        ordersCount: 0,
        totalSpentUzs: 0,
        acceptedTerms: true,
        acceptedTermsVersion: "3.0",
        acceptedTermsAt: "2026-12-16",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Regular customer Alice creates profile
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        fullName: "Alice",
        email: "alice@example.com",
        phone: "+998901234567",
        city: "Ташкент",
        address: "ул. Навои 20",
        savedAddresses: ["Дом: Ташкент, ул. Навои 20"],
        savedAddressEntries: [],
        language: "ru",
        darkMode: "light",
        role: "customer",
        ordersCount: 0,
        totalSpentUzs: 0,
        acceptedTerms: true,
        acceptedTermsVersion: "3.0",
        acceptedTermsAt: "2026-12-16",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Regular customer Bob creates profile
  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set({
        userId: BOB_UID,
        fullName: "Bob",
        email: "bob@example.com",
        phone: "+998909998877",
        city: "Самарканд",
        address: "ул. Регистан 5",
        savedAddresses: [],
        language: "uz",
        darkMode: "light",
        role: "customer",
        ordersCount: 0,
        totalSpentUzs: 0,
        acceptedTerms: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Customer cannot promote themselves or others into /admins
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      grantedBy: ALICE_UID,
      createdAt: now,
    })
  );

  // SUPER_ADMIN promotes Alice to ADMIN
  await assertSucceeds(
    superDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      grantedBy: ADMIN_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(1000),
    })
  );

  // Promoted ADMIN Alice CANNOT promote Bob to ADMIN
  await assertFails(
    aliceDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      grantedBy: ALICE_UID,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      role: "admin",
      updatedAt: pastDate(1000),
    })
  );

  // Promoted ADMIN Alice CANNOT demote or modify SUPER_ADMIN
  await assertFails(
    aliceDb.collection("users").doc(ADMIN_UID).update({
      role: "customer",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(ADMIN_UID).delete());

  // SUPER_ADMIN cannot be demoted even by super_admin profile update
  await assertFails(
    superDb.collection("users").doc(ADMIN_UID).update({
      role: "customer",
      updatedAt: pastDate(1000),
    })
  );

  // SUPER_ADMIN can demote ADMIN Alice back to CUSTOMER
  await assertSucceeds(superDb.collection("admins").doc(ALICE_UID).delete());
  await assertSucceeds(
    superDb.collection("users").doc(ALICE_UID).update({
      role: "customer",
      updatedAt: pastDate(500),
    })
  );
});

test("Reviews: signed-in read, owner create/update with immutable fields, cross-user tamper denied, owner or admin delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext().firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate(4000);
  const reviewId = `rev_${ALICE_UID}_prod_1`;

  await assertFails(unauthDb.collection("reviews").get());

  // Cannot create review impersonating another user
  await assertFails(
    bobDb.collection("reviews").doc("rev_spoof").set({
      productId: "prod_1",
      productNameRu: "Крем",
      productNameUz: "Krem",
      userId: ALICE_UID,
      authorName: "Spoof",
      rating: 5,
      comment: "Fake",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid owner create
  await assertSucceeds(
    aliceDb.collection("reviews").doc(reviewId).set({
      productId: "prod_1",
      productNameRu: "Крем",
      productNameUz: "Krem",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      comment: "Отличный крем",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in user can read reviews
  await assertSucceeds(bobDb.collection("reviews").get());

  // Cross-user update and delete denied
  await assertFails(
    bobDb.collection("reviews").doc(reviewId).update({
      rating: 1,
      comment: "Spam",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("reviews").doc(reviewId).delete());

  // Owner cannot change immutable productId or userId
  await assertFails(
    aliceDb.collection("reviews").doc(reviewId).update({
      productId: "prod_2",
      updatedAt: pastDate(1000),
    })
  );

  // Owner valid update
  await assertSucceeds(
    aliceDb.collection("reviews").doc(reviewId).update({
      rating: 4,
      comment: "Обновлённый отзыв",
      updatedAt: pastDate(1000),
    })
  );

  // Owner or admin can delete
  await assertSucceeds(aliceDb.collection("reviews").doc(reviewId).delete());

  await assertSucceeds(
    bobDb.collection("reviews").doc("rev_bob_prod_1").set({
      productId: "prod_1",
      productNameRu: "Крем",
      productNameUz: "Krem",
      userId: BOB_UID,
      authorName: "Bob",
      rating: 2,
      comment: "Admin can moderate",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(admDb.collection("reviews").doc("rev_bob_prod_1").delete());
});


