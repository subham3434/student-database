const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hit_001";
const BOB_UID = "bob_hit_002";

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

const past = () => new Date(Date.now() - 5000);
const future = () => new Date(Date.now() + 60000);

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("students").doc("s1").set({
      studentCode: "HIT-IT-001",
      fullName: "Test Student",
      email: "test@hit.edu.in",
      phone: "9876543210",
      departmentCode: "IT",
      courseCode: "BTECH-IT",
      academicYear: "2024-25",
      semester: 5,
      registrationNumber: "22101104001",
      enrollmentDate: "2022-08-01",
      status: "ACTIVE",
      createdAt: past(),
      updatedAt: past(),
    })
  );
});

test("UserProfile: owner create, partial update, immutable createdAt, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      displayName: "Subham Ranjan Basak",
      email: "subham@hit.edu.in",
      institution: "Haldia Institute of Technology",
      department: "IT",
      workspaceMode: "ADMIN",
      sidebarCollapsed: false,
      reducedMotion: false,
      emailNotifications: true,
      attendanceAlerts: true,
      examReminders: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      workspaceMode: "FACULTY",
      sidebarCollapsed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid workspaceMode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      workspaceMode: "SUPERADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Students CRUD: valid payload, partial update, @DocumentId exclusion, future timestamp & bounds denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = past();
  const studentsRef = aliceDb.collection("users").doc(ALICE_UID).collection("students");

  // Empty collection list succeeds for owner
  await assertSucceeds(studentsRef.get());

  // Valid create (no `id` key)
  await assertSucceeds(
    studentsRef.doc("stu_01").set({
      studentCode: "HIT-IT-2201",
      fullName: "Subham Ranjan Basak",
      email: "subham.basak@hit.edu.in",
      phone: "9876543210",
      dateOfBirth: "2003-04-12",
      gender: "Male",
      address: "Haldia, West Bengal",
      departmentCode: "IT",
      courseCode: "BTECH-IT",
      academicYear: "2024-25",
      semester: 6,
      registrationNumber: "22101104001",
      enrollmentDate: "2022-08-10",
      status: "ACTIVE",
      gpa: 8.9,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    studentsRef.doc("stu_01").update({
      semester: 7,
      gpa: 9.1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject writing extra `id` field
  await assertFails(
    studentsRef.doc("stu_02").set({
      id: "stu_02",
      studentCode: "HIT-IT-2202",
      fullName: "Extra ID",
      email: "extra@hit.edu.in",
      phone: "9876543210",
      departmentCode: "IT",
      courseCode: "BTECH-IT",
      academicYear: "2024-25",
      semester: 5,
      registrationNumber: "22101104002",
      enrollmentDate: "2022-08-10",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    studentsRef.doc("stu_03").set({
      studentCode: "HIT-IT-2203",
      fullName: "Future Student",
      email: "future@hit.edu.in",
      phone: "9876543210",
      departmentCode: "IT",
      courseCode: "BTECH-IT",
      academicYear: "2024-25",
      semester: 5,
      registrationNumber: "22101104003",
      enrollmentDate: "2022-08-10",
      status: "ACTIVE",
      createdAt: future(),
      updatedAt: future(),
    })
  );

  // Reject GPA out of bounds (> 10)
  await assertFails(
    studentsRef.doc("stu_01").update({
      gpa: 12.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_01").delete());

  // Owner delete succeeds
  await assertSucceeds(studentsRef.doc("stu_01").delete());
});

test("Academic, Attendance, Faculty, Marks, Notifications & ActivityLogs owner access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const root = aliceDb.collection("users").doc(ALICE_UID);
  const ts = past();

  await assertSucceeds(
    root.collection("departments").doc("dept_it").set({
      code: "IT",
      name: "Information Technology",
      hodName: "Dr. A. K. Banerjee",
      description: "B.Tech IT Department",
      studentCapacity: 180,
      establishedYear: 1998,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("courses").doc("crs_btech_it").set({
      code: "BTECH-IT",
      name: "B.Tech Information Technology",
      departmentCode: "IT",
      durationYears: 4,
      totalSemesters: 8,
      degreeType: "UG",
      credits: 160,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("subjects").doc("sub_dbms").set({
      code: "IT-501",
      name: "Database Management Systems",
      departmentCode: "IT",
      courseCode: "BTECH-IT",
      semester: 5,
      credits: 4,
      subjectType: "CORE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("faculty").doc("fac_01").set({
      facultyCode: "FAC-IT-01",
      fullName: "Prof. S. Chatterjee",
      email: "schatterjee@hit.edu.in",
      phone: "9830012345",
      designation: "Associate Professor",
      departmentCode: "IT",
      specialization: "Databases & Java",
      assignedSubjects: "IT-501, IT-502",
      qualification: "Ph.D.",
      joiningDate: "2015-07-01",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("attendance").doc("att_01").set({
      studentId: "stu_01",
      studentCode: "HIT-IT-2201",
      studentName: "Subham Ranjan Basak",
      departmentCode: "IT",
      subjectCode: "IT-501",
      date: "2026-12-22",
      monthKey: "2026-12",
      status: "PRESENT",
      remarks: "On time",
      markedBy: "Prof. S. Chatterjee",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("examinations").doc("exam_01").set({
      title: "Mid-Semester DBMS Exam",
      courseCode: "BTECH-IT",
      departmentCode: "IT",
      semester: 5,
      subjectCode: "IT-501",
      examDate: "2026-12-28",
      maxMarks: 100,
      passMarks: 40,
      examType: "MID_SEM",
      status: "UPCOMING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("marks").doc("mark_01").set({
      examId: "exam_01",
      examTitle: "Mid-Semester DBMS Exam",
      studentId: "stu_01",
      studentCode: "HIT-IT-2201",
      studentName: "Subham Ranjan Basak",
      departmentCode: "IT",
      subjectCode: "IT-501",
      marksObtained: 88,
      maxMarks: 100,
      grade: "A+",
      gradePoint: 9.0,
      passed: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject marks exceeding maxMarks
  await assertFails(
    root.collection("marks").doc("mark_bad").set({
      examId: "exam_01",
      examTitle: "Mid-Semester DBMS Exam",
      studentId: "stu_01",
      studentCode: "HIT-IT-2201",
      studentName: "Subham Ranjan Basak",
      departmentCode: "IT",
      subjectCode: "IT-501",
      marksObtained: 110,
      maxMarks: 100,
      grade: "O",
      gradePoint: 10.0,
      passed: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("notifications").doc("notif_01").set({
      title: "Mid-Sem Exam Scheduled",
      message: "DBMS Mid-Sem scheduled for Dec 28.",
      category: "EXAM",
      unread: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    root.collection("activity_logs").doc("log_01").set({
      action: "CREATE",
      entityType: "STUDENT",
      entityName: "Subham Ranjan Basak",
      actorName: "Admin",
      details: "Enrolled in B.Tech IT",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
