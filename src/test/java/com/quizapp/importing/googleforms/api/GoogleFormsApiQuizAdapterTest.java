package com.quizapp.importing.googleforms.api;

import com.quizapp.domain.AnswerOption;
import com.quizapp.domain.Question;
import com.quizapp.domain.Quiz;
import com.quizapp.domain.QuizStatus;
import com.quizapp.importing.ImportResult;
import com.quizapp.importing.SkippedItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.quizapp.testsupport.ApiForms.choice;
import static com.quizapp.testsupport.ApiForms.choiceWithOptions;
import static com.quizapp.testsupport.ApiForms.form;
import static com.quizapp.testsupport.ApiForms.grid;
import static com.quizapp.testsupport.ApiForms.image;
import static com.quizapp.testsupport.ApiForms.pageBreak;
import static com.quizapp.testsupport.ApiForms.radio;
import static com.quizapp.testsupport.ApiForms.textBlock;
import static com.quizapp.testsupport.ApiForms.textQuestion;
import static org.assertj.core.api.Assertions.assertThat;

class GoogleFormsApiQuizAdapterTest {

    private static final long TEACHER = 10;

    private static ImportResult adapt(ApiForm form) {
        return new GoogleFormsApiQuizAdapter(form).toQuiz(TEACHER);
    }

    @Test
    @DisplayName("Запитання RADIO переносяться в квіз-чернетку викладача з правильною відповіддю")
    void importsRadioQuestions() {
        ImportResult result = adapt(form("Основи Java",
                radio("Що виконує байт-код?", "JVM", "javac", "JVM")));

        Quiz quiz = result.quiz();
        assertThat(quiz.title()).isEqualTo("Основи Java");
        assertThat(quiz.description()).isEqualTo("Опис форми");
        assertThat(quiz.status()).isEqualTo(QuizStatus.DRAFT);
        assertThat(quiz.creatorId()).isEqualTo(TEACHER);
        assertThat(quiz.questions().get(0).options())
                .extracting(AnswerOption::text)
                .containsExactly("javac", "JVM");
        assertThat(quiz.questions().get(0).options())
                .filteredOn(AnswerOption::correct)
                .extracting(AnswerOption::text)
                .containsExactly("JVM");
        assertThat(result.skipped()).isEmpty();
    }

