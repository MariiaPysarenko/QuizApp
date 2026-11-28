package com.quizapp.web.dto;

/**
 * Тіло запиту POST /api/quizzes/import/google-forms-api.
 *
 * @param formUrl посилання на редагування Google Form або її id
 */
public record GoogleFormsApiImportRequest(String formUrl) {
}
