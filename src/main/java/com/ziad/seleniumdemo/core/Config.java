package com.ziad.seleniumdemo.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Locale;
import java.util.Properties;

/**
 * The one place a run reads its settings from.
 *
 * <p>Precedence, highest first:
 * <ol>
 *   <li>a system property, {@code -DbaseUrl=...} - what CI and a one-off run use;</li>
 *   <li>an environment variable, {@code BASE_URL} - for a container or a shell profile;</li>
 *   <li>{@code framework.properties} on the classpath - the file a person edits.</li>
 * </ol>
 *
 * <p>Nothing else in the framework opens a file or asks the environment for anything.
 * If a test or a page needs a value, it asks this class.
 */
public final class Config {

    private static final String FILE_NAME = "framework.properties";
    private static final Properties FILE = load();

    private Config() {
    }

    /** The raw string for a key. Throws when nothing provides it, rather than returning null. */
    public static String get(String key) {
        String fromSystem = System.getProperty(key);
        if (isSet(fromSystem)) {
            return fromSystem.trim();
        }

        String fromEnvironment = System.getenv(environmentName(key));
        if (isSet(fromEnvironment)) {
            return fromEnvironment.trim();
        }

        String fromFile = FILE.getProperty(key);
        if (isSet(fromFile)) {
            return fromFile.trim();
        }

        throw new IllegalStateException(
                "No value for '%s'. Add it to %s, or pass -D%s=...".formatted(key, FILE_NAME, key));
    }

    /** The site under test. A test never spells this out. */
    public static String baseUrl() {
        return get("baseUrl");
    }

    /** chrome or firefox. */
    public static String browser() {
        return get("browser").toLowerCase(Locale.ROOT);
    }

    /** Headless unless a person is watching the browser. */
    public static boolean headless() {
        return Boolean.parseBoolean(get("headless"));
    }

    /** How long one interaction waits for its element. Named this way because wait() is Object's. */
    public static Duration interactionTimeout() {
        return Duration.ofSeconds(positiveLong("waitSeconds"));
    }

    /** How long one page load may take. */
    public static Duration pageLoad() {
        return Duration.ofSeconds(positiveLong("pageLoadSeconds"));
    }

    /** The floor for one locator strategy, so a four-strategy locator cannot eat the whole wait. */
    public static Duration minPerStrategy() {
        return Duration.ofSeconds(positiveLong("minPerStrategySeconds"));
    }

    /** How long to pause between polls when waiting for text. Keeps a wait off the CPU. */
    public static Duration pollInterval() {
        return Duration.ofMillis(positiveLong("pollMillis"));
    }

    /** An account by name: {@code credentials("standard")} reads standard.username and standard.password. */
    public static Credentials credentials(String account) {
        return new Credentials(get(account + ".username"), get(account + ".password"));
    }

    private static long positiveLong(String key) {
        long value = Long.parseLong(get(key));
        if (value <= 0) {
            throw new IllegalStateException("'%s' must be a positive number, but was %d".formatted(key, value));
        }
        return value;
    }

    /** baseUrl -> BASE_URL, standard.username -> STANDARD_USERNAME. */
    private static String environmentName(String key) {
        var name = new StringBuilder();
        for (char character : key.toCharArray()) {
            if (character == '.') {
                name.append('_');
            } else if (Character.isUpperCase(character)) {
                name.append('_').append(character);
            } else {
                name.append(Character.toUpperCase(character));
            }
        }
        return name.toString();
    }

    private static boolean isSet(String value) {
        return value != null && !value.isBlank();
    }

    private static Properties load() {
        var properties = new Properties();
        try (InputStream stream = Config.class.getClassLoader().getResourceAsStream(FILE_NAME)) {
            if (stream == null) {
                throw new IllegalStateException(FILE_NAME + " is missing from the classpath");
            }
            properties.load(stream);
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not read " + FILE_NAME, failure);
        }
        return properties;
    }
}
