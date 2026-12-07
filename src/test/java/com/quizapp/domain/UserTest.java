package com.quizapp.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    @DisplayName("Ім'я для показу — збережене ім'я")
    void displayNameIsName() {
        assertThat(user("Марія Писаренко").displayName()).isEqualTo("Марія Писаренко");
    }

    @Test
    @DisplayName("Акаунт без імені показується частиною email до @")
    void displayNameFallsBackToEmail() {
        assertThat(user(null).displayName()).isEqualTo("maria.p");
        assertThat(user("  ").displayName()).isEqualTo("maria.p");
    }

    private static User user(String name) {
        return new User(1L, "maria.p@example.com", name, "hash", Role.STUDENT, Instant.EPOCH);
    }
}
