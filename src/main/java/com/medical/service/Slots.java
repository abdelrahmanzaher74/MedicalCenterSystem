package com.medical.service;

import com.medical.model.DoctorHours;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Works out the times a patient can book. It does not touch the database, so it is easy to test. */
public final class Slots {

    public static final int MINUTES = 30;
    public static final int DAYS_AHEAD = 60;

    private Slots() {
    }

    /**
     * @param hours when the doctor works on that weekday, or null on a day off
     * @param taken times that already have a patient
     */
    public static List<LocalDateTime> free(LocalDate day, DoctorHours hours, Set<LocalDateTime> taken, LocalDateTime now) {
        List<LocalDateTime> free = new ArrayList<>();
        if (hours == null || day.isAfter(now.toLocalDate().plusDays(DAYS_AHEAD))) {
            return free;
        }
        LocalDateTime end = day.atTime(hours.getEnd());
        for (LocalDateTime at = day.atTime(hours.getStart()); !at.plusMinutes(MINUTES).isAfter(end); at = at.plusMinutes(MINUTES)) {
            if (at.isAfter(now) && !taken.contains(at)) {
                free.add(at);
            }
        }
        return free;
    }

    /** The times of a day that something else covers, even if only for some minutes. */
    static Set<LocalDateTime> touchedBy(LocalDate day, DoctorHours hours, LocalDateTime start, LocalDateTime end) {
        Set<LocalDateTime> touched = new HashSet<>();
        LocalDateTime close = day.atTime(hours.getEnd());
        for (LocalDateTime at = day.atTime(hours.getStart()); at.isBefore(close); at = at.plusMinutes(MINUTES)) {
            if (at.isBefore(end) && at.plusMinutes(MINUTES).isAfter(start)) {
                touched.add(at);
            }
        }
        return touched;
    }
}
