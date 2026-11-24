package com.portfolio.jobalert.service;

import com.portfolio.jobalert.client.DiscordNotificationClient;
import com.portfolio.jobalert.client.JobProvider;
import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.dto.response.JobStatsDto;
import com.portfolio.jobalert.repository.JobOfferRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Servicio orquestador de la lógica de negocio central del bot.
 *
 * RESPONSABILIDAD:
 *   Coordina el flujo completo de procesamiento de ofertas de empleo:
 *
 *   1. Consultar el proveedor externo (JobProvider)    → fetchJobs()
 *   2. Filtrar las relevantes   (JobFilterService)     → isRelevant()
 *   3. Deduplicar               (JobOfferRepository)   → existsByExternalId()
 *   4. Persistir las nuevas en BD                      → saveAll()
 *   5. Notificar a Discord      (DiscordNotificationClient) → sendJobAlerts()
 *   6. Actualizar el estado a notified=true en BD.
 *
 * PATRÓN USADO — Facade / Orquestador:
 *   Este servicio no implementa lógica propia de negocio; delega en servicios
 *   especializados (JobProvider, JobFilterService, DiscordNotificationClient).
 *   Coordina el orden de llamadas y maneja el estado transaccional.
 *
 * INYECCIÓN DE DEPENDENCIAS:
 *   Constructor explícito (sin @RequiredArgsConstructor de Lombok) para que
 *   el IDE de Antigravity pueda resolver todos los campos sin errores.
 *   Spring inyecta automáticamente al encontrar el único constructor.
 */
@Service
public class JobProcessingService {

    // Logger explícito — no se usa @Slf4j de Lombok para compatibilidad con el IDE
    private static final Logger log = LoggerFactory.getLogger(JobProcessingService.class);

    // ── Dependencias inyectadas ──────────────────────────────────────────────
    private final JobProvider              jobProvider;
    private final JobFilterService         jobFilterService;
    private final JobOfferRepository       jobOfferRepository;
    private final DiscordNotificationClient discordNotificationClient;

