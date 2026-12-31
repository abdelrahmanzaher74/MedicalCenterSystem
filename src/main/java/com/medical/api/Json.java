package com.medical.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.medical.service.Input;
import com.medical.service.Problem;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Turns answers into JSON and calls into checked input. Dates look like 2026-12-31 and 2026-12-31T10:30:00. */
final class Json {

    private static final int MAX_BODY = 10_000;
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, (JsonSerializer<LocalDate>) (day, type, context) -> new JsonPrimitive(day.toString()))
            .registerTypeAdapter(LocalDateTime.class, (JsonSerializer<LocalDateTime>) (at, type, context) -> new JsonPrimitive(
                    DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(at)))
            .create();

    private Json() {
    }

    static String write(Object answer) {
        return GSON.toJson(answer);
    }

    static Input read(HttpServletRequest request) throws IOException {
        byte[] body = request.getInputStream().readNBytes(MAX_BODY + 1);
        if (body.length > MAX_BODY) {
            throw new Problem(413, "too_long", "The call is too long");
        }
        if (body.length == 0) {
            return new Input(field -> null);
        }
        try {
            JsonElement parsed = JsonParser.parseString(new String(body, StandardCharsets.UTF_8));
            JsonObject object = parsed.getAsJsonObject();
            return new Input(field -> {
                JsonElement value = object.get(field);
                return value == null || !value.isJsonPrimitive() ? null : value.getAsString();
            });
        } catch (JsonParseException | IllegalStateException e) {
            throw Problem.invalid("The call is not valid JSON");
        }
    }
}
