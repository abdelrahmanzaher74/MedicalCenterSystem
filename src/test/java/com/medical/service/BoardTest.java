package com.medical.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medical.model.Appointment;
import com.medical.model.Doctor;
import com.medical.model.DoctorHours;
import com.medical.model.OperatingRoom;
import com.medical.model.Operation;
import com.medical.model.Patient;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BoardTest {

    private static final LocalDate DAY = LocalDate.of(2027, 1, 4);
    private final Doctor doctor = withId(new Doctor(), 1);

    private static <T> T withId(T thing, int id) {
        try {
            Field field = thing.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(thing, id);
            return thing;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Operation operation(String at, int minutes, OperatingRoom room) {
        Operation operation = new Operation(new Patient(), doctor, "X", minutes, false, null);
        operation.plan(DAY.atTime(LocalTime.parse(at)), minutes, room, BigDecimal.ONE, null);
        return operation;
    }

    private static int width(Board.Row row) {
        return row.cells().stream().mapToInt(Board.Cell::span).sum();
    }

    @Test
    void everyRowFillsTheWholeDay() {
        OperatingRoom one = withId(new OperatingRoom(), 1);
        OperatingRoom two = withId(new OperatingRoom(), 2);
        Board board = Board.ofRooms(DAY, List.of(one, two), List.of(operation("07:30", 90, one), operation("19:00", 30, one)), DAY.atTime(9, 0), null);
        assertEquals(7, board.getHours().get(0).getHour(), "an early operation makes the day longer");
        assertEquals(13, board.getHours().size(), "from 7 to 20");
        board.getRows().forEach(row -> assertEquals(26, width(row)));
        Board.Row row = board.getRows().get(0);
        assertEquals(3, row.cells().get(1).span());
        assertFalse(board.getRows().get(1).cells().get(3).open(), "8:30 is over");
        assertTrue(board.getRows().get(1).cells().get(5).open());
    }

    @Test
    void onlyPlacesWhereTheWholeOperationFitsAreOpen() {
        OperatingRoom one = withId(new OperatingRoom(), 1);
        OperatingRoom two = withId(new OperatingRoom(), 2);
        Operation other = withId(operation("12:00", 60, one), 1);
        Operation planning = withId(operation("09:00", 90, one), 2);
        Board board = Board.ofRooms(DAY, List.of(one, two), List.of(planning, other), DAY.atStartOfDay(), planning);
        for (Board.Row row : board.getRows()) {
            // The doctor of both is the same, so the second room is closed at that time as well
            List<LocalTime> open = row.cells().stream().filter(Board.Cell::open).map(c -> c.at().toLocalTime()).toList();
            assertTrue(open.contains(LocalTime.of(10, 30)), "ends when the other one starts");
            assertFalse(open.contains(LocalTime.of(11, 0)));
            assertFalse(open.contains(LocalTime.of(12, 30)));
            assertTrue(open.contains(LocalTime.of(13, 0)));
            assertTrue(open.contains(LocalTime.of(8, 30)), "its own place does not stand in the way");
        }
    }

    @Test
    void anOperationUntilMidnightFits() {
        OperatingRoom room = withId(new OperatingRoom(), 1);
        Board board = Board.ofRooms(DAY, List.of(room), List.of(operation("22:00", 90, room)), DAY.atStartOfDay(), null);
        assertEquals(16, board.getHours().size());
        assertEquals(32, width(board.getRows().get(0)));
    }

    @Test
    void aDoctorsRowShowsVisitsOperationsAndHours() {
        DoctorHours hours = new DoctorHours(1, 1, LocalTime.of(10, 15), LocalTime.of(12, 15));
        Appointment visit = new Appointment(new Patient(), doctor, DAY.atTime(10, 45), null, null);
        Board board = Board.ofDoctors(DAY, List.of(doctor, withId(new Doctor(), 2)), Map.of(1, hours), List.of(visit), List.of(operation("08:00", 60, withId(new OperatingRoom(), 1))));
        assertEquals(1, board.getRows().size(), "a doctor with a day off has no row");
        List<Board.Cell> cells = board.getRows().get(0).cells();
        assertEquals(20, width(board.getRows().get(0)));
        assertEquals(visit, cells.get(4).visit(), "10:45 stands in the column of 10:30");
        assertFalse(cells.get(3).open());
        assertTrue(cells.get(5).open());
    }

    @Test
    void anOperationHidesTheTimesItTouches() {
        DoctorHours hours = new DoctorHours(1, 1, LocalTime.of(10, 0), LocalTime.of(12, 0));
        assertEquals(java.util.Set.of(DAY.atTime(10, 30), DAY.atTime(11, 0)),
                Slots.touchedBy(DAY, hours, DAY.atTime(10, 45), DAY.atTime(11, 15)));
    }
}
