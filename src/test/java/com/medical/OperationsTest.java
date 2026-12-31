package com.medical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Bill;
import com.medical.model.Doctor;
import com.medical.model.Operation;
import com.medical.model.OperationStatus;
import com.medical.model.Patient;
import com.medical.model.PaymentMethod;
import com.medical.model.SignedIn;
import com.medical.service.AccountService;
import com.medical.service.AppointmentService;
import com.medical.service.BillService;
import com.medical.service.OperationService;
import com.medical.service.PatientService;
import com.medical.service.Problem;
import com.medical.util.Database;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** The rules of the operating rooms, the waiting line, medicines and bills, on the real database. */
class OperationsTest {

    private static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");
    private static final LocalDate TODAY = LocalDate.now(CAIRO);
    private static final int SARA = 1;
    private static final int MARIAM = 5;
    /** Every test uses its own day, far from the demo's. */
    private static int nextDay = 60;

    private static SignedIn reception;
    private static SignedIn sara;

    @BeforeAll
    static void signIn() {
        reception = AccountService.whoHas(Site.demo("reception"));
        sara = AccountService.whoHas(Site.demo("doctor"));
    }

    /** Site makes the database of the first version, like the one online, before it starts the site. */
    @Test
    void anOlderDatabaseKeepsItsRecordsAndGetsTheNewParts() {
        Appointment older = AppointmentService.ofPatient(90).get(0);
        assertEquals("An older note", older.getNote());
        assertFalse(older.isWaiting() || older.isInside() || !older.getMedicines().isEmpty());
        assertTrue(BillService.ofPatient(90).isEmpty(), "nobody gets a bill for the past");
        assertEquals(3, OperationService.rooms().size());
        assertEquals("Dr. Khaled Mansour", com.medical.service.DoctorService.all().stream().filter(d -> d.getId() == 6).findFirst().orElseThrow().getName());
        assertFalse(OperationService.onDay(TODAY.plusDays(1)).isEmpty() && OperationService.onDay(TODAY.plusDays(2)).isEmpty(), "the demo has operations");
        assertEquals(200, Site.page(Site.demo("doctor"), "schedule").status());
    }

    private static synchronized LocalDate freeDay() {
        return TODAY.plusDays(nextDay++);
    }

    private static int patient() {
        return PatientService.save(null, new PatientService.Details("Made Up", null, null, null, null, null, null, null, null));
    }

    private static OperationService.Plan at(LocalDate day, String time, int minutes, int room) {
        return new OperationService.Plan(day.atTime(LocalTime.parse(time)), minutes, room, new BigDecimal("1000"), null);
    }

    private static int plan(int patient, int doctor, OperationService.Plan plan) {
        return OperationService.planNew(reception, patient, doctor, "Made-up operation", false, plan);
    }

    private static String refused(Executable work) {
        return assertThrows(Problem.class, work).code();
    }

    /** A visit that happens today, whatever the hour is now. */
    private static Appointment visitToday(int patient, int doctor, int minute) {
        return Database.call(em -> {
            Appointment visit = new Appointment(em.find(Patient.class, patient), em.find(Doctor.class, doctor), TODAY.atTime(5, minute), null,
                    em.find(PaymentMethod.class, 1));
            em.persist(visit);
            return visit;
        });
    }

    private static Bill billOf(int patient) {
        List<Bill> bills = BillService.ofPatient(patient);
        return bills.isEmpty() ? null : bills.get(0);
    }

    @Test
    void theDoctorAsksAndReceptionPlans() {
        int patient = patient();
        assertEquals("not_found", refused(() -> OperationService.request(sara, patient, "X", 60, false, null)), "only for the doctor's own patients");
        visitToday(patient, SARA, 1);
        int id = OperationService.request(sara, patient, "Made-up operation", 90, true, "In the morning");
        assertTrue(OperationService.requests().stream().anyMatch(o -> o.getId() == id && o.isUrgent()));
        assertNull(billOf(patient), "a request costs nothing yet");

        LocalDate day = freeDay();
        assertEquals("forbidden", refused(() -> OperationService.plan(sara, id, at(day, "08:00", 90, 1))));
        OperationService.plan(reception, id, at(day, "08:00", 90, 1));
        Operation planned = OperationService.get(id);
        assertEquals(OperationStatus.PLANNED, planned.getStatus());
        assertEquals(day.atTime(9, 30), planned.getEndsAt());
        assertEquals(0, billOf(patient).getAmount().compareTo(new BigDecimal("1000")));

        assertEquals("too_early", refused(() -> OperationService.start(sara, id)));
        assertEquals("not_planned", refused(() -> OperationService.cancel(sara, id)), "now it is reception's");
        OperationService.cancel(reception, id);
        assertNull(billOf(patient), "a cancelled operation costs nothing");
    }

