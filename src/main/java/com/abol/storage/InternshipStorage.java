package com.abol.storage;

import com.abol.common.PropertiesStorageUtils;
import com.abol.model.Internship;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

public class InternshipStorage {

private static final String FILE_PATH =
        "data/internships/internships.properties";

    public static String generateInternshipId() {

        return UUID.randomUUID().toString();
    }

    private static Properties loadProperties() throws IOException {
        return PropertiesStorageUtils.load(new File(FILE_PATH));
    }

    private static void saveProperties(Properties properties) throws IOException {
        PropertiesStorageUtils.save(
                new File(FILE_PATH),
                properties,
                "ABOL Internship Information"
        );
    }

    public static void saveInternship(Internship internship)
            throws IOException {

        Properties properties = loadProperties();

        int count = Integer.parseInt(
                properties.getProperty("internship.count", "0")
        );

        int recordNumber = -1;

        for (int i = 1; i <= count; i++) {

            String existingId = properties.getProperty(
                    "internship." + i + ".id"
            );

            if (internship.getInternshipId().equals(existingId)) {
                recordNumber = i;
                break;
            }
        }

        if (recordNumber == -1) {
            recordNumber = ++count;
            properties.setProperty("internship.count", String.valueOf(count));
        }

        String prefix = "internship." + recordNumber + ".";

        properties.setProperty(prefix + "id", internship.getInternshipId());
        properties.setProperty(prefix + "title", PropertiesStorageUtils.value(internship.getTitle()));
        properties.setProperty(prefix + "organizationEmail", PropertiesStorageUtils.value(internship.getOrganizationEmail()));
        properties.setProperty(prefix + "organizationName", PropertiesStorageUtils.value(internship.getOrganizationName()));
        properties.setProperty(prefix + "description", PropertiesStorageUtils.value(internship.getDescription()));

        properties.setProperty(prefix + "requiredSkills", PropertiesStorageUtils.value(internship.getRequiredSkills()));
        properties.setProperty(prefix + "preferredFields", PropertiesStorageUtils.value(internship.getPreferredFields()));
        properties.setProperty(prefix + "qualifications", PropertiesStorageUtils.value(internship.getQualifications()));
        properties.setProperty(prefix + "category", PropertiesStorageUtils.value(internship.getCategory()));

        properties.setProperty(prefix + "location", PropertiesStorageUtils.value(internship.getLocation()));
        properties.setProperty(prefix + "duration", PropertiesStorageUtils.value(internship.getDuration()));
        properties.setProperty(prefix + "workingArrangement", PropertiesStorageUtils.value(internship.getWorkingArrangement()));

        properties.setProperty(prefix + "deadline", PropertiesStorageUtils.dateValue(internship.getDeadline()));
        properties.setProperty(prefix + "availablePositions", String.valueOf(internship.getAvailablePositions()));
        properties.setProperty(prefix + "instructions", PropertiesStorageUtils.value(internship.getInstructions()));

        properties.setProperty(prefix + "publicationDate", PropertiesStorageUtils.dateValue(internship.getPublicationDate()));
        properties.setProperty(prefix + "status", PropertiesStorageUtils.value(internship.getStatus()));
        properties.setProperty(prefix + "compensation", PropertiesStorageUtils.value(internship.getCompensation()));
        properties.setProperty(prefix + "timeCommitment", PropertiesStorageUtils.value(internship.getTimeCommitment()));
        properties.setProperty(prefix + "experienceLevel", PropertiesStorageUtils.value(internship.getExperienceLevel()));
        properties.setProperty(prefix + "languages", PropertiesStorageUtils.value(internship.getLanguages()));

        saveProperties(properties);
    }

