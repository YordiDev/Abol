package com.abol.common;

import com.abol.model.Internship;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Shared filtering, searching, sorting, and option-building utilities for internships.
 * Replaces duplicated filter classes and sort switches across Student and Organization pages.
 */
public final class InternshipFilterUtils {

    private static final String ALL = "ALL";

    private InternshipFilterUtils() {
    }

    /**
     * Returns true when an internship matches the given free-text search query.
     */
    public static boolean matchesSearch(Internship internship, String query) {
        String needle = TextUtils.safe(query).toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return true;
        }
        String combined = String.join(" ",
                TextUtils.safe(internship.getTitle()),
                TextUtils.safe(internship.getOrganizationName()),
                TextUtils.safe(internship.getDescription()),
                TextUtils.safe(internship.getCategory()),
                TextUtils.safe(internship.getPreferredFields()),
                TextUtils.safe(internship.getRequiredSkills()),
                TextUtils.safe(internship.getLocation()),
                TextUtils.safe(internship.getCompensation()),
                TextUtils.safe(internship.getTimeCommitment()),
                TextUtils.safe(internship.getExperienceLevel()),
                TextUtils.safe(internship.getLanguages())
        ).toLowerCase(Locale.ROOT);
        return combined.contains(needle);
    }

    /**
     * Returns true when an internship status matches the selected status tab ("ALL" matches everything).
     */
    public static boolean matchesStatus(Internship internship, String status) {
        if (isAll(status)) {
            return true;
        }
        return TextUtils.safe(internship.getStatus()).equalsIgnoreCase(status.trim());
    }

    /**
     * Returns true when an internship matches the working arrangement filter.
     */
    public static boolean matchesArrangement(Internship internship, String arrangement) {
        if (isAll(arrangement)) {
            return true;
        }
        return TextUtils.safe(internship.getWorkingArrangement()).equalsIgnoreCase(arrangement.trim());
    }

    /**
     * Returns true when an internship matches the selected category or preferred field.
     */
    public static boolean matchesPreferredField(Internship internship, String field) {
        if (isAll(field)) {
            return true;
        }
        String needle = field.trim().toLowerCase(Locale.ROOT);
        return TextUtils.safe(internship.getCategory()).toLowerCase(Locale.ROOT).contains(needle)
                || TextUtils.safe(internship.getPreferredFields()).toLowerCase(Locale.ROOT).contains(needle);
    }

    /**
     * Returns true when an internship matches the selected location.
     */
    public static boolean matchesLocation(Internship internship, String location) {
        if (isAll(location)) {
            return true;
        }
        return TextUtils.safe(internship.getLocation())
                .toLowerCase(Locale.ROOT)
                .contains(location.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * Returns true when an internship matches the selected duration.
     */
    public static boolean matchesDuration(Internship internship, String duration) {
        if (isAll(duration)) {
            return true;
        }
        return TextUtils.safe(internship.getDuration()).equalsIgnoreCase(duration.trim());
    }

    /**
     * Returns true when an internship has at least minPositions available.
     */
    public static boolean matchesMinPositions(Internship internship, int minPositions) {
        return internship.getAvailablePositions() >= Math.max(0, minPositions);
    }

    /**
     * Returns true when the internship's compensation (falling back to organization profile)
     * matches the selected filter.
     */
    public static boolean matchesCompensation(
            Internship internship,
            String compensation,
            Function<String, Properties> profileLoader
    ) {
        if (isAll(compensation)) {
            return true;
        }
        String postingComp = TextUtils.safe(internship.getCompensation()).toLowerCase(Locale.ROOT);
        if (!postingComp.isEmpty()) {
            return postingComp.contains(compensation.trim().toLowerCase(Locale.ROOT));
        }
        Properties profile = profileLoader == null
                ? new Properties()
                : profileLoader.apply(internship.getOrganizationEmail());
        String orgComp = TextUtils.safe(profile == null ? "" : profile.getProperty("compensation", ""))
                .toLowerCase(Locale.ROOT);
        return orgComp.contains(compensation.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * Returns true when an internship matches the selected time commitment (Part-Time / Full-Time / Flexible).
     */
    public static boolean matchesTimeCommitment(Internship internship, String timeCommitment) {
        if (isAll(timeCommitment)) {
            return true;
        }
        return TextUtils.safe(internship.getTimeCommitment()).equalsIgnoreCase(timeCommitment.trim());
    }

    /**
     * Returns true when an internship matches the selected experience level.
     */
    public static boolean matchesExperienceLevel(Internship internship, String experienceLevel) {
        if (isAll(experienceLevel)) {
            return true;
        }
        return TextUtils.safe(internship.getExperienceLevel()).equalsIgnoreCase(experienceLevel.trim());
    }

    /**
     * Returns true when an internship includes the selected language (or has no language restriction).
     */
    public static boolean matchesLanguage(Internship internship, String language) {
        if (isAll(language)) {
            return true;
        }
        String needle = language.trim().toLowerCase(Locale.ROOT);
        return TextUtils.safe(internship.getLanguages()).toLowerCase(Locale.ROOT).contains(needle);
    }

    /**
     * Filters a list of internships using a single simple predicate.
     */
    public static List<Internship> filter(List<Internship> source, Predicate<Internship> criteria) {
        List<Internship> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (Internship internship : source) {
            if (internship != null && (criteria == null || criteria.test(internship))) {
                result.add(internship);
            }
        }
        return result;
    }

    /**
     * Sorts internships by the selected dropdown label.
     */
    public static List<Internship> sort(List<Internship> source, String sortOption) {
        return sort(source, sortOption, null);
    }

    /**
     * Sorts internships by the selected dropdown label, optionally supporting "Most Applications".
     */
    public static List<Internship> sort(
            List<Internship> source,
            String sortOption,
            ToIntFunction<Internship> applicationCounter
    ) {
        List<Internship> result = source == null ? new ArrayList<>() : new ArrayList<>(source);
        String option = TextUtils.safe(sortOption);

        Comparator<Internship> comparator = switch (option) {
            case "Oldest First" -> Comparator.comparing(
                    Internship::getPublicationDate,
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            case "Earliest Deadline" -> Comparator.comparing(
                    Internship::getDeadline,
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            case "Most Positions" -> Comparator.comparingInt(Internship::getAvailablePositions).reversed();
            case "Most Applications" -> applicationCounter != null
                    ? Comparator.comparingInt(applicationCounter).reversed()
                    : Comparator.comparing(
                            Internship::getPublicationDate,
                            Comparator.nullsLast(Comparator.reverseOrder())
                    );
            case "Title A-Z" -> Comparator.comparing(
                    internship -> TextUtils.safe(internship.getTitle()).toLowerCase(Locale.ROOT)
            );
            default -> Comparator.comparing(
                    Internship::getPublicationDate,
                    Comparator.nullsLast(Comparator.reverseOrder())
            );
        };

        result.sort(comparator);
        return result;
    }

    /**
     * Extracts unique non-empty dropdown filter options prefixed with "All".
     */
    public static Set<String> distinctValues(
            List<Internship> items,
            Function<Internship, String> extractor
    ) {
        Set<String> options = new LinkedHashSet<>();
        options.add("All");
        if (items == null) {
            return options;
        }
        for (Internship item : items) {
            String value = TextUtils.safe(extractor.apply(item));
            if (!value.isEmpty()) {
                options.add(value);
            }
        }
        return options;
    }

    /**
     * Extracts unique comma-separated tokens prefixed with "All".
     */
    public static Set<String> distinctCommaValues(
            List<Internship> items,
            Function<Internship, String> extractor
    ) {
        Set<String> options = new LinkedHashSet<>();
        options.add("All");
        if (items == null) {
            return options;
        }
        for (Internship item : items) {
            for (String token : TextUtils.splitCommaValues(extractor.apply(item))) {
                if (!token.isEmpty()) {
                    options.add(token);
                }
            }
        }
        return options;
    }

    /**
     * Counts how many student keywords appear in the internship's title, category, fields, or skills.
     */
    public static int scoreMatch(Internship internship, Set<String> keywords) {
        if (internship == null || keywords == null || keywords.isEmpty()) {
            return 0;
        }
        String haystack = String.join(" ",
                TextUtils.safe(internship.getTitle()),
                TextUtils.safe(internship.getCategory()),
                TextUtils.safe(internship.getPreferredFields()),
                TextUtils.safe(internship.getRequiredSkills())
        ).toLowerCase(Locale.ROOT);

        int score = 0;
        for (String keyword : keywords) {
            if (haystack.contains(keyword)) {
                score++;
            }
        }
        return score;
    }

    /**
     * Scores how well an internship matches a student's skills, field of study, languages,
     * and internship preferences (location, work mode, compensation, time commitment, experience).
     */
    public static int scoreStudentMatch(
            Internship internship,
            Set<String> keywords,
            Properties studentProfile,
            Function<String, Properties> orgProfileLoader
    ) {
        if (internship == null) {
            return 0;
        }
        int score = scoreMatch(internship, keywords);
        if (studentProfile == null || studentProfile.isEmpty()) {
            return score;
        }

        String prefLocation = TextUtils.safe(studentProfile.getProperty("preferredLocation", ""));
        if (!prefLocation.isEmpty() && matchesLocation(internship, prefLocation)) {
            score += 2;
        }

        String prefWorkMode = TextUtils.safe(studentProfile.getProperty("preferredWorkMode", ""));
        if (!prefWorkMode.isEmpty() && matchesArrangement(internship, prefWorkMode)) {
            score += 2;
        }

        String prefComp = TextUtils.safe(studentProfile.getProperty("preferredCompensation", ""));
        if (!prefComp.isEmpty() && matchesCompensation(internship, prefComp, orgProfileLoader)) {
            score += 1;
        }

        String prefTime = TextUtils.safe(studentProfile.getProperty("preferredTimeCommitment", ""));
        if (!prefTime.isEmpty() && matchesTimeCommitment(internship, prefTime)) {
            score += 1;
        }

        String expLevel = TextUtils.safe(studentProfile.getProperty("experienceLevel", ""));
        if (!expLevel.isEmpty() && matchesExperienceLevel(internship, expLevel)) {
            score += 1;
        }

        String studentLangs = TextUtils.safe(studentProfile.getProperty("languages", ""));
        String internshipLangs = TextUtils.safe(internship.getLanguages());
        if (!studentLangs.isEmpty() && !internshipLangs.isEmpty()) {
            for (String lang : TextUtils.splitCommaValues(internshipLangs)) {
                if (studentLangs.toLowerCase(Locale.ROOT).contains(lang.toLowerCase(Locale.ROOT))) {
                    score += 1;
                }
            }
        }

        return score;
    }

    private static boolean isAll(String value) {
        String trimmed = TextUtils.safe(value);
        return trimmed.isEmpty() || ALL.equalsIgnoreCase(trimmed);
    }
}
