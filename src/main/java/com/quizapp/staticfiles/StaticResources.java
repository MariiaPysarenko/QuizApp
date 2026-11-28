package com.quizapp.web.staticfiles;

import java.util.Optional;

/**
 * Файли вебінтерфейсу (HTML, CSS, JS), які лежать у classpath.
 */
public final class StaticResources {

    /** Вміст файлу і його тип для заголовка Content-Type. */
    public record Resource(byte[] content, String contentType) {
    }

    private final String root;

    /** @param root папка в classpath, напр. {@code "web"} */
    public StaticResources(String root) {
        this.root = root;
    }

    /** Файл за шляхом із запиту; порожньо, якщо файлу немає або його не можна віддавати. */
    public Optional<Resource> find(String path) {
        return Optional.empty();
    }
}
