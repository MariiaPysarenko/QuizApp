package com.quizapp.importing.googleforms.api;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Відповідь Google Forms API на {@code GET /v1/forms/{formId}} — лише поля, потрібні для імпорту.
 * Назви полів збігаються з JSON API, решта полів ігнорується.
 * Поля типу {@code Object} важливі лише тим, що вони присутні (наприклад, {@code pageBreakItem: {}}).
 */
public record ApiForm(String formId, Info info, Settings settings, List<Item> items) {

    public record Info(String title, String documentTitle, String description) {
    }

    public record Settings(QuizSettings quizSettings) {
    }

    public record QuizSettings(@JsonProperty("isQuiz") Boolean isQuiz) {
    }

    public record Item(String itemId,
                       String title,
                       String description,
                       QuestionItem questionItem,
                       Object questionGroupItem,
                       Object pageBreakItem,
                       Object textItem,
                       Object imageItem,
                       Object videoItem) {
    }

    public record QuestionItem(Question question) {
    }

    public record Question(String questionId,
                           Boolean required,
                           Grading grading,
                           ChoiceQuestion choiceQuestion,
                           Object textQuestion,
                           Object scaleQuestion,
                           Object dateQuestion,
                           Object timeQuestion,
                           Object fileUploadQuestion,
                           Object ratingQuestion) {
    }

    /** @param type RADIO, CHECKBOX або DROP_DOWN */
    public record ChoiceQuestion(String type, List<Option> options) {
    }

    /** @param isOther варіант «Інше» з полем для власної відповіді */
    public record Option(String value, @JsonProperty("isOther") Boolean isOther) {
    }

    public record Grading(Integer pointValue, CorrectAnswers correctAnswers, Feedback whenRight, Feedback whenWrong) {
    }

    public record CorrectAnswers(List<CorrectAnswer> answers) {
    }

    public record CorrectAnswer(String value) {
    }

    public record Feedback(String text) {
    }
}
