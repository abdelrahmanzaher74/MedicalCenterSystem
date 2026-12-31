package com.medical.service;

import com.medical.util.Words;

/**
 * Something the person can understand and fix, like a time that was just taken.
 * The pages show the message in the visitor's language. The API sends the code and the message, and the app translates the code.
 */
public class Problem extends RuntimeException {

    private final int status;
    private final String code;
    private final String template;
    private final Object[] parts;

    /** The template is English, with {0} and {1} where the parts go. */
    public Problem(int status, String code, String template, Object... parts) {
        super(Words.fill(template, parts), null, false, false);
        this.status = status;
        this.code = code;
        this.template = template;
        this.parts = parts;
    }

    public static Problem invalid(String template, Object... parts) {
        return new Problem(400, "invalid", template, parts);
    }

    public static Problem forbidden(String template) {
        return new Problem(403, "forbidden", template);
    }

    public static Problem missing(String what) {
        return new Problem(404, "not_found", "{0} was not found", what);
    }

    public static Problem conflict(String code, String template, Object... parts) {
        return new Problem(409, code, template, parts);
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    /** The message in the language of the page. */
    public String translated() {
        return Words.t(template, parts);
    }
}
