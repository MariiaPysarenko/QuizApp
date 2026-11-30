package com.quizapp.analytics;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Результати падають кілька спроб поспіль. */
public class DecliningResultsRule implements RiskRule {

    private final int streak;

    /** @param streak скільки останніх спроб мають іти за спаданням, напр. 3 */
    public DecliningResultsRule(int streak) {
        this.streak = streak;
    }

    @Override
    public Optional<RiskFlag> check(StudentActivity activity, Instant now) {
        List<Double> percents = activity.quizPercents();
        if (percents.size() < streak) {
            return Optional.empty();
        }
        List<Double> last = percents.subList(percents.size() - streak, percents.size());
        for (int i = 1; i < last.size(); i++) {
            if (last.get(i) >= last.get(i - 1)) {
                return Optional.empty();
            }
        }
        String trend = last.stream().map(Percents::format).collect(Collectors.joining(" → "));
        return Optional.of(new RiskFlag("DECLINING", "Результати падають " + streak + " спроби поспіль: " + trend));
    }
}
