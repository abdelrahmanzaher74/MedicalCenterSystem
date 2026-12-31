package com.medical;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.medical.service.FrontDoor;
import com.medical.service.Problem;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Someone who keeps guessing is stopped, and nobody else is. */
class LimitTest {

    @Test
    void stopsAfterTenWrongPasswords() {
        Site.page(null, "health");
        for (int i = 0; i < 10; i++) {
            assertEquals(401, status("guesser", "wrong" + i));
        }
        assertEquals(429, status("guesser", "Demo123"), "even the right password has to wait now");
        assertEquals(200, status("someone else", "Demo123"));
    }

    private static int status(String visitor, String password) {
        try {
            Assertions.assertNotNull(FrontDoor.signIn(visitor, "demo-patient", password));
            return 200;
        } catch (Problem problem) {
            return problem.status();
        }
    }
}
