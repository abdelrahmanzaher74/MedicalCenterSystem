package com.medical.util;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;

/**
 * Shares one EntityManagerFactory across the application.
 * Database settings can be set with the DB_URL, DB_USER and DB_PASSWORD
 * environment variables, so no password is stored in the project.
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
        putIfSet(settings, "jakarta.persistence.jdbc.url", "DB_URL");
        putIfSet(settings, "jakarta.persistence.jdbc.user", "DB_USER");
        putIfSet(settings, "jakarta.persistence.jdbc.password", "DB_PASSWORD");
        return Persistence.createEntityManagerFactory("MedicalPU", settings);
    }

    private static void putIfSet(Map<String, Object> settings, String property, String variable) {
        String value = System.getenv(variable);
        if (value != null && !value.isEmpty()) {
            settings.put(property, value);
        }
    }
}
