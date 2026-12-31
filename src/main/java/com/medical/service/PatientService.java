package com.medical.service;

import com.medical.model.BloodType;
import com.medical.model.Disease;
import com.medical.model.OperationStatus;
import com.medical.model.Patient;
import com.medical.model.Role;
import com.medical.model.SignedIn;
import com.medical.util.Database;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;

public final class PatientService {

    public static final int PAGE = 50;

    /** What reception writes about a patient. */
    public record Details(String name, String ssn, String email, String phone, String gender, String maritalStatus,
                          LocalDate birthDate, String address, Integer bloodTypeId) {
    }

    private PatientService() {
    }

    /** The newest patients first, or the ones whose name, phone or SSN matches. */
    public static List<Patient> search(String text) {
        String like = text == null ? "%" : "%" + text.trim().toLowerCase().replaceAll("[%_\\\\]", "") + "%";
        return Database.call(em -> em.createQuery("SELECT p FROM Patient p LEFT JOIN FETCH p.bloodType"
                        + " WHERE LOWER(p.name) LIKE :q OR p.phone LIKE :q OR p.ssn LIKE :q OR :q = '%' ORDER BY p.id DESC", Patient.class)
                .setParameter("q", like).setMaxResults(PAGE).getResultList());
    }

    /**
     * Opens a patient's file with the diseases. A doctor can open it only after the patient booked with them, or for an operation of theirs.
     * For everyone else who should not see it, it does not exist.
     */
    public static Patient open(SignedIn me, int patientId) {
        return Database.call(em -> {
            if (!maySee(em, me, patientId)) {
                throw Problem.missing("The patient");
            }
            return em.createQuery("SELECT p FROM Patient p LEFT JOIN FETCH p.bloodType LEFT JOIN FETCH p.diseases WHERE p.id = :id", Patient.class)
                    .setParameter("id", patientId).getResultStream().findFirst()
                    .orElseThrow(() -> Problem.missing("The patient"));
        });
    }

    static boolean maySee(EntityManager em, SignedIn me, int patientId) {
        return switch (me.role()) {
            case ADMIN, RECEPTION -> true;
            case PATIENT -> me.patientId() == patientId;
            case DOCTOR -> em.createQuery("SELECT COUNT(a) FROM Appointment a WHERE a.patient.id = :patient AND a.doctor.id = :doctor"
                            + " AND a.activeSlot IS NOT NULL", Long.class)
                    .setParameter("patient", patientId).setParameter("doctor", me.doctorId()).getSingleResult() > 0
                    || em.createQuery("SELECT COUNT(o) FROM Operation o WHERE o.patient.id = :patient AND o.doctor.id = :doctor AND o.status <> :cancelled", Long.class)
                    .setParameter("patient", patientId).setParameter("doctor", me.doctorId()).setParameter("cancelled", OperationStatus.CANCELLED).getSingleResult() > 0;
        };
    }

    /** Adds a patient when id is null, or changes one. */
    public static int save(Integer id, Details details) {
        try {
            return Database.call(em -> {
                Patient patient = id == null ? new Patient() : em.find(Patient.class, id);
                if (patient == null) {
                    throw Problem.missing("The patient");
                }
                patient.setName(details.name());
                patient.setSsn(details.ssn());
                patient.setEmail(details.email());
                patient.setPhone(details.phone());
                patient.setGender(details.gender());
                patient.setMaritalStatus(details.maritalStatus());
                patient.setBirthDate(details.birthDate());
                patient.setAddress(details.address());
                patient.setBloodType(details.bloodTypeId() == null ? null : em.find(BloodType.class, details.bloodTypeId()));
                em.persist(patient);
                em.flush();
                return patient.getId();
            });
        } catch (ConstraintViolationException e) {
            throw Problem.conflict("ssn_used", "Another patient has this SSN");
        }
    }

    /** Deletes the patient with their appointments, diseases and account. */
    public static void delete(int id) {
        Database.run(em -> {
            if (em.createNativeQuery("DELETE FROM Patient WHERE Patient_id = ?").setParameter(1, id).executeUpdate() == 0) {
                throw Problem.missing("The patient");
            }
        });
    }

    public static void setDisease(SignedIn me, int patientId, int diseaseId, boolean has) {
        Database.run(em -> {
            if (!me.is(Role.DOCTOR, Role.ADMIN) || !maySee(em, me, patientId)) {
                throw Problem.missing("The patient");
            }
            Patient patient = em.find(Patient.class, patientId);
            Disease disease = em.find(Disease.class, diseaseId);
            if (patient == null || disease == null) {
                throw Problem.missing(patient == null ? "The patient" : "The disease");
            }
            if (has) {
                patient.getDiseases().add(disease);
            } else {
                patient.getDiseases().remove(disease);
            }
        });
    }

    public static List<Disease> allDiseases() {
        return Database.call(em -> em.createQuery("SELECT d FROM Disease d ORDER BY d.name", Disease.class).getResultList());
    }
}
