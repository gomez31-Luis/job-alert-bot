package com.portfolio.jobalert.client.discord;

import com.portfolio.jobalert.client.DiscordNotificationClient;
import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.dto.discord.DiscordWebhookPayload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Tests del DiscordNotificationClient mockeando RestClient.
 * No hacemos llamadas reales al webhook de Discord.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DiscordNotificationClientTest {

    @Mock private RestClient restClient;
    @Mock private RestClient.RequestBodyUriSpec requestBodyUriSpec;
    @Mock private RestClient.RequestBodySpec requestBodySpec;
    @Mock private RestClient.ResponseSpec responseSpec;

    private DiscordNotificationClient discordClient;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        discordClient = new DiscordNotificationClient(restClient);
        ReflectionTestUtils.setField(discordClient, "webhookUrl",
                "https://discord.com/api/webhooks/TEST/TOKEN");

        // Programamos la cadena fluida de RestClient para POST
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
    }

    // ── Helper: construye una JobOffer completa para los tests ────────────────
    private JobOffer buildOffer() {
        return JobOffer.builder()
                .externalId("rem-001")
                .source("remotive")
                .title("Junior Java Developer")
                .company("Acme Corp")
                .location("Worldwide")
                .url("https://remotive.com/job/001")
                .salaryRange("$50,000 - $70,000")
                .tags("java, spring-boot, postgresql")
                .description("We are looking for a motivated junior developer to join our team.")
                .publishedAt(LocalDateTime.of(2024, 11, 20, 10, 0, 0))
                .notified(false)
                .build();
    }

    // ─────────────────────────── Tests ───────────────────────────────────────

    @Test
    @DisplayName("sendJobAlert → retorna true cuando Discord responde 204")
    @SuppressWarnings("unchecked")
    void sendJobAlert_whenDiscordReturns204_returnsTrue() {
        // ARRANGE: Discord devuelve 204 No Content (éxito)
        when(responseSpec.toBodilessEntity())
                .thenReturn(ResponseEntity.noContent().build());

        // ACT
        boolean result = discordClient.sendJobAlert(buildOffer());

        // ASSERT
        assertThat(result).isTrue();
        verify(restClient).post();
    }

    @Test
    @DisplayName("sendJobAlert → retorna false si Discord lanza excepción")
    void sendJobAlert_whenDiscordThrowsException_returnsFalse() {
        // ARRANGE: simulamos fallo de red
        when(responseSpec.toBodilessEntity())
                .thenThrow(new RuntimeException("Connection refused"));

        // ACT
        boolean result = discordClient.sendJobAlert(buildOffer());

        // ASSERT: nunca propaga la excepción
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("sendJobAlerts con lista vacía → retorna 0 sin llamar a Discord")
    void sendJobAlerts_emptyList_returnsZeroWithoutCalling() {
        int sent = discordClient.sendJobAlerts(List.of());

        assertThat(sent).isZero();
        verifyNoInteractions(restClient);
    }

    @Test
    @DisplayName("sendJobAlerts con 2 ofertas → envía 1 único lote (ambas en el mismo mensaje)")
    @SuppressWarnings("unchecked")
    void sendJobAlerts_twoOffers_sendsOneBatch() {
        // ARRANGE
        when(responseSpec.toBodilessEntity())
                .thenReturn(ResponseEntity.noContent().build());

        // ACT: 2 ofertas → caben en un lote de 10 → 1 sola llamada POST a Discord
        int sent = discordClient.sendJobAlerts(List.of(buildOffer(), buildOffer()));

        // ASSERT
        assertThat(sent).isEqualTo(2);
        // Solo 1 llamada POST (un lote con 2 embeds)
        verify(restClient, times(1)).post();
    }

    @Test
    @DisplayName("Oferta con campos nulos no produce NullPointerException")
    @SuppressWarnings("unchecked")
    void sendJobAlert_withNullFields_doesNotThrow() {
        // ARRANGE: oferta mínima sin campos opcionales
        JobOffer minimalOffer = JobOffer.builder()
                .externalId("min-001")
                .source("remotive")
                .title("Java Junior")
                .url("https://remotive.com/job/min-001")
                .build();

        when(responseSpec.toBodilessEntity())
                .thenReturn(ResponseEntity.noContent().build());

        // ACT & ASSERT: no lanza NullPointerException
        assertThat(discordClient.sendJobAlert(minimalOffer)).isTrue();
    }
}
