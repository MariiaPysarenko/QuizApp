package com.quizapp.importing.googleforms.api;

import com.quizapp.importing.ImportResult;
import com.quizapp.importing.QuizImport;
import com.quizapp.importing.SkippedItem;
import com.quizapp.quiz.QuizBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Патерн Adapter (структурний): пристосовує відповідь Google Forms API ({@link ApiForm})
 * до інтерфейсу {@link QuizImport}, з яким працює система.
 * <p>
 * Квіз збирається через {@link QuizBuilder}, тому діють ті самі правила, що й при ручному створенні.
 * Запитання, які неможливо перенести без втрат, не зупиняють імпорт, а потрапляють у звіт.
 */
public class GoogleFormsApiQuizAdapter implements QuizImport {

    static final String DEFAULT_TITLE = "Квіз з Google Forms";

    /** Типи з одним правильним варіантом — їх можна перенести без втрат. */
    private static final Set<String> SUPPORTED_CHOICE_TYPES = Set.of("RADIO", "DROP_DOWN");

    private static final int MIN_OPTIONS = 2;

    private final ApiForm form;

    public GoogleFormsApiQuizAdapter(ApiForm form) {
        this.form = form;
    }

    @Override
    public ImportResult toQuiz(long creatorId) {
        ApiForm.Info info = form.info();
        String title = info == null ? null : firstNonBlank(info.title(), info.documentTitle());
        QuizBuilder builder = new QuizBuilder()
                .creatorId(creatorId)
                .title(isBlank(title) ? DEFAULT_TITLE : title)
                .description(info == null ? null : info.description());

        List<SkippedItem> skipped = new ArrayList<>();
        int imported = 0;
        List<ApiForm.Item> items = form.items() == null ? List.of() : form.items();
        for (int i = 0; i < items.size(); i++) {
            ApiForm.Item item = items.get(i);
            if (isLayout(item)) {
                continue;
            }
            ApiForm.Question question = item.questionItem() == null ? null : item.questionItem().question();
            String reason = whyNotSupported(item, question);
            if (reason != null) {
                skipped.add(new SkippedItem(i + 1, item.title(), reason));
                continue;
            }
            addQuestion(builder, item.title(), question);
            imported++;
        }
        return new ImportResult(imported > 0 ? builder.build() : null, skipped);
    }

    /** Розриви сторінок, текстові блоки, зображення, відео — не запитання, ігноруються мовчки. */
    private static boolean isLayout(ApiForm.Item item) {
        return item.questionGroupItem() == null
                && (item.questionItem() == null || item.questionItem().question() == null);
    }

    /** Причина, чому запитання не можна імпортувати, або {@code null}, якщо можна. */
    private static String whyNotSupported(ApiForm.Item item, ApiForm.Question question) {
        if (question == null) {
            return unsupported("GRID");
        }
        if (question.choiceQuestion() == null) {
            return unsupported(kindOf(question));
        }
        String type = question.choiceQuestion().type();
        if (!SUPPORTED_CHOICE_TYPES.contains(type)) {
            return unsupported(type == null ? "UNKNOWN" : type);
        }
        if (isBlank(item.title())) {
            return "порожній текст запитання";
        }
        List<ApiForm.Option> options = options(question);
        if (options.size() < MIN_OPTIONS) {
            return "менше двох варіантів відповіді";
        }
        Set<String> correct = correctValues(question.grading());
        long correctCount = options.stream().filter(option -> correct.contains(option.value())).count();
        if (correctCount == 0) {
            return "не позначено правильну відповідь (форма не в режимі «Тест»?)";
        }
        if (correctCount > 1) {
            return "кілька правильних відповідей";
        }
        return null;
    }

    private static void addQuestion(QuizBuilder builder, String title, ApiForm.Question question) {
        Set<String> correct = correctValues(question.grading());
        builder.question(title);
        for (ApiForm.Option option : options(question)) {
            builder.option(option.value(), correct.contains(option.value()));
        }
        ApiForm.Grading grading = question.grading();
        if (grading != null && grading.pointValue() != null && grading.pointValue() > 0) {
            builder.points(grading.pointValue());
        }
        if (grading != null && grading.whenWrong() != null && !isBlank(grading.whenWrong().text())) {
            builder.explanation(grading.whenWrong().text());
        }
    }

    /** Варіанти без «Інше» — для нього немає фіксованої правильної відповіді. */
    private static List<ApiForm.Option> options(ApiForm.Question question) {
        List<ApiForm.Option> options = question.choiceQuestion().options();
        return options == null ? List.of() : options.stream()
                                             .filter(option -> !Boolean.TRUE.equals(option.isOther()))
                                             .toList();
    }

    private static Set<String> correctValues(ApiForm.Grading grading) {
        if (grading == null || grading.correctAnswers() == null || grading.correctAnswers().answers() == null) {
            return Set.of();
        }
        return grading.correctAnswers().answers().stream()
                .map(ApiForm.CorrectAnswer::value)
                .collect(Collectors.toSet());
    }

    private static String kindOf(ApiForm.Question question) {
        if (question.textQuestion() != null) {
            return "TEXT";
        }
        if (question.scaleQuestion() != null) {
            return "SCALE";
        }
        if (question.dateQuestion() != null) {
            return "DATE";
        }
        if (question.timeQuestion() != null) {
            return "TIME";
        }
        if (question.fileUploadQuestion() != null) {
            return "FILE_UPLOAD";
        }
        if (question.ratingQuestion() != null) {
            return "RATING";
        }
        return "UNKNOWN";
    }

    private static String unsupported(String type) {
        return "непідтримуваний тип запитання: " + type;
    }

    private static String firstNonBlank(String first, String second) {
        return isBlank(first) ? second : first;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
