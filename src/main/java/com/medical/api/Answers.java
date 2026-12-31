package com.medical.api;

import com.medical.model.Appointment;
import com.medical.model.AppointmentStatus;
import com.medical.model.Disease;
import com.medical.model.Doctor;
import com.medical.model.Patient;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * What the API sends. The tables hold more, and it is left out here on purpose: a patient never gets a doctor's SSN,
 * email or phone, and never the doctor's private notes.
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
            return new DoctorCard(doctor.getId(), doctor.getName(), doctor.getSpecialization(), doctor.getDepartment().getName(),
                    doctor.getPrice(), days == null ? List.of() : days);
        }
    }

    record PatientVisit(int id, LocalDateTime startsAt, AppointmentStatus status, int doctorId, String doctor, String specialization,
                        BigDecimal price, String service, String payment) {
        static PatientVisit of(Appointment a) {
            return new PatientVisit(a.getId(), a.getStartsAt(), a.getStatus(), a.getDoctor().getId(), a.getDoctor().getName(),
                    a.getDoctor().getSpecialization(), a.getDoctor().getPrice(), a.getService() == null ? null : a.getService().getName(),
                    a.getMethod().getName());
        }
    }

    record DoctorVisit(int id, LocalDateTime startsAt, AppointmentStatus status, int patientId, String patient, LocalDate birthDate,
                       String service, String note) {
        static DoctorVisit of(Appointment a) {
            return new DoctorVisit(a.getId(), a.getStartsAt(), a.getStatus(), a.getPatient().getId(), a.getPatient().getName(),
                    a.getPatient().getBirthDate(), a.getService() == null ? null : a.getService().getName(), a.getNote());
        }
    }

    record DiseaseName(int id, String name) {
        static DiseaseName of(Disease disease) {
            return new DiseaseName(disease.getId(), disease.getName());
        }
    }

    /** A patient's file as their doctor sees it. */
    record PatientFile(int id, String name, LocalDate birthDate, String gender, String phone, String bloodType,
                       List<DiseaseName> diseases, List<DoctorVisit> visits) {
        static PatientFile of(Patient patient, List<Appointment> visits) {
            return new PatientFile(patient.getId(), patient.getName(), patient.getBirthDate(), patient.getGender(), patient.getPhone(),
                    patient.getBloodType() == null ? null : patient.getBloodType().getName(),
                    patient.getDiseases().stream().map(DiseaseName::of).toList(), visits.stream().map(DoctorVisit::of).toList());
        }
    }

    record Failure(String code, String message) {
    }
}
