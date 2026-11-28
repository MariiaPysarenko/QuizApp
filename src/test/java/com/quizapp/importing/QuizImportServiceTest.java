package com.quizapp.importing;

import com.quizapp.common.ValidationException;
import com.quizapp.domain.Quiz;
import com.quizapp.domain.QuizStatus;
import com.quizapp.importing.googleforms.api.ApiForm;
import com.quizapp.importing.googleforms.api.GoogleFormsApiQuizAdapter;
import com.quizapp.persistence.memory.InMemoryQuizRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.quizapp.testsupport.ApiForms.choice;
import static com.quizapp.testsupport.ApiForms.form;
import static com.quizapp.testsupport.ApiForms.radio;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuizImportServiceTest {

    private static final long TEACHER = 10;

    private final InMemoryQuizRepository quizzes = new InMemoryQuizRepository();
    private final QuizImportService service = new QuizImportService(quizzes);

    @Test
    @DisplayName("Імпортований квіз зберігається як чернетка викладача")
    void savesImportedQuiz() {
        ImportResult result = service.importQuiz(adapter(form("Форма",
                radio("A?", "перший", "перший", "другий"),
                choice("CHECKBOX", "B?", 1, null, List.of("перший", "другий"), "перший", "другий"))), TEACHER);

        Quiz saved = result.quiz();
        assertThat(saved.id()).isNotNull();
        assertThat(saved.questions().get(0).id()).isNotNull();
        assertThat(quizzes.findById(saved.id()).orElseThrow().status()).isEqualTo(QuizStatus.DRAFT);
        assertThat(saved.creatorId()).isEqualTo(TEACHER);
        assertThat(result.importedCount()).isEqualTo(1);
        assertThat(result.skipped()).hasSize(1);
    }

    @Test
    @DisplayName("Якщо не імпортовано жодного запитання — помилка з причинами, квіз не зберігається")
    void rejectsImportWithoutQuestions() {
        assertThatThrownBy(() -> service.importQuiz(adapter(form("Форма",
                choice("CHECKBOX", "Хобі", 1, null, List.of("спорт", "музика"), "спорт", "музика"))), TEACHER))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("жодного запитання")
                .hasMessageContaining("Хобі");
        assertThat(quizzes.findById(1).isPresent()).isFalse();
    }

    private static GoogleFormsApiQuizAdapter adapter(ApiForm form) {
        return new GoogleFormsApiQuizAdapter(form);
    }
}
