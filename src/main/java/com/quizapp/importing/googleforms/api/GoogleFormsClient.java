package com.quizapp.importing.googleforms.api;

/**
 * Отримання форми з Google. Інтерфейс відокремлює мережу й авторизацію від логіки імпорту:
 * у тестах підставляється реалізація без інтернету.
 */
public interface GoogleFormsClient {

    /**
     * @throws com.quizapp.common.NotFoundException          форму не знайдено
     * @throws com.quizapp.common.AccessDeniedException      немає доступу до форми
     * @throws com.quizapp.common.ServiceUnavailableException Google недоступний або не налаштований
     */
    ApiForm fetch(String formId);
}
