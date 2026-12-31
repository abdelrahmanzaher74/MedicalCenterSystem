package com.medical.web;

import com.medical.service.Clinic;
import com.medical.util.Words;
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

    private Format() {
    }

    public static String day(Temporal when) {
        return when == null ? "" : DateTimeFormatter.ofPattern(Words.isArabic() ? "EEEE d MMMM yyyy" : "EEE d MMM yyyy", Words.locale()).format(when);
    }

    /** Only the day and the month, for lists. */
    public static String shortDay(Temporal when) {
        return when == null ? "" : DateTimeFormatter.ofPattern(Words.isArabic() ? "d MMMM" : "d MMM", Words.locale()).format(when);
    }

    public static String time(LocalDateTime when) {
        return when == null ? "" : Words.time(when, Words.isArabic());
    }

    public static String money(BigDecimal amount) {
        return amount == null ? "" : Words.money(amount, Words.isArabic());
    }

    public static String age(LocalDate birthDate) {
        if (birthDate == null) {
            return "";
        }
        int years = Period.between(birthDate, Clinic.today()).getYears();
        return Words.isArabic() ? years + (years >= 3 && years <= 10 ? " سنين" : " سنة") : years == 1 ? "1 year" : years + " years";
    }

    /** The hour at the top of the day board. */
    public static String hour(LocalDateTime when) {
        return DateTimeFormatter.ofPattern("h a", Words.locale()).format(when);
    }

    /** How long something takes: "30 minutes", "1 hour" or "2.5 hours". */
    public static String length(int minutes) {
        if (minutes < 60) {
            return Words.t("{0} minutes", minutes);
        }
        if (minutes == 60 || minutes == 120) {
            return Words.t(minutes == 60 ? "1 hour" : "2 hours");
        }
        return Words.t("{0} hours", new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(minutes / 60.0));
    }

    public static boolean arabic() {
        return Words.isArabic();
    }

    public static String t(String english) {
        return Words.t(english);
    }

    /** The same with one part, which takes the place of {0}. The page has to escape it when a person typed it. */
    public static String t1(String english, Object part) {
        return Words.t(english, part);
    }

    /** Every doctor keeps one colour on the whole site. */
    public static int tone(Integer id) {
        return id == null ? 0 : 1 + id % 6;
    }

    /** The first letters of the first two names, for the round mark next to a person. */
    public static String initials(String name) {
        String[] names = name == null ? new String[0] : name.replaceFirst("^(Dr\\.|د\\.)\\s*", "").strip().split("\\s+");
        StringBuilder letters = new StringBuilder();
        for (int i = 0; i < Math.min(2, names.length) && !names[i].isEmpty(); i++) {
            letters.appendCodePoint(names[i].codePointAt(0));
            if (Words.isArabic() || Character.UnicodeScript.of(names[i].codePointAt(0)) == Character.UnicodeScript.ARABIC) {
                letters.append('\u200c'); // keeps Arabic letters apart
            }
        }
        return letters.toString();
    }

    public static LocalDate plusDays(LocalDate day, int days) {
        return day.plusDays(days);
    }
}
