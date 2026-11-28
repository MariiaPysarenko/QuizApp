package com.quizapp.importing.googleforms.api;

import com.quizapp.common.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FormIdsTest {

    private static final String ID = "1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms";

    @Test
    @DisplayName("id береться з посилання на редагування")
    void parsesEditUrl() {
        assertThat(FormIds.parse("https://docs.google.com/forms/d/" + ID + "/edit")).isEqualTo(ID);
        assertThat(FormIds.parse("https://docs.google.com/forms/d/" + ID + "/edit?usp=sharing#settings")).isEqualTo(ID);
        assertThat(FormIds.parse("  https://docs.google.com/forms/d/" + ID + "  ")).isEqualTo(ID);
    }

    @Test
    @DisplayName("Можна передати сам id")
    void acceptsBareId() {
        assertThat(FormIds.parse(ID)).isEqualTo(ID);
    }

    @Test
    @DisplayName("Посилання для відповідей не підходить і пояснюється чому")
    void rejectsResponderUrl() {
        assertThatThrownBy(() -> FormIds.parse("https://docs.google.com/forms/d/e/1FAIpQLSf_example/viewform"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("редагування");
    }

    @Test
    @DisplayName("Порожнє або чуже посилання відхиляється")
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> FormIds.parse("  ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> FormIds.parse(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> FormIds.parse("https://example.com/form")).isInstanceOf(ValidationException.class);
    }
}