    /**
     * Constructor explícito con todas las dependencias.
     *
     * Por qué no usamos @RequiredArgsConstructor de Lombok:
     *   El IDE de Antigravity no puede ver los campos generados por Lombok
     *   en tiempo de edición, lo que provoca falsos errores de "campo no resuelto".
     *   Con el constructor explícito el IDE entiende perfectamente la clase.
     *
     * @param jobProvider              Proveedor de ofertas (ej. Remotive API)
     * @param jobFilterService         Servicio de filtrado por tecnología y seniority
     * @param jobOfferRepository       Repositorio JPA para persistencia en PostgreSQL
     * @param discordNotificationClient Cliente para enviar mensajes a Discord Webhook
     */
    public JobProcessingService(JobProvider jobProvider,
                                JobFilterService jobFilterService,
                                JobOfferRepository jobOfferRepository,
                                DiscordNotificationClient discordNotificationClient) {
        this.jobProvider               = jobProvider;
        this.jobFilterService          = jobFilterService;
        this.jobOfferRepository        = jobOfferRepository;
        this.discordNotificationClient = discordNotificationClient;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Métodos de procesamiento (WRITE)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Ejecuta el ciclo completo de búsqueda, filtrado, deduplicación y persistencia.
     *
     * Flujo:
     *   1. Llama al proveedor para obtener las ofertas más recientes.
     *   2. Filtra por tecnología (java) y seniority (junior/trainee/etc.).
     *   3. Descarta duplicados consultando la BD por externalId.
     *   4. Persiste las nuevas ofertas con saveAll().
     *
     * @return Lista de JobOffer recién descubiertas y persistidas (notified=false).
     *         Lista vacía si no hay novedades o si hubo algún error.
     */
    @Transactional
    public List<JobOffer> processNewOffers() {
        String providerName = jobProvider.getProviderName();
        log.info("=== Iniciando ciclo de busqueda — proveedor: {} ===", providerName);

        // ── PASO 1: Obtener ofertas del proveedor externo ──────────────────
        List<JobOffer> fetched = jobProvider.fetchJobs();
        log.info("[{}] Ofertas obtenidas de la API: {}", providerName, fetched.size());

        if (fetched.isEmpty()) {
            log.warn("[{}] El proveedor no devolvio ofertas. Fin del ciclo.", providerName);
            return List.of();
        }

        // ── PASO 2: Filtrar por tecnología, seniority y ubicación ─────────
        List<JobOffer> filtered = fetched.stream()
                .filter(offer -> jobFilterService.isRelevant(
                        offer.getTitle(),
                        offer.getDescription(),
                        offer.getTags(),
                        offer.getLocation()))
                .toList();  // toList() de Java 16+: lista inmutable, más eficiente que collect()

        log.info("[{}] Ofertas tras filtrado (tecnologia + seniority): {}/{}",
                providerName, filtered.size(), fetched.size());

        if (filtered.isEmpty()) {
            log.info("[{}] Ninguna oferta supero el filtro. Fin del ciclo.", providerName);
            return List.of();
        }

        // ── PASO 3: Deduplicar — descartar las que ya tenemos en BD ────────
        // existsByExternalId() usa el índice único de la BD → muy eficiente (O(1) por query)
        List<JobOffer> newOffers = filtered.stream()
                .filter(offer -> !jobOfferRepository.existsByExternalId(offer.getExternalId()))
                .toList();

        log.info("[{}] Ofertas nuevas (no duplicadas): {}/{}",
                providerName, newOffers.size(), filtered.size());

        if (newOffers.isEmpty()) {
            log.info("[{}] Todas las ofertas filtradas ya estaban en BD. Fin del ciclo.", providerName);
            return List.of();
        }

        // ── PASO 4: Persistir las nuevas en BD ─────────────────────────────
        // saveAll() usa un batch INSERT, más eficiente que save() en bucle.
        List<JobOffer> saved = jobOfferRepository.saveAll(newOffers);
        log.info("[{}] {} oferta(s) nueva(s) guardada(s) en BD. Listas para notificar.",
                providerName, saved.size());

        return saved;
    }

    /**
     * Ciclo completo para el Scheduler o para el endpoint POST /api/offers/scan:
     *   1. Busca nuevas ofertas, las filtra, deduplica y persiste.
     *   2. Notifica a Discord todas las ofertas pendientes (notified = false).
     *   3. Marca como notified = true las enviadas con éxito.
     *
     * @return Número de ofertas notificadas con éxito a Discord.
     */
    @Transactional
    public int processAndNotifyNewOffers() {
        processNewOffers();
        return notifyPendingOffers();
    }

    /**
     * Envía a Discord las ofertas pendientes (notified = false).
     * Permite reintentar notificaciones si Discord falló previamente
     * sin volver a buscar ni persistir.
     *
     * @return Cantidad de ofertas enviadas satisfactoriamente.
     */
    @Transactional
    public int notifyPendingOffers() {
        List<JobOffer> pending = jobOfferRepository.findByNotifiedFalse();

        if (pending.isEmpty()) {
            log.info("No hay ofertas pendientes de notificar a Discord.");
            return 0;
        }

        log.info("Notificando {} oferta(s) pendiente(s) a Discord...", pending.size());
        int sentCount = discordNotificationClient.sendJobAlerts(pending);

        if (sentCount > 0) {
            // Marcamos como notified=true solo las que se enviaron correctamente
            for (int i = 0; i < sentCount && i < pending.size(); i++) {
                pending.get(i).setNotified(true);
            }
            jobOfferRepository.saveAll(pending.subList(0, sentCount));
            log.info("{} oferta(s) marcada(s) como notificadas en base de datos.", sentCount);
        }

        return sentCount;
    }

    /**
     * Expone el nombre del proveedor activo.
     * Usado por el Controller para incluirlo en respuestas REST informativas.
     *
     * @return Nombre del proveedor (ej. "remotive")
     */
    public String getProviderName() {
        return jobProvider.getProviderName();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Métodos de consulta (READ)
    // ─────────────────────────────────────────────────────────────────────────
    // Estos métodos son usados por el Controller para exponer la API REST.
    //
    // @Transactional(readOnly = true):
    //   Optimización de BD — Hibernate no hace flush() antes de cada query,
    //   mejorando el rendimiento en operaciones de solo lectura.

    /**
     * Devuelve todas las ofertas paginadas.
     *
     * Pageable lleva: número de página, tamaño y criterio de ordenación.
     * Ejemplo: GET /api/offers?page=0&size=10&sort=discoveredAt,desc
     *
     * @param pageable Parámetros de paginación y ordenación
     * @return Página de JobOffer
     */
    @Transactional(readOnly = true)
    public Page<JobOffer> findAllOffers(Pageable pageable) {
        return jobOfferRepository.findAll(pageable);
    }

    /**
     * Devuelve las últimas 10 ofertas descubiertas.
     * Usada por el endpoint GET /api/offers/latest para un vistazo rápido.
     *
     * @return Lista de las 10 JobOffer más recientes
     */
    @Transactional(readOnly = true)
    public List<JobOffer> findLatestOffers() {
        return jobOfferRepository.findTop10ByOrderByDiscoveredAtDesc();
    }

    /**
     * Calcula y devuelve las estadísticas actuales del bot.
     *
     * @return DTO con total de ofertas, pendientes, encontradas hoy y estado
     */
    public JobStatsDto getStats() {
        long total   = jobOfferRepository.count();
        long pending = jobOfferRepository.countByNotifiedFalse();

        // Rango de hoy: desde las 00:00:00 hasta las 23:59:59
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay   = startOfDay.plusDays(1);
        long today = jobOfferRepository.countDiscoveredBetween(startOfDay, endOfDay);

        String status = (total == 0) ? "Sin datos aun" : "Activo";

        return new JobStatsDto(total, pending, today, status);
    }
}
