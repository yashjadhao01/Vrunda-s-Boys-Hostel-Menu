const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_yash_uid";
const OWNER_EMAIL = "yashjadhao8151@gmail.com";
const STUDENT_UID = "student_rahul_uid";
const STUDENT_EMAIL = "student@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb(emailVerified = true) {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: emailVerified,
    })
    .firestore();
}

function studentDb() {
  return testEnv
    .authenticatedContext(STUDENT_UID, {
      email: STUDENT_EMAIL,
      email_verified: true,
    })
    .firestore();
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

test("Unauthenticated user: cannot read or write weeklyMenu or messConfig", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("weeklyMenu").where("hostelId", "==", "vrunda_boys_hostel").get());
  await assertFails(unauth.collection("weeklyMenu").doc("monday").get());
  await assertFails(unauth.collection("messConfig").doc("timings").get());
  await assertFails(
    unauth.collection("weeklyMenu").doc("monday").set({
      hostelId: "vrunda_boys_hostel",
      dayOfWeek: "Monday",
      dayOrder: 1,
      breakfast: "Shabudana Khichadi + Dahi",
      lunch: "Dal Methi + Rajma Sabji",
      tea: "Masala Chai",
      dinner: "Alo Matar Rassa + Dal",
      updatedBy: OWNER_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner with verified email: valid create & partial update on weeklyMenu succeed", async () => {
  const db = ownerDb(true);
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    db.collection("weeklyMenu").doc("monday").set({
      hostelId: "vrunda_boys_hostel",
      dayOfWeek: "Monday",
      dayOrder: 1,
      breakfast: "Shabudana Khichadi + Dahi",
      lunch: "Dal Methi + Rajma Sabji + Dal + Jeera Rice + Papad + Chapati",
      tea: "Hot Masala Chai & Biscuits",
      dinner: "Alo Matar Rassa + Dal + Rice + Chapati + Salad",
      specialNote: "Fresh curd served",
      updatedBy: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update matching Kotlin repository
  await assertSucceeds(
    db.collection("weeklyMenu").doc("monday").update({
      breakfast: "Shabudana Khichadi + Dahi + Banana",
      specialNote: "Extra fruit",
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    db.collection("weeklyMenu").doc("tuesday").set({
      hostelId: "vrunda_boys_hostel",
      dayOfWeek: "Tuesday",
      dayOrder: 2,
      breakfast: "Upama / Dhokla",
      lunch: "Aakha Masur",
      tea: "",
      dinner: "Patta Kobi",
      ghostField: "hack",
      updatedBy: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId 'id' leakage in document payload
  await assertFails(
    db.collection("weeklyMenu").doc("wednesday").set({
      id: "wednesday",
      hostelId: "vrunda_boys_hostel",
      dayOfWeek: "Wednesday",
      dayOrder: 3,
      breakfast: "Idli + Sambar",
      lunch: "Bhendi Masala",
      tea: "",
      dinner: "Pav Bhaji",
      updatedBy: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation on update
  await assertFails(
    db.collection("weeklyMenu").doc("monday").update({
      createdAt: new Date(Date.now() - 500),
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Email spoofing: owner email with email_verified=false is rejected", async () => {
  const spoofedOwner = ownerDb(false);
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofedOwner.collection("weeklyMenu").doc("monday").set({
      hostelId: "vrunda_boys_hostel",
      dayOfWeek: "Monday",
      dayOrder: 1,
      breakfast: "Spoofed",
      lunch: "Spoofed",
      tea: "",
      dinner: "Spoofed",
      updatedBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Non-owner signed-in student: can read filtered menu & timings, cannot modify or write", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("weeklyMenu").doc("monday").set({
      hostelId: "vrunda_boys_hostel",
      dayOfWeek: "Monday",
      dayOrder: 1,
      breakfast: "Shabudana Khichadi + Dahi",
      lunch: "Dal Methi + Rajma Sabji",
      tea: "Chai",
      dinner: "Alo Matar Rassa",
      updatedBy: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    });
    await admin.collection("messConfig").doc("timings").set({
      hostelName: "Vrunda's Boys Hostel",
      breakfastStartMin: 420,
      breakfastEndMin: 540,
      lunchStartMin: 720,
      lunchEndMin: 870,
      teaStartMin: 960,
      teaEndMin: 1080,
      dinnerStartMin: 1140,
      dinnerEndMin: 1260,
      updatedBy: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    });
  });

  const student = studentDb();
  // Filtered list query matches Kotlin repository
  await assertSucceeds(
    student.collection("weeklyMenu").where("hostelId", "==", "vrunda_boys_hostel").get()
  );
  await assertSucceeds(student.collection("messConfig").doc("timings").get());

  // Unfiltered list query must fail
  await assertFails(student.collection("weeklyMenu").get());

  // Student cannot update menu or timings
  await assertFails(
    student.collection("weeklyMenu").doc("monday").update({
      breakfast: "Pizza",
      updatedBy: STUDENT_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    student.collection("messConfig").doc("timings").update({
      breakfastStartMin: 480,
      updatedBy: STUDENT_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner: messConfig timings create, update, and invalid window bounds", async () => {
  const db = ownerDb(true);
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    db.collection("messConfig").doc("timings").set({
      hostelName: "Vrunda's Boys Hostel",
      breakfastStartMin: 420,
      breakfastEndMin: 540,
      lunchStartMin: 720,
      lunchEndMin: 870,
      teaStartMin: 960,
      teaEndMin: 1080,
      dinnerStartMin: 1140,
      dinnerEndMin: 1260,
      updatedBy: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.collection("messConfig").doc("timings").update({
      dinnerEndMin: 1290,
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject overlapping/invalid timing window (end <= start)
  await assertFails(
    db.collection("messConfig").doc("timings").update({
      breakfastStartMin: 600,
      breakfastEndMin: 540,
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
