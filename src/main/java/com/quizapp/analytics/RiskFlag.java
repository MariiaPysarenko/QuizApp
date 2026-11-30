package com.quizapp.analytics;

/**
 * Причина, з якої студент потрапив у зону ризику.
 *
 * @param code    стабільний код для інтерфейсу, напр. {@code DECLINING}
 * @param message пояснення для викладача з конкретними числами
 */
public record RiskFlag(String code, String message) {
}
