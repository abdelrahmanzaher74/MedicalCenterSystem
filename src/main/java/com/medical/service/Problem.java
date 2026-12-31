package com.medical.service;

/**
 * Something the person can understand and fix, like a time that was just taken.
 * The pages show the message. The API sends the code and the message, and the app translates the code.
 */
public class Problem extends RuntimeException {

    private final int status;
    private final String code;

    public Problem(int status, String code, String message) {
        super(message, null, false, false);
        this.status = status;
        this.code = code;
    }

    public static Problem invalid(String message) {
        return new Problem(400, "invalid", message);
    }

    public static Problem forbidden(String message) {
        return new Problem(403, "forbidden", message);
    }

    public static Problem missing(String what) {
        return new Problem(404, "not_found", what + " was not found");
    }

    public static Problem conflict(String code, String message) {
        return new Problem(409, code, message);
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }
}
