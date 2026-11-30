package com.quizapp.analytics;

import java.time.Instant;
import java.util.Optional;

/** Забагато невиправлених помилок. */
public class OpenMistakesRule implements RiskRule {

    private final int threshold;

    /** @param threshold з якої кількості невиправлених помилок студент у зоні ризику */
    public OpenMistakesRule(int threshold) {
        this.threshold = threshold;
    }

    @Override
    public Optional<RiskFlag> check(StudentActivity activity, Instant now) {
        if (activity.openMistakes() < threshold) {
            return Optional.empty();
        }
        return Optional.of(new RiskFlag("OPEN_MISTAKES", "Не виправлено помилок: " + activity.openMistakes()));
    }
}
