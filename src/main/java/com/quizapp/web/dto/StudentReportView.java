package com.quizapp.web.dto;

import com.quizapp.analytics.RiskFlag;
import com.quizapp.analytics.StudentActivity;
import com.quizapp.analytics.StudentReport;

import java.time.Instant;
import java.util.List;

/**
 * Рядок рейтингу студентів для викладача.
 *
 * @param recentPercents останні (до 10) результати від найстарішого — для міні-графіка
 */
public record StudentReportView(int rank,
                                long studentId,
                                String email,
                                String name,
                                int attempts,
                                double averagePercent,
                                double bestPercent,
                                List<Double> recentPercents,
                                int mistakes,
                                int openMistakes,
                                int fixedMistakes,
                                int practiceSessions,
                                long quizTimeSeconds,
                                Instant lastActivity,
                                List<RiskFlag> risks) {

    private static final int RECENT = 10;

    public static StudentReportView from(StudentReport report) {
        StudentActivity activity = report.activity();
        List<Double> percents = activity.quizPercents();
        return new StudentReportView(
                report.rank(),
                activity.studentId(),
                activity.email(),
                activity.name(),
                activity.attempts(),
                ResultView.round(activity.averagePercent()),
                ResultView.round(activity.bestPercent()),
                percents.subList(Math.max(0, percents.size() - RECENT), percents.size()).stream()
                        .map(ResultView::round)
                        .toList(),
                activity.mistakes(),
                activity.openMistakes(),
                activity.fixedMistakes(),
                activity.practiceSessions(),
                activity.quizTime().toSeconds(),
                activity.lastActivity(),
                report.risks());
    }
}
