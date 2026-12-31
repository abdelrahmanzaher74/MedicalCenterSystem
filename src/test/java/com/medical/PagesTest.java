package com.medical;

import static com.medical.Site.arabicPage;
import static com.medical.Site.demo;
import static com.medical.Site.form;
import static com.medical.Site.page;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medical.Site.Answer;
import com.medical.model.Appointment;
import com.medical.model.Doctor;
import com.medical.model.MedicalService;
import com.medical.model.Patient;
import com.medical.model.PaymentMethod;
import com.medical.model.SignedIn;
import com.medical.service.AccountService;
import com.medical.service.AppointmentService;
import com.medical.service.BillService;
import com.medical.service.PatientService;
import com.medical.util.Database;
import com.medical.util.WordsTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Opens the pages like a browser, as every role. */
class PagesTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Cairo"));
    private static final List<String> ALL_PAGES = List.of("my", "schedule", "patient?id=1", "blood", "dashboard", "appointments",
            "patients", "doctors", "staff", "equipment", "maintenance", "reports", "accounts", "account", "operations", "bills");
    private static final Map<String, List<String>> ALLOWED = Map.of(
            "patient", List.of("my", "bills", "account"),
            "doctor", List.of("schedule", "operations", "patient?id=1", "blood", "account"),
            "reception", List.of("dashboard", "appointments", "patients", "patient?id=1", "doctors", "blood", "operations", "bills", "account"),
            "admin", List.of("dashboard", "operations", "bills", "appointments", "patients", "patient?id=1", "doctors", "staff", "equipment", "maintenance", "reports", "blood", "account"));

    /** The value of a link like bill?id=5 in a page. */
    private static String idIn(String page, String link) {
        Matcher found = Pattern.compile(Pattern.quote(link) + "(\\d+)").matcher(page);
        assertTrue(found.find(), "no " + link + " in the page");
        return found.group(1);
    }

    /** The real admin is created a moment after the site starts. */
    private static String admin() throws InterruptedException {
        page(null, "health");
        for (int i = 0; i < 100; i++) {
            Answer answer = Site.api(null, "POST", "login", "{\"username\":\"boss\",\"password\":\"" + Site.ADMIN_PASSWORD + "\"}");
            if (answer.status() == 200) {
                return answer.json().getAsJsonObject().get("token").getAsString();
            }
            Thread.sleep(300);
        }
        throw new AssertionError("no admin");
    }

    private static String ssn() {
        return String.valueOf(10_000_000_000L + Math.abs(UUID.randomUUID().getMostSignificantBits() % 10_000_000_000L));
    }

    @Test
    void everyRoleOpensItsPagesAndNoOthers() {
        ALLOWED.forEach((role, allowed) -> {
            String token = demo(role);
            for (String path : ALL_PAGES) {
                Answer answer = page(token, path);
                if (allowed.contains(path)) {
                    // Patient 1 is not always a patient of the demo doctor
                    assertTrue(answer.status() == 200 || path.startsWith("patient?") && role.equals("doctor") && answer.status() == 404,
                            role + " " + path + " " + answer.status() + answer.body());
                } else {
                    assertEquals(403, answer.status(), role + " " + path);
                }
            }
        });
        for (String path : ALL_PAGES) {
            assertTrue(page(null, path).location().endsWith("/login"), path);
        }
        assertEquals(404, page(demo("admin"), "WEB-INF/pages/staff.jsp").status());
        assertEquals(404, page(null, "nothing/here").status());
        assertEquals("ok", page(null, "health").body());
    }

    @Test
    void signingInOnTheSiteKeepsASafeCookie() {
        Answer answer = form(null, "login", Map.of("username", "demo-reception", "password", "Demo123"));
        assertEquals(302, answer.status());
        assertTrue(answer.cookie().contains("HttpOnly") && answer.cookie().contains("SameSite=Lax"), answer.cookie());
        Answer wrong = form(null, "login", Map.of("username", "demo-reception", "password", "Demo124"));
        assertEquals(401, wrong.status());
        assertTrue(wrong.body().contains("The username or the password is wrong"));
        assertFalse(wrong.body().contains("Demo124"), "a password never comes back in the page");
    }

    @Test
    void anUpdateNeverMixesNewPagesWithTheOldDesign() {
        String login = page(null, "login").body();
        Matcher design = Pattern.compile("assets/(site\\.css\\?v=[0-9a-f]+)\"").matcher(login);
        assertTrue(design.find(), login);
        assertEquals(200, page(null, "assets/" + design.group(1)).status());
        assertFalse(login.contains("?v=\""));
    }

    @Test
    void readingPagesLeavesNoCookies() {
        for (Answer answer : List.of(page(null, "login"), page(null, "nothing/here"), page(demo("reception"), "dashboard"))) {
            assertNull(answer.cookie());
        }
    }

    @Test
    void formsFromOtherSitesAreRefused() {
        String reception = demo("reception");
        Map<String, String> fields = Map.of("action", "save", "name", "Sent From Outside");
        assertEquals(403, form(reception, "patients", fields, "cross-site").status());
        assertEquals(403, form(reception, "patients", fields, null).status());
        assertTrue(PatientService.search("Sent From Outside").isEmpty());
    }

    @Test
    void whatPeopleTypeIsNeverRunAsCode() throws InterruptedException {
        String admin = admin();
        String attack = "\"'><script>alert(1)</script>";
        String shown = "&lt;script&gt;";
        Answer added = form(admin, "patients", Map.of("action", "save", "name", attack, "address", attack, "ssn", ssn()));
        assertEquals(302, added.status(), added.body());
        String file = added.location().substring(added.location().lastIndexOf('/') + 1);
        int patient = Integer.parseInt(file.replaceAll(".*id=", ""));
        assertEquals(302, form(admin, "staff", Map.of("action", "save", "name", attack, "ssn", ssn(), "departmentId", "1")).status());
        assertEquals(302, form(admin, "equipment", Map.of("action", "save", "name", attack, "model", "x", "price", "5", "interval", "1 month")).status());
        assertEquals(302, form(admin, "doctors", Map.of("action", "save", "name", attack, "specialization", attack, "ssn", ssn(), "departmentId", "1", "price", "5")).status());

        for (String path : List.of(file, "patients", "patients?edit=" + patient, "patients?q=%22%3E%3Cscript%3E", "staff", "equipment", "maintenance", "doctors",
                "appointments?patientId=" + patient, "appointments?day=%22%3E%3Cscript%3E")) {
            Answer answer = page(admin, path);
            assertEquals(200, answer.status(), path);
            assertFalse(answer.body().contains("<script>") || answer.body().contains("\"><script"), path);
        }
        assertTrue(page(admin, file).body().contains(shown));
        Answer refused = form(admin, "patients", Map.of("action", "save", "name", attack, "phone", attack));
        assertEquals(400, refused.status());
        assertFalse(refused.body().contains("<script>"));
        assertTrue(refused.body().contains(shown), "the form keeps what the person typed");
        PatientService.delete(patient);
    }

    @Test
    void receptionAddsAPatientAndBooks() {
        String reception = demo("reception");
        String ssn = ssn();
        Answer added = form(reception, "patients", Map.of("action", "save", "name", "منى سمير", "ssn", ssn, "phone", "01000000077", "bloodTypeId", "2"));
        String id = added.location().replaceAll(".*id=", "");
        assertTrue(page(reception, "patients?q=" + ssn).body().contains("منى سمير"));
        assertEquals(409, form(reception, "patients", Map.of("action", "save", "name", "Someone Else", "ssn", ssn)).status());

        LocalDate day = TODAY.plusDays(12);
        String form = page(reception, "appointments?patientId=" + id + "&doctorId=1&date=" + day).body();
        String time = form.replaceAll("(?s).*?name=\"time\" value=\"([^\"]+)\".*", "$1");
        Answer booked = form(reception, "appointments", Map.of("action", "book", "patientId", id, "doctorId", "1", "time", time, "methodId", "2", "serviceId", "1"));
        assertEquals(302, booked.status(), booked.body());
        String list = page(reception, "appointments?day=" + day).body();
        assertTrue(list.contains("منى سمير") && list.contains("Heart check (ECG)"));

        assertFalse(page(reception, "patient?id=" + id).body().contains("Long-term diseases"), "reception does not see medical details");
        assertEquals(404, form(reception, "patient", Map.of("action", "add", "id", id, "diseaseId", "1")).status());
        assertEquals(403, form(reception, "doctors", Map.of("action", "save")).status());
    }

    @Test
    void anOperationFromTheRequestToTheReport() {
        String reception = demo("reception");
        String doctor = demo("doctor");
        String username = Site.newUsername();
        assertEquals(302, form(null, "signup", Map.of("name", "Waits For Surgery", "username", username, "password", "made-up-1")).status());
        String patient = Site.token(username, "made-up-1");
        String id = String.valueOf(PatientService.search("waits for surgery").get(0).getId());

        assertEquals(404, page(doctor, "patient?id=" + id).status(), "not yet a patient of this doctor");
        LocalDate day = TODAY.plusDays(20);
        String time = page(patient, "my?doctorId=1&date=" + day).body().replaceAll("(?s).*?name=\"time\" value=\"([^\"]+)\".*", "$1");
        assertEquals(302, form(patient, "my", Map.of("action", "book", "doctorId", "1", "time", time, "methodId", "1")).status());

        assertEquals(302, form(doctor, "patient", Map.of("action", "operate", "id", id, "operationName", "Made-up repair", "minutes", "60", "requestNote", "Soon please")).status());
        assertTrue(page(patient, "my").body().contains("Reception will choose the day and tell you."));
        assertTrue(page(reception, "dashboard").body().contains("Soon please"));
        String board = page(reception, "operations").body();
        String operation = board.substring(0, board.indexOf("Made-up repair")).replaceAll("(?s).*id=\"o(\\d+)\".*", "$1");

        String free = page(reception, "operations?plan=" + operation + "&day=" + day).body();
        assertTrue(free.contains("data-at=\"08:00\"") && free.contains("Made-up repair"));
        Map<String, String> plan = Map.of("action", "plan", "plan", operation, "day", day.toString(), "at", "08:00", "roomId", "2", "minutes", "60", "price", "1000",
                "instructions", "Come early");
        assertEquals(403, form(doctor, "operations", plan).status());
        assertEquals(302, form(reception, "operations", plan).status());
        String mine = page(patient, "my").body();
        assertTrue(mine.contains("Come early") && mine.contains("Room 2"));
        assertTrue(page(doctor, "schedule?day=" + day).body().contains("Made-up repair"));

        String bill = idIn(page(patient, "bills").body(), "bill?id=");
        assertEquals(404, page(Site.newPatient("Curious"), "bill?id=" + bill).status(), "a bill is private");
        assertEquals(403, form(patient, "bill", Map.of("action", "pay", "id", bill, "amount", "1000", "methodId", "1")).status());
        assertEquals(409, form(reception, "bill", Map.of("action", "pay", "id", bill, "amount", "1001", "methodId", "1")).status());
        assertEquals(302, form(reception, "bill", Map.of("action", "pay", "id", bill, "amount", "400", "methodId", "1")).status());
        assertTrue(page(patient, "bill?id=" + bill).body().contains("600 EGP"));
        assertEquals(409, form(reception, "operations", Map.of("action", "cancel", "id", operation)).status(), "the money goes back first");
        String payment = page(reception, "bill?id=" + bill).body().replaceAll("(?s).*name=\"paymentId\" value=\"(\\d+)\".*", "$1");
        assertEquals(302, form(reception, "bill", Map.of("action", "return", "id", bill, "paymentId", payment)).status());
        assertEquals(302, form(reception, "operations", Map.of("action", "cancel", "id", operation)).status());
        assertFalse(page(patient, "my").body().contains("Come early"));
    }

    @Test
    void aVisitFromTheDoorToThePrescription() {
        String reception = demo("reception");
        String doctor = demo("doctor");
        String username = Site.newUsername();
        String patient = Site.api(null, "POST", "signup", "{\"name\":\"Comes Today\",\"username\":\"" + username + "\",\"password\":\"made-up-1\"}")
                .json().getAsJsonObject().get("token").getAsString();
        int patientId = PatientService.search("comes today").get(0).getId();
        // At an hour outside the clinic, so it never meets the visits of the demo
        int visitId = Database.call(em -> {
            Appointment visit = new Appointment(em.find(Patient.class, patientId), em.find(Doctor.class, 1), TODAY.atTime(3, 0), null, em.find(PaymentMethod.class, 1));
            em.persist(visit);
            return visit.getId();
        });
        String id = String.valueOf(visitId);

        assertEquals(409, form(doctor, "schedule", Map.of("id", id)).status(), "nobody is there to call yet");
        assertEquals(302, form(reception, "dashboard", Map.of("action", "arrived", "id", id)).status());
        assertTrue(page(patient, "my").body().contains("You are next."));
        assertTrue(page(doctor, "schedule").body().contains("Outside your door"));
        assertTrue(form(doctor, "schedule", Map.of("id", id)).location().endsWith("visit?id=" + id));
        assertTrue(page(patient, "my").body().contains("It is your turn."));

        // The medicine is typed but not added yet. Saving the visit still keeps it
        assertEquals(302, form(doctor, "visit", Map.of("id", id, "action", "medicine", "medicineName", "First medicine", "dose", "1 a day", "note", "A private note")).status());
        assertEquals(302, form(doctor, "visit", Map.of("id", id, "action", "DONE", "medicineName", "Second medicine", "dose", "2 a day", "note", "A private note")).status());
        String prescription = page(patient, "visit?id=" + id).body();
        assertTrue(prescription.contains("First medicine") && prescription.contains("Second medicine"));
        assertFalse(prescription.contains("A private note") || page(patient, "my").body().contains("A private note"), "the note is not for the patient");
        String file = page(reception, "patient?id=" + patientId).body();
        assertFalse(file.contains("First medicine") || file.contains("A private note"), "and nothing medical is for reception");
        assertEquals(404, page(Site.newPatient("Curious"), "visit?id=" + id).status());
        assertEquals(403, page(reception, "visit?id=" + id).status());
        assertTrue(page(patient, "bills").body().contains("500 EGP"));
    }

    @Test
    void aVisitThatWasPaidBackAndCancelledLeavesAnEmptyBill() {
        Site.newPatient("Paid Back");
        int patientId = PatientService.search("paid back").get(0).getId();
        SignedIn reception = AccountService.whoHas(demo("reception"));
        int visitId = Database.call(em -> {
            Appointment visit = new Appointment(em.find(Patient.class, patientId), em.find(Doctor.class, 1), TODAY.atTime(23, 30), em.find(MedicalService.class, 1), em.find(PaymentMethod.class, 1));
            em.persist(visit);
            return visit.getId();
        });
        AppointmentService.setArrived(reception, visitId, true);
        int billId = BillService.ofPatient(patientId).get(0).getId();
        BillService.pay(reception, billId, new BigDecimal("850"), 1);
        BillService.giveBack(reception, billId, BillService.get(reception, billId).getPayments().get(0).getId());
        AppointmentService.cancel(reception, visitId);

        String bill = page(demo("reception"), "bill?id=" + billId).body();
        assertTrue(bill.contains("0 EGP") && bill.contains("Given back"), bill);
        assertFalse(bill.contains("350 EGP"), "the service is not split from a bill of zero");
    }

    @Test
    void theSiteSpeaksArabic() throws InterruptedException {
        ALLOWED.forEach((role, allowed) -> {
            String token = demo(role);
            for (String path : allowed) {
                Answer answer = arabicPage(token, path);
                if (answer.status() == 200) {
                    assertTrue(answer.body().contains("<html lang=\"ar\" dir=\"rtl\">"), path);
                    assertEquals(List.of(), WordsTest.leftInEnglish(answer.body()), role + " " + path);
                }
            }
        });
        assertEquals(List.of(), WordsTest.leftInEnglish(arabicPage(admin(), "accounts").body()));
        Answer wrong = arabicPage(demo("reception"), "patient?id=999999");
        assertTrue(wrong.status() == 404 && wrong.body().contains("لم نجد هذه الصفحة"));
        assertTrue(page(demo("reception"), "dashboard").body().contains("<html lang=\"en\" dir=\"ltr\">"));
    }

    @Test
    void theLanguageButtonStaysOnThePageAndNeverLeavesTheSite() {
        Answer changed = form(null, "language", Map.of("to", "ar", "back", "patients?q=a"));
        assertTrue(changed.location().endsWith("patients?q=a") && changed.cookie().startsWith("language=ar"));
        for (String away : List.of("https://example.com", "//example.com", "/\\example.com", "javascript:alert(1)")) {
            String next = form(null, "language", Map.of("to", "en", "back", away)).location();
            assertTrue(next.endsWith("/home") || next.equals("home"), next);
        }
        assertEquals(302, form(demo("admin"), "language", Map.of("to", "ar", "back", "reports")).status(), "also for the admin who changes nothing");
    }

    @Test
    void demoAccountsCannotDeleteAndTheDemoAdminCannotChange() {
        assertEquals(403, form(demo("reception"), "patients", Map.of("action", "delete", "id", "2")).status());
        String admin = demo("admin");
        for (String path : List.of("staff", "equipment", "maintenance", "doctors", "patients")) {
            assertEquals(403, form(admin, path, Map.of("action", "delete", "id", "1")).status(), path);
            assertEquals(403, form(admin, path, Map.of("action", "save", "name", "x")).status(), path);
        }
        assertEquals(403, form(demo("doctor"), "account", Map.of("oldPassword", "Demo123", "newPassword", "made-up-1")).status());
        assertEquals("Mona Ali", PatientService.search("mona ali").get(0).getName());
    }

    @Test
    void theAdminManagesAccountsAndStaff() throws InterruptedException {
        String admin = admin();
        String username = Site.newUsername();
        assertEquals(302, form(admin, "accounts", Map.of("action", "save", "username", username, "password", "made-up-1", "role", "RECEPTION")).status());
        String reception = Site.token(username, "made-up-1");
        assertEquals(200, page(reception, "patients").status());
        assertEquals(302, form(reception, "account", Map.of("oldPassword", "made-up-1", "newPassword", "made-up-2")).status());
        assertTrue(page(reception, "patients").location().endsWith("/login"), "changing the password closes old sign-ins");

        String ssn = ssn();
        assertEquals(302, form(admin, "staff", Map.of("action", "save", "name", "Test Person", "ssn", ssn, "salary", "8000", "departmentId", "2")).status());
        String page = page(admin, "staff").body();
        assertTrue(page.contains("Test Person") && page.contains("8,000 EGP"));
        assertEquals(409, form(admin, "doctors", Map.of("action", "delete", "id", "1")).status(), "a doctor with visits stays");
        assertEquals(302, form(admin, "equipment", Map.of("action", "delete", "id", "3")).status());
    }

    @Test
    void theDataStaysAfterARestart() {
        String token = Site.newPatient("Stays Here");
        Database.close();
        Database.open();
        assertEquals("Stays Here", PatientService.search("stays here").get(0).getName());
        assertEquals(200, page(token, "my").status(), "and people stay signed in");
    }
}
