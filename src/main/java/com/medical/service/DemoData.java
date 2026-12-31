package com.medical.service;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Doctor;
import com.medical.model.DoctorHours;
import com.medical.model.MedicalService;
import com.medical.model.Patient;
import com.medical.model.PaymentMethod;
import com.medical.util.Database;
import com.medical.util.Migrations;
import com.medical.util.Settings;
import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Fills the demo with made-up people, and keeps appointments around today so the demo never looks old. */
public final class DemoData {

    private static final int DEMO_DOCTORS = 5;
    private static final int DEMO_PATIENTS = 8;
    private static final int VISITS_PER_DAY = 6;
    private static final List<String> NOTES = List.of(
            "Blood pressure is better. Continue the same medicine.", "Mild cold. Rest and drink water.",
            "Asked for a blood test.", "Follow up in two weeks.");

    private static LocalDate filledOn;

    private DemoData() {
    }

    public static boolean isOn() {
        return Settings.isOn("DEMO", Settings.get("DATABASE_URL", null) == null);
    }

    /** Adds the demo people if the database has none. It does not use Hibernate, which is still starting. */
    static void load() {
        if (isOn() && isEmpty()) {
            runDemoFile(false);
        }
    }

    private static boolean isEmpty() {
        try (Connection connection = Database.connections().getConnection(); Statement sql = connection.createStatement();
             ResultSet doctors = sql.executeQuery("SELECT 1 FROM Doctors WHERE Doctor_ID = 1")) {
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
        runDemoFile(true);
        filledOn = null;
        fillAppointments();
    }

    private static void runDemoFile(boolean emptyFirst) {
        try (Connection connection = Database.connections().getConnection()) {
            connection.setAutoCommit(false);
            try (Statement sql = connection.createStatement()) {
                if (emptyFirst) {
                    sql.execute("DELETE FROM Appointment");
                    sql.execute("DELETE FROM Users WHERE Demo OR Role <> 'ADMIN'");
                    for (String table : List.of("Patient", "Maintenance", "Services", "Equipment", "Staff", "Doctors")) {
                        sql.execute("DELETE FROM " + table);
                    }
                }
                Migrations.runFile(sql, "demo.sql");
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load the demo data", e);
        }
    }

    /** Runs once a day: makes sure the demo doctors have visits from last week to next week. */
    public static synchronized void fillAppointments() {
        LocalDate today = Clinic.today();
        if (!isOn() || today.equals(filledOn)) {
            return;
        }
        Database.run(em -> {
            for (LocalDate day = today.minusDays(7); !day.isAfter(today.plusDays(7)); day = day.plusDays(1)) {
                for (int doctorId = 1; doctorId <= DEMO_DOCTORS; doctorId++) {
                    fill(em, doctorId, day);
                }
            }
        });
        filledOn = today;
    }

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
            if (patient == null || at.plusMinutes(Slots.MINUTES).toLocalTime().isAfter(hours.getEnd()) || isBusy(em, patient, at)) {
                continue;
            }
            MedicalService service = i % 3 == 0 ? em.find(MedicalService.class, 1 + Math.floorMod(seed + i, 3)) : null;
            Appointment visit = new Appointment(patient, doctor, at, service, em.find(PaymentMethod.class, 1 + i % 2));
            if (day.isBefore(Clinic.today())) {
                visit.setStatus(i == 4 ? AppointmentStatus.NO_SHOW : AppointmentStatus.DONE);
                visit.setNote(i == 4 ? null : NOTES.get(Math.floorMod(seed + i, NOTES.size())));
            }
            em.persist(visit);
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
