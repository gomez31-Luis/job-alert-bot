package com.portfolio.jobalert.service;

import com.portfolio.jobalert.config.JobAlertProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Servicio responsable de decidir si una oferta de empleo pasa los criterios de filtrado.
 *
 * CONCEPTOS CLAVE - Responsabilidad Única (SRP):
 *   Esta clase tiene UNA sola responsabilidad: saber si una oferta es relevante.
 *   No sabe nada de BD, ni de APIs externas, ni de Discord. Solo filtra.
 *   Si los criterios cambian, solo cambia esta clase.
 *
 * LÓGICA DE FILTRADO (dos niveles, ambos deben cumplirse):
 *
 *   Nivel 1 — Keyword de seniority (al menos una debe aparecer):
 *     La oferta debe contener "junior", "jr", "trainee", "entry level", etc.
 *     en el título o en la descripción.
 *
 *   Nivel 2 — Tecnología (obligatorio):
 *     La oferta debe mencionar "java" en el título, descripción o tags.
 *
 * CONFIGURACIÓN:
 *   Las keywords y la tecnología se leen de JobAlertProperties (application.yml),
 *   por lo que puedes cambiarlas sin recompilar.
 *
 * CONCEPTO — Locale.ROOT en toLowerCase():
 *   Siempre usamos Locale.ROOT para conversiones a minúsculas en texto técnico,
 *   para evitar anomalías con idiomas con alfabetos especiales (p.ej. turco).
 */
@Service
public class JobFilterService {

    // Logger explícito — no se usa @Slf4j de Lombok para compatibilidad con el IDE
    private static final Logger log = LoggerFactory.getLogger(JobFilterService.class);

    // Propiedades inyectadas por constructor (inmutable, testeable)
    private final JobAlertProperties properties;

