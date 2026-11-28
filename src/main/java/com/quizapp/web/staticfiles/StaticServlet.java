package com.quizapp.web.staticfiles;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

/**
 * Віддає файли вебінтерфейсу для всіх шляхів, крім {@code /api/*}.
 * Які файли можна віддати, вирішує {@link StaticResources}; тут лише HTTP-заголовки.
 */
public class StaticServlet extends HttpServlet {

    /** Сторінка може завантажувати скрипти й стилі лише з цього ж сервера — захист від XSS. */
    private static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'none'; frame-ancestors 'none'";

    private final transient StaticResources resources;

    public StaticServlet(StaticResources resources) {
        this.resources = resources;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Optional<StaticResources.Resource> found = resources.find(request.getRequestURI());
        if (found.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        StaticResources.Resource resource = found.get();
        response.setContentType(resource.contentType());
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy", CONTENT_SECURITY_POLICY);
        response.setContentLength(resource.content().length);
        response.getOutputStream().write(resource.content());
    }
}
