package com.portfolio.jobalert.client;

import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.dto.remotive.RemotiveResponseDto;
import com.portfolio.jobalert.service.JobMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * Cliente HTTP que consume la API pública de Remotive para obtener ofertas de empleo.
 *
 * API de Remotive (SIN autenticación):
 * GET https://remotive.com/api/remote-jobs
 *   Parámetros:
 *     - search    (String)  : Término de búsqueda. Ej: "java"
 *     - category  (String)  : Categoría de empleo. Ej: "software-dev"
 *     - limit     (int)     : Máximo de resultados por página. Máx: 100
 *
 * CONCEPTOS CLAVE:
 * - @Slf4j (Lombok): Genera automáticamente un campo estático `log` de tipo Logger.
 *   Usamos `log.info(...)`, `log.debug(...)`, `log.error(...)` en vez de System.out.println.
 *   En producción los logs van a fichero/Datadog/CloudWatch; System.out no.
 *
 * - @Component: Registra esta clase como bean de Spring. Es como @Service pero
 *   semánticamente más apropiado para clientes de infraestructura.
 *
 * - Inyección por constructor explícito con @Qualifier:
 *   Lombok @RequiredArgsConstructor NO propaga @Qualifier a los argumentos del
 *   constructor generado. Por eso usamos un constructor manual cuando necesitamos
 *   calificar qué bean concreto de RestClient inyectar.
 *
 * - @Value("${...}"): Inyecta valores de application.yml en campos.
 *   Estos campos NO son final (Spring los inyecta después del constructor).
 *
 * - RestClient API fluida:
 *   restClient.get()          → empieza una petición GET
 *     .uri(url, params)       → construye la URL con query params
 *     .retrieve()             → ejecuta la petición y prepara la respuesta
 *     .onStatus(...)          → manejo de errores HTTP
 *     .body(Class.class)      → deserializa el cuerpo JSON a la clase indicada
 */
@Component
public class RemotiveJobClient implements JobProvider {

    private static final Logger log = LoggerFactory.getLogger(RemotiveJobClient.class);

    private static final String PROVIDER_NAME = "remotive";
    private static final String CATEGORY = "software-dev";

    private final JobMapper jobMapper;
    private final RestClient restClient;

    /**
     * Constructor explícito necesario para aplicar @Qualifier al RestClient.
     * Lombok @RequiredArgsConstructor no transfiere @Qualifier a los parámetros
     * del constructor que genera, por lo que lo escribimos manualmente.
     */
    public RemotiveJobClient(JobMapper jobMapper,
                             @Qualifier("jobApiRestClient") RestClient restClient) {
        this.jobMapper = jobMapper;
        this.restClient = restClient;
    }

    @Value("${job-alert.apis.remotive.base-url}")
    private String baseUrl;

    @Value("${job-alert.technology:java}")
    private String technology;

    @Value("${job-alert.apis.remotive.limit:50}")
    private int limit;

    /**
     * Obtiene las últimas ofertas de empleo de Remotive filtrando por tecnología.
     *
     * Flujo:
     * 1. Construye la URL con parámetros de búsqueda.
     * 2. Realiza la petición GET con RestClient.
     * 3. Maneja errores HTTP (4xx, 5xx).
     * 4. Mapea la lista de DTOs a entidades del dominio usando JobMapper.
     * 5. Retorna la lista (vacía si falla, nunca null).
     *
     * @return Lista de JobOffer mapeadas al dominio.
     */
    @Override
    public List<JobOffer> fetchJobs() {
        log.info("Consultando API de Remotive. Búsqueda: '{}', Categoría: '{}', Límite: {}",
                technology, CATEGORY, limit);

        try {
            RemotiveResponseDto response = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("remotive.com")
                            .path("/api/remote-jobs")
                            .queryParam("search", technology)
                            .queryParam("category", CATEGORY)
                            .queryParam("limit", limit)
                            .build())
                    /*
                     * onStatus(): Manejo declarativo de errores HTTP.
                     * Si la API devuelve 4xx (error nuestro) o 5xx (error del servidor),
                     * lanzamos nuestra excepción personalizada con contexto útil.
                     */
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        // El handler de onStatus declara throws IOException; lo usamos como
                        // wrapper para nuestra excepción de dominio (que es RuntimeException).
                        throw new IOException("[" + PROVIDER_NAME + "] Error del cliente HTTP "
                                + res.getStatusCode() + ". Revisa la URL o los parámetros.");
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new IOException("[" + PROVIDER_NAME + "] El servidor de Remotive falló. HTTP "
                                + res.getStatusCode() + ". Reintentando en el próximo ciclo.");
                    })
                    // body() deserializa automáticamente el JSON a RemotiveResponseDto con Jackson
                    .body(RemotiveResponseDto.class);

            if (response == null || response.jobs() == null) {
                log.warn("Remotive devolvió una respuesta vacía o nula.");
                return Collections.emptyList();
            }

            log.info("Remotive devolvió {} ofertas. Mapeando a dominio...", response.jobCount());

            // Mapeamos cada RemotiveJobDto → JobOffer (entidad del dominio)
            List<JobOffer> offers = response.jobs().stream()
                    .map(jobMapper::fromRemotive)
                    .toList();  // toList() de Java 16+: devuelve lista inmutable

            log.info("Mapeadas {} ofertas de Remotive correctamente.", offers.size());
            return offers;

        } catch (JobProviderException e) {
            // Re-lanzamos nuestras propias excepciones sin envolver
            log.error("Error al consultar Remotive: {}", e.getMessage());
            return Collections.emptyList();
        } catch (Exception e) {
            // Capturamos cualquier otro error inesperado (timeout, conexión, etc.)
            log.error("Error inesperado al consultar Remotive: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }
}
