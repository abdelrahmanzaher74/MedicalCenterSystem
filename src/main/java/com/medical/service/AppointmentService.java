package com.medical.service;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Doctor;
import com.medical.model.DoctorHours;
import com.medical.model.MedicalService;
import com.medical.model.Medicine;
import com.medical.model.Operation;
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
    static final int MAX_MEDICINES = 20;

    private static final String WITH_NAMES = "SELECT a FROM Appointment a JOIN FETCH a.doctor JOIN FETCH a.patient"
            + " JOIN FETCH a.method LEFT JOIN FETCH a.service ";

    private AppointmentService() {
    }

    // ---------- Lists ----------

    public static List<Appointment> ofPatient(int patientId) {
        return Database.call(em -> withMedicines(em, em.createQuery(WITH_NAMES + "WHERE a.patient.id = :id ORDER BY a.startsAt DESC", Appointment.class)
                .setParameter("id", patientId).setMaxResults(100).getResultList()));
    }

    public static List<Appointment> ofDoctor(int doctorId, LocalDate day) {
        return Database.call(em -> withMedicines(em, em.createQuery(WITH_NAMES + "WHERE a.doctor.id = :id AND a.startsAt >= :from AND a.startsAt < :to"
                        + " AND a.status <> :cancelled ORDER BY a.startsAt", Appointment.class)
                .setParameter("id", doctorId)
                .setParameter("from", day.atStartOfDay())
                .setParameter("to", day.plusDays(1).atStartOfDay())
                .setParameter("cancelled", AppointmentStatus.CANCELLED)
                .getResultList()));
    }

    /** Fills the medicines of visits that were just read. One query for all of them, however many there are. */
    private static List<Appointment> withMedicines(EntityManager em, List<Appointment> visits) {
        if (!visits.isEmpty()) {
            em.createQuery("SELECT DISTINCT a FROM Appointment a LEFT JOIN FETCH a.medicines WHERE a IN :visits", Appointment.class)
                    .setParameter("visits", visits).getResultList();
        }
        return visits;
    }

    public static List<Appointment> onDay(LocalDate day) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE a.startsAt >= :from AND a.startsAt < :to ORDER BY a.startsAt, a.id", Appointment.class)
                .setParameter("from", day.atStartOfDay())
                .setParameter("to", day.plusDays(1).atStartOfDay())
                .getResultList());
    }

    /** One visit with its medicines, for its patient, its doctor or the admin. */
    public static Appointment open(SignedIn me, int id) {
        return Database.call(em -> {
            Appointment visit = em.createQuery(WITH_NAMES + "LEFT JOIN FETCH a.medicines WHERE a.id = :id", Appointment.class)
                    .setParameter("id", id).getResultStream().findFirst().orElse(null);
            if (visit == null || !(me.is(Role.ADMIN) || me.is(Role.DOCTOR) && visit.getDoctor().getId().equals(me.doctorId())
                    || me.is(Role.PATIENT) && visit.getPatient().getId().equals(me.patientId()))) {
                throw Problem.missing("The visit");
            }
            return visit;
        });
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
        // A doctor in the operating room cannot see patients
        for (Operation operation : OperationService.placedBetween(em, day.atStartOfDay(), day.plusDays(1).atStartOfDay())) {
            if (operation.getDoctor().getId() == doctorId && hours != null) {
                taken.addAll(Slots.touchedBy(day, hours, operation.getStartsAt(), operation.getEndsAt()));
            }
        }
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
                // And with this one, reception cannot plan an operation of the doctor in the same second
                Doctor doctor = em.find(Doctor.class, doctorId, LockModeType.PESSIMISTIC_WRITE);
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
                    throw Problem.conflict("too_many", "You already have {0} upcoming appointments", MAX_UPCOMING);
                }
                if (!freeSlots(em, doctorId, at.toLocalDate()).contains(at)) {
                    throw slotTaken();
                }
                if (OperationService.placedBetween(em, at, at.plusMinutes(Slots.MINUTES)).stream().anyMatch(o -> o.getPatient().getId() == patientId)) {
                    throw Problem.conflict("patient_busy", "This patient has an operation at that time");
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
            BillService.drop(em, appointment);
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
            if (result == AppointmentStatus.DONE) {
                BillService.forVisit(em, appointment);
            } else if (result == AppointmentStatus.NO_SHOW) {
                BillService.drop(em, appointment);
                appointment.setArrivedAt(null);
                appointment.setCalledAt(null);
            }
            appointment.setStatus(result);
            appointment.setNote(note);
        });
    }

    // ---------- The waiting line ----------

    /** Reception says the patient is here, or takes it back after a wrong tap. The bill opens at the same moment. */
    public static void setArrived(SignedIn me, int appointmentId, boolean here) {
        if (!me.is(Role.ADMIN, Role.RECEPTION)) {
            throw Problem.forbidden("Only reception can say who arrived");
        }
        Database.run(em -> {
            Appointment visit = findOpenToday(em, me, appointmentId);
            if (visit.getCalledAt() != null) {
                throw Problem.conflict("inside", "This patient is already with the doctor");
            }
            if (here) {
                BillService.forVisit(em, visit);
            } else {
                BillService.drop(em, visit);
            }
            visit.setArrivedAt(here ? Clinic.now() : null);
        });
    }

    /** The doctor calls a waiting patient in. */
    public static void call(SignedIn me, int appointmentId) {
        if (!me.is(Role.DOCTOR)) {
            throw Problem.forbidden("Only the doctor can do this");
        }
        Database.run(em -> {
            Appointment visit = findOpenToday(em, me, appointmentId);
            if (visit.getArrivedAt() == null) {
                throw Problem.conflict("not_here", "This patient has not arrived yet");
            }
            visit.setCalledAt(Clinic.now());
        });
    }

    private static Appointment findOpenToday(EntityManager em, SignedIn me, int id) {
        Appointment visit = findFor(em, me, id);
        if (visit.getStatus() != AppointmentStatus.BOOKED) {
            throw Problem.conflict("not_booked", "This visit is over or cancelled");
        }
        if (!visit.getStartsAt().toLocalDate().equals(Clinic.today())) {
            throw Problem.conflict("too_early", "This appointment is on another day");
        }
        return visit;
    }

    /** How many people the doctor sees before this waiting patient. The line goes by the time of the visit, not by who came first. */
    public static int ahead(Appointment visit) {
        return (int) ofDoctor(visit.getDoctor().getId(), visit.getStartsAt().toLocalDate()).stream()
                .filter(other -> other.isWaiting() && other.getStartsAt().isBefore(visit.getStartsAt())).count();
    }

    // ---------- Medicines ----------

    public static void addMedicine(SignedIn me, int appointmentId, String name, String dose, String howLong) {
        Database.run(em -> {
            Appointment visit = findToPrescribe(em, me, appointmentId);
            if (visit.getMedicines().size() >= MAX_MEDICINES) {
                throw Problem.conflict("many_medicines", "A visit can have up to {0} medicines", MAX_MEDICINES);
            }
            em.persist(new Medicine(visit, name, dose, howLong));
        });
    }

    public static void removeMedicine(SignedIn me, int appointmentId, int medicineId) {
        Database.run(em -> {
            Appointment visit = findToPrescribe(em, me, appointmentId);
            Medicine medicine = visit.getMedicines().stream().filter(m -> m.getId() == medicineId).findFirst()
                    .orElseThrow(() -> Problem.missing("The medicine"));
            em.remove(medicine);
        });
    }

    private static Appointment findToPrescribe(EntityManager em, SignedIn me, int id) {
        Appointment visit = findFor(em, me, id);
        if (!me.is(Role.DOCTOR)) {
            throw Problem.forbidden("Only the doctor can do this");
        }
        if (visit.getStatus() == AppointmentStatus.CANCELLED || visit.getStatus() == AppointmentStatus.NO_SHOW) {
            throw Problem.conflict("not_booked", "The patient did not come to this visit");
        }
        if (visit.getStartsAt().toLocalDate().isAfter(Clinic.today())) {
            throw Problem.conflict("too_early", "This appointment is on another day");
        }
        return visit;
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
