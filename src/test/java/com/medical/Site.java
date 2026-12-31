package com.medical;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.medical.util.Migrations;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Starts the real site in Tomcat on a real PostgreSQL, once for all tests, and talks to it like a browser or the app. */
public final class Site {

    /** The password of the real admin in the tests. A new one every time. */
    public static final String ADMIN_PASSWORD = UUID.randomUUID().toString();

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static int port;

    private Site() {
    }

    public static synchronized void start() {
        if (port != 0) {
            return;
        }
        try {
            EmbeddedPostgres postgres = EmbeddedPostgres.start();
            makeTheFirstVersion(postgres);
            System.setProperty("DATABASE_URL", "postgresql://postgres:postgres@localhost:" + postgres.getPort() + "/postgres");
            System.setProperty("DEMO", "true");
            System.setProperty("CLIENT_IP_HEADER", "X-Test-Visitor");
            System.setProperty("ADMIN_USERNAME", "boss");
            System.setProperty("ADMIN_PASSWORD", ADMIN_PASSWORD);

            port = Main.start(0, new File("src/main/webapp"), new File("target/classes")).getConnector().getLocalPort();
        } catch (Exception e) {
            throw new IllegalStateException("Could not start the site", e);
        }
    }

    /** Like the database online: made by the first version, and a visitor already booked in it. Starting the site brings it up to date. */
    private static void makeTheFirstVersion(EmbeddedPostgres postgres) throws SQLException {
        try (Connection connection = postgres.getPostgresDatabase().getConnection(); Statement sql = connection.createStatement()) {
            Migrations.runFile(sql, "schema.sql");
            sql.execute("CREATE TABLE Schema_history (File_name VARCHAR(100) PRIMARY KEY)");
            sql.execute("INSERT INTO Schema_history VALUES ('schema.sql')");
            Migrations.runFile(sql, "demo.sql");
            sql.execute("INSERT INTO Patient (Patient_id, Patient_Name) VALUES (90, 'Older Visitor')");
            sql.execute("INSERT INTO Appointment (Starts_at, Status, Active_slot, Doctor_note, Doctor_id, Patient_id, Method_id)"
                    + " VALUES ('2026-12-30 10:00', 'DONE', '2026-12-30 10:00', 'An older note', 2, 90, 1)");
        }
    }

    public record Answer(int status, String body, String location, String cookie) {
        public JsonElement json() {
            return JsonParser.parseString(body);
        }

        public String code() {
            return json().getAsJsonObject().get("code").getAsString();
        }
    }

    // ---------- As the app ----------

    public static Answer api(String token, String method, String path, String json) {
        HttpRequest.Builder request = request("/api/v1/" + path)
                .method(method, json == null ? BodyPublishers.noBody() : BodyPublishers.ofString(json));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return send(request);
    }

    /** Reads from the API like a phone in Arabic. */
    public static Answer arabicApi(String token, String path) {
        return send(request("/api/v1/" + path).GET().header("Accept-Language", "ar").header("Authorization", "Bearer " + token));
    }

    public static String token(String username, String password) {
        Answer answer = api(null, "POST", "login", "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}");
        return answer.json().getAsJsonObject().get("token").getAsString();
    }

    public static String demo(String role) {
        return token("demo-" + role, "Demo123");
    }

    /** Opens an account for a new made-up patient and returns the token. */
    public static String newPatient(String name) {
        Answer answer = api(null, "POST", "signup", "{\"name\":\"" + name + "\",\"username\":\"" + newUsername() + "\",\"password\":\"made-up-1\"}");
        return answer.json().getAsJsonObject().get("token").getAsString();
    }

    public static String newUsername() {
        return "u" + UUID.randomUUID().toString().substring(0, 12);
    }

    // ---------- As a browser ----------

    /** The site and the app use the same tokens, so a token also works as the browser's cookie. */
    public static Answer page(String token, String path) {
        HttpRequest.Builder request = request("/" + path).GET();
        if (token != null) {
            request.header("Cookie", "medical_center=" + token);
        }
        return send(request);
    }

    /** The same page for a visitor whose browser asks for Arabic. */
    public static Answer arabicPage(String token, String path) {
        return send(request("/" + path).GET().header("Accept-Language", "ar-EG,ar;q=0.9,en;q=0.5").header("Cookie", "medical_center=" + token));
    }

    public static Answer form(String token, String path, Map<String, String> fields) {
        return form(token, path, fields, "same-origin");
    }

    public static Answer form(String token, String path, Map<String, String> fields, String sentFrom) {
        HttpRequest.Builder request = request("/" + path).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(BodyPublishers.ofString(fields.entrySet().stream()
                        .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"))));
        if (sentFrom != null) {
            request.header("Sec-Fetch-Site", sentFrom);
        }
        if (token != null) {
            request.header("Cookie", "medical_center=" + token);
        }
        return send(request);
    }

    /** Every call comes from a new visitor, so the limit on tries does not stop the tests. LimitTest checks the limit. */
    private static HttpRequest.Builder request(String path) {
        start();
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).header("X-Test-Visitor", UUID.randomUUID().toString());
    }

    private static Answer send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = HTTP.send(request.build(), BodyHandlers.ofString());
            return new Answer(response.statusCode(), response.body(), response.headers().firstValue("Location").orElse(null),
                    response.headers().firstValue("Set-Cookie").orElse(null));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
