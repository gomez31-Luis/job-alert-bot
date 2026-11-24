package com.portfolio.jobalert.repository;

import com.portfolio.jobalert.domain.JobOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repositorio JPA para la entidad JobOffer.
 *
 * CONCEPTOS CLAVE:
 * - JpaRepository<T, ID>: Hereda decenas de métodos CRUD y de paginación listos para usar.
 * - Spring Data JPA genera la query SQL automáticamente a partir del nombre del método (Query DSL).
 *   Ej: "findByExternalId" → SELECT * FROM job_offers WHERE external_id = ?
 * - @Query con JPQL: Para queries más complejas que no se pueden expresar con el DSL de nombres.
 * - @Repository: Marca el bean como repositorio y activa la traducción de excepciones de JPA.
 */
@Repository
public interface JobOfferRepository extends JpaRepository<JobOffer, Long> {

    /**
     * Verifica si una oferta con ese ID externo ya existe en nuestra BD.
     * Es el método CRÍTICO de la deduplicación. Se usará en el servicio de procesamiento.
     *
     * SQL generado automáticamente:
     * SELECT COUNT(*) > 0 FROM job_offers WHERE external_id = ?
     */
    boolean existsByExternalId(String externalId);

    /**
     * Busca todas las ofertas que aún no han sido notificadas a Discord.
     * Útil si el webhook falla: el scheduler puede re-intentar sin re-descargar desde la API.
     *
     * SQL generado automáticamente:
     * SELECT * FROM job_offers WHERE notified = false
     */
    List<JobOffer> findByNotifiedFalse();

    /**
     * Cuenta cuántas ofertas pendientes de notificar existen (notified = false).
     * Más eficiente que findByNotifiedFalse().size() porque solo ejecuta SELECT COUNT(*).
     */
    long countByNotifiedFalse();

    /**
     * Encuentra las últimas N ofertas por fecha de descubrimiento.
     * Útil para estadísticas o comandos de resumen en Discord.
     *
     * SQL generado automáticamente:
     * SELECT * FROM job_offers ORDER BY discovered_at DESC LIMIT ?
     */
    List<JobOffer> findTop10ByOrderByDiscoveredAtDesc();

    /**
     * Cuenta las ofertas descubiertas hoy. Útil para el resumen diario.
     *
     * Usamos @Query con JPQL porque la condición de rango de fechas es más compleja
     * de expresar solo con el nombre del método.
     *
     * JPQL es similar a SQL pero opera sobre Entidades (JobOffer) no sobre tablas (job_offers).
     */
    @Query("SELECT COUNT(j) FROM JobOffer j WHERE j.discoveredAt >= :startOfDay AND j.discoveredAt < :endOfDay")
    long countDiscoveredBetween(@Param("startOfDay") LocalDateTime startOfDay,
                                @Param("endOfDay") LocalDateTime endOfDay);

    long countByDiscoveredAtBetween(LocalDateTime startOfDay, LocalDateTime endOfDay);

    /**
     * Busca ofertas de una fuente concreta que no hayan sido notificadas.
     * Permite reintentar notificaciones fallidas por proveedor.
     */
    List<JobOffer> findBySourceAndNotifiedFalse(String source);
}
