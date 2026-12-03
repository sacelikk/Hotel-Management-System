package org.apache.maven.archetypes.hotelflow.Util;

import org.apache.maven.archetypes.hotelflow.Model.*;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Configuration;
import org.hibernate.service.ServiceRegistry;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * FR-24: Hibernate SessionFactory & Database Connection Manager.
 * Configured primarily for PostgreSQL. When PostgreSQL is offline, falls back to
 * a persistent disk-backed H2 database (in PostgreSQL compatibility mode) so data
 * persists across application restarts even without a local PostgreSQL service.
 */
public class HibernateUtil {

    private static SessionFactory sessionFactory;
    private static boolean postgreSqlActive = false;
    private static String databaseMode = "UNKNOWN";

    static {
        initSessionFactory();
    }

    private static synchronized void initSessionFactory() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            return;
        }

        String pgUrl = System.getenv("HOTELFLOW_DB_URL");
        if (pgUrl == null || pgUrl.isBlank()) {
            pgUrl = System.getProperty("hotelflow.db.url", "jdbc:postgresql://localhost:5432/hotelflow");
        }
        String pgUser = System.getenv("HOTELFLOW_DB_USER");
        if (pgUser == null || pgUser.isBlank()) {
            pgUser = System.getProperty("hotelflow.db.user", "postgres");
        }
        String pgPassword = System.getenv("HOTELFLOW_DB_PASSWORD");
        if (pgPassword == null) {
            pgPassword = System.getProperty("hotelflow.db.password", "postgres");
        }

        boolean forceMemory = "true".equalsIgnoreCase(System.getProperty("hotelflow.db.memory", "false"));

        // 1. Attempt PostgreSQL connection first (unless forceMemory is set for isolated tests)
        boolean canConnectToPg = !forceMemory && testDirectConnection("org.postgresql.Driver", pgUrl, pgUser, pgPassword);

        if (canConnectToPg) {
            try {
                Configuration configuration = new Configuration();
                configuration.configure("hibernate.cfg.xml");
                configuration.setProperty("hibernate.connection.url", pgUrl);
                configuration.setProperty("hibernate.connection.username", pgUser);
                configuration.setProperty("hibernate.connection.password", pgPassword);

                registerEntityClasses(configuration);

                ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                        .applySettings(configuration.getProperties()).build();

                sessionFactory = configuration.buildSessionFactory(serviceRegistry);
                postgreSqlActive = true;
                databaseMode = "PostgreSQL (" + pgUrl + ")";
                ActivityLogger.logInfo("DB_INIT", "Connected successfully to PostgreSQL at " + pgUrl);
                return;
            } catch (Exception e) {
                ActivityLogger.logError("DB_INIT", "Failed to initialize PostgreSQL session factory", e);
            }
        }

        // 2. Fallback: Persistent local H2 file DB (PostgreSQL compatible) or in-memory H2 when requested
        try {
            String fallbackUrl = forceMemory
                    ? "jdbc:h2:mem:hotelflow;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
                    : "jdbc:h2:file:./data/hotelflow;MODE=PostgreSQL;AUTO_SERVER=TRUE";

            Configuration fallbackConfig = new Configuration();
            fallbackConfig.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
            fallbackConfig.setProperty("hibernate.connection.url", fallbackUrl);
            fallbackConfig.setProperty("hibernate.connection.username", "sa");
            fallbackConfig.setProperty("hibernate.connection.password", "");
            fallbackConfig.setProperty("hibernate.dialect", "org.hibernate.dialect.H2Dialect");
            fallbackConfig.setProperty("hibernate.hbm2ddl.auto", "update");
            fallbackConfig.setProperty("hibernate.show_sql", "false");

            registerEntityClasses(fallbackConfig);

            ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                    .applySettings(fallbackConfig.getProperties()).build();

            sessionFactory = fallbackConfig.buildSessionFactory(serviceRegistry);
            postgreSqlActive = false;
            databaseMode = forceMemory
                    ? "Embedded In-Memory H2 (PostgreSQL Compatible)"
                    : "Embedded Persistent File H2 (./data/hotelflow, PostgreSQL Compatible)";
            ActivityLogger.logInfo("DB_INIT", "PostgreSQL server unavailable at " + pgUrl + ". Using " + databaseMode);
        } catch (Exception e) {
            ActivityLogger.logError("DB_INIT", "Critical: Could not start fallback database", e);
        }
    }

    private static void registerEntityClasses(Configuration configuration) {
        configuration.addAnnotatedClass(User.class);
        configuration.addAnnotatedClass(Hotel.class);
        configuration.addAnnotatedClass(RoomCategory.class);
        configuration.addAnnotatedClass(Room.class);
        configuration.addAnnotatedClass(Client.class);
        configuration.addAnnotatedClass(Booking.class);
        configuration.addAnnotatedClass(CheckIn.class);
        configuration.addAnnotatedClass(Service.class);
        configuration.addAnnotatedClass(ServiceUsage.class);
        configuration.addAnnotatedClass(ClientRating.class);
        configuration.addAnnotatedClass(RoomRating.class);
        configuration.addAnnotatedClass(Notification.class);
    }

    private static boolean testDirectConnection(String driver, String url, String user, String pass) {
        try {
            Class.forName(driver);
            DriverManager.setLoginTimeout(2);
            try (Connection conn = DriverManager.getConnection(url, user, pass)) {
                return conn != null && !conn.isClosed();
            }
        } catch (Throwable t) {
            return false;
        }
    }

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null || sessionFactory.isClosed()) {
            initSessionFactory();
        }
        return sessionFactory;
    }

    public static Session openSession() {
        return getSessionFactory().openSession();
    }

    public static boolean isPostgreSqlActive() {
        return postgreSqlActive;
    }

    public static String getDatabaseMode() {
        return databaseMode;
    }

    public static void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
            sessionFactory = null;
            ActivityLogger.logInfo("DB_SHUTDOWN", "Hibernate SessionFactory closed cleanly.");
        }
    }
}
