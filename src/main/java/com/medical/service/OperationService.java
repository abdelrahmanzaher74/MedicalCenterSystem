package com.medical.service;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Doctor;
import com.medical.model.OperatingRoom;
import com.medical.model.Operation;
import com.medical.model.OperationStatus;
import com.medical.model.Patient;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.util.Database;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Doctors ask for operations and do them. Reception gives each one a time, a room and a price. */
public final class OperationService {

    public static final int DAYS_AHEAD = 180;
    private static final int LONGEST = 720;

    /** What reception decides about an operation. */
    public record Plan(LocalDateTime startsAt, int minutes, int roomId, BigDecimal price, String instructions) {
    }

    private static final String WITH_NAMES = "SELECT o FROM Operation o JOIN FETCH o.doctor JOIN FETCH o.patient LEFT JOIN FETCH o.room ";
    /** These hold their room. A cancelled one gives it back, and a request has none yet. */
    private static final List<OperationStatus> PLACED = List.of(OperationStatus.PLANNED, OperationStatus.RUNNING, OperationStatus.DONE);

    private OperationService() {
    }

    // ---------- Lists ----------

    public static List<OperatingRoom> rooms() {
        return Database.call(em -> em.createQuery("SELECT r FROM OperatingRoom r ORDER BY r.id", OperatingRoom.class).getResultList());
    }

