package com.medical.util;

/** Reads the site's settings. They come from environment variables, so no password is kept in the project. */
public final class Settings {

    private Settings() {
    }

    /** Returns the setting, or the fallback when it is missing. Tests use system properties instead of the environment. */
    public static String get(String name, String fallback) {
        String value = System.getProperty(name, System.getenv(name));
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    public static boolean isOn(String name, boolean fallback) {
        return Boolean.parseBoolean(get(name, String.valueOf(fallback)));
    }
}
