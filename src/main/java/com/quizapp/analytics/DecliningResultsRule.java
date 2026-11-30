package com.quizapp.analytics;

import java.time.Instant;
import java.util.Optional;

/** Результати падають кілька спроб поспіль. */
public class DecliningResultsRule implements RiskRule {

    private final int streak;

    /** @param streak скільки останніх спроб мають іти за спаданням, напр. 3 */
    public DecliningResultsRule(int streak) {
        this.streak = streak;
    }

    @Override
    public Optional<RiskFlag> check(StudentActivity activity, Instant now) {
        return Optional.empty();
    }
}
