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
        Duration pause = Duration.between(activity.lastActivity(), now);
        if (pause.compareTo(maxPause) < 0) {
            return Optional.empty();
        }
        return Optional.of(new RiskFlag("INACTIVE", "Немає активності " + days(pause.toDays())));
    }

    /** 1 день, 2 дні, 5 днів, 21 день. */
    static String days(long count) {
        long mod10 = count % 10;
        long mod100 = count % 100;
        String word = mod10 == 1 && mod100 != 11 ? "день"
                : mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14) ? "дні"
                : "днів";
        return count + " " + word;
    }
}
