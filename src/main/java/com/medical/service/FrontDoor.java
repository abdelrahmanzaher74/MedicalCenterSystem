package com.medical.service;

import java.time.Duration;
import java.time.LocalDate;

/** Signing in and signing up with a limit on tries. The site and the app both come through here. */
public final class FrontDoor {

    private static final SignInLimit WRONG_PASSWORDS = new SignInLimit(10, Duration.ofMinutes(15));
    private static final SignInLimit NEW_ACCOUNTS = new SignInLimit(10, Duration.ofHours(1));

    private FrontDoor() {
    }

    /** Returns a token. Only wrong passwords use up tries. */
    public static String signIn(String visitor, String username, String password) {
        WRONG_PASSWORDS.check(visitor);
        String token = AccountService.signIn(username, password);
        if (token == null) {
            WRONG_PASSWORDS.count(visitor);
            throw new Problem(401, "wrong_password", "The username or the password is wrong");
        }
        return token;
    }

    /** Opens the account and signs the new patient in. */
    public static String signUp(String visitor, String name, String username, String password, String phone, String gender, LocalDate birthDate) {
        NEW_ACCOUNTS.check(visitor);
        AccountService.signUp(name, username, password, phone, gender, birthDate);
        NEW_ACCOUNTS.count(visitor);
        return AccountService.signIn(username, password);
    }
}
