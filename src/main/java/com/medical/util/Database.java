package com.medical.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.sql.DataSource;

/** Opens the database once and runs every piece of work in its own transaction. */
public final class Database {

    private static final String IN_MEMORY =
            "jdbc:h2:mem:medical;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1";

    private static HikariDataSource connections;
    private static EntityManagerFactory factory;
    private static final Object FACTORY = new Object();

    private Database() {
    }

    public static synchronized void open() {
        String address = Settings.get("DATABASE_URL", null);
        if (address == null) {
            if (Settings.get("RAILWAY_PROJECT_ID", null) != null) {
                // Without this check an online site would start, look fine, and lose its data on every restart
                throw new IllegalStateException("Set DATABASE_URL in the host's settings");
            }
            address = IN_MEMORY;
        }
        DatabaseAddress database = DatabaseAddress.parse(address);

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(database.jdbcUrl());
        config.setUsername(database.user());
        config.setPassword(database.password());
        config.setMaximumPoolSize(5);
        // No idle connections: a free database goes to sleep when nobody uses it, and an open connection keeps it awake
        config.setMinimumIdle(0);
        config.setIdleTimeout(60_000);
        config.setMaxLifetime(600_000);
        config.setInitializationFailTimeout(60_000);
        connections = new HikariDataSource(config);

        Migrations.run(connections);
    }

    /** Hibernate takes most of the starting time, so it starts in the background, and whoever needs it earlier waits. */
    private static EntityManagerFactory factory() {
        synchronized (FACTORY) {
            if (factory == null) {
                factory = Persistence.createEntityManagerFactory("MedicalPU",
                        Map.of("jakarta.persistence.nonJtaDataSource", connections));
            }
            return factory;
        }
    }

    public static synchronized void close() {
        synchronized (FACTORY) {
            if (factory != null) {
                factory.close();
                factory = null;
            }
        }
        if (connections != null) {
            connections.close();
            connections = null;
        }
    }

    public static DataSource connections() {
        return connections;
    }

    /** Runs the work in a transaction and returns its result. Any error undoes everything the work changed. */
    public static <T> T call(Function<EntityManager, T> work) {
        try (EntityManager em = factory().createEntityManager()) {
            em.getTransaction().begin();
            try {
                T result = work.apply(em);
                em.getTransaction().commit();
                return result;
            } catch (RuntimeException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw e;
            }
        }
    }

    public static void run(Consumer<EntityManager> work) {
        call(em -> {
            work.accept(em);
            return null;
        });
    }
}
