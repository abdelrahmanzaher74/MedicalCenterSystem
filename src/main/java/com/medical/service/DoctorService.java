package com.medical.service;

import com.medical.model.Department;
import com.medical.model.Doctor;
import com.medical.model.DoctorHours;
import com.medical.util.Database;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;

public final class DoctorService {

    public record Details(String name, String ssn, String specialization, String gender, String email, String phone,
                          BigDecimal price, int departmentId) {
    }

    private DoctorService() {
    }

    public static List<Doctor> all() {
        return Database.call(em -> em.createQuery("SELECT d FROM Doctor d JOIN FETCH d.department ORDER BY d.name", Doctor.class).getResultList());
    }

    public static Doctor get(int id) {
        return Database.call(em -> em.createQuery("SELECT d FROM Doctor d JOIN FETCH d.department WHERE d.id = :id", Doctor.class)
                .setParameter("id", id).getResultStream().findFirst().orElseThrow(() -> Problem.missing("The doctor")));
    }

    public static List<DoctorHours> hours(int doctorId) {
        return Database.call(em -> em.createQuery("SELECT h FROM DoctorHours h WHERE h.doctorId = :id ORDER BY h.weekday", DoctorHours.class)
                .setParameter("id", doctorId).getResultList());
    }

    /** The hours of every doctor who works on that day, by doctor id. */
    public static Map<Integer, DoctorHours> hoursOn(LocalDate day) {
        return Database.call(em -> em.createQuery("SELECT h FROM DoctorHours h WHERE h.weekday = :day", DoctorHours.class)
                .setParameter("day", day.getDayOfWeek().getValue()).getResultList()).stream().collect(Collectors.toMap(DoctorHours::getDoctorId, h -> h));
    }

    /** The weekdays each doctor works, from 1 for Monday to 7 for Sunday, by doctor id. */
    public static Map<Integer, List<Integer>> workdays() {
        return Database.call(em -> em.createQuery("SELECT h FROM DoctorHours h ORDER BY h.doctorId, h.weekday", DoctorHours.class).getResultList())
                .stream().collect(Collectors.groupingBy(DoctorHours::getDoctorId, Collectors.mapping(DoctorHours::getWeekday, Collectors.toList())));
    }

    /** Adds a doctor when id is null, or changes one. The hours replace the old ones; booked visits stay. */
    public static int save(Integer id, Details details, List<DoctorHours> hours) {
        try {
            return Database.call(em -> {
                Doctor doctor = id == null ? new Doctor() : em.find(Doctor.class, id);
                Department department = em.find(Department.class, details.departmentId());
                if (doctor == null || department == null) {
                    throw Problem.missing(doctor == null ? "The doctor" : "The department");
                }
                doctor.setName(details.name());
                doctor.setSsn(details.ssn());
                doctor.setSpecialization(details.specialization());
                doctor.setGender(details.gender());
                doctor.setEmail(details.email());
                doctor.setPhone(details.phone());
                doctor.setPrice(details.price());
                doctor.setDepartment(department);
                em.persist(doctor);
                em.flush();
                em.createQuery("DELETE FROM DoctorHours h WHERE h.doctorId = :id").setParameter("id", doctor.getId()).executeUpdate();
                for (DoctorHours day : hours) {
                    em.persist(new DoctorHours(doctor.getId(), day.getWeekday(), day.getStart(), day.getEnd()));
                }
                return doctor.getId();
            });
        } catch (ConstraintViolationException e) {
            throw Problem.conflict("ssn_used", "Another doctor has this SSN");
        }
    }

    public static void delete(int id) {
        try {
            Database.run(em -> {
                if (em.createNativeQuery("DELETE FROM Doctors WHERE Doctor_id = ?").setParameter(1, id).executeUpdate() == 0) {
                    throw Problem.missing("The doctor");
                }
            });
        } catch (ConstraintViolationException e) {
            throw Problem.conflict("has_visits", "This doctor has visits or operations, so the record has to stay");
        }
    }
}
