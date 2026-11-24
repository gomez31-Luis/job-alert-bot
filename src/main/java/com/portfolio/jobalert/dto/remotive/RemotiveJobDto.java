package com.portfolio.jobalert.dto.remotive;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * DTO que representa una oferta de empleo individual en la respuesta de Remotive.
 *
 * CONCEPTOS CLAVE:
 * - Cada campo del Record se corresponde con un campo JSON de la API.
 * - @JsonProperty solo es necesario cuando el nombre JSON difiere del nombre Java
 *   (ej: "company_name" → companyName), o cuando queremos ser explícitos.
 * - Los campos que no nos interesan simplemente no se declaran: Jackson los ignora.
 *
 * Ejemplo de un job en la respuesta JSON de Remotive:
 * {
 *   "id": 2543012,
 *   "url": "https://remotive.com/remote-jobs/software-dev/java-junior-developer-2543012",
 *   "title": "Junior Java Developer",
 *   "company_name": "Acme Corp",
 *   "company_logo": "https://...",
 *   "category": "Software Development",
 *   "tags": ["java", "spring-boot", "backend"],
 *   "job_type": "full_time",
 *   "publication_date": "2024-11-20T14:30:00",
 *   "candidate_required_location": "Worldwide",
 *   "salary": "$50,000 - $70,000",
 *   "description": "<p>We are looking for...</p>"
 * }
 */
public record RemotiveJobDto(

        @JsonProperty("id")
        int id,

        @JsonProperty("url")
        String url,

        @JsonProperty("title")
        String title,

        @JsonProperty("company_name")
        String companyName,

        @JsonProperty("company_logo")
        String companyLogo,

        @JsonProperty("category")
        String category,

        /**
         * Lista de tecnologías/etiquetas asociadas a la oferta.
         * Remotive las devuelve como array JSON: ["java", "spring", "aws"]
         */
        @JsonProperty("tags")
        List<String> tags,

        @JsonProperty("job_type")
        String jobType,

        /**
         * Fecha de publicación en formato ISO-8601.
         * Ej: "2024-11-20T14:30:00"
         * La mantenemos como String aquí y convertimos a LocalDateTime en el Mapper
         * para mantener los DTOs libres de lógica de transformación.
         */
        @JsonProperty("publication_date")
        String publicationDate,

        /**
         * Ubicación o restricción geográfica de candidatos.
         * Ej: "Worldwide", "Europe", "USA only"
         */
        @JsonProperty("candidate_required_location")
        String candidateRequiredLocation,

        /**
         * Rango salarial como texto libre. No tiene formato estándar.
         * Ej: "$50,000 - $70,000", "€40k - €60k", null (si no lo especifican)
         */
        @JsonProperty("salary")
        String salary,

        /**
         * Descripción completa en HTML. La guardamos como texto.
         * En el mapper la limpiaremos para quitar las etiquetas HTML antes de persistir.
         */
        @JsonProperty("description")
        String description

) {}
