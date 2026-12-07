package com.quizapp.web;

import com.quizapp.auth.Pbkdf2PasswordHasher;
import com.quizapp.common.NotFoundException;
import com.quizapp.domain.QuizStatus;
import com.quizapp.domain.Role;
import com.quizapp.importing.googleforms.api.ApiForm;
import com.quizapp.importing.googleforms.api.GoogleFormsClient;
import com.quizapp.testsupport.InMemorySession;
import com.quizapp.testsupport.TestClock;
import com.quizapp.web.dto.GoogleFormsApiImportRequest;
import com.quizapp.web.dto.ImportView;
import com.quizapp.web.dto.LoginRequest;
import com.quizapp.web.dto.RegisterRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static com.quizapp.testsupport.ApiForms.form;
import static com.quizapp.testsupport.ApiForms.radio;
import static com.quizapp.testsupport.ApiForms.textQuestion;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Імпорт через Google Forms API на рівні REST: клієнт Google підмінено, мережі немає.
 */
class GoogleFormsApiImportTest {

    private static final String INVITE_CODE = "teacher-2026";
    private static final String PASSWORD = "secret-password";
    private static final String FORM_ID = "1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms";
    private static final String EDIT_URL = "https://docs.google.com/forms/d/" + FORM_ID + "/edit";

    private final List<String> requestedIds = new ArrayList<>();
    private final GoogleFormsClient fakeGoogle = formId -> {
        requestedIds.add(formId);
        if (!formId.equals(FORM_ID)) {
            throw new NotFoundException("Форму не знайдено");
        }
        return form("Основи Java", radio("Що виконує байт-код?", "JVM", "JVM", "javac"), textQuestion("Прізвище"));
    };

    private final InMemorySession teacher = new InMemorySession();
    private final InMemorySession student = new InMemorySession();

    @Test
    @DisplayName("Викладач імпортує форму за посиланням: чернетка і звіт")
    void importsFormByUrl() {
        Router router = app(fakeGoogle);
        login(router, teacher, "teacher@example.com", Role.TEACHER);

        ApiResponse response = importForm(router, teacher, EDIT_URL);

        assertThat(response.status()).isEqualTo(201);
        ImportView view = (ImportView) response.body();
        assertThat(view.importedCount()).isEqualTo(1);
        assertThat(view.skipped()).hasSize(1);
        assertThat(view.quiz().status()).isEqualTo(QuizStatus.DRAFT);
        assertThat(requestedIds).containsExactly(FORM_ID);
    }

    @Test
    @DisplayName("Якщо API не налаштовано — 503 з поясненням")
    void notConfiguredGives503() {
        Router router = app(null);
        login(router, teacher, "teacher@example.com", Role.TEACHER);

        ApiResponse response = importForm(router, teacher, EDIT_URL);

        assertThat(response.status()).isEqualTo(503);
        assertThat(((ErrorBody) response.body()).error().contains("GOOGLE_CREDENTIALS")).isTrue();
    }

    @Test
    @DisplayName("Посилання для відповідей — 400, до Google запит не йде")
    void responderUrlGives400() {
        Router router = app(fakeGoogle);
        login(router, teacher, "teacher@example.com", Role.TEACHER);

        ApiResponse response = importForm(router, teacher, "https://docs.google.com/forms/d/e/1FAIpQLSexample/viewform");

        assertThat(response.status()).isEqualTo(400);
        assertThat(requestedIds).isEmpty();
    }

    @Test
    @DisplayName("Неіснуюча форма — 404")
    void unknownFormGives404() {
        Router router = app(fakeGoogle);
        login(router, teacher, "teacher@example.com", Role.TEACHER);

        assertThat(importForm(router, teacher, "https://docs.google.com/forms/d/AnotherForm1234567890/edit").status())
                .isEqualTo(404);
    }

    @Test
    @DisplayName("Студент не може імпортувати — 403")
    void studentCannotImport() {
        Router router = app(fakeGoogle);
        login(router, student, "student@example.com", Role.STUDENT);

        assertThat(importForm(router, student, EDIT_URL).status()).isEqualTo(403);
    }

    private static Router app(GoogleFormsClient google) {
        return QuizApp.inMemory(new Pbkdf2PasswordHasher(1_000), INVITE_CODE,
                new TestClock(Instant.parse("2026-11-28T10:00:00Z")), google).router();
    }

    private static void login(Router router, InMemorySession session, String email, Role role) {
        router.dispatch("POST", "/api/auth/register",
                BodyReader.of(new RegisterRequest(email, "Тест", PASSWORD, role, role == Role.TEACHER ? INVITE_CODE : null)), session);
        router.dispatch("POST", "/api/auth/login", BodyReader.of(new LoginRequest(email, PASSWORD)), session);
    }

    private static ApiResponse importForm(Router router, InMemorySession session, String url) {
        return router.dispatch("POST", "/api/quizzes/import/google-forms-api",
                BodyReader.of(new GoogleFormsApiImportRequest(url)), session);
    }
}
