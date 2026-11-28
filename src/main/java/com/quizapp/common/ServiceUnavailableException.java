package com.quizapp.common;

/**
 * Зовнішній сервіс недоступний або не налаштований (HTTP 503).
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
