package com.quizapp.analytics;

import java.util.List;

/**
 * Рядок рейтингу: місце студента, його показники та причини потрапляння в зону ризику.
 */
public record StudentReport(int rank, StudentActivity activity, List<RiskFlag> risks) {

    public StudentReport {
        risks = List.copyOf(risks);
    }

    public boolean atRisk() {
        return !risks.isEmpty();
    }
}
