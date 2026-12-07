package com.quizapp.analytics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RiskRulesTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    // ---------- результати падають ----------

    @Test
    @DisplayName("Три останні результати спадають — прапорець із цими результатами")
    void decliningResults() {
        RiskRule rule = new DecliningResultsRule(3);

        assertThat(rule.check(activity(List.of(30.0, 80.0, 65.0, 40.0), 0, NOW), NOW))
                .hasValueSatisfying(flag -> {
                    assertThat(flag.code()).isEqualTo("DECLINING");
                    assertThat(flag.message()).contains("80% → 65% → 40%");
                });
    }

    @Test
    @DisplayName("Однаковий результат, зростання або менше трьох спроб — не спад")
    void notDeclining() {
        RiskRule rule = new DecliningResultsRule(3);

        assertThat(rule.check(activity(List.of(80.0, 80.0, 60.0), 0, NOW), NOW)).isEmpty();
        assertThat(rule.check(activity(List.of(90.0, 50.0, 70.0), 0, NOW), NOW)).isEmpty();
        assertThat(rule.check(activity(List.of(90.0, 50.0), 0, NOW), NOW)).isEmpty();
    }

    // ---------- низький середній ----------

    @Test
    @DisplayName("Середній нижче порогу — прапорець із середнім")
    void lowAverage() {
        RiskRule rule = new LowAverageRule(50, 2);

        assertThat(rule.check(activity(List.of(40.0, 50.0), 0, NOW), NOW))
                .hasValueSatisfying(flag -> {
                    assertThat(flag.code()).isEqualTo("LOW_AVERAGE");
                    assertThat(flag.message()).contains("45%");
                });
    }

    @Test
    @DisplayName("Рівно поріг або одна невдала спроба — не зона ризику")
    void averageNotLow() {
        RiskRule rule = new LowAverageRule(50, 2);

        assertThat(rule.check(activity(List.of(50.0, 50.0), 0, NOW), NOW)).isEmpty();
        assertThat(rule.check(activity(List.of(10.0), 0, NOW), NOW)).isEmpty();
    }

    // ---------- невиправлені помилки ----------

    @Test
    @DisplayName("Невиправлених помилок не менше порогу — прапорець із кількістю")
    void manyOpenMistakes() {
        RiskRule rule = new OpenMistakesRule(5);

        assertThat(rule.check(activity(List.of(70.0), 5, NOW), NOW))
                .hasValueSatisfying(flag -> {
                    assertThat(flag.code()).isEqualTo("OPEN_MISTAKES");
                    assertThat(flag.message()).contains("5");
                });
        assertThat(rule.check(activity(List.of(70.0), 4, NOW), NOW)).isEmpty();
    }

    // ---------- неактивність ----------

    @Test
    @DisplayName("Немає активності тиждень і більше — прапорець із кількістю днів")
    void inactive() {
        RiskRule rule = new InactivityRule(Duration.ofDays(7));

        assertThat(rule.check(activity(List.of(90.0), 0, NOW.minus(Duration.ofDays(8))), NOW))
                .hasValueSatisfying(flag -> {
                    assertThat(flag.code()).isEqualTo("INACTIVE");
                    assertThat(flag.message()).contains("8 днів");
                });
        assertThat(rule.check(activity(List.of(90.0), 0, NOW.minus(Duration.ofDays(7))), NOW)).isPresent();
        assertThat(rule.check(activity(List.of(90.0), 0, NOW.minus(Duration.ofDays(6))), NOW)).isEmpty();
    }

    // ---------- усі правила разом ----------

    @Test
    @DisplayName("Правила за замовчуванням: проблемний студент отримує всі чотири прапорці, успішний — жодного")
    void defaultRules() {
        RiskRules rules = RiskRules.defaults();

        StudentActivity struggling = activity(List.of(60.0, 40.0, 20.0), 6, NOW.minus(Duration.ofDays(10)));
        assertThat(rules.check(struggling, NOW)).extracting(RiskFlag::code)
                .containsExactly("DECLINING", "LOW_AVERAGE", "OPEN_MISTAKES", "INACTIVE");

        StudentActivity doingWell = activity(List.of(70.0, 85.0, 95.0), 1, NOW.minus(Duration.ofDays(1)));
        assertThat(rules.check(doingWell, NOW)).isEmpty();
    }

    private static StudentActivity activity(List<Double> percents, int openMistakes, Instant lastActivity) {
        return new StudentActivity(1, "student@example.com", "Студент", percents, openMistakes, openMistakes, 0, 0,
                Duration.ZERO, lastActivity);
    }
}
