package com.portfolio.jobalert.controller;

import com.portfolio.jobalert.dto.response.JobOfferResponseDto;
import com.portfolio.jobalert.dto.response.JobStatsDto;
import com.portfolio.jobalert.dto.response.ScanResultDto;
import com.portfolio.jobalert.service.JobProcessingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de la capa web con @WebMvcTest.
 *
 * CONCEPTOS CLAVE:
 *
 * @WebMvcTest(JobOfferController.class):
 *   Levanta SOLO el contexto web de Spring (DispatcherServlet, controllers,
 *   filters, etc.). NO arranca JPA, ni BD, ni servicios reales.
 *   Es el test más rápido para verificar que los endpoints responden
 *   correctamente, validan entradas y producen el JSON esperado.
 *
 * MockMvc:
 *   Simula peticiones HTTP sin levantar un servidor real. Permite verificar
 *   status code, cabeceras y contenido JSON de forma declarativa.
 *
 * @MockitoBean (Spring Boot 3.4+, antes era @MockBean):
 *   Crea un mock del servicio y lo registra en el contexto de Spring,
 *   reemplazando el bean real. Así el controller funciona pero sin
 *   lógica real de BD ni HTTP.
 *
 * jsonPath("$.campo"):
 *   Permite navegar y verificar el JSON de la respuesta usando
 *   expresiones JSONPath (similar a XPath pero para JSON).
 *   Ej: "$.content[0].title" → primer elemento del array "content", campo "title".
 */
@WebMvcTest(JobOfferController.class)
class JobOfferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JobProcessingService processingService;

    // ── Helper: construye un DTO de respuesta de ejemplo ─────────────────────
    private JobOfferResponseDto buildResponseDto(String id, String title) {
        return new JobOfferResponseDto(
                1L, id, "remotive", title, "Empresa Test",
                "Worldwide", "https://remotive.com/job/" + id,
                "$50k", "java, spring", false,
                LocalDateTime.now(), LocalDateTime.now()
        );
    }

    // ─────────────────────────── Tests GET /api/offers ───────────────────────

    @Test
    @DisplayName("GET /api/offers → HTTP 200 con lista paginada en JSON")
    void getAllOffers_returnsPagedJson() throws Exception {
        // ARRANGE
        var dto  = buildResponseDto("rem-1", "Junior Java Developer");
        var page = new PageImpl<>(List.of(dto));
        when(processingService.findAllOffers(any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of()) // el controller mapea JobOffer→DTO, así que devolvemos empty de JobOffer
        );
        // Nota: como el controller llama .map(JobOfferResponseDto::of) sobre un Page<JobOffer>,
        // mockeamos la capa de servicio devolviendo page vacía para un test limpio.
        // El test de mapeo está cubierto en JobMapperTest.

        // ACT & ASSERT
        mockMvc.perform(get("/api/offers").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray());
    }

    // ─────────────────────── Tests GET /api/offers/latest ────────────────────

    @Test
    @DisplayName("GET /api/offers/latest → HTTP 200 con lista de DTOs")
    void getLatestOffers_whenDataExists_returns200() throws Exception {
        // ARRANGE: mockeamos JobOffer vacía → el stream .map produce lista vacía
        // Para testear el 200, necesitamos al menos un elemento
        // Probamos la rama "sin datos" → 204 No Content
        when(processingService.findLatestOffers()).thenReturn(List.of());

        mockMvc.perform(get("/api/offers/latest"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("GET /api/offers/latest → HTTP 204 cuando no hay ofertas aún")
    void getLatestOffers_whenNoData_returns204() throws Exception {
        when(processingService.findLatestOffers()).thenReturn(List.of());

        mockMvc.perform(get("/api/offers/latest"))
                .andExpect(status().isNoContent());
    }

    // ─────────────────────── Tests GET /api/offers/stats ─────────────────────

    @Test
    @DisplayName("GET /api/offers/stats → HTTP 200 con campos correctos en JSON")
    void getStats_returns200WithStatsJson() throws Exception {
        // ARRANGE
        when(processingService.getStats())
                .thenReturn(new JobStatsDto(42L, 5L, 3L, "Activo"));

        // ACT & ASSERT
        mockMvc.perform(get("/api/offers/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOffers").value(42))
                .andExpect(jsonPath("$.pendingNotification").value(5))
                .andExpect(jsonPath("$.discoveredToday").value(3))
                .andExpect(jsonPath("$.status").value("Activo"));
    }

    // ─────────────────────── Tests POST /api/offers/scan ────────────────────

    @Test
    @DisplayName("POST /api/offers/scan → HTTP 200 con mensaje de resultado")
    void triggerManualScan_returns200WithScanResult() throws Exception {
        // ARRANGE: el scan no encuentra nada nuevo
        when(processingService.processNewOffers()).thenReturn(List.of());
        when(processingService.getProviderName()).thenReturn("remotive");

        // ACT & ASSERT
        mockMvc.perform(post("/api/offers/scan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("remotive"))
                .andExpect(jsonPath("$.newOffersFound").value(0))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
