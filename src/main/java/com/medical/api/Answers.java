package com.medical.api;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Bill;
import com.medical.model.Disease;
import com.medical.model.Doctor;
import com.medical.model.Medicine;
import com.medical.model.Operation;
import com.medical.model.OperationStatus;
import com.medical.model.Patient;
import com.medical.model.Payment;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.service.AppointmentService;
import com.medical.service.Clinic;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.medical.util.Words.t;

/**
 * What the API sends. The tables hold more, and it is left out here on purpose: a patient never gets a doctor's SSN,
 * email or phone, and never the doctor's private notes or the report of an operation. The records of the demo come in the language
 * the phone asks for, like on the site. What people typed themselves stays as they typed it.
 */
final class Answers {

    private Answers() {
    }

    record Me(String username, String name, Role role, boolean demo) {
        static Me of(SignedIn me) {
            return new Me(me.username(), me.name(), me.role(), me.demo());
        }
    }

    record Token(String token, Me me) {
    }

    /** The days are the weekdays the doctor works, from 1 for Monday to 7 for Sunday. */
    record DoctorCard(int id, String name, String specialization, String department, BigDecimal price, List<Integer> days) {
        static DoctorCard of(Doctor doctor, List<Integer> days) {
            return new DoctorCard(doctor.getId(), t(doctor.getName()), t(doctor.getSpecialization()), t(doctor.getDepartment().getName()),
                    doctor.getPrice(), days == null ? List.of() : days);
        }
    }

    record MedicineLine(int id, String name, String dose, String howLong) {
        static List<MedicineLine> of(Appointment visit) {
            return visit.getMedicines().stream().map((Medicine m) -> new MedicineLine(m.getId(), t(m.getName()), t(m.getDose()), t(m.getHowLong()))).toList();
        }
    }

    /** Where a patient is between the door and the doctor. Null when they are at neither. */
    enum Place {
        WAITING, INSIDE;

        static Place of(Appointment visit) {
            return !visit.getStartsAt().toLocalDate().equals(Clinic.today()) ? null : visit.isInside() ? INSIDE : visit.isWaiting() ? WAITING : null;
        }
    }

    /** While the patient waits, "ahead" says how many people the doctor sees before them. */
    record PatientVisit(int id, LocalDateTime startsAt, AppointmentStatus status, Place place, Integer ahead, int doctorId, String doctor,
                        String specialization, BigDecimal price, String service, String payment, List<MedicineLine> medicines) {
        static PatientVisit of(Appointment a) {
            Place place = Place.of(a);
            return new PatientVisit(a.getId(), a.getStartsAt(), a.getStatus(), place, place == Place.WAITING ? AppointmentService.ahead(a) : null,
                    a.getDoctor().getId(), t(a.getDoctor().getName()), t(a.getDoctor().getSpecialization()), a.getPrice(), serviceOf(a),
                    t(a.getMethod().getName()), MedicineLine.of(a));
        }
    }

    private static String serviceOf(Appointment a) {
        return a.getService() == null ? null : t(a.getService().getName());
    }

    /** An operation as its patient sees it. */
    record PatientOperation(int id, String name, OperationStatus status, LocalDateTime startsAt, int minutes, String room, int doctorId, String doctor,
                            BigDecimal price, String instructions) {
        static PatientOperation of(Operation o) {
            return new PatientOperation(o.getId(), t(o.getName()), o.getStatus(), o.getStartsAt(), o.getMinutes(), roomOf(o), o.getDoctor().getId(),
                    t(o.getDoctor().getName()), o.getPrice(), t(o.getInstructions()));
        }
    }

    /** An operation as its doctor sees it. */
    record DoctorOperation(int id, String name, OperationStatus status, boolean urgent, LocalDateTime startsAt, int minutes, String room,
                           int patientId, String patient, String requestNote, String report) {
        static DoctorOperation of(Operation o) {
            return new DoctorOperation(o.getId(), t(o.getName()), o.getStatus(), o.isUrgent(), o.getStartsAt(), o.getMinutes(), roomOf(o),
                    o.getPatient().getId(), o.getPatient().getName(), t(o.getRequestNote()), t(o.getReport()));
        }
    }

    private static String roomOf(Operation o) {
        return o.getRoom() == null ? null : t(o.getRoom().getName());
    }

    /** "operation" is its name, or null when the bill is for a visit. */
    record BillCard(int id, LocalDateTime createdAt, String doctor, String operation, String service, BigDecimal amount, BigDecimal paid,
                    BigDecimal left, List<PaymentLine> payments) {
        static BillCard of(Bill b) {
            return new BillCard(b.getId(), b.getCreatedAt(), t(b.getDoctor().getName()), b.getOperation() == null ? null : t(b.getOperation().getName()),
                    b.getVisit() == null ? null : serviceOf(b.getVisit()), b.getAmount(), b.getPaid(), b.getLeft(),
                    b.getPayments().stream().map(PaymentLine::of).toList());
        }
    }

    record PaymentLine(BigDecimal amount, String method, LocalDateTime paidAt, boolean returned) {
        static PaymentLine of(Payment p) {
            return new PaymentLine(p.getAmount(), t(p.getMethod().getName()), p.getPaidAt(), p.getReturnedAt() != null);
        }
    }

    record DoctorVisit(int id, LocalDateTime startsAt, AppointmentStatus status, Place place, int patientId, String patient, LocalDate birthDate,
                       String service, String note, List<MedicineLine> medicines) {
        static DoctorVisit of(Appointment a) {
            return new DoctorVisit(a.getId(), a.getStartsAt(), a.getStatus(), Place.of(a), a.getPatient().getId(), a.getPatient().getName(),
                    a.getPatient().getBirthDate(), serviceOf(a), t(a.getNote()), MedicineLine.of(a));
        }
    }

    record DiseaseName(int id, String name) {
        static DiseaseName of(Disease disease) {
            return new DiseaseName(disease.getId(), t(disease.getName()));
        }
    }

    /** A patient's file as their doctor sees it. */
    record PatientFile(int id, String name, LocalDate birthDate, String gender, String phone, String bloodType,
                       List<DiseaseName> diseases, List<DoctorVisit> visits, List<DoctorOperation> operations) {
        static PatientFile of(Patient patient, List<Appointment> visits, List<Operation> operations) {
            return new PatientFile(patient.getId(), patient.getName(), patient.getBirthDate(), patient.getGender(), patient.getPhone(),
                    patient.getBloodType() == null ? null : patient.getBloodType().getName(),
                    patient.getDiseases().stream().map(DiseaseName::of).toList(), visits.stream().map(DoctorVisit::of).toList(),
                    operations.stream().map(DoctorOperation::of).toList());
        }
    }

    record Failure(String code, String message) {
    }
}
