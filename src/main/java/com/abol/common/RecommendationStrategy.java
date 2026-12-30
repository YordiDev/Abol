package com.abol.common;

import com.abol.model.Internship;

import java.util.Properties;
import java.util.Set;
import java.util.function.Function;

/**
 * Strategy pattern interface for scoring how well an internship matches a student.
 * Annotated with @FunctionalInterface so it can be implemented by concrete strategy
 * classes or passed as a lambda expression.
 */
@FunctionalInterface
public interface RecommendationStrategy {

    /**
     * Computes a relevance score for the given internship and student profile data.
     */
    int score(
            Internship internship,
            Set<String> keywords,
            Properties studentProfile,
            Function<String, Properties> orgProfileLoader
    );
}
