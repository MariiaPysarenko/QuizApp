package com.quizapp.analytics;

import java.time.Instant;
import java.util.List;

/**
 * Набір правил зони ризику: перевіряє студента всіма правилами й збирає прапорці.
 */
public class RiskRules {

    private final List<RiskRule> rules;

    public RiskRules(List<RiskRule> rules) {
        this.rules = List.copyOf(rules);
    }

    /** Правила за замовчуванням з порогами, описаними в SDD. */
    public static RiskRules defaults() {
        return new RiskRules(List.of());
    }

    public List<RiskFlag> check(StudentActivity activity, Instant now) {
        return List.of();
    }
}