    public static List<Operation> onDay(LocalDate day) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE o.startsAt >= :from AND o.startsAt < :to AND o.status IN :placed ORDER BY o.startsAt, o.id", Operation.class)
                .setParameter("from", day.atStartOfDay()).setParameter("to", day.plusDays(1).atStartOfDay())
                .setParameter("placed", PLACED).getResultList());
    }

    /** The operations that wait for a time, urgent ones first. */
    public static List<Operation> requests() {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE o.status = :requested ORDER BY o.urgent DESC, o.id", Operation.class)
                .setParameter("requested", OperationStatus.REQUESTED).setMaxResults(100).getResultList());
    }

    /** Everything a doctor asked for or does: what is ahead first, then the last ones done. */
    public static List<Operation> ofDoctor(int doctorId) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE o.doctor.id = :id AND o.status <> :cancelled ORDER BY o.startsAt DESC, o.id DESC", Operation.class)
                .setParameter("id", doctorId).setParameter("cancelled", OperationStatus.CANCELLED).setMaxResults(100).getResultList());
    }

    public static List<Operation> ofPatient(int patientId) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE o.patient.id = :id ORDER BY o.startsAt DESC, o.id DESC", Operation.class)
                .setParameter("id", patientId).setMaxResults(100).getResultList());
    }

    /** The operations a doctor may read about one patient: only their own. */
    public static List<Operation> ofPatientWithDoctor(int patientId, int doctorId) {
        return ofPatient(patientId).stream().filter(o -> o.getDoctor().getId() == doctorId).toList();
    }

    public static Operation get(int id) {
        return Database.call(em -> em.createQuery(WITH_NAMES + "WHERE o.id = :id", Operation.class).setParameter("id", id)
                .getResultStream().findFirst().orElseThrow(() -> Problem.missing("The operation")));
    }

    // ---------- The doctor asks ----------

    public static int request(SignedIn me, int patientId, String name, int minutes, boolean urgent, String note) {
        if (!me.is(Role.DOCTOR)) {
            throw Problem.forbidden("Only a doctor can ask for an operation");
        }
        checkLength(minutes);
        return Database.call(em -> {
            if (!PatientService.maySee(em, me, patientId)) {
                throw Problem.missing("The patient");
            }
            Operation operation = new Operation(em.find(Patient.class, patientId), em.find(Doctor.class, me.doctorId()), name, minutes, urgent, note);
            em.persist(operation);
            return operation.getId();
        });
    }

    // ---------- Reception plans ----------

    /** Plans a new operation without a request, for example one that was agreed on the phone. */
    public static int planNew(SignedIn me, int patientId, int doctorId, String name, boolean urgent, Plan plan) {
        onlyReception(me);
        return Database.call(em -> {
            Patient patient = found(em.find(Patient.class, patientId), "The patient");
            Doctor doctor = found(em.find(Doctor.class, doctorId), "The doctor");
            Operation operation = new Operation(patient, doctor, name, plan.minutes(), urgent, null);
            place(em, operation, plan);
            em.persist(operation);
            BillService.forOperation(em, operation);
            return operation.getId();
        });
    }

    /** Gives a request its time, or moves an operation that did not start yet. */
    public static void plan(SignedIn me, int id, Plan plan) {
        onlyReception(me);
        Database.run(em -> {
            Operation operation = findFor(em, me, id);
            if (operation.getStatus() != OperationStatus.REQUESTED && operation.getStatus() != OperationStatus.PLANNED) {
                throw Problem.conflict("already_started", "This operation has started, so its time cannot change");
            }
            place(em, operation, plan);
            BillService.forOperation(em, operation);
        });
    }

    private static void place(EntityManager em, Operation operation, Plan plan) {
        checkLength(plan.minutes());
        LocalDateTime start = plan.startsAt();
        LocalDateTime now = Clinic.now();
        if (start.getMinute() % Slots.MINUTES != 0 || start.getSecond() != 0) {
            throw Problem.invalid("An operation starts on the hour or at half past");
        }
        if (start.isBefore(now.minusMinutes(Slots.MINUTES)) || start.isAfter(now.plusDays(DAYS_AHEAD))) {
            throw Problem.invalid("Choose a time from now up to {0} days ahead", DAYS_AHEAD);
        }
        if (!start.plusMinutes(plan.minutes()).toLocalDate().equals(start.toLocalDate())) {
            throw Problem.invalid("An operation has to end on the same day");
        }
        // Always in this order, here and when a visit is booked, so two people never wait for each other forever
        em.find(Patient.class, operation.getPatient().getId(), LockModeType.PESSIMISTIC_WRITE);
        em.find(Doctor.class, operation.getDoctor().getId(), LockModeType.PESSIMISTIC_WRITE);
        OperatingRoom room = found(em.find(OperatingRoom.class, plan.roomId(), LockModeType.PESSIMISTIC_WRITE), "The room");
        Problem clash = clash(em, operation, start, start.plusMinutes(plan.minutes()), room);
        if (clash != null) {
            throw clash;
        }
        operation.plan(start, plan.minutes(), room, plan.price(), plan.instructions());
    }

    /** Says who or what is busy at that time, or null when everyone is free. */
    static Problem clash(EntityManager em, Operation operation, LocalDateTime start, LocalDateTime end, OperatingRoom room) {
        for (Operation other : placedBetween(em, start, end)) {
            if (other.getId().equals(operation.getId())) {
                continue;
            }
            LocalDateTime from = other.getStartsAt();
            LocalDateTime to = other.getEndsAt();
            if (other.getRoom().getId().equals(room.getId())) {
                return Problem.conflict("room_busy", "{0} is taken from {1} to {2}", room.getName(), from, to);
            }
            if (other.getDoctor().getId().equals(operation.getDoctor().getId())) {
                return Problem.conflict("doctor_busy", "{0} has another operation from {1} to {2}", operation.getDoctor().getName(), from, to);
            }
            if (other.getPatient().getId().equals(operation.getPatient().getId())) {
                return Problem.conflict("patient_busy", "This patient has another operation from {0} to {1}", from, to);
            }
        }
        List<Appointment> visits = em.createQuery("SELECT a FROM Appointment a WHERE a.activeSlot > :from AND a.activeSlot < :to AND a.status = :booked"
                        + " AND (a.doctor = :doctor OR a.patient = :patient) ORDER BY a.startsAt", Appointment.class)
                .setParameter("from", start.minusMinutes(Slots.MINUTES)).setParameter("to", end).setParameter("booked", AppointmentStatus.BOOKED)
                .setParameter("doctor", operation.getDoctor()).setParameter("patient", operation.getPatient()).getResultList();
        if (visits.isEmpty()) {
            return null;
        }
        Appointment first = visits.get(0);
        return first.getDoctor().getId().equals(operation.getDoctor().getId())
                ? Problem.conflict("doctor_busy", "{0} has a visit at {1}. Choose another time, or move the visit first", operation.getDoctor().getName(), first.getStartsAt())
                : Problem.conflict("patient_busy", "This patient has a visit at {0}", first.getStartsAt());
    }

    /** The operations that touch this time, by anyone and in any room. */
    static List<Operation> placedBetween(EntityManager em, LocalDateTime start, LocalDateTime end) {
        return em.createQuery("SELECT o FROM Operation o JOIN FETCH o.room WHERE o.startsAt < :end AND o.endsAt > :start AND o.status IN :placed ORDER BY o.startsAt", Operation.class)
                .setParameter("start", start).setParameter("end", end).setParameter("placed", PLACED).getResultList();
    }

    // ---------- Changes ----------

    /** Reception can cancel until it starts. The doctor can only take back a request. */
    public static void cancel(SignedIn me, int id) {
        Database.run(em -> {
            Operation operation = findFor(em, me, id);
            boolean open = operation.getStatus() == OperationStatus.REQUESTED || operation.getStatus() == OperationStatus.PLANNED && !me.is(Role.DOCTOR);
            if (me.is(Role.PATIENT)) {
                throw Problem.forbidden("Ask reception to cancel an operation");
            }
            if (!open) {
                throw Problem.conflict("not_planned", me.is(Role.DOCTOR) ? "Reception planned this operation, so ask them to cancel it" : "This operation cannot be cancelled any more");
            }
            BillService.drop(em, operation);
            operation.setStatus(OperationStatus.CANCELLED);
        });
    }

    public static void start(SignedIn me, int id) {
        Database.run(em -> {
            Operation operation = findForItsDoctor(em, me, id);
            if (operation.getStatus() != OperationStatus.PLANNED) {
                throw Problem.conflict("not_planned", "Only a planned operation can start");
            }
            checkToday(operation);
            operation.setStatus(OperationStatus.RUNNING);
        });
    }

    /** Ends the operation with the doctor's report. Calling it again changes the report. */
    public static void finish(SignedIn me, int id, String report) {
        Database.run(em -> {
            Operation operation = findForItsDoctor(em, me, id);
            if (!PLACED.contains(operation.getStatus())) {
                throw Problem.conflict("not_planned", "Only a planned operation can end");
            }
            checkToday(operation);
            operation.setStatus(OperationStatus.DONE);
            operation.setReport(report);
        });
    }

    private static void checkToday(Operation operation) {
        if (operation.getStartsAt().toLocalDate().isAfter(Clinic.today())) {
            throw Problem.conflict("too_early", "This operation is on another day");
        }
    }

    private static void checkLength(int minutes) {
        if (minutes < Slots.MINUTES || minutes > LONGEST || minutes % Slots.MINUTES != 0) {
            throw Problem.invalid("Choose how long the operation takes from the list");
        }
    }

    private static void onlyReception(SignedIn me) {
        if (!me.is(Role.ADMIN, Role.RECEPTION)) {
            throw Problem.forbidden("Only reception can plan operations");
        }
    }

    private static Operation findForItsDoctor(EntityManager em, SignedIn me, int id) {
        if (!me.is(Role.DOCTOR, Role.ADMIN)) {
            throw Problem.forbidden("Only the doctor can do this");
        }
        return findFor(em, me, id);
    }

    /** Finds an operation. For anyone it does not belong to, it does not exist. */
    private static Operation findFor(EntityManager em, SignedIn me, int id) {
        Operation operation = em.find(Operation.class, id, LockModeType.PESSIMISTIC_WRITE);
        boolean mine = operation != null && switch (me.role()) {
            case ADMIN, RECEPTION -> true;
            case DOCTOR -> operation.getDoctor().getId().equals(me.doctorId());
            case PATIENT -> operation.getPatient().getId().equals(me.patientId());
        };
        if (!mine) {
            throw Problem.missing("The operation");
        }
        return operation;
    }

    private static <T> T found(T thing, String what) {
        if (thing == null) {
            throw Problem.missing(what);
        }
        return thing;
    }
}
