package com.abol.storage;

import com.abol.common.PropertiesStorageUtils;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SavedInternshipStorage {

    private static final Logger LOGGER = Logger.getLogger(SavedInternshipStorage.class.getName());
    private static final File FILE = new File("data/internships/saved_internships.properties");
    private static final String HEADER = "ABOL Saved Internships";

    private SavedInternshipStorage() {
    }

    public static Set<String> getSavedIds(String studentEmail) {
        if (studentEmail == null || studentEmail.isBlank()) {
            return new LinkedHashSet<>();
        }
        String key = normalizeEmail(studentEmail);
        try {
            Properties properties = PropertiesStorageUtils.load(FILE);
            String rawIds = properties.getProperty(key, "");
            return parseIds(rawIds);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to read saved internships for " + key, exception);
            return new LinkedHashSet<>();
        }
    }

    public static boolean isSaved(String studentEmail, String internshipId) {
        if (internshipId == null || internshipId.isBlank()) {
            return false;
        }
        return getSavedIds(studentEmail).contains(internshipId.trim());
    }

    public static boolean toggle(String studentEmail, String internshipId) throws IOException {
        if (studentEmail == null || studentEmail.isBlank()
                || internshipId == null || internshipId.isBlank()) {
            throw new IllegalArgumentException("Student email and internship ID are required.");
        }

        String key = normalizeEmail(studentEmail);
        String cleanId = internshipId.trim();

        Properties properties = PropertiesStorageUtils.load(FILE);
        Set<String> ids = parseIds(properties.getProperty(key, ""));

        boolean nowSaved;
        if (ids.contains(cleanId)) {
            ids.remove(cleanId);
            nowSaved = false;
        } else {
            ids.add(cleanId);
            nowSaved = true;
        }

        if (ids.isEmpty()) {
            properties.remove(key);
        } else {
            properties.setProperty(key, String.join(",", ids));
        }

        PropertiesStorageUtils.save(FILE, properties, HEADER);
        return nowSaved;
    }

    private static Set<String> parseIds(String rawIds) {
        Set<String> ids = new LinkedHashSet<>();
        if (rawIds == null || rawIds.isBlank()) {
            return ids;
        }
        for (String part : rawIds.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                ids.add(trimmed);
            }
        }
        return ids;
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
