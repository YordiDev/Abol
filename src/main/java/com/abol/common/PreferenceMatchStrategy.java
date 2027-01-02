package com.abol.common;

import com.abol.model.Internship;

import java.util.Properties;
import java.util.Set;
import java.util.function.Function;

public final class PreferenceMatchStrategy implements RecommendationStrategy {

    @Override
    public int score(
            Internship internship,
            Set<String> keywords,
            Properties studentProfile,
            Function<String, Properties> orgProfileLoader
    ) {
        return InternshipFilterUtils.scoreStudentMatch(
                internship,
                keywords,
                studentProfile,
                orgProfileLoader
        );
    }
}
