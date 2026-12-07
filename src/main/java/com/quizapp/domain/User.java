package com.quizapp.domain;

import java.time.Instant;

/**
 * Зареєстрований користувач.
 *
 * @param id           ідентифікатор; {@code null}, доки користувача не збережено
 * @param email        email у нижньому регістрі — використовується як логін
 * @param name         ім'я для привітання й рейтингу; {@code null} в акаунтів, створених до появи цього поля
 * @param passwordHash хеш пароля; сам пароль ніде не зберігається
 */
public record User(Long id, String email, String name, String passwordHash, Role role, Instant createdAt) {

    /** Ім'я для показу; в акаунта без імені — частина email до @. */
    public String displayName() {
        if (name != null && !name.isBlank()) {
            return name;
        }
        return email.substring(0, email.indexOf('@'));
    }
}
