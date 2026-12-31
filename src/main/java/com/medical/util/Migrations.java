package com.medical.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import javax.sql.DataSource;

/**
 * Runs each database file once, in order, and remembers it in the table Schema_history.
 * To change the tables later, add a new file to FILES. Never edit a file that has already run online.
 */
public final class Migrations {

    private static final List<String> FILES = List.of("schema.sql", "operations.sql");
    private static final Logger LOG = Logger.getLogger(Migrations.class.getName());

    private Migrations() {
    }

    static void run(DataSource database) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try (Statement sql = connection.createStatement()) {
                if (connection.getMetaData().getDatabaseProductName().equals("PostgreSQL")) {
                    // During an update the old and the new site can start together. One waits here for the other
                    sql.execute("SELECT pg_advisory_xact_lock(74001)");
                }
                sql.execute("CREATE TABLE IF NOT EXISTS Schema_history (File_name VARCHAR(100) PRIMARY KEY)");
                for (String file : FILES) {
                    if (!hasRun(sql, file)) {
                        runFile(sql, file);
                        sql.execute("INSERT INTO Schema_history (File_name) VALUES ('" + file + "')");
                        LOG.info("Database file applied: " + file);
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not prepare the database", e);
        }
    }

    private static boolean hasRun(Statement sql, String file) throws SQLException {
        try (ResultSet found = sql.executeQuery("SELECT 1 FROM Schema_history WHERE File_name = '" + file + "'")) {
            return found.next();
        }
    }

    public static void runFile(Statement sql, String file) throws SQLException {
        for (String statement : statements(read("/db/" + file))) {
            sql.execute(statement);
        }
    }

    /** Splits a file into statements. A statement ends with a semicolon at the end of a line. */
    static List<String> statements(String text) {
        List<String> found = new ArrayList<>();
        StringBuilder statement = new StringBuilder();
        for (String line : text.split("\\R")) {
            if (line.isBlank() || line.strip().startsWith("--")) {
                continue;
            }
            statement.append(line).append('\n');
            if (line.stripTrailing().endsWith(";")) {
                found.add(statement.substring(0, statement.lastIndexOf(";")));
                statement.setLength(0);
            }
        }
        return found;
    }

    private static String read(String path) {
        try (InputStream in = Migrations.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }
}