    public static List<Internship> loadInternships()
            throws IOException {

        Properties properties = loadProperties();

        List<Internship> internships = new ArrayList<>();

        int count = Integer.parseInt(
                properties.getProperty("internship.count", "0")
        );

        for (int i = 1; i <= count; i++) {

            String prefix = "internship." + i + ".";

            String id = properties.getProperty(prefix + "id");

            if (id == null) {
                continue;
            }

            Internship internship = new Internship(
                    id,
                    properties.getProperty(prefix + "title", ""),
                    properties.getProperty(prefix + "organizationEmail", ""),
                    properties.getProperty(prefix + "organizationName", ""),
                    properties.getProperty(prefix + "description", ""),
                    properties.getProperty(prefix + "requiredSkills", ""),
                    properties.getProperty(prefix + "preferredFields", ""),
                    properties.getProperty(prefix + "qualifications", ""),
                    properties.getProperty(prefix + "category", ""),
                    properties.getProperty(prefix + "location", ""),
                    properties.getProperty(prefix + "duration", ""),
                    properties.getProperty(prefix + "workingArrangement", ""),
                    PropertiesStorageUtils.parseDate(properties.getProperty(prefix + "deadline")),
                    Integer.parseInt(properties.getProperty(prefix + "availablePositions", "0")),
                    properties.getProperty(prefix + "instructions", ""),
                    PropertiesStorageUtils.parseDate(properties.getProperty(prefix + "publicationDate")),
                    properties.getProperty(prefix + "status", "ACTIVE"),
                    properties.getProperty(prefix + "compensation", ""),
                    properties.getProperty(prefix + "timeCommitment", ""),
                    properties.getProperty(prefix + "experienceLevel", ""),
                    properties.getProperty(prefix + "languages", "")
            );

            internships.add(internship);
        }

        return internships;
    }

    public static Internship loadInternship(String internshipId)
            throws IOException {

        for (Internship internship : loadInternships()) {

            if (internship.getInternshipId().equals(internshipId)) {
                return internship;
            }
        }

        return null;
    }

    public static List<Internship> loadInternshipsByOrganization(
            String organizationEmail) throws IOException {

        List<Internship> result = new ArrayList<>();

        for (Internship internship : loadInternships()) {

            if (internship.getOrganizationEmail()
                    .equalsIgnoreCase(organizationEmail)) {

                result.add(internship);
            }
        }

        return result;
    }

    public static void deleteInternship(String internshipId)
            throws IOException {

        Properties properties = loadProperties();

        int count = Integer.parseInt(
                properties.getProperty("internship.count", "0")
        );

        int recordNumber = -1;

        for (int i = 1; i <= count; i++) {

            if (internshipId.equals(
                    properties.getProperty("internship." + i + ".id"))) {

                recordNumber = i;
                break;
            }
        }

        if (recordNumber == -1) {
            return;
        }

        String prefix = "internship." + recordNumber + ".";

        List<String> keys = new ArrayList<>();

        for (String key : properties.stringPropertyNames()) {

            if (key.startsWith(prefix)) {
                keys.add(key);
            }
        }

        for (String key : keys) {
            properties.remove(key);
        }

        for (int i = recordNumber + 1; i <= count; i++) {

            String oldPrefix = "internship." + i + ".";
            String newPrefix = "internship." + (i - 1) + ".";

            for (String key : new ArrayList<>(properties.stringPropertyNames())) {

                if (key.startsWith(oldPrefix)) {

                    String newKey = newPrefix
                            + key.substring(oldPrefix.length());

                    properties.setProperty(
                            newKey,
                            properties.getProperty(key)
                    );

                    properties.remove(key);
                }
            }
        }

        properties.setProperty(
                "internship.count",
                String.valueOf(count - 1)
        );

        saveProperties(properties);
    }

    public static void updateOrganizationName(
            String organizationEmail,
            String newOrganizationName
    ) throws IOException {
        if (organizationEmail == null || organizationEmail.isBlank()
                || newOrganizationName == null || newOrganizationName.isBlank()) {
            return;
        }
        Properties properties = loadProperties();
        int count = Integer.parseInt(properties.getProperty("internship.count", "0"));
        boolean changed = false;
        String targetEmail = organizationEmail.trim();
        for (int i = 1; i <= count; i++) {
            String prefix = "internship." + i + ".";
            String savedEmail = properties.getProperty(prefix + "organizationEmail", "");
            if (savedEmail.equalsIgnoreCase(targetEmail)) {
                String currentName = properties.getProperty(prefix + "organizationName", "");
                if (!newOrganizationName.equals(currentName)) {
                    properties.setProperty(prefix + "organizationName", newOrganizationName);
                    changed = true;
                }
            }
        }
        if (changed) {
            saveProperties(properties);
        }
    }

}
