package com.medical.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** The clock on the wall of the medical center. The server itself may be in another country. */
public final class Clinic {

    private static volatile Clock clock = Clock.system(ZoneId.of("Africa/Cairo"));

    private Clinic() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    public static LocalDate today() {
        return LocalDate.now(clock);
    }

    /** For tests. */
    static void setClock(Clock other) {
        clock = other;
    }
}
