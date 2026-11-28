package com.quizapp.testsupport;

import com.quizapp.importing.googleforms.api.ApiForm;

import java.util.Arrays;
import java.util.List;

/**
 * Побудова відповідей Google Forms API для тестів.
 */
public final class ApiForms {

    private ApiForms() {
    }

    public static ApiForm form(String title, ApiForm.Item... items) {
        return new ApiForm("form-1", new ApiForm.Info(title, "Документ форми", "Опис форми"),
                new ApiForm.Settings(new ApiForm.QuizSettings(true)), List.of(items));
    }

    /** Запитання з вибором; {@code correct = null} — без ключа відповідей. */
    public static ApiForm.Item choice(String type, String title, Integer points, String whenWrong,
                                      List<String> correct, String... options) {
        List<ApiForm.Option> opts = Arrays.stream(options).map(value -> new ApiForm.Option(value, null)).toList();
        return choiceWithOptions(type, title, points, whenWrong, correct, opts);
    }

    public static ApiForm.Item choiceWithOptions(String type, String title, Integer points, String whenWrong,
                                                 List<String> correct, List<ApiForm.Option> options) {
        ApiForm.Grading grading = correct == null ? null : new ApiForm.Grading(points,
                new ApiForm.CorrectAnswers(correct.stream().map(ApiForm.CorrectAnswer::new).toList()),
                null, whenWrong == null ? null : new ApiForm.Feedback(whenWrong));
        ApiForm.Question question = new ApiForm.Question("q-" + title, true, grading,
                new ApiForm.ChoiceQuestion(type, options), null, null, null, null, null, null);
        return new ApiForm.Item("i-" + title, title, null, new ApiForm.QuestionItem(question),
                null, null, null, null, null);
    }

    public static ApiForm.Item radio(String title, String correct, String... options) {
        return choice("RADIO", title, 1, null, List.of(correct), options);
    }

    public static ApiForm.Item textQuestion(String title) {
        ApiForm.Question question = new ApiForm.Question("q-" + title, false, null, null,
                new Object(), null, null, null, null, null);
        return new ApiForm.Item("i-" + title, title, null, new ApiForm.QuestionItem(question),
                null, null, null, null, null);
    }

    public static ApiForm.Item grid(String title) {
        return new ApiForm.Item("i-" + title, title, null, null, new Object(), null, null, null, null);
    }

    public static ApiForm.Item pageBreak(String title) {
        return new ApiForm.Item("i-" + title, title, null, null, null, new Object(), null, null, null);
    }

    public static ApiForm.Item textBlock(String title) {
        return new ApiForm.Item("i-" + title, title, null, null, null, null, new Object(), null, null);
    }

    public static ApiForm.Item image(String title) {
        return new ApiForm.Item("i-" + title, title, null, null, null, null, null, new Object(), null);
    }
}
