package com.quizapp.analytics;

import com.quizapp.attempt.AttemptRepository;
import com.quizapp.auth.UserRepository;
import com.quizapp.domain.Attempt;
import com.quizapp.domain.AttemptType;
import com.quizapp.domain.Question;
import com.quizapp.domain.Quiz;
import com.quizapp.domain.SubmittedAnswer;
import com.quizapp.domain.User;
import com.quizapp.quiz.QuizRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Статистика для викладача: рейтинг студентів, які проходили його квізи, і зона ризику.
 * <p>
 * Враховуються лише квізи й запитання цього викладача: результати студента в чужих квізах
 * викладач не бачить.
 */
public class AnalyticsService {

    private static final Comparator<StudentActivity> RANKING =
            Comparator.comparingDouble(StudentActivity::averagePercent).reversed()
                    .thenComparing(Comparator.comparingInt(StudentActivity::attempts).reversed())
                    .thenComparing(StudentActivity::email);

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
        List<Quiz> ownQuizzes = quizzes.findAll().stream()
                .filter(quiz -> quiz.isCreatedBy(teacherId))
                .toList();
        Set<Long> quizIds = ownQuizzes.stream().map(Quiz::id).collect(Collectors.toSet());
        Set<Long> questionIds = ownQuizzes.stream()
                .flatMap(quiz -> quiz.questions().stream())
                .map(Question::id)
                .collect(Collectors.toSet());

        Set<Long> studentIds = new LinkedHashSet<>();
        for (Quiz quiz : ownQuizzes) {
            attempts.findCompletedByQuiz(quiz.id()).forEach(attempt -> studentIds.add(attempt.userId()));
        }

        List<StudentActivity> activities = new ArrayList<>();
        for (long studentId : studentIds) {
            users.findById(studentId).ifPresent(student ->
                    activities.add(activityOf(student, quizIds, questionIds)));
        }
        activities.sort(RANKING);

        Instant now = clock.instant();
        List<StudentReport> ranking = new ArrayList<>();
        for (int i = 0; i < activities.size(); i++) {
            StudentActivity activity = activities.get(i);
            ranking.add(new StudentReport(i + 1, activity, riskRules.check(activity, now)));
        }
        return ranking;
    }

    /** Збирає показники студента з його історії, відкидаючи все, що не стосується квізів викладача. */
    private StudentActivity activityOf(User student, Set<Long> quizIds, Set<Long> questionIds) {
        List<Double> percents = new ArrayList<>();
        int mistakes = 0;
        int practiceSessions = 0;
        Duration quizTime = Duration.ZERO;
        Instant lastActivity = null;
        Map<Long, Boolean> lastAnswerCorrect = new LinkedHashMap<>();
        Set<Long> everWrong = new HashSet<>();

        // Історія впорядкована від найстарішої спроби, тож остання відповідь перезаписує попередні.
        for (Attempt attempt : attempts.findCompletedByUser(student.id())) {
            boolean ownQuiz = attempt.type() == AttemptType.QUIZ && quizIds.contains(attempt.quizId());
            List<SubmittedAnswer> ownAnswers = attempt.answers().stream()
                    .filter(answer -> questionIds.contains(answer.questionId()))
                    .toList();
            if (!ownQuiz && ownAnswers.isEmpty()) {
                continue;
            }
            if (ownQuiz) {
                percents.add(percent(attempt));
                mistakes += (int) ownAnswers.stream().filter(answer -> !answer.correct()).count();
                quizTime = quizTime.plus(Duration.between(attempt.startedAt(), attempt.completedAt()));
            } else {
                practiceSessions++;
            }
            for (SubmittedAnswer answer : ownAnswers) {
                lastAnswerCorrect.put(answer.questionId(), answer.correct());
                if (!answer.correct()) {
                    everWrong.add(answer.questionId());
                }
            }
            lastActivity = attempt.completedAt();
        }

        int openMistakes = (int) lastAnswerCorrect.values().stream().filter(correct -> !correct).count();
        return new StudentActivity(student.id(), student.email(), student.displayName(), percents, mistakes, openMistakes,
                everWrong.size() - openMistakes, practiceSessions, quizTime, lastActivity);
    }

    private static double percent(Attempt attempt) {
        if (attempt.maxScore() <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, attempt.score() * 100 / attempt.maxScore()));
    }
}
