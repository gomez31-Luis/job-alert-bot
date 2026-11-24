package com.portfolio.jobalert.service;

import com.portfolio.jobalert.client.DiscordNotificationClient;
import com.portfolio.jobalert.client.JobProvider;
import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.repository.JobOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios de JobProcessingService.
 *
 * CONCEPTOS CLAVE - @InjectMocks:
 * @InjectMocks crea la instancia de JobProcessingService e inyecta
 * automáticamente en ella todos los campos anotados con @Mock de esta clase.
 * Es la forma más limpia de testear un servicio con dependencias.
 *
 * Diferencia entre @Mock e @InjectMocks:
 * - @Mock:        Crea un doble (mock) de la dependencia.
 * - @InjectMocks: Crea la clase REAL bajo test y le inyecta los mocks.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JobProcessingServiceTest {

    @Mock private JobProvider jobProvider;
    @Mock private JobFilterService jobFilterService;
    @Mock private JobOfferRepository jobOfferRepository;
    @Mock private DiscordNotificationClient discordNotificationClient;

    @InjectMocks
    private JobProcessingService processingService;

    // Helper: construye una JobOffer mínima para los tests
    private JobOffer buildOffer(String externalId, String title) {
        return JobOffer.builder()
                .externalId(externalId)
                .source("remotive")
                .title(title)
                .url("https://remotive.com/job/" + externalId)
                .build();
    }

    @BeforeEach
    void setUp() {
        when(jobProvider.getProviderName()).thenReturn("remotive");
    }

    // ─── Happy path ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("Flujo completo: obtiene → filtra → deduplica → guarda → retorna nuevas")
    void processNewOffers_fullHappyPath_savesAndReturnsNewOffers() {
        // ARRANGE
        JobOffer offer1 = buildOffer("1", "Junior Java Developer");
        JobOffer offer2 = buildOffer("2", "Java Trainee Backend");
        JobOffer offer3 = buildOffer("3", "Senior Java Architect");  // será filtrado

        when(jobProvider.fetchJobs()).thenReturn(List.of(offer1, offer2, offer3));

        // El filtro aprueba offer1 y offer2, rechaza offer3 (Senior)
        when(jobFilterService.isRelevant(eq("Junior Java Developer"), any(), any(), any())).thenReturn(true);
        when(jobFilterService.isRelevant(eq("Java Trainee Backend"), any(), any(), any())).thenReturn(true);
        when(jobFilterService.isRelevant(eq("Senior Java Architect"), any(), any(), any())).thenReturn(false);

        // offer1 es nueva, offer2 ya existe en BD
        when(jobOfferRepository.existsByExternalId("1")).thenReturn(false);
        when(jobOfferRepository.existsByExternalId("2")).thenReturn(true);  // duplicado

        when(jobOfferRepository.saveAll(List.of(offer1))).thenReturn(List.of(offer1));

        // ACT
        List<JobOffer> result = processingService.processNewOffers();

        // ASSERT
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getExternalId()).isEqualTo("1");

        // Verificamos que saveAll se llamó exactamente una vez con solo offer1
        verify(jobOfferRepository, times(1)).saveAll(List.of(offer1));
    }

    // ─── Casos límite ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Si la API devuelve lista vacía, retorna lista vacía sin tocar BD")
    void processNewOffers_emptyFromApi_returnsEmptyWithoutDbAccess() {
        when(jobProvider.fetchJobs()).thenReturn(List.of());

        List<JobOffer> result = processingService.processNewOffers();

        assertThat(result).isEmpty();
        // Verificamos que NUNCA se llamó al repositorio (ni a existsByExternalId ni a saveAll)
        verifyNoInteractions(jobOfferRepository);
    }

    @Test
    @DisplayName("Si ninguna oferta pasa el filtro, retorna lista vacía sin tocar BD")
    void processNewOffers_nonePassesFilter_returnsEmptyWithoutSaving() {
        JobOffer offer = buildOffer("x", "Senior Python Engineer");
        when(jobProvider.fetchJobs()).thenReturn(List.of(offer));
        when(jobFilterService.isRelevant(any(), any(), any(), any())).thenReturn(false);

        List<JobOffer> result = processingService.processNewOffers();

        assertThat(result).isEmpty();
        verifyNoInteractions(jobOfferRepository);
    }

    @Test
    @DisplayName("Si todas las ofertas ya existen en BD, retorna lista vacía sin guardar")
    void processNewOffers_allAreDuplicates_returnsEmptyWithoutSaving() {
        JobOffer offer = buildOffer("dup-1", "Junior Java Developer");
        when(jobProvider.fetchJobs()).thenReturn(List.of(offer));
        when(jobFilterService.isRelevant(any(), any(), any(), any())).thenReturn(true);
        when(jobOfferRepository.existsByExternalId("dup-1")).thenReturn(true); // ya existe

        List<JobOffer> result = processingService.processNewOffers();

        assertThat(result).isEmpty();
        // Verificamos que saveAll NUNCA fue llamado
        verify(jobOfferRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("El filtro se llama exactamente una vez por oferta recibida de la API")
    void processNewOffers_filterCalledOncePerFetchedOffer() {
        List<JobOffer> offers = List.of(
                buildOffer("a", "Java Junior Dev"),
                buildOffer("b", "Java Trainee"),
                buildOffer("c", "Senior Java Lead")
        );
        when(jobProvider.fetchJobs()).thenReturn(offers);
        when(jobFilterService.isRelevant(any(), any(), any(), any())).thenReturn(false);

        processingService.processNewOffers();

        // El filtro debe haberse invocado exactamente 3 veces (una por oferta)
        verify(jobFilterService, times(3)).isRelevant(anyString(), any(), any(), any());
    }

    // ─── Tests de Notificación a Discord ──────────────────────────────────────

    @Test
    @DisplayName("notifyPendingOffers: cuando no hay ofertas pendientes retorna 0 sin llamar a Discord")
    void notifyPendingOffers_whenNoPending_returnsZero() {
        when(jobOfferRepository.findByNotifiedFalse()).thenReturn(List.of());

        int result = processingService.notifyPendingOffers();

        assertThat(result).isZero();
        verifyNoInteractions(discordNotificationClient);
    }

    @Test
    @DisplayName("notifyPendingOffers: envía a Discord y marca notified=true en BD")
    void notifyPendingOffers_whenPendingExist_sendsAndMarksNotified() {
        JobOffer pendingOffer = buildOffer("pen-1", "Java Junior");
        pendingOffer.setNotified(false);

        when(jobOfferRepository.findByNotifiedFalse()).thenReturn(List.of(pendingOffer));
        when(discordNotificationClient.sendJobAlerts(anyList())).thenReturn(1);

        int result = processingService.notifyPendingOffers();

        assertThat(result).isEqualTo(1);
        assertThat(pendingOffer.isNotified()).isTrue();
        verify(jobOfferRepository).saveAll(List.of(pendingOffer));
    }
}
