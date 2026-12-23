const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_andy";
const ADMIN_EMAIL = "Andyzebua45@gmail.com";
const STAFF_UID = "staff_budi";
const STAFF_EMAIL = "budi.reporter@gmail.com";
const PUBLIC_UID = "public_sari";
const PUBLIC_EMAIL = "sari.reader@gmail.com";
const OTHER_UID = "other_user";
const OTHER_EMAIL = "other@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

async function seedEmployee(uid = STAFF_UID, email = STAFF_EMAIL, status = "ACTIVE") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("employees").doc(uid).set({
      userId: uid,
      fullName: "Budi Ndruru",
      email,
      division: "REPORTER",
      position: "Wartawan Senior",
      status,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("news_articles").where("status", "in", ["PUBLISHED", "BREAKING"]).get());
  await assertFails(db.collection("live_broadcasts").where("status", "in", ["LIVE", "SCHEDULED", "ENDED"]).get());
  await assertFails(db.collection("portal_menus").where("portalTarget", "==", "PUBLIK").get());
  await assertFails(db.collection("system_config").doc("media_group_main").get());
  await assertFails(db.collection("recruitment_applications").where("applicantUid", "==", PUBLIC_UID).get());
});

test("Email spoofing attack (email_verified: false) is rejected for Admin access", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofDb.collection("system_config").doc("media_group_main").set({
      updatedByUid: "spoof_uid",
      mediaName: "Fake Media",
      tagline: "Spoof",
      breakingTicker: "Spoof",
      officialEmail: ADMIN_EMAIL,
      defaultStreamUrl: "",
      recruitmentOpen: true,
      maintenanceMode: false,
      announcement: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Spoofer",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Users: public user cannot self-assign ADMIN, can only read own profile", async () => {
  const publicDb = testEnv.authenticatedContext(PUBLIC_UID, { email: PUBLIC_EMAIL, email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: OTHER_EMAIL, email_verified: true }).firestore();

  await assertFails(
    publicDb.collection("users").doc(PUBLIC_UID).set({
      userId: PUBLIC_UID,
      displayName: "Sari",
      email: PUBLIC_EMAIL,
      role: "ADMIN",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    publicDb.collection("users").doc(PUBLIC_UID).set({
      userId: PUBLIC_UID,
      displayName: "Sari",
      email: PUBLIC_EMAIL,
      role: "PUBLIC",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertFails(otherDb.collection("users").doc(PUBLIC_UID).get());
  await assertSucceeds(publicDb.collection("users").doc(PUBLIC_UID).update({
    displayName: "Sari Nias",
    updatedAt: pastDate(1000),
  }));
  await assertFails(publicDb.collection("users").doc(PUBLIC_UID).update({
    role: "EMPLOYEE",
    updatedAt: pastDate(1000),
  }));
});

test("Verified Admin can manage system_config, employees, and portal_menus", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    adminDb.collection("system_config").doc("media_group_main").set({
      updatedByUid: ADMIN_UID,
      mediaName: "Media Group Berita Nias",
      tagline: "Cepat, Akurat, Terpercaya dari Pulau Nias",
      breakingTicker: "Liputan khusus festival budaya Bawomataluo berlangsung meriah.",
      officialEmail: ADMIN_EMAIL,
      defaultStreamUrl: "https://beritanias.example.com/live",
      recruitmentOpen: true,
      maintenanceMode: false,
      announcement: "Pendaftaran karyawan baru telah dibuka.",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    adminDb.collection("employees").doc(STAFF_UID).set({
      userId: STAFF_UID,
      fullName: "Budi Ndruru",
      email: STAFF_EMAIL,
      division: "REPORTER",
      position: "Wartawan Senior",
      status: "ACTIVE",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    adminDb.collection("portal_menus").doc("menu_live").set({
      updatedByUid: ADMIN_UID,
      label: "Live Berita",
      subtitle: "Siaran langsung studio & lapangan",
      portalTarget: "PUBLIK",
      routeKey: "live",
      iconName: "live_tv",
      enabled: true,
      sortOrder: 1,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );
});

test("News articles: employee publishes, public queries published/breaking & increments views only", async () => {
  await seedEmployee();
  const staffDb = testEnv.authenticatedContext(STAFF_UID, { email: STAFF_EMAIL, email_verified: true }).firestore();
  const publicDb = testEnv.authenticatedContext(PUBLIC_UID, { email: PUBLIC_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    staffDb.collection("news_articles").doc("art_1").set({
      authorUid: STAFF_UID,
      authorName: "Budi Ndruru",
      title: "Pembangunan Pelabuhan Gunungsitoli Dipercepat",
      summary: "Pemerintah daerah meninjau kesiapan dermaga baru.",
      body: "Laporan lengkap pembangunan fasilitas pelabuhan utama di Kota Gunungsitoli untuk mendorong ekonomi kepulauan.",
      category: "NIAS",
      imageKey: "hero",
      status: "BREAKING",
      views: 0,
      publishedLocation: "Gunungsitoli",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Public cannot create article
  await assertFails(
    publicDb.collection("news_articles").doc("art_2").set({
      authorUid: PUBLIC_UID,
      authorName: "Sari",
      title: "Berita Palsu",
      summary: "Coba posting tanpa izin",
      body: "Isi berita percobaan yang harus ditolak.",
      category: "TERKINI",
      imageKey: "hero",
      status: "PUBLISHED",
      views: 0,
      publishedLocation: "Nias",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Public aligned query succeeds; unfiltered query fails
  await assertSucceeds(publicDb.collection("news_articles").where("status", "in", ["PUBLISHED", "BREAKING"]).get());
  await assertFails(publicDb.collection("news_articles").get());

  // Public can increment views by exactly +1, cannot edit title
  await assertSucceeds(publicDb.collection("news_articles").doc("art_1").update({ views: 1 }));
  await assertFails(publicDb.collection("news_articles").doc("art_1").update({ views: 99 }));
  await assertFails(publicDb.collection("news_articles").doc("art_1").update({ title: "Diubah Publik", updatedAt: pastDate(1000) }));

  // Employee cannot write future timestamp
  await assertFails(
    staffDb.collection("news_articles").doc("art_1").update({
      title: "Judul Baru",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    staffDb.collection("news_articles").doc("art_id_trap").set({
      id: "art_id_trap",
      authorUid: STAFF_UID,
      authorName: "Budi Ndruru",
      title: "ID Trap",
      summary: "Harus ditolak",
      body: "Dokumen dengan id field tidak boleh lolos.",
      category: "NIAS",
      imageKey: "hero",
      status: "DRAFT",
      views: 0,
      publishedLocation: "Nias",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Live broadcasts: employee creates/updates status, public watches and increments viewers", async () => {
  await seedEmployee();
  const staffDb = testEnv.authenticatedContext(STAFF_UID, { email: STAFF_EMAIL, email_verified: true }).firestore();
  const publicDb = testEnv.authenticatedContext(PUBLIC_UID, { email: PUBLIC_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    staffDb.collection("live_broadcasts").doc("live_1").set({
      hostUid: STAFF_UID,
      hostName: "Budi Ndruru",
      title: "Live Studio Berita Nias Malam",
      description: "Sorotan peristiwa penting seputar Kepulauan Nias.",
      streamUrl: "https://youtube.com/live/beritanias",
      category: "BERITA UTAMA",
      status: "LIVE",
      viewerCount: 0,
      location: "Studio Gunungsitoli",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Reject unsafe javascript: URL
  await assertFails(
    staffDb.collection("live_broadcasts").doc("live_bad").set({
      hostUid: STAFF_UID,
      hostName: "Budi Ndruru",
      title: "Bad URL",
      description: "Unsafe stream URL",
      streamUrl: "javascript:alert(1)",
      category: "UMUM",
      status: "LIVE",
      viewerCount: 0,
      location: "Nias",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(publicDb.collection("live_broadcasts").where("status", "in", ["LIVE", "SCHEDULED", "ENDED"]).get());
  await assertSucceeds(publicDb.collection("live_broadcasts").doc("live_1").update({ viewerCount: 1 }));
  await assertFails(publicDb.collection("live_broadcasts").doc("live_1").update({ status: "ENDED", updatedAt: pastDate(1000) }));
});

test("Attendance logs: immutable, email-verified owner only or Admin", async () => {
  const staffDb = testEnv.authenticatedContext(STAFF_UID, { email: STAFF_EMAIL, email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: OTHER_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    staffDb.collection("attendance_logs").doc("log_1").set({
      userId: STAFF_UID,
      employeeName: "Budi Ndruru",
      email: STAFF_EMAIL,
      actionType: "CHECK_IN",
      shiftNote: "Liputan pagi Gunungsitoli",
      location: "Kantor Redaksi",
      createdAt: pastDate(5000),
    })
  );

  // Cannot spoof another email
  await assertFails(
    staffDb.collection("attendance_logs").doc("log_spoof").set({
      userId: STAFF_UID,
      employeeName: "Budi",
      email: ADMIN_EMAIL,
      actionType: "CHECK_IN",
      shiftNote: "Spoof",
      location: "Kantor",
      createdAt: pastDate(5000),
    })
  );

  // Cannot modify existing log
  await assertFails(staffDb.collection("attendance_logs").doc("log_1").update({ actionType: "CHECK_OUT" }));

  // Cross-user read blocked; admin list allowed
  await assertFails(otherDb.collection("attendance_logs").doc("log_1").get());
  await assertSucceeds(staffDb.collection("attendance_logs").where("userId", "==", STAFF_UID).get());
  await assertSucceeds(adminDb.collection("attendance_logs").get());
});

test("Recruitment applications: PII isolated to applicant and Admin, only Admin reviews", async () => {
  const applicantDb = testEnv.authenticatedContext(PUBLIC_UID, { email: PUBLIC_EMAIL, email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: OTHER_EMAIL, email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    applicantDb.collection("recruitment_applications").doc("app_1").set({
      applicantUid: PUBLIC_UID,
      fullName: "Sari Lase",
      email: PUBLIC_EMAIL,
      phone: "081234567890",
      division: "REPORTER",
      education: "S1 Ilmu Komunikasi",
      experience: "2 tahun jurnalis kampus",
      portfolioUrl: "https://portfolio.example.com/sari",
      motivation: "Ingin berkontribusi menghadirkan informasi terpercaya bagi masyarakat Pulau Nias.",
      status: "NEW",
      reviewNote: "",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Cross-user PII read rejected
  await assertFails(otherDb.collection("recruitment_applications").doc("app_1").get());
  await assertFails(otherDb.collection("recruitment_applications").get());

  // Applicant cannot self-accept
  await assertFails(
    applicantDb.collection("recruitment_applications").doc("app_1").update({
      status: "ACCEPTED",
      reviewNote: "Auto approve",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can list and update review status
  await assertSucceeds(adminDb.collection("recruitment_applications").get());
  await assertSucceeds(
    adminDb.collection("recruitment_applications").doc("app_1").update({
      status: "ACCEPTED",
      reviewNote: "Jadwal wawancara Senin pukul 10.00 WIB",
      updatedAt: pastDate(1000),
    })
  );
});

test("Employee cannot edit ADMIN portal menus", async () => {
  await seedEmployee();
  const staffDb = testEnv.authenticatedContext(STAFF_UID, { email: STAFF_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    staffDb.collection("portal_menus").doc("menu_staff_ok").set({
      updatedByUid: STAFF_UID,
      label: "Jadwal Liputan",
      subtitle: "Agenda redaksi harian",
      portalTarget: "KARYAWAN",
      routeKey: "staff_schedule",
      iconName: "newspaper",
      enabled: true,
      sortOrder: 5,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  await assertFails(
    staffDb.collection("portal_menus").doc("menu_admin_deny").set({
      updatedByUid: STAFF_UID,
      label: "Kontrol Admin",
      subtitle: "Percobaan akses",
      portalTarget: "ADMIN",
      routeKey: "admin_override",
      iconName: "admin_panel_settings",
      enabled: true,
      sortOrder: 1,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );
});
