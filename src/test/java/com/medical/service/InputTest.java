package com.medical.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class InputTest {

    private static Input typed(String field, String value) {
        return new Input(Map.of(field, value)::get);
    }

    @Test
    void trimsAndTreatsSpacesAsEmpty() {
        assertEquals("منى علي", typed("name", "  منى علي ").text("name", 100));
        assertNull(typed("name", "   ").optional("name", 100));
        assertEquals("Full name is required", assertThrows(Problem.class, () -> typed("x", "y").text("fullName", 9)).getMessage());
    }

    @Test
    void refusesWrongValues() {
        assertThrows(Problem.class, () -> typed("name", "abcdef").text("name", 5));
        assertThrows(Problem.class, () -> typed("phone", "call me").phone("phone"));
        assertThrows(Problem.class, () -> typed("ssn", "12345678").ssn("ssn"));
        assertThrows(Problem.class, () -> typed("email", "nobody").email("email"));
        assertThrows(Problem.class, () -> typed("price", "-1").money("price"));
        assertThrows(Problem.class, () -> typed("price", "1.005").money("price"));
        assertThrows(Problem.class, () -> typed("price", "1e30").money("price"));
        assertThrows(Problem.class, () -> typed("date", "2026-02-30").date("date"));
        assertThrows(Problem.class, () -> typed("date", "99999-01-01").date("date"));
        assertThrows(Problem.class, () -> typed("id", "5 OR 1=1").id("id"));
        assertThrows(Problem.class, () -> typed("role", "ROOT").oneOf("role", "ADMIN"));
    }

    @Test
    void theLimitOpensAgainAfterTheWindow() {
        AtomicLong now = new AtomicLong(1_000_000);
        SignInLimit limit = new SignInLimit(2, Duration.ofMinutes(15), now::get);
        limit.count("a");
        limit.check("a");
        limit.count("a");
        assertEquals(429, assertThrows(Problem.class, () -> limit.check("a")).status());
        limit.check("b");
        now.addAndGet(Duration.ofMinutes(15).toMillis());
        limit.check("a");
    }
}
