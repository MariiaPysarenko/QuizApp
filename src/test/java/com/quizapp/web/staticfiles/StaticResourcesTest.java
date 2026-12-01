package com.quizapp.web.staticfiles;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class StaticResourcesTest {

    private final StaticResources resources = new StaticResources("static-test");

    @Test
    @DisplayName("Корінь сайту віддає index.html")
    void rootServesIndex() {
        assertThat(resources.find("/")).hasValueSatisfying(resource -> {
            assertThat(resource.contentType()).isEqualTo("text/html; charset=UTF-8");
            assertThat(new String(resource.content(), StandardCharsets.UTF_8)).contains("test index");
        });
        assertThat(resources.find("")).isPresent();
        assertThat(resources.find(null)).isPresent();
    }

    @Test
    @DisplayName("Тип вмісту визначається за розширенням")
    void detectsContentType() {
        assertThat(resources.find("/app.js")).hasValueSatisfying(resource ->
                assertThat(resource.contentType()).isEqualTo("text/javascript; charset=UTF-8"));
        assertThat(resources.find("/style.css")).hasValueSatisfying(resource ->
                assertThat(resource.contentType()).isEqualTo("text/css; charset=UTF-8"));
        assertThat(resources.find("/index.html")).hasValueSatisfying(resource ->
                assertThat(resource.contentType()).isEqualTo("text/html; charset=UTF-8"));
    }

    @Test
    @DisplayName("Шрифти woff2 з підпапки віддаються з типом font/woff2")
    void servesWebFonts() {
        assertThat(resources.find("/fonts/test.woff2")).hasValueSatisfying(resource -> {
            assertThat(resource.contentType()).isEqualTo("font/woff2");
            assertThat(new String(resource.content(), StandardCharsets.UTF_8)).isEqualTo("wOF2-test-font");
        });
    }

    @Test
    @DisplayName("Неіснуючий файл не знаходиться")
    void missingFile() {
        assertThat(resources.find("/missing.js")).isEmpty();
    }

    @Test
    @DisplayName("Файли з непередбаченими розширеннями не віддаються")
    void unknownExtensionIsNotServed() {
        assertThat(resources.find("/notes.txt")).isEmpty();
        assertThat(resources.find("/static-test")).isEmpty();
    }

    @Test
    @DisplayName("Не можна вийти за межі папки зі статикою")
    void blocksPathTraversal() {
        assertThat(resources.find("/../outside.html")).isEmpty();
        assertThat(resources.find("/./index.html")).isEmpty();
        assertThat(resources.find("/sub/../../outside.html")).isEmpty();
        assertThat(resources.find("/..%2Foutside.html")).isEmpty();
        assertThat(resources.find("\\..\\outside.html")).isEmpty();
        assertThat(resources.find("//index.html")).isEmpty();
    }
}
