package com.portfolio.jobalert.dto.response;

import com.portfolio.jobalert.domain.JobOffer;
import java.time.LocalDateTime;

/**
 * DTO de salida que representa una oferta en la respuesta JSON de la REST API.
 *
 * CONCEPTOS CLAVE:
 * - Separamos la entidad JPA del contrato de la API REST.
 *   Si mañana cambia la BD (ej: renombramos una columna), el JSON que
 *   recibe el cliente no cambia. Son dos cosas independientes.
 *
 * - 'static of(JobOffer)' es un factory method: encapsula la conversión
 *   entidad → DTO dentro del propio DTO. Es un patrón limpio y muy legible:
 *   JobOfferResponseDto.of(offer)  ← se lee solo.
 *
 * - No exponemos campos internos como 'id' de BD por seguridad, pero sí
 *   el 'externalId' (ID del proveedor) que es público de todas formas.
 */
public record JobOfferResponseDto(
        Long id,
        String externalId,
        String source,
        String title,
        String company,
        String location,
        String url,
        String salaryRange,
        String tags,
        boolean notified,
        LocalDateTime publishedAt,
        LocalDateTime discoveredAt
) {
    /**
     * Factory method: convierte una entidad JobOffer en su DTO de respuesta.
     * Se llama así: JobOfferResponseDto.of(offer)
     */
    public static JobOfferResponseDto of(JobOffer offer) {
        return new JobOfferResponseDto(
                offer.getId(),
                offer.getExternalId(),
                offer.getSource(),
                offer.getTitle(),
                offer.getCompany(),
                offer.getLocation(),
                offer.getUrl(),
                offer.getSalaryRange(),
                offer.getTags(),
                offer.isNotified(),
                offer.getPublishedAt(),
                offer.getDiscoveredAt()
        );
    }
}
