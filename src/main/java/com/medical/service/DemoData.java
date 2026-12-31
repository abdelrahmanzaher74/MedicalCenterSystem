package com.medical.service;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Bill;
import com.medical.model.Doctor;
import com.medical.model.DoctorHours;
import com.medical.model.MedicalService;
import com.medical.model.Medicine;
import com.medical.model.OperatingRoom;
import com.medical.model.Operation;
import com.medical.model.OperationStatus;
import com.medical.model.Patient;
import com.medical.model.Payment;
import com.medical.model.PaymentMethod;
import com.medical.util.Database;
import com.medical.util.Migrations;
import com.medical.util.Settings;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Fills the demo with made-up people, and keeps appointments around today so the demo never looks old. */
public final class DemoData {

    private static final Logger LOG = Logger.getLogger(DemoData.class.getName());
    private static final int DEMO_DOCTORS = 6;
    private static final int DEMO_PATIENTS = 8;
    private static final int VISITS_PER_DAY = 6;
    private static final List<String> NOTES = List.of(
            "Blood pressure is better. Continue the same medicine.", "Mild cold. Rest and drink water.",
            "Asked for a blood test.", "Follow up in two weeks.");
    private static final String[][] MEDICINES = {{"Paracetamol 500 mg", "1 tablet every 8 hours", "5 days"}, {"Vitamin D", "1 capsule a day", "1 month"},
            {"Saline nose spray", "2 times a day", "1 week"}};

    /** An operation that comes back on most days. */
    private record Usual(int doctorId, int roomId, LocalTime at, int minutes, String name, int price, boolean urgent) {
    }

    private static final List<Usual> OPERATIONS = List.of(
            new Usual(1, 1, LocalTime.of(8, 0), 120, "Heart catheter", 18000, false),
            new Usual(6, 3, LocalTime.of(8, 0), 90, "Gallbladder removal", 30000, false),
            new Usual(5, 2, LocalTime.of(8, 30), 150, "Knee replacement", 65000, false),
            new Usual(4, 3, LocalTime.of(10, 0), 30, "Mole removal", 2500, false),
            new Usual(6, 3, LocalTime.of(11, 0), 60, "Hernia repair", 20000, false),
            new Usual(6, 1, LocalTime.of(12, 30), 60, "Appendix removal", 22000, true),
            new Usual(5, 2, LocalTime.of(13, 0), 60, "Wrist fracture repair", 15000, false),
            new Usual(1, 1, LocalTime.of(15, 30), 90, "Pacemaker", 42000, false));
    /** The demo patient has one now and then. The others share the rest. */
    private static final int DEMO_PATIENT = 1;
    private static final List<Integer> ADULTS = List.of(2, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18);

    private static LocalDate filledOn;
    private static LocalDateTime movedAt;

    private DemoData() {
    }

    public static boolean isOn() {
        return Settings.isOn("DEMO", Settings.get("DATABASE_URL", null) == null);
    }

    /** Adds the demo people if the database has none. It does not use Hibernate, which is still starting. */
    static void load() {
        if (isOn()) {
            if (isMissing(1)) {
                runDemoFiles(false, "demo.sql");
            }
            if (isMissing(DEMO_DOCTORS)) {
                try {
                    runDemoFiles(false, "demo-more.sql");
                } catch (IllegalStateException e) {
                    // A visitor may already use one of these numbers. The demo is smaller then, and the site still starts
                    LOG.log(Level.WARNING, "The extra demo people were not added", e);
                }
            }
        }
    }

    private static boolean isMissing(int doctorId) {
        try (Connection connection = Database.connections().getConnection(); Statement sql = connection.createStatement();
             ResultSet doctors = sql.executeQuery("SELECT 1 FROM Doctors WHERE Doctor_ID = " + doctorId)) {
            return !doctors.next();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not look for the demo data", e);
        }
    }

    /** Puts the demo back as it was on the first day. Real admin accounts stay, everything else goes. */
    public static synchronized void reset() {
        if (!isOn()) {
            throw Problem.forbidden("This site is not a demo");
        }
        runDemoFiles(true, "demo.sql", "demo-more.sql");
        filledOn = null;
        fillAppointments();
    }

