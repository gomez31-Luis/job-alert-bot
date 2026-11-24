package com.portfolio.jobalert.repository;

import com.portfolio.jobalert.domain.JobOffer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de integración para JobOfferRepository.
 *
 * CONCEPTOS CLAVE:
 * - @DataJpaTest: Levanta solo el contexto JPA de Spring (entidades, repositorios, BD).
 *   Es mucho más rápido que @SpringBootTest porque no arranca el servidor web completo.
 *   Usa H2 en memoria automáticamente para los tests.
 *
 * - Cada método @Test se ejecuta en una transacción que se revierte al terminar (rollback).
 *   Esto garantiza el aislamiento entre tests: cada test parte de BD vacía.
 *
 * - AssertJ (@assertThat): Librería de aserciones fluidas, más legible que JUnit asserts puro.
 *   Incluida automáticamente con spring-boot-starter-test.
 */
@DataJpaTest
@ActiveProfiles("test")  // Podría tener application-test.yml con configuración específica
class JobOfferRepositoryTest {

    @Autowired
    private JobOfferRepository jobOfferRepository;

    // ---- Método helper para construir ofertas de prueba fácilmente ----
    private JobOffer buildOffer(String externalId, String source, boolean notified) {
        return JobOffer.builder()
                .externalId(externalId)
                .source(source)
                .title("Java Junior Developer")
                .company("Empresa Test S.L.")
                .location("Madrid, España")
                .url("https://example.com/oferta/" + externalId)
                .notified(notified)
                .publishedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Debe detectar que una oferta con el mismo externalId ya existe (deduplicación)")
    void existsByExternalId_whenOfferExists_returnsTrue() {
        // ARRANGE (preparar) - Guardamos una oferta en la BD de test
        jobOfferRepository.save(buildOffer("adzuna-123", "adzuna", false));

        // ACT (actuar) - Llamamos al método a testear
        boolean exists = jobOfferRepository.existsByExternalId("adzuna-123");

        // ASSERT (verificar) - Comprobamos que el resultado es el esperado
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Debe retornar false si una oferta con ese externalId NO existe")
    void existsByExternalId_whenOfferDoesNotExist_returnsFalse() {
        // ACT & ASSERT
        assertThat(jobOfferRepository.existsByExternalId("id-que-no-existe")).isFalse();
    }

    @Test
    @DisplayName("Debe encontrar solo las ofertas pendientes de notificar")
    void findByNotifiedFalse_returnsOnlyUnnotifiedOffers() {
        // ARRANGE
        jobOfferRepository.save(buildOffer("remotive-1", "remotive", false)); // Pendiente
        jobOfferRepository.save(buildOffer("remotive-2", "remotive", true));  // Ya notificada
        jobOfferRepository.save(buildOffer("adzuna-99", "adzuna", false));    // Pendiente

        // ACT
        List<JobOffer> pendientes = jobOfferRepository.findByNotifiedFalse();

        // ASSERT
        assertThat(pendientes).hasSize(2);
        assertThat(pendientes).extracting(JobOffer::getExternalId)
                .containsExactlyInAnyOrder("remotive-1", "adzuna-99");
    }

    @Test
    @DisplayName("Debe rellenar discoveredAt automáticamente al persistir (@PrePersist)")
    void prePersist_setsDiscoveredAt_automatically() {
        // ARRANGE & ACT
        JobOffer saved = jobOfferRepository.save(buildOffer("test-persist", "test", false));

        // ASSERT
        assertThat(saved.getDiscoveredAt()).isNotNull();
        assertThat(saved.getDiscoveredAt()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    @DisplayName("Debe recuperar las 10 últimas ofertas ordenadas por fecha de descubrimiento")
    void findTop10ByOrderByDiscoveredAtDesc_returnsMaxTen() {
        // ARRANGE - Guardamos 12 ofertas
        for (int i = 1; i <= 12; i++) {
            jobOfferRepository.save(buildOffer("offer-" + i, "test", false));
        }

        // ACT
        List<JobOffer> top10 = jobOfferRepository.findTop10ByOrderByDiscoveredAtDesc();

        // ASSERT
        assertThat(top10).hasSize(10);
    }
}
