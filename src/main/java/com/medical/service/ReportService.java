package com.medical.service;

import com.medical.model.AppointmentStatus;
import com.medical.util.Database;
import com.medical.util.Words;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Numbers for the dashboard and the reports page. */
public final class ReportService {

    /** One bar of a chart. Percent is its length next to the longest bar. */
    public record Bar(String name, long count, int percent) {
        public String getName() {
            return name;
        }

        public long getCount() {
            return count;
        }

        public int getPercent() {
            return percent;
        }
    }

    private ReportService() {
    }

    public static Map<String, Long> totals() {
        return Database.call(em -> {
            Map<String, Long> totals = new LinkedHashMap<>();
            for (String entity : List.of("Patient", "Doctor", "Appointment", "Operation", "Staff", "Equipment")) {
                totals.put(entity, em.createQuery("SELECT COUNT(x) FROM " + entity + " x", Long.class).getSingleResult());
            }
            return totals;
        });
    }

    /** Visits on each of the last 7 days and the next 7 days. */
    public static List<Bar> visitsPerDay(LocalDate today) {
        Map<LocalDate, Long> perDay = new LinkedHashMap<>();
        for (int i = -7; i <= 7; i++) {
            perDay.put(today.plusDays(i), 0L);
        }
        Database.call(em -> em.createQuery("SELECT a.startsAt FROM Appointment a WHERE a.startsAt >= :from AND a.startsAt < :to"
                                + " AND a.status <> :cancelled", LocalDateTime.class)
                        .setParameter("from", today.minusDays(7).atStartOfDay()).setParameter("to", today.plusDays(8).atStartOfDay())
                        .setParameter("cancelled", AppointmentStatus.CANCELLED).getResultList())
                .forEach(at -> perDay.merge(at.toLocalDate(), 1L, Long::sum));
        DateTimeFormatter format = DateTimeFormatter.ofPattern(Words.isArabic() ? "EEEE d MMMM" : "EEE d MMM", Words.locale());
        List<Object[]> rows = new ArrayList<>();
        perDay.forEach((day, count) -> rows.add(new Object[]{format.format(day), count}));
        return bars(rows);
    }

    public static List<Bar> visitsPerDoctor() {
        return query("SELECT d.name, COUNT(a) FROM Appointment a JOIN a.doctor d WHERE a.activeSlot IS NOT NULL GROUP BY d.id, d.name ORDER BY COUNT(a) DESC");
    }

    public static List<Bar> commonDiseases() {
        return query("SELECT d.name, COUNT(p) FROM Patient p JOIN p.diseases d GROUP BY d.id, d.name ORDER BY COUNT(p) DESC");
    }

    // ---------- Money ----------

    /** What the center took in the last 30 days, without the money it gave back. */
    public static BigDecimal income(LocalDate today) {
        return Database.call(em -> em.createQuery("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.returnedAt IS NULL AND p.paidAt >= :from", BigDecimal.class)
                .setParameter("from", today.minusDays(29).atStartOfDay()).getSingleResult());
    }

    public static List<Bar> incomePerDoctor(LocalDate today) {
        Map<String, BigDecimal> perDoctor = new LinkedHashMap<>();
        Database.call(em -> em.createQuery("SELECT COALESCE(vd.name, od.name), SUM(p.amount) FROM Payment p JOIN p.bill b"
                                + " LEFT JOIN b.visit v LEFT JOIN v.doctor vd LEFT JOIN b.operation o LEFT JOIN o.doctor od"
                                + " WHERE p.returnedAt IS NULL AND p.paidAt >= :from GROUP BY COALESCE(vd.name, od.name) ORDER BY SUM(p.amount) DESC", Object[].class)
                        .setParameter("from", today.minusDays(29).atStartOfDay()).setMaxResults(8).getResultList())
                .forEach(row -> perDoctor.put((String) row[0], (BigDecimal) row[1]));
        return bars(perDoctor.entrySet().stream().map(e -> new Object[]{e.getKey(), e.getValue().longValue()}).toList());
    }

    public static List<Bar> commonOperations() {
        return query("SELECT o.name, COUNT(o) FROM Operation o WHERE o.status = com.medical.model.OperationStatus.DONE GROUP BY o.name ORDER BY COUNT(o) DESC");
    }

    private static List<Bar> query(String query) {
        return bars(Database.call(em -> em.createQuery(query, Object[].class).setMaxResults(8).getResultList()));
    }

    static List<Bar> bars(List<Object[]> rows) {
        long longest = rows.stream().mapToLong(row -> (Long) row[1]).max().orElse(0);
        return rows.stream().map(row -> new Bar((String) row[0], (Long) row[1],
                longest == 0 ? 0 : (int) Math.round(100.0 * (Long) row[1] / longest))).toList();
    }
}
