package com.quizapp.analytics;

import java.time.Instant;
import java.util.Optional;

/**
 * Одне правило зони ризику. Кожне правило — окремий клас (патерн Strategy),
 * тож нове правило додається без змін у сервісі й інших правилах.
 */
public interface RiskRule {

    /** Прапорець із поясненням, якщо студент порушує правило. */
    Optional<RiskFlag> check(StudentActivity activity, Instant now);
}