    /**
     * Constructor para inyección de dependencias.
     * Spring detecta automáticamente el único constructor y lo usa para inyectar.
     *
     * @param properties Configuración del bot leída de application.yml
     */
    public JobFilterService(JobAlertProperties properties) {
        this.properties = properties;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Método público principal
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Evalúa si una oferta cumple los criterios de filtrado (tecnología y seniority).
     * Mantiene compatibilidad con llamadas que no especifican ubicación.
     *
     * @param title       Título de la oferta (campo más importante, mayor peso).
     * @param description Descripción completa de la oferta (ya limpiada de HTML).
     * @param tags        Tags/tecnologías de la oferta como string separado por comas.
     * @return true si la oferta pasa el filtro y debe enviarse a Discord.
     */
    public boolean isRelevant(String title, String description, String tags) {
        return isRelevant(title, description, tags, null);
    }

    /**
     * Evalúa si una oferta cumple los TRES criterios de filtrado:
     *   1. Tecnología objetivo (ej. "java")
     *   2. Seniority (ej. "junior", "trainee", "jr", "entry level")
     *   3. Ubicación geográfica (ej. "mexico", "latam", "worldwide", etc.)
     *
     * @param title       Título de la oferta.
     * @param description Descripción completa de la oferta.
     * @param tags        Tags/tecnologías separados por comas.
     * @param location    Ubicación requerida por el empleador (ej. "Mexico", "LATAM", "Worldwide").
     * @return true si la oferta cumple los tres criterios.
     */
    public boolean isRelevant(String title, String description, String tags, String location) {
        // Normalizamos todo a minúsculas para comparaciones case-insensitive
        String titleLower       = toLower(title);
        String descriptionLower = toLower(description);
        String tagsLower        = toLower(tags);
        String locationLower    = toLower(location);

        boolean hasTechnology = containsTechnology(titleLower, descriptionLower, tagsLower);
        boolean hasSeniority  = containsSeniorityKeyword(titleLower, descriptionLower);
        boolean hasLocation   = containsLocation(locationLower, descriptionLower);

        if (log.isDebugEnabled()) {
            log.debug("Filtro — titulo: '{}' | tecnologia: {} | seniority: {} | ubicacion: {}",
                    title, hasTechnology, hasSeniority, hasLocation);
        }

        return hasTechnology && hasSeniority && hasLocation;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Métodos privados de filtrado
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Verifica si la tecnología configurada aparece en alguno de los campos.
     * El título tiene más peso semántico, pero también buscamos en descripción y tags.
     *
     * @param title       Título ya normalizado a minúsculas
     * @param description Descripción ya normalizada a minúsculas
     * @param tags        Tags ya normalizados a minúsculas
     * @return true si la tecnología aparece en alguno de los tres campos
     */
    private boolean containsTechnology(String title, String description, String tags) {
        // Leemos la tecnología de las propiedades; si no está configurada, usamos "java"
        String tech = (properties != null && properties.getTechnology() != null)
                ? properties.getTechnology().toLowerCase(Locale.ROOT)
                : "java";

        return contains(title, tech)
                || contains(tags, tech)
                || contains(description, tech);
    }

    /**
     * Verifica si ALGUNA de las keywords de seniority aparece en el título o descripción.
     *
     * Usamos Stream.anyMatch() — devuelve true en cuanto encuentra la primera coincidencia,
     * sin recorrer el resto de la lista (cortocircuito, más eficiente).
     *
     * @param title       Título ya normalizado a minúsculas
     * @param description Descripción ya normalizada a minúsculas
     * @return true si alguna keyword de seniority aparece en alguno de los dos campos
     */
    private boolean containsSeniorityKeyword(String title, String description) {
        List<String> keywords = (properties != null) ? properties.getKeywords() : null;

        if (keywords == null || keywords.isEmpty()) {
            log.warn("No hay keywords de seniority configuradas — toda oferta falla el filtro.");
            return false;
        }

        return keywords.stream()
                .filter(kw -> kw != null && !kw.isBlank())          // descartamos nulos/vacíos
                .map(kw -> kw.toLowerCase(Locale.ROOT))              // normalizamos a minúsculas
                .anyMatch(kw -> contains(title, kw) || contains(description, kw));
    }

    /**
     * Verifica si la ubicación de la oferta es compatible con México y Latinoamérica.
     * Acepta ubicaciones explícitas de México/LATAM y también ofertas "Worldwide",
     * "Anywhere" o "Remote" abiertas a candidatos globales.
     *
     * Si la oferta no especifica restricción de ubicación (null o vacía),
     * se asume compatible para no descartar ofertas remotas abiertas.
     *
     * @param location    Ubicación normalizada a minúsculas
     * @param description Descripción normalizada a minúsculas
     * @return true si la ubicación es compatible
     */
    private boolean containsLocation(String location, String description) {
        List<String> targetLocations = (properties != null) ? properties.getLocations() : null;

        // Si no hay lista de ubicaciones configurada o la oferta no restringe ubicación, pasa
        if (targetLocations == null || targetLocations.isEmpty() || location == null || location.isBlank()) {
            return true;
        }

        // Si la ubicación viene especificada (ej: "USA only", "Europe", "LATAM", "Mexico", "Worldwide"),
        // verificamos si coincide con alguna de las ubicaciones permitidas:
        return targetLocations.stream()
                .filter(loc -> loc != null && !loc.isBlank())
                .map(loc -> loc.toLowerCase(Locale.ROOT))
                .anyMatch(loc -> contains(location, loc));
    }

    /**
     * Null-safe: comprueba si 'text' contiene 'keyword'.
     * Retorna false si cualquiera de los dos es null, en lugar de lanzar NullPointerException.
     *
     * @param text    Texto donde buscar
     * @param keyword Palabra a buscar
     * @return true si text no es null y contiene keyword
     */
    private boolean contains(String text, String keyword) {
        return text != null && keyword != null && text.contains(keyword);
    }

    /**
     * Convierte a minúsculas con Locale.ROOT.
     * Retorna cadena vacía (no null) si el texto es null,
     * así los métodos que llaman a esto no necesitan comprobar null.
     *
     * @param text Texto a convertir
     * @return texto en minúsculas o "" si era null
     */
    private String toLower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }
}
