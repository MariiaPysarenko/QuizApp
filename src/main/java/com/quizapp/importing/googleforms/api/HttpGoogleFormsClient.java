package com.quizapp.importing.googleforms.api;

/**
 * Запит форми до Google Forms API звичайним HTTP з OAuth-токеном.
 * Поки що заглушка — тести мають падати.
 */
public class HttpGoogleFormsClient implements GoogleFormsClient {

    public static final String DEFAULT_BASE_URL = "https://forms.googleapis.com/v1/forms/";

    private final AccessTokenProvider tokens;
    private final String baseUrl;

    public HttpGoogleFormsClient(AccessTokenProvider tokens) {
        this(tokens, DEFAULT_BASE_URL);
    }

    public HttpGoogleFormsClient(AccessTokenProvider tokens, String baseUrl) {
        this.tokens = tokens;
        this.baseUrl = baseUrl;
    }

    @Override
    public ApiForm fetch(String formId) {
        throw new UnsupportedOperationException("Ще не реалізовано");
    }
}
