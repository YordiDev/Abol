package com.abol.storage;

import com.abol.common.PropertiesStorageUtils;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public class OrganizationProfileStorage {

    private static final File FILE = new File("data/profiles/organizations.properties");
    private static final String HEADER = "ABOL Organization Profiles";
    private static final Map<String, Properties> PROFILE_CACHE = new HashMap<>();

    public static boolean profileExists(String email) {
        return PropertiesStorageUtils.profileExists(FILE, email);
    }

    public static void saveProfile(String email, Map<String, String> profileData) throws IOException {
        PropertiesStorageUtils.saveProfile(FILE, email, profileData, HEADER);
        if (email != null && !email.isBlank()) {
            PROFILE_CACHE.remove(normalizeKey(email));
        }
    }

    public static Properties loadProfile(String email) throws IOException {
        if (email == null || email.isBlank()) {
            return new Properties();
        }
        String key = normalizeKey(email);
        Properties cached = PROFILE_CACHE.get(key);
        if (cached != null) {
            return copyProperties(cached);
        }
        Properties loaded = PropertiesStorageUtils.loadProfile(FILE, email);
        PROFILE_CACHE.put(key, copyProperties(loaded));
        return loaded;
    }

    public static Properties loadAllProfiles() throws IOException {
        return PropertiesStorageUtils.load(FILE);
    }

    private static String normalizeKey(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static Properties copyProperties(Properties source) {
        Properties copy = new Properties();
        if (source != null) {
            copy.putAll(source);
        }
        return copy;
    }
}
