package com.quizapp.web;

import com.quizapp.auth.Pbkdf2PasswordHasher;
import com.quizapp.domain.Role;
import com.quizapp.testsupport.InMemorySession;
import com.quizapp.testsupport.TestClock;
import com.quizapp.web.dto.CreateQuizRequest;
import com.quizapp.web.dto.CreateQuizRequest.OptionRequest;
import com.quizapp.web.dto.CreateQuizRequest.QuestionRequest;
import com.quizapp.web.dto.LoginRequest;
import com.quizapp.web.dto.QuizView;
import com.quizapp.web.dto.RegisterRequest;
import com.quizapp.web.dto.StartAttemptView;
import com.quizapp.web.dto.StudentReportView;
import com.quizapp.web.dto.SubmitAnswersRequest;
import com.quizapp.web.dto.SubmitAnswersRequest.AnswerRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Рейтинг студентів і зона ризику через API: GET /api/teacher/students.
 */
class TeacherStudentsApiTest {

    private static final String INVITE_CODE = "teacher-2026";
    private static final String PASSWORD = "secret-password";

    private final TestClock clock = new TestClock(Instant.parse("2026-12-01T10:00:00Z"));
    private final Router router = QuizApp.inMemory(new Pbkdf2PasswordHasher(1_000), INVITE_CODE, clock).router();
    private final InMemorySession teacher = new InMemorySession();
    private final InMemorySession student = new InMemorySession();

    @Test
    @DisplayName("Викладач бачить студента з результатом, помилками й часом; через 10 днів — у зоні ризику")
    void teacherSeesRanking() {
        login(teacher, "teacher@example.com", Role.TEACHER);
        QuizView quiz = (QuizView) call(teacher, "POST", "/api/quizzes", sampleQuiz()).body();
        call(teacher, "POST", "/api/quizzes/" + quiz.id() + "/publish", null);

        login(student, "maria@example.com", Role.STUDENT);
        StartAttemptView started = (StartAttemptView) call(student, "POST",
                "/api/quizzes/" + quiz.id() + "/attempts", null).body();
        clock.advance(Duration.ofMinutes(4));
        QuizView.QuestionView first = started.quiz().questions().get(0);
        call(student, "POST", "/api/attempts/" + started.attemptId() + "/submit",
                new SubmitAnswersRequest(List.of(new AnswerRequest(first.id(), first.options().get(1).id()))));

        ApiResponse response = call(teacher, "GET", "/api/teacher/students", null);

        assertThat(response.status()).isEqualTo(200);
        @SuppressWarnings("unchecked")
        List<StudentReportView> ranking = (List<StudentReportView>) response.body();
        assertThat(ranking).hasSize(1);
        StudentReportView row = ranking.get(0);
        assertThat(row.rank()).isEqualTo(1);
        assertThat(row.email()).isEqualTo("maria@example.com");
        assertThat(row.name()).isEqualTo("Тест");
        assertThat(row.attempts()).isEqualTo(1);
        assertThat(row.averagePercent()).isEqualTo(66.7);
        assertThat(row.recentPercents()).containsExactly(66.7);
        assertThat(row.mistakes()).isEqualTo(1);
        assertThat(row.openMistakes()).isEqualTo(1);
        assertThat(row.quizTimeSeconds()).isEqualTo(240L);
        assertThat(row.risks()).isEmpty();

        clock.advance(Duration.ofDays(10));
        @SuppressWarnings("unchecked")
        List<StudentReportView> later = (List<StudentReportView>) call(teacher, "GET", "/api/teacher/students", null).body();
        assertThat(later.get(0).risks()).extracting(flag -> flag.code()).containsExactly("INACTIVE");
    }

    @Test
    @DisplayName("Студенту рейтинг недоступний — 403, без входу — 401")
    void onlyTeacher() {
        login(student, "maria@example.com", Role.STUDENT);

        assertThat(call(student, "GET", "/api/teacher/students", null).status()).isEqualTo(403);
        assertThat(call(new InMemorySession(), "GET", "/api/teacher/students", null).status()).isEqualTo(401);
    }

    private ApiResponse call(InMemorySession session, String method, String path, Object body) {
        return router.dispatch(method, path, BodyReader.of(body), session);
    }

    private void login(InMemorySession session, String email, Role role) {
        call(session, "POST", "/api/auth/register",
                new RegisterRequest(email, "Тест", PASSWORD, role, role == Role.TEACHER ? INVITE_CODE : null));
        call(session, "POST", "/api/auth/login", new LoginRequest(email, PASSWORD));
    }

    /** Запитання на 2 бали (правильний — другий варіант) і на 1 бал (правильний — перший). */
    private static CreateQuizRequest sampleQuiz() {
        return new CreateQuizRequest("Основи Java", "ООП", null, 600, List.of(
                new QuestionRequest("Який модифікатор робить поле видимим лише в класі?", 2, null, List.of(
                        new OptionRequest("public", false), new OptionRequest("private", true))),
                new QuestionRequest("Що виконує байт-код?", 1, null, List.of(
                        new OptionRequest("JVM", true), new OptionRequest("javac", false)))));
    }
}
