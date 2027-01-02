package com.abol.common;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class PropertiesStorageUtils {

    private PropertiesStorageUtils() {
    }

    public static Properties load(File file) throws IOException {
        Properties properties = new Properties();
        if (file == null || !file.exists()) {
            return properties;
        }
        try (FileInputStream input = new FileInputStream(file)) {
            properties.load(input);
        }
        return properties;
    }

    public static void save(File file, Properties properties, String comment) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Unable to create storage directory: " + parent.getAbsolutePath());
        }
        try (FileOutputStream output = new FileOutputStream(file)) {
            properties.store(output, comment);
        }
    }

    public static String value(String raw) {
        return raw == null ? "" : raw;
    }

    public static String dateValue(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    public static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    public static boolean profileExists(File file, String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        try {
            Properties properties = load(file);
            return findProfileIndex(properties, email) > 0;
        } catch (IOException | NumberFormatException exception) {
            return false;
        }
    }

    public static Properties loadProfile(File file, String email) throws IOException {
        Properties result = new Properties();
        if (email == null || email.isBlank()) {
            return result;
        }
        Properties all = load(file);
        int index = findProfileIndex(all, email);
        if (index < 0) {
            return result;
        }
        String prefix = "profile." + index + ".";
        for (String key : all.stringPropertyNames()) {
            if (key.startsWith(prefix)) {
                result.setProperty(key.substring(prefix.length()), all.getProperty(key, ""));
            }
        }
        return result;
    }

    public static void saveProfile(
            File file,
            String email,
            Map<String, String> profileData,
            String comment
    ) throws IOException {
        if (email == null || email.isBlank()) {
            throw new IOException("Email cannot be empty.");
        }
        if (profileData == null) {
            throw new IOException("Profile data cannot be empty.");
        }

        Properties all = load(file);
        int count = Integer.parseInt(all.getProperty("profile.count", "0"));
        int index = findProfileIndex(all, email);
        if (index < 0) {
            index = count + 1;
            all.setProperty("profile.count", String.valueOf(index));
        }

        String prefix = "profile." + index + ".";
        List<String> oldKeys = new ArrayList<>();
        for (String key : all.stringPropertyNames()) {
            if (key.startsWith(prefix)) {
                oldKeys.add(key);
            }
        }
        for (String key : oldKeys) {
            all.remove(key);
        }

        all.setProperty(prefix + "email", email.trim());
        for (Map.Entry<String, String> entry : profileData.entrySet()) {
            all.setProperty(prefix + entry.getKey(), value(entry.getValue()));
        }
        save(file, all, comment);
    }

    private static int findProfileIndex(Properties properties, String email) {
        int count = Integer.parseInt(properties.getProperty("profile.count", "0"));
        String needle = email.trim();
        for (int i = 1; i <= count; i++) {
            String savedEmail = properties.getProperty("profile." + i + ".email", "");
            if (savedEmail.equalsIgnoreCase(needle)) {
                return i;
            }
        }
        return -1;
    }
}
