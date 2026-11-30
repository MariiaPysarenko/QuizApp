package com.quizapp.analytics;

import java.time.Instant;
import java.util.Optional;

/** Середній результат нижчий за поріг. */
public class LowAverageRule implements RiskRule {

    private final double thresholdPercent;
    private final int minAttempts;

    /**
     * @param thresholdPercent поріг, напр. 50
     * @param minAttempts      з якої кількості спроб правило має сенс — одна невдача ще не тенденція
     */
    public LowAverageRule(double thresholdPercent, int minAttempts) {
        this.thresholdPercent = thresholdPercent;
        this.minAttempts = minAttempts;
    }

    @Override
    public Optional<RiskFlag> check(StudentActivity activity, Instant now) {
        if (activity.attempts() < minAttempts || activity.averagePercent() >= thresholdPercent) {
            return Optional.empty();
        }
        return Optional.of(new RiskFlag("LOW_AVERAGE", "Середній результат " + Percents.format(activity.averagePercent())
                + " — нижче " + Percents.format(thresholdPercent)));
    }
}
