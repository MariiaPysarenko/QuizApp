package com.quizapp.importing.googleforms.api;

import com.quizapp.common.ValidationException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Отримує id форми з посилання на її редагування або з самого id.
 */
public final class FormIds {

    private static final Pattern EDIT_URL = Pattern.compile("/forms/d/([A-Za-z0-9_-]{10,})");
    private static final Pattern BARE_ID = Pattern.compile("[A-Za-z0-9_-]{10,}");

    private FormIds() {
    }

    public static String parse(String urlOrId) {
        if (urlOrId == null || urlOrId.isBlank()) {
            throw new ValidationException("Вкажіть посилання на Google Form");
        }
        String input = urlOrId.strip();
        if (input.contains("/forms/d/e/")) {
            throw new ValidationException("Це посилання для відповідей. Потрібне посилання на редагування форми: "
                    + "https://docs.google.com/forms/d/<id>/edit");
        }
        Matcher url = EDIT_URL.matcher(input);
        if (url.find()) {
            return url.group(1);
        }
        if (BARE_ID.matcher(input).matches()) {
            return input;
        }
        throw new ValidationException("Не вдалося знайти id форми в посиланні");
    }
}
