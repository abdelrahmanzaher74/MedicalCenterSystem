package com.medical.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class UtilTest {

    @Test
    void passwordsAreHashedWithTheirOwnSalt() {
        String hash = PasswordUtil.hash("made-up-1");
        assertTrue(PasswordUtil.matches("made-up-1", hash));
        assertFalse(PasswordUtil.matches("made-up-2", hash));
        assertNotEquals(hash, PasswordUtil.hash("made-up-1"));
        assertFalse(PasswordUtil.matches("plain", "plain"));
        String sameStart = "كلمة سر طويلة ".repeat(6);
        assertFalse(PasswordUtil.matches(sameStart + "1", PasswordUtil.hash(sameStart + "2")), "the end of a long password counts");
    }

    @Test
    void readsTheAddressAHostGives() {
        DatabaseAddress address = DatabaseAddress.parse(
                "postgresql://some_user:p%40ss+word@ep-test.example.com/center?sslmode=require&channel_binding=require");
        assertEquals("some_user", address.user());
        assertEquals("p@ss+word", address.password());
        assertTrue(address.jdbcUrl().startsWith("jdbc:postgresql://ep-test.example.com/center?"));
        assertTrue(address.jdbcUrl().contains("sslmode=verify-full"));
    }

    @Test
    void neverPrintsThePassword() {
        assertFalse(DatabaseAddress.parse("postgres://me:hidden-1@db.example.com:5433/x").toString().contains("hidden-1"));
        String broken = "postgresql://me:hidden 1@db.example.com/x";
        assertFalse(String.valueOf(assertThrows(IllegalStateException.class, () -> DatabaseAddress.parse(broken))).contains("hidden"));
    }

    @Test
    void splitsAFileIntoStatements() {
        assertEquals(List.of("CREATE TABLE a (b INT)", "INSERT INTO a VALUES (1),\n(2)"),
                Migrations.statements("-- note; here\nCREATE TABLE a (b INT);\n\nINSERT INTO a VALUES (1),\n(2);\n"));
    }
}
