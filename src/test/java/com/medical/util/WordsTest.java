package com.medical.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Keeps ar.txt complete: a new text in a page or a message fails here until it has its Arabic. */
public class WordsTest {

    private static final Pattern CALL = Pattern.compile("f:t1?\\(((?:[^()']|'[^']*'|\\([^()]*\\))*)\\)");
    private static final Pattern QUOTED = Pattern.compile("'([^']*[a-z]{2}[^']*)'");
    private static final Pattern ATTRIBUTE = Pattern.compile("\\b(?:label|hint|none|title)=\"([^\"$<]+)\"");
    private static final Pattern OPTIONS = Pattern.compile("\\boptions=\"([^\"]+)\"");
    private static final Pattern MESSAGE = Pattern.compile("(?:Problem\\.(?:invalid|forbidden|missing)\\(|Problem\\.conflict\\(\\s*\"\\w+\",|Words\\.t\\()\\s*\"([^\"]+)\"");

    @AfterEach
    void backToEnglish() {
        Words.useArabic(false);
    }

    /** The texts of a page that ar.txt translates and that still came out in English. */
    public static List<String> leftInEnglish(String page) {
        return Stream.of(page.replaceAll("(?s)<(script|style).*?</\\1>", "").split("<[^>]*>")).map(String::strip)
                .filter(text -> text.matches(".*[a-z]{3}.*") && Words.knows(text) && !text.startsWith("demo-")).toList();
    }

    @Test
    void everyTextHasItsArabic() throws IOException {
        TreeSet<String> missing = new TreeSet<>();
        for (String file : texts("src/main/webapp/WEB-INF")) {
            String page = file.replaceAll("(?s)<%--.*?--%>", "");
            for (Matcher call = CALL.matcher(page); call.find(); ) {
                // Inside a choice like (param.done eq 'booked' ? 'The appointment is booked.' : ...) only the results are texts
                QUOTED.matcher(call.group(1).replaceAll("(eq|ne) '[^']*'", "")).results().forEach(text -> check(text.group(1), missing));
            }
            ATTRIBUTE.matcher(page).results().forEach(text -> check(text.group(1), missing));
            OPTIONS.matcher(page).results().flatMap(list -> Stream.of(list.group(1).split(","))).forEach(option -> check(option.split(":")[1], missing));
        }
        for (String file : texts("src/main/java")) {
            MESSAGE.matcher(file).results().forEach(text -> check(text.group(1), missing));
        }
        missing.removeIf(text -> text.startsWith("The call is ")); // only the app can cause these
        assertEquals(new TreeSet<>(), missing);
    }

    private static void check(String text, TreeSet<String> missing) {
        if (!Words.knows(text)) {
            missing.add(text);
        }
    }

    private static List<String> texts(String folder) throws IOException {
        try (Stream<Path> files = Files.walk(Path.of(folder))) {
            return files.filter(Files::isRegularFile).map(file -> {
                try {
                    return Files.readString(file);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }).toList();
        }
    }

    @Test
    void fillsThePartsInBothLanguages() {
        LocalDateTime at = LocalDateTime.of(2027, 1, 4, 15, 30);
        assertEquals("Only 1,250.5 EGP is left to pay", Words.t("Only {0} is left to pay", new BigDecimal("1250.50")));
        assertEquals("This patient has a visit at 3:30\u00a0PM", Words.t("This patient has a visit at {0}", at));
        Words.useArabic(true);
        assertEquals("المتبقي 1,250.5 جنيه فقط", Words.t("Only {0} is left to pay", new BigDecimal("1250.50")));
        assertTrue(Words.t("This patient has a visit at {0}", at).contains("3:30\u00a0م"));
        assertEquals("المريض: غير موجود", Words.t("{0} was not found", "The patient"), "the part is translated too");
        assertEquals("Mona Ali", Words.t("Mona Ali"), "names stay as they are");
    }
}
