package com.frontline.apitests.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads every setting the tests need, so no address, token or number is typed into a test.
 * Order of priority: a -D system property, then an environment variable, then config/dev.properties.
 */
public final class Config {

    private static final String FILE = "config/dev.properties";
    private static Properties fileValues;

    private Config() {
    }

    public static String baseUri() {
        return get("api.baseUri", "API_BASE_URI");
    }

    public static String staffToken() {
        return get("staff.token", "STAFF_TOKEN");
    }

    public static int eventDaysAhead() {
        return Integer.parseInt(get("event.daysAhead", "EVENT_DAYS_AHEAD"));
    }

    public static int ticketTypeCapacity() {
        return Integer.parseInt(get("ticketType.capacity", "TICKET_TYPE_CAPACITY"));
    }

    public static String ticketTypePrice() {
        return get("ticketType.price", "TICKET_TYPE_PRICE");
    }

    private static String get(String key, String envName) {
        String fromSystem = System.getProperty(key);
        if (fromSystem != null && !fromSystem.isBlank()) {
            return fromSystem.trim();
        }
        String fromEnv = System.getenv(envName);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }
        String fromFile = fileValues().getProperty(key);
        if (fromFile == null || fromFile.isBlank()) {
            throw new IllegalStateException("Missing setting '" + key + "' (set -D" + key + ", "
                    + envName + ", or add it to " + FILE + ")");
        }
        return fromFile.trim();
    }

    /** Reads the file the first time it is needed, so a missing file fails with the clear message below. */
    private static Properties fileValues() {
        if (fileValues == null) {
            fileValues = load();
        }
        return fileValues;
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) {
                throw new IllegalStateException(FILE + " not found on the test classpath");
            }
            properties.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + FILE, e);
        }
        return properties;
    }
}