    private static void runDemoFiles(boolean emptyFirst, String... files) {
        try (Connection connection = Database.connections().getConnection()) {
            connection.setAutoCommit(false);
            try (Statement sql = connection.createStatement()) {
                if (emptyFirst) {
                    sql.execute("DELETE FROM Appointment");
                    sql.execute("DELETE FROM Operation");
                    sql.execute("DELETE FROM Users WHERE Demo OR Role <> 'ADMIN'");
                    for (String table : List.of("Patient", "Maintenance", "Services", "Equipment", "Staff", "Doctors")) {
                        sql.execute("DELETE FROM " + table);
                    }
                }
                for (String file : files) {
                    Migrations.runFile(sql, file);
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load the demo data", e);
        }
    }

    /** Makes sure the demo doctors have visits from last week to next week, and lets today go on. */
    public static synchronized void fillAppointments() {
        if (isOn()) {
            fillWeeks();
            moveOn();
        }
    }

    private static void fillWeeks() {
        LocalDate today = Clinic.today();
        if (today.equals(filledOn)) {
            return;
        }
        Database.run(em -> {
            for (LocalDate day = today.minusDays(7); !day.isAfter(today.plusDays(7)); day = day.plusDays(1)) {
                fillOperations(em, day);
                for (int doctorId = 1; doctorId <= DEMO_DOCTORS; doctorId++) {
                    fill(em, doctorId, day);
                }
            }
            fillRequests(em);
        });
        filledOn = today;
        movedAt = null;
    }

    /**
     * Nobody works in a demo, so every few minutes this plays the day: old visits end, operations start and end at their time,
     * and some people sit in the waiting room. It leaves alone the records of patients that visitors added.
     */
    private static void moveOn() {
        LocalDateTime now = Clinic.now();
        if (movedAt != null && now.isBefore(movedAt.plusMinutes(10))) {
            return;
        }
        Database.run(em -> {
            List<Appointment> open = em.createQuery("SELECT a FROM Appointment a WHERE a.status = :booked AND a.startsAt >= :from AND a.startsAt < :to"
                            + " AND a.patient.id < 100 AND a.doctor.id < 100 ORDER BY a.startsAt", Appointment.class)
                    .setParameter("booked", AppointmentStatus.BOOKED).setParameter("from", now.toLocalDate().atStartOfDay())
                    .setParameter("to", now.plusMinutes(45)).getResultList();
            int waiting = 0;
            for (Appointment visit : open) {
                if (visit.getStartsAt().isBefore(now.minusHours(2))) {
                    finish(em, visit, visit.getPatient().getId());
                } else if (visit.isWaiting()) {
                    waiting++;
                } else if (waiting < 2 && !visit.isInside() && !visit.getPatient().getId().equals(DEMO_PATIENT)) {
                    visit.setArrivedAt(now.minusMinutes(5L + 7L * waiting));
                    BillService.forVisit(em, visit);
                    waiting++;
                }
            }
            for (Operation operation : OperationService.placedBetween(em, now.toLocalDate().atStartOfDay(), now)) {
                if (operation.getPatient().getId() < 100 && operation.getStatus() != OperationStatus.DONE) {
                    boolean over = !operation.getEndsAt().isAfter(now);
                    operation.setStatus(over ? OperationStatus.DONE : OperationStatus.RUNNING);
                    if (over && operation.getReport() == null) {
                        operation.setReport("It went well. Next visit in two weeks.");
                    }
                }
            }
        });
        movedAt = now;
    }

    // ---------- Operations ----------

    private static void fillOperations(EntityManager em, LocalDate day) {
        if (!OperationService.placedBetween(em, day.atStartOfDay(), day.plusDays(1).atStartOfDay()).isEmpty()) {
            return;
        }
        LocalDateTime now = Clinic.now();
        for (int i = 0; i < OPERATIONS.size(); i++) {
            Usual usual = OPERATIONS.get(i);
            boolean forDemoPatient = i == 4 && day.toEpochDay() % 6 == 0;
            LocalDateTime start = day.atTime(usual.at());
            LocalDateTime end = start.plusMinutes(usual.minutes());
            Doctor doctor = em.find(Doctor.class, usual.doctorId());
            Patient patient = em.find(Patient.class, forDemoPatient ? DEMO_PATIENT : ADULTS.get(Math.floorMod(day.toEpochDay() * 8 + i, ADULTS.size())));
            OperatingRoom room = em.find(OperatingRoom.class, usual.roomId());
            if (doctor == null || patient == null || room == null || Math.floorMod(day.toEpochDay() + i, 4) == 0 && !forDemoPatient
                    || isInClinic(em, doctor, start, end)) {
                continue;
            }
            Operation operation = new Operation(patient, doctor, usual.name(), usual.minutes(), usual.urgent(), null);
            if (OperationService.clash(em, operation, start, end, room) != null) {
                continue;
            }
            operation.plan(start, usual.minutes(), room, BigDecimal.valueOf(usual.price()), usual.minutes() > 30 ? "Nothing to eat or drink for 8 hours before it" : null);
            if (!end.isAfter(now)) {
                operation.setStatus(OperationStatus.DONE);
                operation.setReport("It went well. Next visit in two weeks.");
            } else if (!start.isAfter(now)) {
                operation.setStatus(OperationStatus.RUNNING);
            }
            em.persist(operation);
            Bill bill = new Bill(operation, day.isBefore(now.toLocalDate()) ? start : now);
            em.persist(bill);
            // Most people pay half before the operation, and the rest on the day
            BigDecimal half = BigDecimal.valueOf(usual.price() / 2);
            pay(em, bill, half, i, bill.getCreatedAt());
            if (operation.getStatus() == OperationStatus.DONE && i % 3 != 2) {
                pay(em, bill, half, i, start);
            }
        }
    }

    private static boolean isInClinic(EntityManager em, Doctor doctor, LocalDateTime start, LocalDateTime end) {
        DoctorHours hours = em.find(DoctorHours.class, new DoctorHours.Key(doctor.getId(), start.getDayOfWeek().getValue()));
        return hours != null && start.toLocalTime().isBefore(hours.getEnd()) && end.toLocalTime().isAfter(hours.getStart());
    }

    /** Reception always finds operations that wait for a time. */
    private static void fillRequests(EntityManager em) {
        if (em.createQuery("SELECT COUNT(o) FROM Operation o WHERE o.status = :requested", Long.class)
                .setParameter("requested", OperationStatus.REQUESTED).getSingleResult() > 0) {
            return;
        }
        ask(em, 1, 4, "Heart catheter", 120, false, "Any morning this week");
        ask(em, 5, 5, "Shoulder repair", 90, true, "As soon as a room is free");
    }

    private static void ask(EntityManager em, int doctorId, int patientId, String name, int minutes, boolean urgent, String note) {
        Doctor doctor = em.find(Doctor.class, doctorId);
        Patient patient = em.find(Patient.class, patientId);
        if (doctor != null && patient != null) {
            em.persist(new Operation(patient, doctor, name, minutes, urgent, note));
        }
    }

    private static void pay(EntityManager em, Bill bill, BigDecimal amount, int seed, LocalDateTime at) {
        em.persist(new Payment(bill, amount, em.find(PaymentMethod.class, 1 + Math.floorMod(seed, 2)), at));
    }

    // ---------- Visits ----------

    private static void fill(EntityManager em, int doctorId, LocalDate day) {
        Doctor doctor = em.find(Doctor.class, doctorId);
        DoctorHours hours = em.find(DoctorHours.class, new DoctorHours.Key(doctorId, day.getDayOfWeek().getValue()));
        if (doctor == null || hours == null || hasVisits(em, doctorId, day)) {
            return;
        }
        // Always the same people for the same day, without a random generator
        int seed = (int) (day.toEpochDay() * 7 + doctorId * 3L);
        for (int i = 0; i < VISITS_PER_DAY; i += 1 + (seed + i) % 2) {
            LocalDateTime at = day.atTime(hours.getStart()).plusMinutes((long) Slots.MINUTES * i);
            Patient patient = em.find(Patient.class, 1 + Math.floorMod(seed + i, DEMO_PATIENTS));
            if (patient == null || at.plusMinutes(Slots.MINUTES).toLocalTime().isAfter(hours.getEnd()) || isBusy(em, patient, at)
                    || OperationService.placedBetween(em, at, at.plusMinutes(Slots.MINUTES)).stream()
                    .anyMatch(o -> o.getDoctor().getId() == doctorId || o.getPatient().getId().equals(patient.getId()))) {
                continue;
            }
            MedicalService service = i % 3 == 0 ? em.find(MedicalService.class, 1 + Math.floorMod(seed + i, 3)) : null;
            Appointment visit = new Appointment(patient, doctor, at, service, em.find(PaymentMethod.class, 1 + i % 2));
            em.persist(visit);
            if (day.isBefore(Clinic.today()) && i == 4) {
                visit.setStatus(AppointmentStatus.NO_SHOW);
            } else if (day.isBefore(Clinic.today())) {
                finish(em, visit, seed + i);
            }
        }
    }

    private static void finish(EntityManager em, Appointment visit, int seed) {
        visit.setStatus(AppointmentStatus.DONE);
        visit.setNote(NOTES.get(Math.floorMod(seed, NOTES.size())));
        String[] medicine = MEDICINES[Math.floorMod(seed, MEDICINES.length)];
        em.persist(new Medicine(visit, medicine[0], medicine[1], medicine[2]));
        if (visit.getArrivedAt() == null) {
            Bill bill = new Bill(visit, visit.getPrice(), visit.getStartsAt());
            em.persist(bill);
            if (seed % 4 != 0) {
                pay(em, bill, bill.getAmount(), seed, visit.getStartsAt());
            }
        }
    }

    private static boolean hasVisits(EntityManager em, int doctorId, LocalDate day) {
        return em.createQuery("SELECT COUNT(a) FROM Appointment a WHERE a.doctor.id = :id AND a.startsAt >= :from AND a.startsAt < :to", Long.class)
                .setParameter("id", doctorId).setParameter("from", day.atStartOfDay())
                .setParameter("to", day.plusDays(1).atStartOfDay()).getSingleResult() > 0;
    }

    private static boolean isBusy(EntityManager em, Patient patient, LocalDateTime at) {
        return em.createQuery("SELECT COUNT(a) FROM Appointment a WHERE a.patient = :patient AND a.activeSlot = :at", Long.class)
                .setParameter("patient", patient).setParameter("at", at).getSingleResult() > 0;
    }
}
