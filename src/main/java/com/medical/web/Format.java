package com.medical.web;

import com.medical.service.Clinic;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.Locale;

/** How dates and money look on the pages. WEB-INF/format.tld makes these available as f:day(...) and so on. */
public final class Format {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private Format() {
    }

    public static String day(Temporal when) {
        return when == null ? "" : DAY.format(when);
    }

    public static String time(LocalDateTime when) {
        return when == null ? "" : TIME.format(when);
    }

    public static String money(BigDecimal amount) {
        return amount == null ? "" : new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(amount) + " EGP";
    }

    public static String age(LocalDate birthDate) {
        if (birthDate == null) {
            return "";
        }
        int years = Period.between(birthDate, Clinic.today()).getYears();
        return years == 1 ? "1 year" : years + " years";
    }

    public static LocalDate plusDays(LocalDate day, int days) {
        return day.plusDays(days);
    }
}
