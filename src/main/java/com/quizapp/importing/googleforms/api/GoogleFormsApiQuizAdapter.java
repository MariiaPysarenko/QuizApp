package com.quizapp.importing.googleforms.api;

import com.quizapp.importing.ImportResult;
import com.quizapp.importing.QuizImport;

/**
 * Патерн Adapter: пристосовує відповідь Google Forms API ({@link ApiForm}) до {@link QuizImport}.
 * Поки що заглушка — тести мають падати.
 */
public class GoogleFormsApiQuizAdapter implements QuizImport {

    private final ApiForm form;

    public GoogleFormsApiQuizAdapter(ApiForm form) {
        this.form = form;
    }

    @Override
    public ImportResult toQuiz(long creatorId) {
        throw new UnsupportedOperationException("Ще не реалізовано");
    }
}
