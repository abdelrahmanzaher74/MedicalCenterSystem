package com.medical.util;

import at.favre.lib.crypto.bcrypt.BCrypt;
import at.favre.lib.crypto.bcrypt.BCrypt.Version;
import at.favre.lib.crypto.bcrypt.LongPasswordStrategies;
import at.favre.lib.crypto.bcrypt.LongPasswordStrategy;

/**
 * Hashes passwords with bcrypt. It is slow for someone who guesses with graphics cards,
 * and still quick enough for the small processor of a free host.
 */
public final class PasswordUtil {

    private static final int COST = 10;
    private static final Version VERSION = Version.VERSION_2A;
    /** bcrypt alone reads only 72 bytes, and an Arabic letter takes two. */
    private static final LongPasswordStrategy LONG_PASSWORDS = LongPasswordStrategies.hashSha512(VERSION);

    private PasswordUtil() {
    }

    public static String hash(String password) {
        return BCrypt.with(LONG_PASSWORDS).hashToString(COST, password.toCharArray());
    }

    public static boolean matches(String password, String stored) {
        return password != null && stored != null
                && BCrypt.verifyer(VERSION, LONG_PASSWORDS).verify(password.toCharArray(), stored.toCharArray()).verified;
    }
}
