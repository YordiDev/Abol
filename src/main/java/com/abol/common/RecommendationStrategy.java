package com.abol.common;

import com.abol.model.Internship;

import java.util.Properties;
import java.util.Set;
import java.util.function.Function;

@FunctionalInterface
public interface RecommendationStrategy {

    int score(
            Internship internship,
            Set<String> keywords,
            Properties studentProfile,
            Function<String, Properties> orgProfileLoader
    );
}
