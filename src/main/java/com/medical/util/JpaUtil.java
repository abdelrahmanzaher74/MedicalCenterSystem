package com.medical.util;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;

/**
 * Shares one EntityManagerFactory across the application.
 * Database settings can be set with the DB_URL, DB_USER and DB_PASSWORD
 * environment variables, so no password is stored in the project.
 * A DB_URL that starts with jdbc:h2: runs the demo: an in-memory database
 * created from the entities and filled from demo-data.sql.
 */
public final class JpaUtil {

    private JpaUtil() {
    }

    private static final class Holder {
        private static final EntityManagerFactory FACTORY = create();
    }

    public static EntityManagerFactory getEntityManagerFactory() {
        return Holder.FACTORY;
    }

    private static EntityManagerFactory create() {
        Map<String, Object> settings = new HashMap<>();
        String url = System.getenv("DB_URL");
        if (url != null && url.startsWith("jdbc:h2:")) {
            addDemoSettings(settings);
        }
        putIfSet(settings, "jakarta.persistence.jdbc.url", "DB_URL");
        putIfSet(settings, "jakarta.persistence.jdbc.user", "DB_USER");
        putIfSet(settings, "jakarta.persistence.jdbc.password", "DB_PASSWORD");
        return Persistence.createEntityManagerFactory("MedicalPU", settings);
    }

    private static void addDemoSettings(Map<String, Object> settings) {
        settings.put("jakarta.persistence.jdbc.driver", "org.h2.Driver");
        settings.put("hibernate.dialect", "org.hibernate.dialect.H2Dialect");
        settings.put("hibernate.hbm2ddl.auto", "create");
        settings.put("jakarta.persistence.sql-load-script-source", "demo-data.sql");
        settings.put("hibernate.hbm2ddl.import_files_sql_extractor", "multi-line");
        settings.put("hibernate.hbm2ddl.charset_name", "UTF-8");
        settings.put("hibernate.show_sql", "false");
    }

    private static void putIfSet(Map<String, Object> settings, String property, String variable) {
        String value = System.getenv(variable);
        if (value != null && !value.isEmpty()) {
            settings.put(property, value);
        }
    }
}