    @Test
    @DisplayName("Випадний список (DROP_DOWN) теж імпортується")
    void importsDropDown() {
        ImportResult result = adapt(form("Квіз",
                choice("DROP_DOWN", "Столиця України?", 1, null, List.of("Київ"), "Київ", "Львів")));

        assertThat(result.importedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Бали та пояснення до неправильної відповіді переносяться")
    void importsPointsAndFeedback() {
        Question question = adapt(form("Квіз",
                choice("RADIO", "2 + 2 = ?", 3, "Перевірте додавання", List.of("4"), "4", "5")))
                .quiz().questions().get(0);

        assertThat(question.points()).isEqualTo(3);
        assertThat(question.explanation()).isEqualTo("Перевірте додавання");
    }

    @Test
    @DisplayName("Прапорці (CHECKBOX) пропускаються з причиною")
    void skipsCheckbox() {
        ImportResult result = adapt(form("Квіз",
                radio("A?", "так", "так", "ні"),
                choice("CHECKBOX", "Парні числа", 1, null, List.of("2", "4"), "2", "3", "4")));

        assertThat(result.skipped()).hasSize(1);
        SkippedItem skipped = result.skipped().get(0);
        assertThat(skipped.position()).isEqualTo(2);
        assertThat(skipped.reason()).contains("CHECKBOX");
    }

    @Test
    @DisplayName("Текстові запитання та сітки пропускаються")
    void skipsTextQuestionsAndGrids() {
        ImportResult result = adapt(form("Квіз",
                radio("A?", "так", "так", "ні"),
                textQuestion("Ваше ім'я"),
                grid("Оцініть теми")));

        assertThat(result.skipped())
                .extracting(SkippedItem::reason)
                .containsExactly("непідтримуваний тип запитання: TEXT", "непідтримуваний тип запитання: GRID");
    }

    @Test
    @DisplayName("Розриви сторінок, текстові блоки й зображення ігноруються без звіту")
    void ignoresLayoutItems() {
        ImportResult result = adapt(form("Квіз",
                textBlock("Частина 1"),
                radio("A?", "так", "так", "ні"),
                pageBreak("Сторінка 2"),
                image("Схема")));

        assertThat(result.importedCount()).isEqualTo(1);
        assertThat(result.skipped()).isEmpty();
    }

    @Test
    @DisplayName("Запитання без ключа відповідей пропускається")
    void skipsQuestionWithoutAnswerKey() {
        ImportResult result = adapt(form("Квіз",
                radio("A?", "так", "так", "ні"),
                choice("RADIO", "B?", 1, null, null, "так", "ні")));

        assertThat(result.skipped().get(0).reason()).contains("правильну відповідь");
    }

    @Test
    @DisplayName("Правильна відповідь, якої немає серед варіантів, — запитання пропускається")
    void skipsWhenCorrectValueIsNotAnOption() {
        ImportResult result = adapt(form("Квіз",
                radio("A?", "так", "так", "ні"),
                radio("B?", "може", "так", "ні")));

        assertThat(result.skipped()).hasSize(1);
    }

    @Test
    @DisplayName("Варіант «Інше» не переноситься")
    void dropsOtherOption() {
        ImportResult result = adapt(form("Квіз",
                choiceWithOptions("RADIO", "Мова?", 1, null, List.of("Java"), List.of(
                        new ApiForm.Option("Java", null),
                        new ApiForm.Option("Python", false),
                        new ApiForm.Option(null, true)))));

        assertThat(result.quiz().questions().get(0).options())
                .extracting(AnswerOption::text)
                .containsExactly("Java", "Python");
    }

    @Test
    @DisplayName("Без назви форми береться назва документа")
    void fallsBackToDocumentTitle() {
        ApiForm untitled = new ApiForm("f", new ApiForm.Info(null, "Документ", null), null,
                List.of(radio("A?", "так", "так", "ні")));

        assertThat(adapt(untitled).quiz().title()).isEqualTo("Документ");
    }

    @Test
    @DisplayName("Запитання без тексту пропускається")
    void skipsQuestionWithBlankTitle() {
        ImportResult result = adapt(form("Квіз",
                radio("A?", "так", "так", "ні"),
                radio("   ", "так", "так", "ні")));

        assertThat(result.skipped().get(0).reason()).contains("порожній текст");
    }

    @Test
    @DisplayName("Запитання з одним варіантом пропускається")
    void skipsQuestionWithOneOption() {
        ImportResult result = adapt(form("Квіз",
                radio("A?", "так", "так", "ні"),
                choice("RADIO", "B?", 1, null, List.of("так"), "так")));

        assertThat(result.skipped().get(0).reason()).contains("менше двох");
    }

    @Test
    @DisplayName("Запитання з кількома правильними відповідями пропускається")
    void skipsQuestionWithSeveralCorrectAnswers() {
        ImportResult result = adapt(form("Квіз",
                radio("A?", "так", "так", "ні"),
                choice("RADIO", "B?", 1, null, List.of("так", "ні"), "так", "ні")));

        assertThat(result.skipped().get(0).reason()).contains("кілька правильних");
    }

    @Test
    @DisplayName("Якщо бали не задані або 0, запитання коштує 1 бал")
    void defaultsPointsToOne() {
        Quiz quiz = adapt(form("Квіз",
                choice("RADIO", "A?", null, null, List.of("так"), "так", "ні"),
                choice("RADIO", "B?", 0, null, List.of("так"), "так", "ні"))).quiz();

        assertThat(quiz.questions())
                .extracting(Question::points)
                .containsExactly(1, 1);
    }

    @Test
    @DisplayName("Форма без назви отримує назву за замовчуванням")
    void usesDefaultTitleForUntitledForm() {
        ApiForm untitled = new ApiForm("f", new ApiForm.Info("  ", null, null), null,
                List.of(radio("A?", "так", "так", "ні")));

        assertThat(adapt(untitled).quiz().title()).isEqualTo("Квіз з Google Forms");
    }

    @Test
    @DisplayName("Якщо жодне запитання не підходить — квізу немає, але є звіт")
    void noQuizWhenNothingImported() {
        ImportResult result = adapt(form("Опитування",
                textQuestion("Ваше ім'я"),
                choice("CHECKBOX", "Хобі", 1, null, List.of("спорт", "музика"), "спорт", "музика")));

        assertThat(result.hasQuiz()).isFalse();
        assertThat(result.importedCount()).isEqualTo(0);
        assertThat(result.skipped()).hasSize(2);
    }
}
