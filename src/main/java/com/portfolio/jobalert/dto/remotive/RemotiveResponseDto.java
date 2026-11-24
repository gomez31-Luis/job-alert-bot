package com.portfolio.jobalert.dto.remotive;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * DTO raíz que representa la respuesta completa de la API de Remotive.
 *
 * CONCEPTOS CLAVE - Java Records:
 * - Un Record es una clase inmutable y final que genera automáticamente:
 *   constructor canónico, getters (sin prefijo "get"), equals(), hashCode() y toString().
 * - Son PERFECTOS para DTOs porque un DTO nunca debería mutarse tras crearse.
 * - Sintaxis: en vez de "getJobCount()" el getter de un Record es simplemente "jobCount()".
 *
 * Respuesta real de la API (https://remotive.com/api/remote-jobs?search=java&limit=5):
 * {
 *   "job-count": 5,
 *   "jobs": [ { ... }, { ... } ]
 * }
 *
 * @JsonProperty("job-count"): Mapea el campo JSON "job-count" (con guion)
 * al campo del record "jobCount" (camelCase de Java). Jackson lo necesita
 * porque el guion no es válido como nombre de variable en Java.
 */
public record RemotiveResponseDto(

        @JsonProperty("job-count")
        int jobCount,

        @JsonProperty("jobs")
        List<RemotiveJobDto> jobs

) {}
