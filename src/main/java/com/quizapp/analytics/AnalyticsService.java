package com.quizapp.analytics;

import com.quizapp.attempt.AttemptRepository;
import com.quizapp.auth.UserRepository;
import com.quizapp.quiz.QuizRepository;

import java.time.Clock;
import java.util.List;

/**
 * Статистика для викладача: рейтинг студентів, які проходили його квізи, і зона ризику.
 */
public class AnalyticsService {

    private final QuizRepository quizzes;
    private final AttemptRepository attempts;
    private final UserRepository users;
    private final RiskRules riskRules;
    private final Clock clock;

    public AnalyticsService(QuizRepository quizzes, AttemptRepository attempts, UserRepository users,
                            RiskRules riskRules, Clock clock) {
        this.quizzes = quizzes;
        this.attempts = attempts;
        this.users = users;
        this.riskRules = riskRules;
        this.clock = clock;
    }

    /** Студенти, які завершили хоча б один квіз викладача, від найкращого середнього результату. */
    public List<StudentReport> studentRanking(long teacherId) {
        return List.of();
    }
}
