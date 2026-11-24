package com.portfolio.jobalert.service;

import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.dto.remotive.RemotiveJobDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper que transforma DTOs externos al dominio de nuestra aplicación.
 *
 * CONCEPTOS CLAVE:
 * - Separación de responsabilidades: El cliente HTTP (RemotiveJobClient) solo
 *   sabe hacer peticiones. El mapper solo sabe transformar datos. Dos clases,
 *   dos razones para cambiar. → Principio de Responsabilidad Única (SRP).
 *
 * - Por qué NO usar MapStruct aquí:
 *   MapStruct es una herramienta genial, pero para un portafolio es más valioso
 *   escribir el mapper a mano: demuestra que entiendes las transformaciones.
 *   Lo podríamos refactorizar a MapStruct como mejora futura.
 *
 * - Limpiar HTML: La descripción de Remotive viene con tags HTML (<p>, <ul>, etc.)
 *   Los limpiamos con una expresión regular simple antes de guardar.
 *
 * - Parseo defensivo de fechas: Si el formato de fecha de la API cambia o viene null,
 *   no queremos que toda la importación falle. Capturamos el error y usamos null.
 */
@Component
public class JobMapper {

    private static final Logger log = LoggerFactory.getLogger(JobMapper.class);

    private static final String SOURCE_REMOTIVE = "remotive";
    // Formato de fecha que usa Remotive: "2024-11-20T14:30:00"
    private static final DateTimeFormatter REMOTIVE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    /**
     * Transforma un RemotiveJobDto (DTO externo) a un JobOffer (entidad del dominio).
     *
     * @param dto El objeto recibido de la API de Remotive.
     * @return JobOffer listo para persistir en base de datos.
     */
    public JobOffer fromRemotive(RemotiveJobDto dto) {
        return JobOffer.builder()
                // El ID de la oferta en Remotive lo convertimos a String para externalId
                .externalId(String.valueOf(dto.id()))
                .source(SOURCE_REMOTIVE)
                .title(cleanText(dto.title()))
                .company(cleanText(dto.companyName()))
                // Usamos la ubicación requerida del candidato como "location"
                .location(cleanText(dto.candidateRequiredLocation()))
                .description(stripHtml(dto.description()))
                .url(dto.url())
                .salaryRange(dto.salary())
                // Convertimos la lista de tags ["java", "spring"] → "java, spring"
                .tags(joinTags(dto.tags()))
                .publishedAt(parseDate(dto.publicationDate()))
                // notified = false por defecto (definido en la entidad con @Builder.Default)
                .build();
    }

    // ─────────────────────────── Métodos auxiliares privados ───────────────────────────

    /**
     * Elimina todas las etiquetas HTML de un String.
     * Expresión regular: "<[^>]*>" coincide con cualquier tag HTML.
     *
     * Ej: "<p>Hello <b>world</b></p>" → "Hello world"
     */
    private String stripHtml(String html) {
        if (html == null || html.isBlank()) return null;
        return html
                .replaceAll("<[^>]*>", " ")  // Reemplaza tags por espacio
                .replaceAll("\\s{2,}", " ")  // Colapsa múltiples espacios
                .replaceAll("&nbsp;", " ")   // Entidad HTML "espacio no rompible"
                .replaceAll("&amp;", "&")    // Entidad HTML "&"
                .replaceAll("&lt;", "<")     // Entidad HTML "<"
                .replaceAll("&gt;", ">")     // Entidad HTML ">"
                .trim();
    }

    /**
     * Limpia un String de espacios extra. Retorna null si es null o vacío.
     * Se usa en campos de texto corto que no tienen HTML pero sí pueden tener
     * espacios innecesarios al principio o al final.
     */
    private String cleanText(String text) {
        if (text == null || text.isBlank()) return null;
        return text.trim();
    }

    /**
     * Convierte una lista de Strings a un String separado por comas.
     * Stream API: recorremos, filtramos nulos/vacíos y unimos.
     *
     * Ej: ["java", "spring-boot", "aws"] → "java, spring-boot, aws"
     */
    private String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return null;
        return tags.stream()
                .filter(tag -> tag != null && !tag.isBlank())
                .collect(Collectors.joining(", "));
    }

    /**
     * Parsea la fecha de publicación de Remotive (String → LocalDateTime).
     * Si el String es null, está vacío o tiene un formato inesperado,
     * retorna null en lugar de lanzar una excepción que aborte el proceso completo.
     *
     * CONCEPTO: Parseo defensivo. Un error en un campo no debe tumbar toda la importación.
     */
    private LocalDateTime parseDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        try {
            return LocalDateTime.parse(dateStr, REMOTIVE_DATE_FORMAT);
        } catch (DateTimeParseException e) {
            log.warn("No se pudo parsear la fecha '{}' con el formato esperado. Se guardará como null.", dateStr);
            return null;
        }
    }
}
