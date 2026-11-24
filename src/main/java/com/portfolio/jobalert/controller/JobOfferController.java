package com.portfolio.jobalert.controller;

import com.portfolio.jobalert.dto.response.JobOfferResponseDto;
import com.portfolio.jobalert.dto.response.JobStatsDto;
import com.portfolio.jobalert.dto.response.ScanResultDto;
import com.portfolio.jobalert.service.JobProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST que expone la API del bot de ofertas de empleo.
 *
 * CONCEPTOS CLAVE - Spring MVC REST:
 *
 * @RestController = @Controller + @ResponseBody.
 *   Indica que esta clase es un controlador web y que cada método
 *   devuelve directamente el cuerpo de la respuesta HTTP en JSON
 *   (no una vista HTML como Thymeleaf o JSP).
 *
 * @RequestMapping("/api/offers"):
 *   Prefijo común para todos los endpoints de este controlador.
 *   Todos los métodos heredan esta ruta base.
 *
 * ResponseEntity<T>:
 *   Permite controlar tanto el cuerpo como el código de estado HTTP:
 *   - ResponseEntity.ok(body)         → HTTP 200 OK
 *   - ResponseEntity.noContent()      → HTTP 204 No Content
 *   - ResponseEntity.badRequest()     → HTTP 400 Bad Request
 *   Usarlo da más control que devolver directamente el objeto.
 *
 * @PageableDefault:
 *   Configura los valores por defecto de paginación cuando el cliente
 *   no envía parámetros. Permite paginación automática con ?page=0&size=10&sort=field,asc.
 *
 * ENDPOINTS EXPUESTOS:
 *   GET  /api/offers           → Lista paginada de todas las ofertas
 *   GET  /api/offers/latest    → Últimas 10 ofertas descubiertas
 *   GET  /api/offers/stats     → Estadísticas del bot
 *   POST /api/scan             → Dispara escaneo manual
 */
@RestController
@RequestMapping("/api/offers")
public class JobOfferController {

    private static final Logger log = LoggerFactory.getLogger(JobOfferController.class);

    private final JobProcessingService processingService;

    public JobOfferController(JobProcessingService processingService) {
        this.processingService = processingService;
    }

    // ─────────────────────────── GET /api/offers ─────────────────────────────

    /**
     * Devuelve todas las ofertas guardadas en BD, paginadas y ordenadas.
     *
     * Parámetros de query (opcionales, con defaults):
     *   ?page=0        → número de página (base 0)
     *   ?size=10       → elementos por página
     *   ?sort=discoveredAt,desc → campo y dirección de ordenación
     *
     * Ejemplo: GET /api/offers?page=0&size=5&sort=discoveredAt,desc
     *
     * @PageableDefault: si el cliente no manda parámetros de paginación,
     * usamos page=0, size=10, ordenado por discoveredAt descendente.
     */
    @GetMapping
    public ResponseEntity<Page<JobOfferResponseDto>> getAllOffers(
            @PageableDefault(size = 10, sort = "discoveredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {

        log.debug("GET /api/offers — page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());

        Page<JobOfferResponseDto> page = processingService
                .findAllOffers(pageable)
                .map(JobOfferResponseDto::of);  // Convertimos cada JobOffer → DTO

        return ResponseEntity.ok(page);
    }

    // ─────────────────────── GET /api/offers/latest ──────────────────────────

    /**
     * Devuelve las últimas 10 ofertas descubiertas (acceso rápido sin paginación).
     * Útil para un widget de dashboard o para validar que el bot está funcionando.
     */
    @GetMapping("/latest")
    public ResponseEntity<List<JobOfferResponseDto>> getLatestOffers() {
        log.debug("GET /api/offers/latest");

        List<JobOfferResponseDto> latest = processingService.findLatestOffers()
                .stream()
                .map(JobOfferResponseDto::of)
                .toList();

        // Si no hay datos aún, devolvemos 204 No Content en lugar de lista vacía con 200.
        // Esto comunica mejor al cliente que el bot aún no ha encontrado nada.
        if (latest.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(latest);
    }

    // ─────────────────────── GET /api/offers/stats ───────────────────────────

    /**
     * Devuelve estadísticas actuales del bot:
     * - Total de ofertas en BD
     * - Ofertas pendientes de notificar a Discord
     * - Ofertas descubiertas hoy
     * - Estado general del bot
     */
    @GetMapping("/stats")
    public ResponseEntity<JobStatsDto> getStats() {
        log.debug("GET /api/offers/stats");
        return ResponseEntity.ok(processingService.getStats());
    }

    // ─────────────────────── POST /api/offers/scan ──────────────────────────

    /**
     * Dispara un escaneo manual inmediato, sin esperar al scheduler.
     * Útil durante el desarrollo para probar el bot, o para forzar
     * una búsqueda puntual desde un panel de administración o curl.
     *
     * Parámetro opcional:
     *   ?notify=true  (por defecto true: envía alertas a Discord si hay nuevas ofertas)
     *   ?notify=false (solo busca y guarda en BD, sin enviar a Discord)
     */
    @PostMapping("/scan")
    public ResponseEntity<ScanResultDto> triggerManualScan(
            @RequestParam(defaultValue = "true") boolean notify) {
        log.info("POST /api/offers/scan — escaneo manual solicitado (notify={})", notify);

        var newOffers = processingService.processNewOffers();
        int notified = 0;

        if (notify && !newOffers.isEmpty()) {
            notified = processingService.notifyPendingOffers();
        }

        var result = ScanResultDto.of(
                processingService.getProviderName(),
                newOffers.size(),
                notified
        );

        return ResponseEntity.ok(result);
    }
}
