package com.medical.service;

import com.medical.model.Appointment;
import com.medical.model.Doctor;
import com.medical.model.DoctorHours;
import com.medical.model.OperatingRoom;
import com.medical.model.Operation;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The day as a board: a row for each room or doctor, and a column for each half hour.
 * It only counts and sorts what it is given, so it is easy to test. The page draws it as a table.
 */
public final class Board {

    /** The board always shows these hours, and more when something is earlier or later. */
    private static final int OPENS = 8;
    private static final int CLOSES = 18;

    /** A piece of a row, as many half hours wide as span. It holds a visit, an operation, or nothing. */
    public record Cell(int span, LocalDateTime at, Appointment visit, Operation operation, boolean open) {
        public int getSpan() {
            return span;
        }

        public LocalDateTime getAt() {
            return at;
        }

        public Appointment getVisit() {
            return visit;
        }

        public Operation getOperation() {
            return operation;
        }

        /** Whether something can be planned here. */
        public boolean isOpen() {
            return open;
        }
    }

    public record Row(int id, String name, List<Cell> cells) {
        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public List<Cell> getCells() {
            return cells;
        }
    }

    private final List<LocalDateTime> hours = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final LocalDateTime from;
    private final LocalDateTime to;

    private Board(LocalDate day, List<Appointment> visits, List<Operation> operations) {
        int first = OPENS;
        int last = CLOSES;
        for (Appointment visit : visits) {
            first = Math.min(first, visit.getStartsAt().getHour());
            last = Math.max(last, hourAfter(visit.getStartsAt().plusMinutes(Slots.MINUTES), day));
        }
        for (Operation operation : operations) {
            first = Math.min(first, operation.getStartsAt().getHour());
            last = Math.max(last, hourAfter(operation.getEndsAt(), day));
        }
        from = day.atTime(first, 0);
        to = day.atStartOfDay().plusHours(last);
        for (LocalDateTime hour = from; hour.isBefore(to); hour = hour.plusHours(1)) {
            hours.add(hour);
        }
    }

    private static int hourAfter(LocalDateTime end, LocalDate day) {
        return end.toLocalDate().isAfter(day) ? 24 : end.getHour() + (end.getMinute() > 0 ? 1 : 0);
    }

    /**
     * The operating rooms of a day. A free half hour is open while it is still ahead, and when an operation is
     * being planned, only where all of it fits and its doctor is not in another room.
     *
     * @param planning can be null
     */
    public static Board ofRooms(LocalDate day, List<OperatingRoom> rooms, List<Operation> operations, LocalDateTime now, Operation planning) {
        Board board = new Board(day, List.of(), operations);
        int minutes = planning == null ? Slots.MINUTES : planning.getMinutes();
        for (OperatingRoom room : rooms) {
            board.add(room.getId(), room.getName(), List.of(), operations.stream().filter(o -> o.getRoom().getId().equals(room.getId())).toList(),
                    at -> at.isAfter(now) && operations.stream().noneMatch(o -> o.getStartsAt().isBefore(at.plusMinutes(minutes)) && o.getEndsAt().isAfter(at)
                            && (planning == null || !o.getId().equals(planning.getId()))
                            && (o.getRoom().getId().equals(room.getId()) || planning != null && o.getDoctor().getId().equals(planning.getDoctor().getId()))));
        }
        return board;
    }

    /** The doctors who work or operate on a day. A free half hour is open inside the doctor's hours. */
    public static Board ofDoctors(LocalDate day, List<Doctor> doctors, Map<Integer, DoctorHours> hours, List<Appointment> visits, List<Operation> operations) {
        Board board = new Board(day, visits, operations);
        for (Doctor doctor : doctors) {
            DoctorHours works = hours.get(doctor.getId());
            List<Appointment> own = visits.stream().filter(v -> v.getDoctor().getId().equals(doctor.getId())).toList();
            List<Operation> ownOperations = operations.stream().filter(o -> o.getDoctor().getId().equals(doctor.getId())).toList();
            if (works != null || !own.isEmpty() || !ownOperations.isEmpty()) {
                board.add(doctor.getId(), doctor.getName(), own, ownOperations, at -> works != null && isInside(at.toLocalTime(), works));
            }
        }
        return board;
    }

    private static boolean isInside(LocalTime at, DoctorHours hours) {
        return !at.isBefore(hours.getStart()) && at.isBefore(hours.getEnd());
    }

    private record Piece(LocalDateTime start, LocalDateTime end, Appointment visit, Operation operation) {
    }

    private void add(int id, String name, List<Appointment> visits, List<Operation> operations, Predicate<LocalDateTime> open) {
        List<Piece> pieces = new ArrayList<>();
        visits.forEach(v -> pieces.add(new Piece(v.getStartsAt(), v.getStartsAt().plusMinutes(Slots.MINUTES), v, null)));
        operations.forEach(o -> pieces.add(new Piece(o.getStartsAt(), o.getEndsAt(), null, o)));
        pieces.sort(Comparator.comparing(Piece::start));

        List<Cell> cells = new ArrayList<>();
        LocalDateTime at = from;
        for (Piece piece : pieces) {
            LocalDateTime start = floor(piece.start());
            if (start.isBefore(at)) {
                continue; // two things at once cannot be drawn. The list under the board still shows both
            }
            for (; at.isBefore(start); at = at.plusMinutes(Slots.MINUTES)) {
                cells.add(new Cell(1, at, null, null, open.test(at)));
            }
            int span = Math.max(1, (int) Math.ceil(Duration.between(piece.start(), piece.end()).toMinutes() / (double) Slots.MINUTES));
            cells.add(new Cell(span, piece.start(), piece.visit(), piece.operation(), false));
            at = at.plusMinutes((long) span * Slots.MINUTES);
        }
        for (; at.isBefore(to); at = at.plusMinutes(Slots.MINUTES)) {
            cells.add(new Cell(1, at, null, null, open.test(at)));
        }
        rows.add(new Row(id, name, cells));
    }

    /** A doctor's hours can start at any minute, and the board has a column only every half hour. */
    private static LocalDateTime floor(LocalDateTime at) {
        return at.withMinute(at.getMinute() / Slots.MINUTES * Slots.MINUTES).withSecond(0);
    }

    public List<LocalDateTime> getHours() {
        return hours;
    }

    public List<Row> getRows() {
        return rows;
    }
}
