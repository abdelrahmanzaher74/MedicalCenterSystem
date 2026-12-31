package com.medical;

import static com.medical.Site.demo;
import static com.medical.Site.form;
import static com.medical.Site.page;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medical.Site.Answer;
import com.medical.service.PatientService;
import com.medical.util.Database;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Opens the pages like a browser, as every role. */
class PagesTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Cairo"));
    private static final List<String> ALL_PAGES = List.of("my", "schedule", "patient?id=1", "blood", "dashboard", "appointments",
            "patients", "doctors", "staff", "equipment", "maintenance", "reports", "accounts", "account");
    private static final Map<String, List<String>> ALLOWED = Map.of(
            "patient", List.of("my", "account"),
            "doctor", List.of("schedule", "patient?id=1", "blood", "account"),
            "reception", List.of("dashboard", "appointments", "patients", "patient?id=1", "doctors", "blood", "account"),
            "admin", List.of("dashboard", "appointments", "patients", "patient?id=1", "doctors", "staff", "equipment", "maintenance", "reports", "blood", "account"));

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
