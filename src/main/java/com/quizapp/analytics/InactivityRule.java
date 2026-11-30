package com.quizapp.analytics;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** Студент давно нічого не проходив. */
public class InactivityRule implements RiskRule {

    private final Duration maxPause;

    /** @param maxPause допустима перерва, напр. 7 днів */
    public InactivityRule(Duration maxPause) {
        this.maxPause = maxPause;
    }

    @Override
    public Optional<RiskFlag> check(StudentActivity activity, Instant now) {
        return Optional.empty();
    }
}
