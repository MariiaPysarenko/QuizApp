package com.quizapp.web.staticfiles;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Файли вебінтерфейсу (HTML, CSS, JS, шрифти), які лежать у classpath.
 * <p>
 * Віддаються лише файли з дозволеними розширеннями, а шляхи з {@code ..}, {@code .},
 * порожніми сегментами чи зворотною косою рискою відхиляються. Так через сервер не можна
 * прочитати інші ресурси застосунку (наприклад, {@code db/schema.sql}).
 */
public final class StaticResources {

    /** Вміст файлу і його тип для заголовка Content-Type. */
    public record Resource(byte[] content, String contentType) {
    }

    private static final String INDEX = "index.html";

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "html", "text/html; charset=UTF-8",
            "css", "text/css; charset=UTF-8",
            "js", "text/javascript; charset=UTF-8",
            "svg", "image/svg+xml",
            "png", "image/png",
            "ico", "image/x-icon",
            "woff2", "font/woff2");

    private final String root;

    /** @param root папка в classpath, напр. {@code "web"} */
    public StaticResources(String root) {
        this.root = root;
    }

    /** Файл за шляхом із запиту; порожньо, якщо файлу немає або його не можна віддавати. */
    public Optional<Resource> find(String path) {
        String relative = normalize(path);
        if (relative == null) {
            return Optional.empty();
        }
        String contentType = CONTENT_TYPES.get(extension(relative));
        if (contentType == null) {
            return Optional.empty();
        }
        return read(root + "/" + relative).map(content -> new Resource(content, contentType));
    }

    /** Шлях відносно кореня або {@code null}, якщо шлях підозрілий. */
    private static String normalize(String path) {
        if (path == null || path.isEmpty() || path.equals("/")) {
            return INDEX;
        }
        if (path.contains("\\") || path.contains("%")) {
            return null;
        }
        String relative = path.startsWith("/") ? path.substring(1) : path;
        for (String segment : relative.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                return null;
            }
        }
        return relative;
    }

    private static String extension(String path) {
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        return dot > slash ? path.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }

    private static Optional<byte[]> read(String resource) {
        try (InputStream in = StaticResources.class.getClassLoader().getResourceAsStream(resource)) {
            return in == null ? Optional.empty() : Optional.of(in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("Не вдалося прочитати " + resource, e);
        }
    }
}
