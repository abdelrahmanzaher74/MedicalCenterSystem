package com.medical.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Reads and checks what a person typed, in a form on the site or in a call from the app.
 * Nothing reaches the database without passing here.
 */
public final class Input {

    private final UnaryOperator<String> values;

    public Input(UnaryOperator<String> values) {
        this.values = values;
    }

    /** The text without spaces around it, or null when it is empty. */
    public String optional(String field, int maxLength) {
        String value = values.apply(field);
        if (value == null || value.isBlank()) {
            return null;
        }
        value = value.strip();
        if (value.length() > maxLength) {
            throw Problem.invalid("{0} is too long. The limit is {1} characters", label(field), maxLength);
        }
        return value;
    }

    public String text(String field, int maxLength) {
        return required(field, optional(field, maxLength));
    }

    /** One of the listed values, or null when it is empty. */
    public String oneOf(String field, String... allowed) {
        String value = optional(field, 50);
        for (String each : allowed) {
            if (each.equals(value)) {
                return value;
            }
        }
        if (value == null) {
            return null;
        }
        throw Problem.invalid("Choose one from the list: {0}", label(field));
    }

    public String phone(String field) {
        return matching(field, 15, "\\+?[0-9]{7,14}", "{0} needs 7 to 14 digits");
    }

    public String email(String field) {
        return matching(field, 150, "[^@\\s]+@[^@\\s]+\\.[^@\\s]+", "{0} is not a valid address");
    }

    public String ssn(String field) {
        return matching(field, 14, "[0-9]{9,14}", "{0} needs 9 to 14 digits");
    }

    private String matching(String field, int maxLength, String pattern, String rule) {
        String value = optional(field, maxLength);
        if (value != null && !value.matches(pattern)) {
            throw Problem.invalid(rule, label(field));
        }
        return value;
    }

    public Integer optionalId(String field) {
        return parse(field, Integer::valueOf);
    }

    public int id(String field) {
        return required(field, optionalId(field));
    }

    public LocalDate optionalDate(String field) {
        LocalDate date = parse(field, LocalDate::parse);
        if (date != null && (date.getYear() < 1900 || date.getYear() > 2200)) {
            throw Problem.invalid("{0} is not a real date", label(field));
        }
        return date;
    }

    public LocalDate date(String field) {
        return required(field, optionalDate(field));
    }

    public LocalDate pastDate(String field) {
        LocalDate date = optionalDate(field);
        if (date != null && date.isAfter(Clinic.today())) {
            throw Problem.invalid("{0} is in the future", label(field));
        }
        return date;
    }

    public LocalTime optionalTime(String field) {
        return parse(field, LocalTime::parse);
    }

    public LocalDateTime dateTime(String field) {
        return required(field, parse(field, LocalDateTime::parse));
    }

    public BigDecimal money(String field) {
        BigDecimal amount = parse(field, BigDecimal::new);
        if (amount != null && (amount.signum() < 0 || amount.compareTo(new BigDecimal("99999999")) > 0 || amount.stripTrailingZeros().scale() > 2)) {
            throw Problem.invalid("{0} is not a valid amount", label(field));
        }
        return amount;
    }

    public <T> T required(String field, T value) {
        if (value == null) {
            throw Problem.invalid("{0} is required", label(field));
        }
        return value;
    }

    private <T> T parse(String field, Function<String, T> parser) {
        String value = optional(field, 40);
        try {
            return value == null ? null : parser.apply(value);
        } catch (NumberFormatException | DateTimeParseException e) {
            throw Problem.invalid("{0} is not valid", label(field));
        }
    }

    /** Turns birthDate into "Birth date". */
    private static String label(String field) {
        String words = field.replaceAll("([A-Z])", " $1").toLowerCase().replace(" id", "").replace("ssn", "SSN");
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}
