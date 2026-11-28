package com.quizapp.importing.googleforms.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizapp.common.AccessDeniedException;
import com.quizapp.common.NotFoundException;
import com.quizapp.common.ServiceUnavailableException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Запит форми до Google Forms API звичайним HTTP (java.net.http) з OAuth-токеном.
 */
public class HttpGoogleFormsClient implements GoogleFormsClient {

    public static final String DEFAULT_BASE_URL = "https://forms.googleapis.com/v1/forms/";

    private final AccessTokenProvider tokens;
    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper mapper = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public HttpGoogleFormsClient(AccessTokenProvider tokens) {
        this(tokens, DEFAULT_BASE_URL);
    }

    /** @param baseUrl адреса API; у тестах — локальний сервер */
    public HttpGoogleFormsClient(AccessTokenProvider tokens, String baseUrl) {
        this.tokens = tokens;
        this.baseUrl = baseUrl;
    }

    @Override
    public ApiForm fetch(String formId) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + URLEncoder.encode(formId, StandardCharsets.UTF_8)))
                .header("Authorization", "Bearer " + tokens.accessToken())
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        HttpResponse<String> response = send(request);
        return switch (response.statusCode()) {
            case 200 -> parse(response.body());
            case 404 -> throw new NotFoundException("Форму не знайдено. Перевірте посилання");
            case 401, 403 -> throw new AccessDeniedException(
                    "Немає доступу до форми: вона має належати Google-акаунту, через який виконано вхід, або бути йому надана");
            default -> throw new ServiceUnavailableException(
                    "Google Forms API повернув помилку " + response.statusCode());
        };
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ServiceUnavailableException("Не вдалося зв'язатися з Google Forms API");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnavailableException("Запит до Google Forms API перервано");
        }
    }

    private ApiForm parse(String body) {
        try {
            return mapper.readValue(body, ApiForm.class);
        } catch (JsonProcessingException e) {
            throw new ServiceUnavailableException("Не вдалося розібрати відповідь Google Forms API");
        }
    }
}
