package com.quizapp.importing.googleforms.api;

import com.quizapp.common.AccessDeniedException;
import com.quizapp.common.NotFoundException;
import com.quizapp.common.ServiceUnavailableException;
import com.quizapp.importing.ImportResult;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * HTTP-клієнт проти локального сервера, який відповідає як Google Forms API.
 */
class HttpGoogleFormsClientTest {

    private static final String TOKEN = "test-token";

    /** Запускає сервер, виконує дію з клієнтом і зупиняє сервер. */
    private static <T> T withServer(java.util.function.Function<HttpGoogleFormsClient, T> action) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/forms/", exchange -> {
            String id = exchange.getRequestURI().getPath().substring("/v1/forms/".length());
            boolean authorized = ("Bearer " + TOKEN).equals(exchange.getRequestHeaders().getFirst("Authorization"));
            int status;
            byte[] body = new byte[0];
            if (!authorized) {
                status = 401;
            } else if (id.equals("known")) {
                status = 200;
                body = sampleResponse();
            } else if (id.equals("forbidden")) {
                status = 403;
            } else if (id.equals("broken")) {
                status = 500;
            } else {
                status = 404;
            }
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/forms/";
            return action.apply(new HttpGoogleFormsClient(() -> TOKEN, baseUrl));
        } finally {
            server.stop(0);
        }
    }

    private static byte[] sampleResponse() throws IOException {
        try (InputStream in = HttpGoogleFormsClientTest.class.getResourceAsStream("/googleforms/form-response.json")) {
            return in.readAllBytes();
        }
    }

    @Test
    @DisplayName("Відповідь API розбирається в ApiForm з усіма потрібними полями")
    void parsesFormResponse() throws IOException {
        ApiForm form = withServer(client -> client.fetch("known"));

        assertThat(form.formId()).isEqualTo("1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms");
        assertThat(form.info().title()).isEqualTo("Основи Java");
        assertThat(form.settings().quizSettings().isQuiz()).isTrue();
        assertThat(form.items()).hasSize(6);
        ApiForm.Question question = form.items().get(1).questionItem().question();
        assertThat(question.choiceQuestion().type()).isEqualTo("RADIO");
        assertThat(question.grading().pointValue()).isEqualTo(2);
        assertThat(question.grading().correctAnswers().answers().get(0).value()).isEqualTo("private");
        assertThat(question.grading().whenWrong().text()).isEqualTo("Перегляньте тему інкапсуляції");
        assertThat(form.items().get(3).questionItem().question().choiceQuestion().options().get(3).isOther()).isTrue();
        assertThat(form.items().get(4).questionItem().question().textQuestion()).isNotNull();
        assertThat(form.items().get(5).pageBreakItem()).isNotNull();
    }

    @Test
    @DisplayName("Справжня відповідь API імпортується: 2 запитання, 2 пропущено, оформлення ігнорується")
    void importsSampleResponse() throws IOException {
        ApiForm form = withServer(client -> client.fetch("known"));

        ImportResult result = new GoogleFormsApiQuizAdapter(form).toQuiz(1);

        assertThat(result.importedCount()).isEqualTo(2);
        assertThat(result.skipped()).hasSize(2);
        assertThat(result.quiz().questions().get(0).points()).isEqualTo(2);
    }

    @Test
    @DisplayName("Неіснуюча форма — NotFoundException")
    void missingFormGivesNotFound() {
        assertThatThrownBy(() -> withServer(client -> client.fetch("missing")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Немає доступу до форми — AccessDeniedException")
    void forbiddenFormGivesAccessDenied() {
        assertThatThrownBy(() -> withServer(client -> client.fetch("forbidden")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Помилка Google — ServiceUnavailableException")
    void serverErrorGivesServiceUnavailable() {
        assertThatThrownBy(() -> withServer(client -> client.fetch("broken")))
                .isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    @DisplayName("Google недоступний — ServiceUnavailableException")
    void unreachableServerGivesServiceUnavailable() {
        HttpGoogleFormsClient client = new HttpGoogleFormsClient(() -> TOKEN, "http://127.0.0.1:1/v1/forms/");

        assertThatThrownBy(() -> client.fetch("known"))
                .isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    @DisplayName("Відповідь у UTF-8 читається без зіпсованих літер")
    void keepsUtf8() throws IOException {
        ApiForm form = withServer(client -> client.fetch("known"));

        assertThat(new String(form.info().description().getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8))
                .isEqualTo("Контрольна з теми ООП");
    }
}
