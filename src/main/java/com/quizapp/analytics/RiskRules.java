package com.quizapp.analytics;

import java.time.Duration;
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
        return new RiskRules(List.of(
                new DecliningResultsRule(3),
                new LowAverageRule(50, 2),
                new OpenMistakesRule(5),
                new InactivityRule(Duration.ofDays(7))));
    }

    public List<RiskFlag> check(StudentActivity activity, Instant now) {
        return rules.stream()
                .flatMap(rule -> rule.check(activity, now).stream())
                .toList();
    }
}
