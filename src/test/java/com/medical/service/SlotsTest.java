package com.medical.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medical.model.DoctorHours;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SlotsTest {

    private static final LocalDate DAY = LocalDate.of(2027, 1, 4);
    private static final LocalDateTime DAY_BEFORE = DAY.minusDays(1).atTime(12, 0);

    private static DoctorHours hours(String start, String end) {
        return new DoctorHours(1, 1, LocalTime.parse(start), LocalTime.parse(end));
    }

    @Test
    void cutsTheHoursIntoHalfHours() {
        assertEquals(List.of(DAY.atTime(10, 0), DAY.atTime(10, 30), DAY.atTime(11, 0)),
                Slots.free(DAY, hours("10:00", "11:30"), Set.of(), DAY_BEFORE));
    }

    @Test
    void aVisitMustEndBeforeTheDoctorLeaves() {
        assertEquals(1, Slots.free(DAY, hours("10:00", "10:50"), Set.of(), DAY_BEFORE).size());
    }

    @Test
    void skipsTakenAndPastTimes() {
        assertEquals(List.of(DAY.atTime(11, 0)),
                Slots.free(DAY, hours("10:00", "12:00"), Set.of(DAY.atTime(11, 30)), DAY.atTime(10, 30)));
    }

    @Test
    void nothingOnADayOffOrTooFarAhead() {
        assertTrue(Slots.free(DAY, null, Set.of(), DAY_BEFORE).isEmpty());
        assertTrue(Slots.free(DAY, hours("10:00", "12:00"), Set.of(), DAY_BEFORE.minusDays(Slots.DAYS_AHEAD)).isEmpty());
        assertEquals(4, Slots.free(DAY, hours("10:00", "12:00"), Set.of(), DAY_BEFORE.minusDays(Slots.DAYS_AHEAD - 1)).size());
    }

    @Test
    void hoursUntilMidnightDoNotRunForever() {
        assertEquals(LocalDateTime.of(DAY, LocalTime.of(23, 0)),
                Slots.free(DAY, hours("23:00", "23:59"), Set.of(), DAY_BEFORE).get(0));
        assertEquals(1, Slots.free(DAY, hours("23:00", "23:59"), Set.of(), DAY_BEFORE).size());
    }
}
