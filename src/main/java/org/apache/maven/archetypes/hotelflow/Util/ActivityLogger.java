package org.apache.maven.archetypes.hotelflow.Util;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.maven.archetypes.hotelflow.Model.User;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * FR-23 & Event Logger Module (Log4j 2):
 * Records significant user operations, security events, and system errors
 * using Apache Log4j 2 (configured in log4j2.xml -> logs/hotelflow.log)
 * alongside an in-memory audit buffer for fast inspection.
 */
public class ActivityLogger {

    private static final Logger LOGGER = LogManager.getLogger(ActivityLogger.class);
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_MEMORY_ENTRIES = 500;
    private static final List<String> recentLogs = Collections.synchronizedList(new ArrayList<>());
    private static final Path LOG_FILE_PATH = Paths.get("logs", "hotelflow.log");

    private static String getActorTag() {
        try {
            User current = UserSession.getInstance().getCurrentUser();
            if (current != null) {
                return current.getUsername() + " (" + current.getRole() + ")";
            }
        } catch (Exception ignored) {}
        return "SYSTEM";
    }

    private static String buildPayload(String action, String details) {
        return String.format("[%s] [%s] %s", getActorTag(), action, details != null ? details : "");
    }

    private static void appendMemory(String level, String payload) {
        String ts = LocalDateTime.now().format(TS_FORMAT);
        String entry = String.format("[%s] [%s] %s", ts, level, payload);
        synchronized (recentLogs) {
            if (recentLogs.size() >= MAX_MEMORY_ENTRIES) {
                recentLogs.remove(0);
            }
            recentLogs.add(entry);
        }
    }

    public static void logInfo(String action, String details) {
        String payload = buildPayload(action, details);
        appendMemory("INFO", payload);
        LOGGER.info(payload);
    }

    public static void logWarning(String action, String details) {
        String payload = buildPayload(action, details);
        appendMemory("WARN", payload);
        LOGGER.warn(payload);
    }

    public static void logError(String action, String details, Throwable error) {
        String errSuffix = (error != null && error.getMessage() != null) ? " | Exception: " + error.getMessage() : "";
        String payload = buildPayload(action, (details != null ? details : "") + errSuffix);
        appendMemory("ERROR", payload);
        if (error != null) {
            LOGGER.error(payload, error);
        } else {
            LOGGER.error(payload);
        }
    }

    public static List<String> getRecentLogs() {
        synchronized (recentLogs) {
            return new ArrayList<>(recentLogs);
        }
    }

    public static Path getLogFilePath() {
        return LOG_FILE_PATH;
    }
}