    @Test
    void aRoomADoctorAndAPatientDoOneThingAtATime() {
        LocalDate day = freeDay();
        int patient = patient();
        int id = plan(patient, SARA, at(day, "08:00", 120, 1));
        assertEquals("room_busy", refused(() -> plan(patient(), MARIAM, at(day, "09:30", 60, 1))));
        assertEquals("doctor_busy", refused(() -> plan(patient(), SARA, at(day, "07:30", 60, 2))));
        assertEquals("patient_busy", refused(() -> plan(patient, MARIAM, at(day, "09:00", 30, 2))));
        plan(patient(), MARIAM, at(day, "10:00", 60, 1));
        plan(patient(), MARIAM, at(day, "07:00", 60, 1));
        OperationService.plan(reception, id, at(day, "08:30", 90, 1));
        assertEquals(day.atTime(8, 30), OperationService.get(id).getStartsAt(), "it can move over its own old place");
        OperationService.cancel(reception, id);
        plan(patient(), SARA, at(day, "08:00", 120, 1));
    }

    @Test
    void twoReceptionistsCannotTakeTheSameRoom() {
        LocalDate day = freeDay();
        List<Integer> patients = IntStream.range(0, 5).mapToObj(i -> patient()).toList();
        long planned = patients.stream().map(p -> CompletableFuture.supplyAsync(() -> {
            try {
                return plan(p, MARIAM, at(day, "12:00", 60, 3));
            } catch (Problem taken) {
                return null;
            }
        })).toList().stream().map(CompletableFuture::join).filter(java.util.Objects::nonNull).count();
        assertEquals(1, planned);
    }

    @Test
    void visitsAndOperationsOfADoctorDoNotCross() {
        // Dr. Sara sees patients every day, and on every day but Friday from 10:00
        LocalDate day = TODAY.plusDays(40).getDayOfWeek().getValue() == 5 ? TODAY.plusDays(41) : TODAY.plusDays(40);
        LocalDateTime ten = day.atTime(10, 0);
        assertTrue(AppointmentService.freeSlots(SARA, day).contains(ten));
        int id = plan(patient(), SARA, at(day, "09:30", 60, 1));
        assertFalse(AppointmentService.freeSlots(SARA, day).contains(ten), "nobody books a doctor who is operating");
        assertTrue(AppointmentService.freeSlots(SARA, day).contains(day.atTime(10, 30)));
        OperationService.cancel(reception, id);

        int visitor = patient();
        AppointmentService.book(reception, visitor, SARA, ten, null, 1);
        assertEquals("doctor_busy", refused(() -> plan(patient(), SARA, at(day, "09:30", 60, 1))));
        assertEquals("patient_busy", refused(() -> plan(visitor, MARIAM, at(day, "10:00", 30, 2))));
        plan(patient(), SARA, at(day, "09:00", 60, 1));

        int operated = patient();
        plan(operated, MARIAM, at(day, "10:30", 60, 2));
        assertEquals("patient_busy", refused(() -> AppointmentService.book(reception, operated, SARA, day.atTime(11, 0), null, 1)));
    }

    @Test
    void refusesTimesThatMakeNoSense() {
        LocalDate day = freeDay();
        int patient = patient();
        for (OperationService.Plan wrong : List.of(at(day, "08:10", 60, 1), at(day, "23:00", 120, 1), at(day, "08:00", 45, 1), at(day, "08:00", 0, 1),
                at(TODAY.minusDays(1), "08:00", 60, 1), at(TODAY.plusDays(500), "08:00", 60, 1))) {
            assertEquals("invalid", refused(() -> plan(patient, SARA, wrong)), wrong.toString());
        }
        assertEquals("not_found", refused(() -> plan(patient, SARA, at(day, "08:00", 60, 99))));
    }

