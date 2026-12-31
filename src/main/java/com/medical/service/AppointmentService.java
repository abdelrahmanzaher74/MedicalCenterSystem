package com.medical.service;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Doctor;
import com.medical.model.DoctorHours;
import com.medical.model.MedicalService;
import com.medical.model.Patient;
import com.medical.model.PaymentMethod;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.util.Database;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.exception.ConstraintViolationException;

public final class AppointmentService {

    /** So one visitor cannot fill a doctor's whole week. */
    static final int MAX_UPCOMING = 5;

    private static final String WITH_NAMES = "SELECT a FROM Appointment a JOIN FETCH a.doctor JOIN FETCH a.patient"
            + " JOIN FETCH a.method LEFT JOIN FETCH a.service ";

    private AppointmentService() {
    }

    // ---------- Lists ----------

    public static List<Appointment> ofPatient(int patientId) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE a.patient.id = :id ORDER BY a.startsAt DESC", Appointment.class)
                .setParameter("id", patientId).setMaxResults(100).getResultList());
    }

    public static List<Appointment> ofDoctor(int doctorId, LocalDate day) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE a.doctor.id = :id AND a.startsAt >= :from AND a.startsAt < :to"
                        + " AND a.status <> :cancelled ORDER BY a.startsAt", Appointment.class)
                .setParameter("id", doctorId)
                .setParameter("from", day.atStartOfDay())
                .setParameter("to", day.plusDays(1).atStartOfDay())
                .setParameter("cancelled", AppointmentStatus.CANCELLED)
                .getResultList());
    }

    public static List<Appointment> onDay(LocalDate day) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE a.startsAt >= :from AND a.startsAt < :to ORDER BY a.startsAt, a.id", Appointment.class)
                .setParameter("from", day.atStartOfDay())
                .setParameter("to", day.plusDays(1).atStartOfDay())
                .getResultList());
    }

    /** The visits a doctor may read about one patient: only the visits to that doctor. */
    public static List<Appointment> ofPatientWithDoctor(int patientId, int doctorId) {
        return ofPatient(patientId).stream().filter(a -> a.getDoctor().getId() == doctorId).toList();
    }

    // ---------- Booking ----------

    public static List<LocalDateTime> freeSlots(int doctorId, LocalDate day) {
        return Database.call(em -> {
            if (em.find(Doctor.class, doctorId) == null) {
                throw Problem.missing("The doctor");
            }
            return freeSlots(em, doctorId, day);
        });
    }

    private static List<LocalDateTime> freeSlots(EntityManager em, int doctorId, LocalDate day) {
        DoctorHours hours = em.find(DoctorHours.class, new DoctorHours.Key(doctorId, day.getDayOfWeek().getValue()));
        Set<LocalDateTime> taken = new HashSet<>(em.createQuery(
                        "SELECT a.activeSlot FROM Appointment a WHERE a.doctor.id = :id AND a.activeSlot >= :from AND a.activeSlot < :to",
                        LocalDateTime.class)
                .setParameter("id", doctorId)
                .setParameter("from", day.atStartOfDay())
                .setParameter("to", day.plusDays(1).atStartOfDay())
                .getResultList());
        return Slots.free(day, hours, taken, Clinic.now());
    }

    /** Books a visit. A patient can only book for themself; reception and admin can book for anyone. */
    public static int book(SignedIn me, int patientId, int doctorId, LocalDateTime at, Integer serviceId, int methodId) {
        if (!me.is(Role.ADMIN, Role.RECEPTION) && !(me.is(Role.PATIENT) && me.patientId() == patientId)) {
            throw Problem.forbidden("You can only book for yourself");
        }
        try {
            return Database.call(em -> {
                // The lock makes two bookings of the same patient wait for each other, so the limit below holds
                Patient patient = em.find(Patient.class, patientId, LockModeType.PESSIMISTIC_WRITE);
                Doctor doctor = em.find(Doctor.class, doctorId);
                PaymentMethod method = em.find(PaymentMethod.class, methodId);
                MedicalService service = serviceId == null ? null : em.find(MedicalService.class, serviceId);
                if (patient == null) {
                    throw Problem.missing("The patient");
                }
                if (doctor == null) {
                    throw Problem.missing("The doctor");
                }
                if (method == null || (serviceId != null && service == null)) {
                    throw Problem.invalid("Choose a service and a payment method from the list");
                }
                if (me.is(Role.PATIENT) && upcoming(em, patientId) >= MAX_UPCOMING) {
                    throw Problem.conflict("too_many", "You already have " + MAX_UPCOMING + " upcoming appointments");
                }
                if (!freeSlots(em, doctorId, at.toLocalDate()).contains(at)) {
                    throw slotTaken();
                }
                Appointment appointment = new Appointment(patient, doctor, at, service, method);
                em.persist(appointment);
                em.flush();
                return appointment.getId();
            });
        } catch (ConstraintViolationException e) {
            // Someone took the time between our check and our save, or the patient sees another doctor then
            if (String.valueOf(e.getMessage()).toLowerCase().contains("one_doctor_per_slot")) {
                throw Problem.conflict("patient_busy", "This patient already has an appointment at that time");
            }
            throw slotTaken();
        }
    }

    private static Problem slotTaken() {
        return Problem.conflict("slot_taken", "This time is not free any more. Choose another one");
    }

    private static long upcoming(EntityManager em, int patientId) {
        return em.createQuery("SELECT COUNT(a) FROM Appointment a WHERE a.patient.id = :id AND a.status = :booked AND a.startsAt > :now", Long.class)
                .setParameter("id", patientId)
                .setParameter("booked", AppointmentStatus.BOOKED)
                .setParameter("now", Clinic.now())
                .getSingleResult();
    }

    // ---------- Changes ----------

    public static void cancel(SignedIn me, int appointmentId) {
        Database.run(em -> {
            Appointment appointment = findFor(em, me, appointmentId);
            if (me.is(Role.DOCTOR)) {
                throw Problem.forbidden("Ask reception to cancel an appointment");
            }
            if (appointment.getStatus() != AppointmentStatus.BOOKED) {
                throw Problem.conflict("not_booked", "Only a booked appointment can be cancelled");
            }
            if (me.is(Role.PATIENT) && !appointment.getStartsAt().isAfter(Clinic.now())) {
                throw Problem.conflict("too_late", "This appointment has already started");
            }
            appointment.setStatus(AppointmentStatus.CANCELLED);
        });
    }

    /** The doctor says whether the patient came, and can go back to BOOKED after a wrong tap. */
    public static void setResult(SignedIn me, int appointmentId, AppointmentStatus result, String note) {
        Database.run(em -> {
            Appointment appointment = findFor(em, me, appointmentId);
            if (!me.is(Role.DOCTOR, Role.ADMIN)) {
                throw Problem.forbidden("Only the doctor can do this");
            }
            if (result == AppointmentStatus.CANCELLED || appointment.getStatus() == AppointmentStatus.CANCELLED) {
                throw Problem.conflict("not_booked", "This appointment was cancelled");
            }
            if (appointment.getStartsAt().toLocalDate().isAfter(Clinic.today())) {
                throw Problem.conflict("too_early", "This appointment is on another day");
            }
            appointment.setStatus(result);
            appointment.setNote(note);
        });
    }

    /** Finds an appointment. For anyone it does not belong to, it does not exist. */
    private static Appointment findFor(EntityManager em, SignedIn me, int id) {
        Appointment appointment = em.find(Appointment.class, id, LockModeType.PESSIMISTIC_WRITE);
        boolean mine = appointment != null && switch (me.role()) {
            case ADMIN, RECEPTION -> true;
            case DOCTOR -> appointment.getDoctor().getId().equals(me.doctorId());
            case PATIENT -> appointment.getPatient().getId().equals(me.patientId());
        };
        if (!mine) {
            throw Problem.missing("The appointment");
        }
        return appointment;
    }
}
