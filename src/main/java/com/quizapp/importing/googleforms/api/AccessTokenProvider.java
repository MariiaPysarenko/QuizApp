package com.quizapp.importing.googleforms.api;

/**
 * Джерело OAuth-токена доступу до Google API.
 */
@FunctionalInterface
public interface AccessTokenProvider {

    String accessToken();
}
