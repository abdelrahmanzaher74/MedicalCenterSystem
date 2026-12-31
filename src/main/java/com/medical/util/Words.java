package com.medical.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The site in two languages. The pages are written in English, and ar.txt holds the Arabic for each text.
 * A text that is not in the file stays as it is, which is right for names of people.
 */
public final class Words {

    private static final Map<String, String> ARABIC = read();
    private static final Locale EGYPT = Locale.forLanguageTag("ar-EG");
    private static final ThreadLocal<Boolean> IN_ARABIC = ThreadLocal.withInitial(() -> false);

    private Words() {
    }

    /** Chooses the language of the page that this thread is making. SecurityFilter calls it for every page. */
    public static void useArabic(boolean arabic) {
        IN_ARABIC.set(arabic);
    }

    public static boolean isArabic() {
        return IN_ARABIC.get();
    }

    public static String t(String english, Object... parts) {
        if (english == null || !isArabic()) {
            return fill(english, parts);
        }
        return fill(ARABIC.getOrDefault(english, english), true, parts);
    }

    /** Puts the parts into the English text. */
    public static String fill(String template, Object... parts) {
        return fill(template, false, parts);
    }

    private static String fill(String template, boolean arabic, Object... parts) {
        for (int i = 0; i < parts.length; i++) {
            Object part = parts[i];
            String text = part instanceof LocalDateTime at ? time(at, arabic)
                    : part instanceof BigDecimal amount ? money(amount, arabic)
                    : arabic ? ARABIC.getOrDefault(String.valueOf(part), String.valueOf(part)) : String.valueOf(part);
            template = template.replace("{" + i + "}", text);
        }
        return template;
    }

    // ---------- Dates and money, in the language of the page ----------

    public static Locale locale() {
        return isArabic() ? EGYPT : Locale.ENGLISH;
    }

    public static String time(LocalDateTime at, boolean arabic) {
        return DateTimeFormatter.ofPattern("h:mm\u00a0a", arabic ? EGYPT : Locale.ENGLISH).format(at);
    }

    public static String money(BigDecimal amount, boolean arabic) {
        return new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(amount) + (arabic ? " جنيه" : " EGP");
    }

    static boolean knows(String english) {
        return ARABIC.containsKey(english);
    }

    private static Map<String, String> read() {
        Map<String, String> words = new HashMap<>();
        try (BufferedReader file = new BufferedReader(new InputStreamReader(Words.class.getResourceAsStream("/ar.txt"), StandardCharsets.UTF_8))) {
            for (String line = file.readLine(); line != null; line = file.readLine()) {
                int middle = line.indexOf(" = ");
                if (middle > 0 && !line.startsWith("#")) {
                    words.put(line.substring(0, middle).strip(), line.substring(middle + 3).strip());
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read ar.txt", e);
        }
        return Map.copyOf(words);
    }
}
