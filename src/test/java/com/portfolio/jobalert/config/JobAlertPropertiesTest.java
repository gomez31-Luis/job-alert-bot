package com.portfolio.jobalert.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JobAlertPropertiesTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("Debe ser válido cuando todas las propiedades requeridas están presentes")
    void validProperties_hasNoViolations() {
        JobAlertProperties props = new JobAlertProperties();
        props.setKeywords(List.of("junior", "trainee"));
        props.setTechnology("java");
        props.getDiscord().setWebhookUrl("https://discord.com/api/webhooks/123/abc");

        var violations = validator.validate(props);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Debe fallar validación cuando falta el webhook de Discord")
    void missingDiscordWebhook_hasViolation() {
        JobAlertProperties props = new JobAlertProperties();
        props.setKeywords(List.of("junior"));
        props.setTechnology("java");
        props.getDiscord().setWebhookUrl(""); // Inválido (@NotBlank)

        var violations = validator.validate(props);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().contains("discord.webhookUrl"));
    }

    @Test
    @DisplayName("Debe fallar validación cuando la lista de keywords está vacía")
    void emptyKeywords_hasViolation() {
        JobAlertProperties props = new JobAlertProperties();
        props.setKeywords(List.of()); // Inválido (@NotEmpty)
        props.setTechnology("java");
        props.getDiscord().setWebhookUrl("https://discord.com/api/webhooks/123/abc");

        var violations = validator.validate(props);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().contains("keywords"));
    }
}
