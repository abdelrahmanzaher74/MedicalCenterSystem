package com.medical;

import static com.medical.Site.api;
import static com.medical.Site.demo;
import static com.medical.Site.newPatient;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.medical.Site.Answer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/** Uses the API like the app does, and like someone who tries to see what is not theirs. */
class ApiTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Africa/Cairo"));

    /** Dr. Sara, the demo doctor, works every day. */
    private static final int SARA = 1;

    private static String freeTime(String token, int doctor, int daysAhead) {
        JsonArray slots = api(token, "GET", "doctors/" + doctor + "/slots?date=" + TODAY.plusDays(daysAhead), null).json().getAsJsonArray();
        return slots.get(slots.size() - 1).getAsString();
    }

    private static Answer book(String token, int doctor, String time) {
        return api(token, "POST", "appointments", "{\"doctorId\":" + doctor + ",\"startsAt\":\"" + time + "\"}");
    }

    private static int id(Answer answer) {
        assertEquals(200, answer.status(), answer.body());
        return answer.json().getAsJsonObject().get("id").getAsInt();
    }

    private static JsonObject find(Answer list, int id) {
        for (var each : list.json().getAsJsonArray()) {
            if (each.getAsJsonObject().get("id").getAsInt() == id) {
                return each.getAsJsonObject();
            }
        }
        return null;
    }

    @Test
    void aPatientBooksAndTheDoctorSeesIt() {
        String patient = newPatient("سارة إبراهيم");
        String time = freeTime(patient, SARA, 8);
        int id = id(book(patient, SARA, time));

        assertEquals("BOOKED", find(api(patient, "GET", "appointments", null), id).get("status").getAsString());
        JsonObject visit = find(api(demo("doctor"), "GET", "schedule?date=" + TODAY.plusDays(8), null), id);
        assertEquals("سارة إبراهيم", visit.get("patient").getAsString());
        assertEquals(time, visit.get("startsAt").getAsString());

        assertEquals(200, api(patient, "POST", "appointments/" + id + "/cancel", null).status());
        assertEquals("CANCELLED", find(api(patient, "GET", "appointments", null), id).get("status").getAsString());
        assertEquals("not_booked", api(patient, "POST", "appointments/" + id + "/cancel", null).code());
        assertEquals(time, freeTime(patient, SARA, 8), "a cancelled time is free again");
    }

    @Test
    void twoPeopleCannotTakeTheSameTime() {
        List<String> people = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            people.add(newPatient("Made Up " + i));
        }
        String time = freeTime(people.get(0), SARA, 9);
        List<Integer> answers = people.stream().map(person -> CompletableFuture.supplyAsync(() -> book(person, SARA, time)))
                .toList().stream().map(CompletableFuture::join).map(Answer::status).sorted().toList();
        assertEquals(List.of(200, 409, 409, 409, 409, 409), answers);
    }

    @Test
    void refusesTimesThatAreNotOnTheList() {
        String patient = newPatient("Made Up");
        assertEquals("slot_taken", book(patient, SARA, TODAY.minusDays(1) + "T10:00:00").code());
        assertEquals("slot_taken", book(patient, SARA, TODAY.plusDays(8) + "T03:00:00").code());
        assertEquals("slot_taken", book(patient, SARA, TODAY.plusDays(8) + "T10:07:00").code());
        assertEquals(404, book(patient, 9999, TODAY.plusDays(8) + "T10:00:00").status());
        assertEquals(400, book(patient, SARA, "tomorrow").status());
        assertEquals(400, api(patient, "POST", "appointments", "not json").status());
    }

    @Test
    void aPatientCannotFillTheWholeWeek() {
        String patient = newPatient("Made Up");
        for (int day = 20; day < 25; day++) {
            id(book(patient, SARA, freeTime(patient, SARA, day)));
        }
        assertEquals("too_many", book(patient, SARA, freeTime(patient, SARA, 25)).code());
    }

    @Test
    void aPatientSeesOnlyTheirOwnVisits() {
        String one = newPatient("One Person");
        String two = newPatient("Two Person");
        int id = id(book(one, SARA, freeTime(one, SARA, 10)));
        assertEquals(0, api(two, "GET", "appointments", null).json().getAsJsonArray().size());
        assertEquals(404, api(two, "POST", "appointments/" + id + "/cancel", null).status());
        assertEquals("BOOKED", find(api(one, "GET", "appointments", null), id).get("status").getAsString());
    }

    @Test
    void aPatientNeverGetsPrivateDetailsOfDoctorsOrTheirNotes() {
        String patient = demo("patient");
        String doctors = api(patient, "GET", "doctors", null).body();
        assertTrue(doctors.contains("Dr. Sara Adel"));
        assertTrue(doctors.matches("(?s).*\"days\":\\[\\d.*"), doctors);
        assertFalse(doctors.contains("100000001"), "SSN");
        assertFalse(doctors.contains("example.com"), "email");
        String visits = api(patient, "GET", "appointments", null).body();
        assertTrue(visits.contains("DONE"), visits);
        assertFalse(visits.contains("note"), visits);
    }

    @Test
    void theDoctorOpensOnlyTheFilesOfTheirPatients() {
        String doctor = demo("doctor");
        JsonArray today = api(doctor, "GET", "schedule", null).json().getAsJsonArray();
        assertTrue(today.size() > 0, "the demo doctor always has visits today");
        int patientId = today.get(0).getAsJsonObject().get("patientId").getAsInt();
        JsonObject file = api(doctor, "GET", "patients/" + patientId, null).json().getAsJsonObject();
        assertNotNull(file.get("name"));
        assertFalse(file.toString().contains("30000000"), "the SSN is not part of the file");

        String stranger = newPatient("Not His Patient");
        int visit = id(book(stranger, 3, freeTimeOnAWorkday(stranger, 3)));
        assertEquals(404, api(doctor, "GET", "patients/" + newestPatientId(), null).status());
        assertEquals(404, api(doctor, "PUT", "patients/" + newestPatientId() + "/diseases/1", null).status());
        assertEquals(404, api(doctor, "POST", "appointments/" + visit + "/result", "{\"result\":\"DONE\"}").status());
    }

    private static int newestPatientId() {
        return com.medical.service.PatientService.search("Not His Patient").get(0).getId();
    }

    private static String freeTimeOnAWorkday(String token, int doctor) {
        for (int day = 1; day < 8; day++) {
            JsonArray slots = api(token, "GET", "doctors/" + doctor + "/slots?date=" + TODAY.plusDays(day), null).json().getAsJsonArray();
            if (!slots.isEmpty()) {
                return slots.get(0).getAsString();
            }
        }
        throw new AssertionError("no free time in a week");
    }

    @Test
    void theDoctorWritesANoteAndADisease() {
        String doctor = demo("doctor");
        JsonObject visit = api(doctor, "GET", "schedule?date=" + TODAY.minusDays(1), null).json().getAsJsonArray().get(0).getAsJsonObject();
        int id = visit.get("id").getAsInt();
        int patient = visit.get("patientId").getAsInt();
        assertEquals(200, api(doctor, "POST", "appointments/" + id + "/result", "{\"result\":\"DONE\",\"note\":\"ضغط الدم أحسن\"}").status());
        assertEquals("ضغط الدم أحسن", find(api(doctor, "GET", "schedule?date=" + TODAY.minusDays(1), null), id).get("note").getAsString());

        int anemia = 0;
        for (var disease : api(doctor, "GET", "diseases", null).json().getAsJsonArray()) {
            if (disease.getAsJsonObject().get("name").getAsString().equals("Anemia")) {
                anemia = disease.getAsJsonObject().get("id").getAsInt();
            }
        }
        String address = "patients/" + patient + "/diseases/" + anemia;
        assertEquals(200, api(doctor, "PUT", address, null).status());
        assertEquals(200, api(doctor, "PUT", address, null).status(), "adding twice is fine");
        assertTrue(api(doctor, "GET", "patients/" + patient, null).body().contains("Anemia"));
        assertEquals(200, api(doctor, "DELETE", address, null).status());
        assertFalse(api(doctor, "GET", "patients/" + patient, null).body().contains("Anemia"));
    }

    @Test
    void theDoctorCannotFinishAVisitOnAnotherDay() {
        String patient = newPatient("Made Up");
        int id = id(book(patient, SARA, freeTime(patient, SARA, 11)));
        assertEquals("too_early", api(demo("doctor"), "POST", "appointments/" + id + "/result", "{\"result\":\"DONE\"}").code());
    }

    @Test
    void everyCallChecksTheRole() {
        String patient = demo("patient");
        String doctor = demo("doctor");
        List<String> forPatients = List.of("GET doctors", "GET doctors/1/slots?date=2027-01-01", "GET appointments", "POST appointments", "POST appointments/1/cancel");
        List<String> forDoctors = List.of("GET schedule", "GET patients/1", "GET diseases", "POST appointments/1/result", "PUT patients/1/diseases/1", "DELETE patients/1/diseases/1");
        for (String call : forPatients) {
            assertRefused(call, doctor);
        }
        for (String call : forDoctors) {
            assertRefused(call, patient);
        }
        List<String> all = new ArrayList<>(forPatients);
        all.addAll(forDoctors);
        for (String call : all) {
            assertRefused(call, demo("reception"));
            String[] parts = call.split(" ");
            assertEquals(401, api(null, parts[0], parts[1], null).status(), call);
            assertEquals(401, api("made-up-token", parts[0], parts[1], null).status(), call);
        }
    }

    private static void assertRefused(String call, String token) {
        String[] parts = call.split(" ");
        assertEquals(403, api(token, parts[0], parts[1], null).status(), call);
    }

    @Test
    void signingUpChecksTheAccount() {
        String username = Site.newUsername();
        String account = "{\"name\":\"Made Up\",\"username\":\"" + username.toUpperCase() + "\",\"password\":\"made-up-1\",\"role\":\"ADMIN\"}";
        Answer first = api(null, "POST", "signup", account);
        assertEquals("PATIENT", first.json().getAsJsonObject().getAsJsonObject("me").get("role").getAsString(), "nobody can ask for a role");
        assertEquals("username_used", api(null, "POST", "signup", account).code());
        assertEquals("bad_password", api(null, "POST", "signup", "{\"name\":\"A\",\"username\":\"abcd\",\"password\":\"short\"}").code());
        assertEquals("bad_username", api(null, "POST", "signup", "{\"name\":\"A\",\"username\":\"a b\",\"password\":\"made-up-1\"}").code());
        assertNotNull(Site.token(username, "made-up-1"));
    }

    @Test
    void signingOutClosesTheToken() {
        String token = newPatient("Made Up");
        assertEquals(200, api(token, "GET", "me", null).status());
        assertEquals(200, api(token, "POST", "logout", null).status());
        assertEquals("signed_out", api(token, "GET", "me", null).code());
    }
}
