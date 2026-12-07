package com.quizapp.analytics;

import com.quizapp.domain.Attempt;
import com.quizapp.domain.Question;
import com.quizapp.domain.Quiz;
import com.quizapp.domain.Role;
import com.quizapp.domain.SubmittedAnswer;
import com.quizapp.domain.User;
import com.quizapp.persistence.memory.InMemoryAttemptRepository;
import com.quizapp.persistence.memory.InMemoryQuizRepository;
import com.quizapp.persistence.memory.InMemoryUserRepository;
import com.quizapp.quiz.QuizBuilder;
import com.quizapp.testsupport.TestClock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnalyticsServiceTest {

    private static final Instant T0 = Instant.parse("2026-12-01T09:00:00Z");

    private final InMemoryQuizRepository quizzes = new InMemoryQuizRepository();
    private final InMemoryAttemptRepository attempts = new InMemoryAttemptRepository();
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final TestClock clock = new TestClock(T0);
    private final AnalyticsService analytics =
            new AnalyticsService(quizzes, attempts, users, RiskRules.defaults(), clock);

    private final User teacher = user("teacher@example.com", Role.TEACHER);
    private final User otherTeacher = user("other-teacher@example.com", Role.TEACHER);

    @Test
    @DisplayName("У рейтингу лише студенти, які проходили квізи цього викладача, від кращого середнього")
    void ranksOnlyStudentsOfTeacher() {
        Quiz quiz = quiz(teacher);
        Quiz foreignQuiz = quiz(otherTeacher);
        User weak = user("weak@example.com", Role.STUDENT);
        User strong = user("strong@example.com", Role.STUDENT);
        User foreign = user("foreign@example.com", Role.STUDENT);
        complete(weak, quiz, 1, 3, Duration.ofMinutes(5), List.of());
        complete(strong, quiz, 3, 3, Duration.ofMinutes(5), List.of());
        complete(foreign, foreignQuiz, 3, 3, Duration.ofMinutes(5), List.of());

        List<StudentReport> ranking = analytics.studentRanking(teacher.id());

        assertThat(ranking).extracting(report -> report.activity().email())
                .containsExactly("strong@example.com", "weak@example.com");
        assertThat(ranking).extracting(StudentReport::rank).containsExactly(1, 2);
        assertThat(ranking).extracting(report -> report.activity().name()).containsExactly("strong", "weak");
    }

    @Test
    @DisplayName("Показники студента: спроби, середній і кращий результат, помилки, час на квізи")
    void computesActivity() {
        Quiz quiz = quiz(teacher);
        Question q1 = quiz.questions().get(0);
        Question q2 = quiz.questions().get(1);
        User student = users.save(new User(null, "student@example.com", "Марія Писаренко", "hash", Role.STUDENT, T0));
        complete(student, quiz, 0, 3, Duration.ofMinutes(5), List.of(wrong(q1), skipped(q2)));
        complete(student, quiz, 2, 3, Duration.ofMinutes(3), List.of(correct(q1), wrong(q2)));

        StudentActivity activity = analytics.studentRanking(teacher.id()).get(0).activity();

        assertThat(activity.name()).isEqualTo("Марія Писаренко");
        assertThat(activity.attempts()).isEqualTo(2);
        assertThat(activity.quizPercents()).containsExactly(0.0, 200.0 / 3);
        assertThat(activity.bestPercent()).isEqualTo(200.0 / 3);
        assertThat(activity.mistakes()).isEqualTo(3);
        assertThat(activity.quizTime()).isEqualTo(Duration.ofMinutes(8));
    }

    @Test
    @DisplayName("Виправлені й невиправлені помилки враховують практику, але лише запитання цього викладача")
    void countsFixedAndOpenMistakes() {
        Quiz quiz = quiz(teacher);
        Quiz foreignQuiz = quiz(otherTeacher);
        Question q1 = quiz.questions().get(0);
        Question q2 = quiz.questions().get(1);
        User student = user("student@example.com", Role.STUDENT);
        complete(student, quiz, 0, 3, Duration.ofMinutes(5), List.of(wrong(q1), wrong(q2)));
        complete(student, foreignQuiz, 0, 3, Duration.ofMinutes(5),
                List.of(wrong(foreignQuiz.questions().get(0)), wrong(foreignQuiz.questions().get(1))));
        clock.advance(Duration.ofHours(2));
        attempts.save(Attempt.completedPractice(student.id(), 2, 2, List.of(correct(q1)), clock.instant()));

        StudentActivity activity = analytics.studentRanking(teacher.id()).get(0).activity();

        assertThat(activity.openMistakes()).isEqualTo(1);
        assertThat(activity.fixedMistakes()).isEqualTo(1);
        assertThat(activity.practiceSessions()).isEqualTo(1);
        assertThat(activity.lastActivity()).isEqualTo(clock.instant());
    }

    @Test
    @DisplayName("Однаковий середній — вище той, хто пройшов більше спроб")
    void tieBrokenByAttempts() {
        Quiz quiz = quiz(teacher);
        User once = user("once@example.com", Role.STUDENT);
        User twice = user("twice@example.com", Role.STUDENT);
        complete(once, quiz, 3, 3, Duration.ofMinutes(1), List.of());
        complete(twice, quiz, 3, 3, Duration.ofMinutes(1), List.of());
        complete(twice, quiz, 3, 3, Duration.ofMinutes(1), List.of());

        assertThat(analytics.studentRanking(teacher.id())).extracting(report -> report.activity().email())
                .containsExactly("twice@example.com", "once@example.com");
    }

    @Test
    @DisplayName("Зона ризику обчислюється правилами на поточний момент")
    void flagsStudentsAtRisk() {
        Quiz quiz = quiz(teacher);
        User student = user("student@example.com", Role.STUDENT);
        complete(student, quiz, 3, 3, Duration.ofMinutes(1), List.of());

        assertThat(analytics.studentRanking(teacher.id()).get(0).atRisk()).isFalse();

        clock.advance(Duration.ofDays(10));
        StudentReport report = analytics.studentRanking(teacher.id()).get(0);

        assertThat(report.atRisk()).isTrue();
        assertThat(report.risks()).extracting(RiskFlag::code).containsExactly("INACTIVE");
    }

    @Test
    @DisplayName("Викладач без квізів або без спроб — порожній рейтинг")
    void emptyRanking() {
        assertThat(analytics.studentRanking(teacher.id())).isEmpty();
        quiz(teacher);
        assertThat(analytics.studentRanking(teacher.id())).isEmpty();
    }

    // ---------- helpers ----------

    private User user(String email, Role role) {
        return users.save(new User(null, email, null, "hash", role, T0));
    }

    /** Квіз із двома запитаннями: на 2 бали і на 1 бал. */
    private Quiz quiz(User author) {
        return quizzes.save(new QuizBuilder()
                .creatorId(author.id())
                .title("Квіз " + author.email())
                .question("Перше запитання").wrong("A").correct("B").points(2)
                .question("Друге запитання").correct("C").wrong("D")
                .build());
    }

    /** Завершена спроба, що тривала {@code duration} і закінчилася на поточному часі годинника. */
    private void complete(User student, Quiz quiz, double score, double maxScore, Duration duration,
                          List<SubmittedAnswer> answers) {
        clock.advance(duration);
        Attempt started = attempts.save(Attempt.startQuiz(student.id(), quiz.id(), clock.instant().minus(duration)));
        attempts.save(started.complete(score, maxScore, new ArrayList<>(answers), clock.instant()));
    }

    private static SubmittedAnswer correct(Question question) {
        return new SubmittedAnswer(question.id(), question.options().stream()
                .filter(option -> option.correct()).findFirst().orElseThrow().id(), true);
    }

    private static SubmittedAnswer wrong(Question question) {
        return new SubmittedAnswer(question.id(), question.options().stream()
                .filter(option -> !option.correct()).findFirst().orElseThrow().id(), false);
    }

    private static SubmittedAnswer skipped(Question question) {
        return new SubmittedAnswer(question.id(), null, false);
    }
}
