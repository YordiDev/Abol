package com.abol.common;

import com.abol.model.Internship;

import java.util.Properties;
import java.util.Set;
import java.util.function.Function;

/**
 * Concrete RecommendationStrategy that ranks internships solely by matching
 * the student's field-of-study and skill keywords.
 */
public final class KeywordMatchStrategy implements RecommendationStrategy {

    @Override
    public int score(
            Internship internship,
            Set<String> keywords,
            Properties studentProfile,
            Function<String, Properties> orgProfileLoader
    ) {
        return InternshipFilterUtils.scoreMatch(internship, keywords);
    }
}