    @Test
    void theDoctorStartsEndsAndReports() {
        int patient = patient();
        // Placed today by hand, because reception cannot plan the past and this test runs at any hour
        int id = Database.call(em -> {
            Operation operation = new Operation(em.find(Patient.class, patient), em.find(Doctor.class, SARA), "Made-up operation", 30, false, null);
            operation.plan(TODAY.atTime(4, 0), 30, em.find(com.medical.model.OperatingRoom.class, 2), BigDecimal.TEN, null);
            em.persist(operation);
            return operation.getId();
        });
        SignedIn other = new SignedIn(0, "x", "x", com.medical.model.Role.DOCTOR, null, MARIAM, false);
        assertEquals("not_found", refused(() -> OperationService.start(other, id)));
        assertEquals("forbidden", refused(() -> OperationService.start(reception, id)));
        OperationService.start(sara, id);
        assertEquals("already_started", refused(() -> OperationService.plan(reception, id, at(freeDay(), "08:00", 30, 1))));
        assertEquals("not_planned", refused(() -> OperationService.cancel(reception, id)));
        OperationService.finish(sara, id, "It went well");
        assertEquals("It went well", OperationService.get(id).getReport());
        assertTrue(PatientService.open(sara, patient) != null, "a doctor can open the file of someone they operated on");
    }

    @Test
    void theWaitingLineAndTheBill() {
        int first = patient();
        int second = patient();
        Appointment early = visitToday(first, MARIAM, 10);
        Appointment late = visitToday(second, MARIAM, 20);
        SignedIn mariam = new SignedIn(0, "x", "x", com.medical.model.Role.DOCTOR, null, MARIAM, false);

        assertEquals("not_here", refused(() -> AppointmentService.call(mariam, early.getId())));
        assertEquals("forbidden", refused(() -> AppointmentService.setArrived(mariam, early.getId(), true)));
        AppointmentService.setArrived(reception, late.getId(), true);
        AppointmentService.setArrived(reception, early.getId(), true);
        assertEquals(1, AppointmentService.ahead(AppointmentService.open(mariam, late.getId())), "the time of the visit decides, not who came first");
        assertEquals(0, billOf(first).getAmount().compareTo(new BigDecimal("450")));

        AppointmentService.call(mariam, early.getId());
        assertEquals(0, AppointmentService.ahead(AppointmentService.open(mariam, late.getId())));
        assertEquals("inside", refused(() -> AppointmentService.setArrived(reception, early.getId(), false)));
        AppointmentService.addMedicine(mariam, early.getId(), "Made-up medicine", "1 a day", null);
        assertEquals("not_found", refused(() -> AppointmentService.addMedicine(sara, early.getId(), "X", "1", null)));
        AppointmentService.setResult(mariam, early.getId(), AppointmentStatus.DONE, "Fine");
        assertEquals("Made-up medicine", AppointmentService.ofPatient(first).get(0).getMedicines().get(0).getName());

        AppointmentService.setArrived(reception, late.getId(), false);
        assertNull(billOf(second), "a wrong tap leaves no bill");
    }

    @Test
    void moneyIsCountedOnceAndNeverMoreThanTheBill() {
        int patient = patient();
        LocalDate day = freeDay();
        int id = plan(patient, SARA, at(day, "08:00", 60, 2));
        int bill = billOf(patient).getId();
        assertEquals("forbidden", refused(() -> BillService.pay(sara, bill, BigDecimal.ONE, 1)));
        assertEquals("invalid", refused(() -> BillService.pay(reception, bill, BigDecimal.ZERO, 1)));
        assertEquals("too_much", refused(() -> BillService.pay(reception, bill, new BigDecimal("1000.01"), 1)));
        BillService.pay(reception, bill, new BigDecimal("400"), 1);
        assertEquals("paid", refused(() -> OperationService.cancel(reception, id)));
        assertEquals("paid", refused(() -> OperationService.plan(reception, id, new OperationService.Plan(day.atTime(8, 0), 60, 2, new BigDecimal("300"), null))));

        // Two people take the last 600 in the same second. Only one of them can
        long accepted = IntStream.range(0, 4).mapToObj(i -> CompletableFuture.supplyAsync(() -> {
            try {
                BillService.pay(reception, bill, new BigDecimal("600"), 2);
                return true;
            } catch (Problem full) {
                return false;
            }
        })).toList().stream().filter(CompletableFuture::join).count();
        assertEquals(1, accepted);
        assertTrue(billOf(patient).isSettled());
        assertTrue(BillService.search("made up", true).stream().noneMatch(b -> b.getId() == bill), "it left the list of open bills");

        billOf(patient).getPayments().forEach(p -> BillService.giveBack(reception, bill, p.getId()));
        assertEquals("already_returned", refused(() -> BillService.giveBack(reception, bill, billOf(patient).getPayments().get(0).getId())));
        OperationService.cancel(reception, id);
        assertEquals(2, billOf(patient).getPayments().size(), "money that came and went stays on record");
        assertEquals(0, billOf(patient).getAmount().signum());
        assertNotNull(BillService.get(reception, bill));
        assertEquals("not_found", refused(() -> BillService.get(AccountService.whoHas(Site.newPatient("Someone Else")), bill)));
    }
}
