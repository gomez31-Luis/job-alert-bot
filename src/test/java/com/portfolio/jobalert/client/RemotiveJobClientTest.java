package com.portfolio.jobalert.client;

import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.dto.remotive.RemotiveJobDto;
import com.portfolio.jobalert.dto.remotive.RemotiveResponseDto;
import com.portfolio.jobalert.service.JobMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests del RemotiveJobClient usando Mockito para simular el RestClient.
 *
 * CONCEPTOS CLAVE - Mocking con Mockito:
 * - @ExtendWith(MockitoExtension.class): Integra Mockito con JUnit 5.
 *   Sin esto, los @Mock no se inicializan automáticamente.
 *
 * - @Mock: Crea un "doble" de una clase. El mock imita la interfaz de la clase real
 *   pero no hace NADA a menos que lo programemos con when(...).thenReturn(...).
 *   Usamos mocks para:
 *   1. Evitar llamadas HTTP reales en los tests (lentas, dependientes de red, pueden fallar).
 *   2. Controlar exactamente qué devuelve la API en cada escenario de test.
 *
 * - when(...).thenReturn(...): "Cuando llamen a este método con estos argumentos,
 *   devuelve esto." Es la forma de programar el comportamiento de un mock.
 *
 * - ReflectionTestUtils.setField(): Inyecta valores en campos @Value de Spring
 *   sin arrancar el contexto Spring. Útil para tests unitarios de clientes.
 *
 * - La cadena RestClient es compleja de mockear porque es una API fluida (builder pattern).
 *   El patrón habitual es mockear cada paso intermedio: get() → uri() → retrieve() → etc.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RemotiveJobClientTest {

    // ── Mocks de la cadena fluida de RestClient ──────────────────────────────
    @Mock private RestClient restClient;
    @Mock private RestClient.RequestHeadersUriSpec<?> requestHeadersUriSpec;
    @Mock private RestClient.RequestHeadersSpec<?> requestHeadersSpec;
    @Mock private RestClient.ResponseSpec responseSpec;

    // ── Dependencias reales (sin mockear, lógica propia) ──────────────────────
    private JobMapper jobMapper;

    // ── Clase bajo test ────────────────────────────────────────────────────────
    private RemotiveJobClient remotiveJobClient;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        jobMapper = new JobMapper();
        // Constructor: RemotiveJobClient(JobMapper, RestClient)
        // El orden es: JobMapper primero, RestClient segundo (ver constructor explícito en la clase)
        remotiveJobClient = new RemotiveJobClient(jobMapper, restClient);

        // Inyectamos los @Value sin Spring
        ReflectionTestUtils.setField(remotiveJobClient, "baseUrl", "https://remotive.com/api/remote-jobs");
        ReflectionTestUtils.setField(remotiveJobClient, "technology", "java");
        ReflectionTestUtils.setField(remotiveJobClient, "limit", 50);

        // Programamos la cadena fluida del mock:
        // restClient.get() → retorna el mock de requestHeadersUriSpec
        when(restClient.get()).thenReturn((RestClient.RequestHeadersUriSpec) requestHeadersUriSpec);
        // .uri(cualquier función) → retorna el mock de requestHeadersSpec
        when(requestHeadersUriSpec.uri(any(java.util.function.Function.class)))
                .thenReturn((RestClient.RequestHeadersSpec) requestHeadersSpec);
        // .retrieve() → retorna el mock de responseSpec
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        // Los onStatus(...) deben retornar el mismo responseSpec para permitir encadenar
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
    }

    @Test
    @DisplayName("Debe retornar lista de JobOffer cuando la API responde correctamente")
    void fetchJobs_whenApiReturnsJobs_returnsMappedOffers() {
        // ARRANGE - Preparamos la respuesta simulada de la API
        RemotiveJobDto jobDto = new RemotiveJobDto(
                12345, "https://remotive.com/job/12345", "Junior Java Developer",
                "Empresa Mock S.L.", null, "Software Development",
                List.of("java", "spring-boot"), "full_time",
                "2024-11-20T10:00:00", "Worldwide", "$50,000", "<p>Descripción</p>"
        );
        RemotiveResponseDto apiResponse = new RemotiveResponseDto(1, List.of(jobDto));

        // Programamos el mock: cuando llame a .body(RemotiveResponseDto.class), devuelve apiResponse
        when(responseSpec.body(RemotiveResponseDto.class)).thenReturn(apiResponse);

        // ACT
        List<JobOffer> result = remotiveJobClient.fetchJobs();

        // ASSERT
        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getExternalId()).isEqualTo("12345");
        assertThat(result.get(0).getSource()).isEqualTo("remotive");
        assertThat(result.get(0).getTitle()).isEqualTo("Junior Java Developer");
        assertThat(result.get(0).isNotified()).isFalse();
    }

    @Test
    @DisplayName("Debe retornar lista vacía si la API devuelve null")
    void fetchJobs_whenApiReturnsNull_returnsEmptyList() {
        // ARRANGE
        when(responseSpec.body(RemotiveResponseDto.class)).thenReturn(null);

        // ACT
        List<JobOffer> result = remotiveJobClient.fetchJobs();

        // ASSERT: nunca null, siempre lista vacía
        assertThat(result).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("Debe retornar lista vacía y NO propagar la excepción si la API falla")
    void fetchJobs_whenApiThrowsException_returnsEmptyListGracefully() {
        // ARRANGE - Simulamos un error de red o de servidor
        when(responseSpec.body(RemotiveResponseDto.class))
                .thenThrow(new RuntimeException("Connection refused"));

        // ACT
        List<JobOffer> result = remotiveJobClient.fetchJobs();

        // ASSERT: El cliente absorbe el error y devuelve lista vacía.
        // El scheduler de Fase 5 reintentará en el siguiente ciclo.
        assertThat(result).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("getProviderName debe retornar 'remotive'")
    void getProviderName_returnsExpectedName() {
        assertThat(remotiveJobClient.getProviderName()).isEqualTo("remotive");
    }
}
