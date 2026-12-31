package com.medical.service;

import com.medical.model.BloodType;
import com.medical.model.Department;
import com.medical.model.Equipment;
import com.medical.model.Maintenance;
import com.medical.model.MaintenanceCompany;
import com.medical.model.MedicalService;
import com.medical.model.PaymentMethod;
import com.medical.model.Staff;
import com.medical.util.Database;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;

/** Running the center itself: staff, equipment, maintenance, and the lists the forms need. */
public final class CenterService {

    public record StaffDetails(String name, String ssn, String gender, String email, String phone, BigDecimal salary,
                               LocalDate startDate, int departmentId) {
    }

    public record EquipmentDetails(String name, String model, BigDecimal price, String interval) {
    }

    public record MaintenanceDetails(LocalDate date, BigDecimal cost, String type, String status, int equipmentId, int companyId) {
    }

    private CenterService() {
    }

    // ---------- Lists for the forms ----------

    public static List<Department> departments() {
        return list("SELECT d FROM Department d ORDER BY d.name", Department.class);
    }

    public static List<MedicalService> services() {
        return list("SELECT s FROM MedicalService s ORDER BY s.name", MedicalService.class);
    }

    public static List<PaymentMethod> paymentMethods() {
        return list("SELECT m FROM PaymentMethod m ORDER BY m.id", PaymentMethod.class);
    }

    public static List<MaintenanceCompany> companies() {
        return list("SELECT c FROM MaintenanceCompany c ORDER BY c.name", MaintenanceCompany.class);
    }

    /** Every blood type with the types that can receive it. */
    public static List<BloodType> bloodTypes() {
        return list("SELECT DISTINCT b FROM BloodType b LEFT JOIN FETCH b.receivers ORDER BY b.id", BloodType.class);
    }

    private static <T> List<T> list(String query, Class<T> type) {
        return Database.call(em -> em.createQuery(query, type).getResultList());
    }

    // ---------- Staff ----------

    public static List<Staff> staff() {
        return list("SELECT s FROM Staff s JOIN FETCH s.department ORDER BY s.name", Staff.class);
    }

    public static void saveStaff(Integer id, StaffDetails details) {
        try {
            Database.run(em -> {
                Staff person = id == null ? new Staff() : found(em.find(Staff.class, id), "The staff member");
                person.setName(details.name());
                person.setSsn(details.ssn());
                person.setGender(details.gender());
                person.setEmail(details.email());
                person.setPhone(details.phone());
                person.setSalary(details.salary());
                person.setStartDate(details.startDate());
                person.setDepartment(found(em.find(Department.class, details.departmentId()), "The department"));
                em.persist(person);
            });
        } catch (ConstraintViolationException e) {
            throw Problem.conflict("ssn_used", "Another staff member has this SSN");
        }
    }

    public static void deleteStaff(int id) {
        Database.run(em -> em.remove(found(em.find(Staff.class, id), "The staff member")));
    }

    // ---------- Equipment and maintenance ----------

    public static List<Equipment> equipment() {
        return list("SELECT e FROM Equipment e ORDER BY e.name", Equipment.class);
    }

    public static void saveEquipment(Integer id, EquipmentDetails details) {
        Database.run(em -> {
            Equipment device = id == null ? new Equipment() : found(em.find(Equipment.class, id), "The device");
            device.setName(details.name());
            device.setModel(details.model());
            device.setPrice(details.price());
            device.setInterval(details.interval());
            em.persist(device);
        });
    }

    /** Deletes the device with its maintenance records. */
    public static void deleteEquipment(int id) {
        Database.run(em -> em.remove(found(em.find(Equipment.class, id), "The device")));
    }

    public static List<Maintenance> maintenance() {
        return list("SELECT m FROM Maintenance m JOIN FETCH m.equipment JOIN FETCH m.company ORDER BY m.date DESC", Maintenance.class);
    }

    public static void saveMaintenance(Integer id, MaintenanceDetails details) {
        Database.run(em -> {
            Maintenance record = id == null ? new Maintenance() : found(em.find(Maintenance.class, id), "The record");
            record.setDate(details.date());
            record.setCost(details.cost());
            record.setType(details.type());
            record.setStatus(details.status());
            record.setEquipment(found(em.find(Equipment.class, details.equipmentId()), "The device"));
            record.setCompany(found(em.find(MaintenanceCompany.class, details.companyId()), "The company"));
            em.persist(record);
        });
    }

    public static void deleteMaintenance(int id) {
        Database.run(em -> em.remove(found(em.find(Maintenance.class, id), "The record")));
    }

    private static <T> T found(T thing, String what) {
        if (thing == null) {
            throw Problem.missing(what);
        }
        return thing;
    }
}
