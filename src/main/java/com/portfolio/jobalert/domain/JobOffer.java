package com.portfolio.jobalert.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entidad JPA que representa una oferta de empleo almacenada en base de datos.
 *
 * CONCEPTOS CLAVE:
 *
 * @Entity
 *   Le dice a JPA/Hibernate que esta clase se mapea a una tabla en la BD.
 *   Cada instancia de JobOffer = una fila en la tabla "job_offers".
 *
 * @Table
 *   Personaliza el nombre de la tabla y define índices para optimizar consultas.
 *   Los índices en external_id y source aceleran enormemente las búsquedas
 *   de deduplicación y de filtrado por proveedor.
 *
 * @Id / @GeneratedValue
 *   Define la clave primaria y su estrategia de generación.
 *   IDENTITY delega en la BD la generación del ID (SERIAL/BIGSERIAL en PostgreSQL).
 *
 * @Column
 *   Personaliza columnas: nombre en BD, nulabilidad, longitud, unicidad.
 *
 * @PrePersist
 *   Callback del ciclo de vida JPA: se ejecuta justo ANTES del primer INSERT.
 *   Garantiza que discoveredAt siempre tenga valor sin depender de la capa de servicio.
 *
 * POR QUÉ NO USAMOS LOMBOK AQUÍ:
 *   El IDE de Antigravity no puede resolver métodos generados por Lombok
 *   (@Getter, @Setter, @Builder, etc.) en tiempo de edición, lo que provoca
 *   subrayados rojos en TODAS las clases que usan JobOffer.
 *   Al escribir los métodos explícitamente el IDE los indexa correctamente.
 *
 * PATRÓN BUILDER MANUAL:
 *   Implementamos el patrón Builder interno (JobOffer.builder().title("...").build())
 *   compatible con el que genera Lombok, para no cambiar el resto del código.
 */
@Entity
@Table(
    name = "job_offers",
    indexes = {
        // Índice en external_id para búsquedas de deduplicación muy rápidas (O(log n))
        @Index(name = "idx_job_offer_external_id", columnList = "external_id", unique = true),
        // Índice en source para filtrar por proveedor (ej. "remotive")
        @Index(name = "idx_job_offer_source", columnList = "source")
    }
)
public class JobOffer {

    // ─────────────────────────────────────────────────────────────────────────
    // Campos / columnas de la tabla
    // ─────────────────────────────────────────────────────────────────────────

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * ID único del proveedor externo. Es la clave para evitar duplicados.
     * Ejemplo: el ID de la oferta en la API de Remotive.
     */
    @Column(name = "external_id", nullable = false, unique = true, length = 255)
    private String externalId;

    /**
     * Nombre que identifica la fuente/API de donde proviene esta oferta.
     * Ejemplo: "remotive", "adzuna"
     */
    @Column(name = "source", nullable = false, length = 50)
    private String source;

    @Column(name = "title", nullable = false, length = 500)
    private String title;

    @Column(name = "company", length = 255)
    private String company;

    @Column(name = "location", length = 255)
    private String location;

    /**
     * Descripción larga de la oferta. Se guarda en un TEXT (columna sin límite).
     * columnDefinition = "TEXT" evita el límite de 255 caracteres por defecto.
     */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "url", nullable = false, length = 2048)
    private String url;

    @Column(name = "salary_range", length = 100)
    private String salaryRange;

    /**
     * Tecnologías/etiquetas de la oferta en texto plano separado por comas.
     * Ejemplo: "java, spring, docker"
     */
    @Column(name = "tags", length = 500)
    private String tags;

    /**
     * Indica si esta oferta ya fue notificada a Discord.
     * Permite re-intentar notificaciones fallidas sin duplicar mensajes.
     */
    @Column(name = "notified", nullable = false)
    private boolean notified = false;

    /**
     * Fecha y hora en que se publicó la oferta según el proveedor externo.
     */
    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    /**
     * Fecha y hora en que nuestro bot detectó y guardó esta oferta.
     * Se rellena automáticamente antes del primer INSERT gracias a @PrePersist.
     * updatable = false → Hibernate nunca genera un UPDATE para esta columna.
     */
    @Column(name = "discovered_at", nullable = false, updatable = false)
    private LocalDateTime discoveredAt;

    // ─────────────────────────────────────────────────────────────────────────
    // Ciclo de vida JPA
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Se ejecuta justo ANTES de hacer el INSERT en la base de datos.
     * Garantiza que discoveredAt siempre tenga un valor.
     */
    @PrePersist
    protected void onPrePersist() {
        this.discoveredAt = LocalDateTime.now();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Constructor sin argumentos requerido por JPA/Hibernate
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * JPA necesita un constructor sin argumentos para instanciar entidades
     * al leerlas de la base de datos (mediante reflexión).
     * No lo usamos directamente en el código de la aplicación — usamos el Builder.
     */
    public JobOffer() {
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Constructor completo (usado internamente por el Builder)
    // ─────────────────────────────────────────────────────────────────────────

    private JobOffer(Builder builder) {
        this.id           = builder.id;
        this.externalId   = builder.externalId;
        this.source       = builder.source;
        this.title        = builder.title;
        this.company      = builder.company;
        this.location     = builder.location;
        this.description  = builder.description;
        this.url          = builder.url;
        this.salaryRange  = builder.salaryRange;
        this.tags         = builder.tags;
        this.notified     = builder.notified;
        this.publishedAt  = builder.publishedAt;
        this.discoveredAt = builder.discoveredAt;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Patrón Builder — reemplaza @Builder de Lombok
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Punto de entrada del patrón Builder.
     * Uso: JobOffer.builder().title("...").company("...").build()
     *
     * @return nueva instancia de Builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder interno que permite construir un JobOffer campo a campo.
     *
     * PATRÓN BUILDER:
     *   Resuelve el problema de constructores con muchos parámetros.
     *   Cada método del Builder devuelve 'this' (el propio Builder),
     *   lo que permite encadenar llamadas (fluent API):
     *   JobOffer.builder().title("x").company("y").build()
     */
    public static class Builder {
        private Long id;
        private String externalId;
        private String source;
        private String title;
        private String company;
        private String location;
        private String description;
        private String url;
        private String salaryRange;
        private String tags;
        private boolean notified = false;   // valor por defecto
        private LocalDateTime publishedAt;
        private LocalDateTime discoveredAt;

        private Builder() { }

        public Builder id(Long id)                         { this.id = id; return this; }
        public Builder externalId(String externalId)       { this.externalId = externalId; return this; }
        public Builder source(String source)               { this.source = source; return this; }
        public Builder title(String title)                 { this.title = title; return this; }
        public Builder company(String company)             { this.company = company; return this; }
        public Builder location(String location)           { this.location = location; return this; }
        public Builder description(String description)     { this.description = description; return this; }
        public Builder url(String url)                     { this.url = url; return this; }
        public Builder salaryRange(String salaryRange)     { this.salaryRange = salaryRange; return this; }
        public Builder tags(String tags)                   { this.tags = tags; return this; }
        public Builder notified(boolean notified)          { this.notified = notified; return this; }
        public Builder publishedAt(LocalDateTime t)        { this.publishedAt = t; return this; }
        public Builder discoveredAt(LocalDateTime t)       { this.discoveredAt = t; return this; }

        /**
         * Construye y retorna la instancia de JobOffer con los valores configurados.
         * @return nueva instancia de JobOffer
         */
        public JobOffer build() {
            return new JobOffer(this);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Getters y Setters — reemplazan @Getter y @Setter de Lombok
    // ─────────────────────────────────────────────────────────────────────────

    public Long getId()                      { return id; }
    public void setId(Long id)               { this.id = id; }

    public String getExternalId()            { return externalId; }
    public void setExternalId(String v)      { this.externalId = v; }

    public String getSource()                { return source; }
    public void setSource(String v)          { this.source = v; }

    public String getTitle()                 { return title; }
    public void setTitle(String v)           { this.title = v; }

    public String getCompany()               { return company; }
    public void setCompany(String v)         { this.company = v; }

    public String getLocation()              { return location; }
    public void setLocation(String v)        { this.location = v; }

    public String getDescription()           { return description; }
    public void setDescription(String v)     { this.description = v; }

    public String getUrl()                   { return url; }
    public void setUrl(String v)             { this.url = v; }

    public String getSalaryRange()           { return salaryRange; }
    public void setSalaryRange(String v)     { this.salaryRange = v; }

    public String getTags()                  { return tags; }
    public void setTags(String v)            { this.tags = v; }

    public boolean isNotified()              { return notified; }
    public void setNotified(boolean v)       { this.notified = v; }

    public LocalDateTime getPublishedAt()    { return publishedAt; }
    public void setPublishedAt(LocalDateTime v) { this.publishedAt = v; }

    public LocalDateTime getDiscoveredAt()   { return discoveredAt; }
    public void setDiscoveredAt(LocalDateTime v) { this.discoveredAt = v; }

    // ─────────────────────────────────────────────────────────────────────────
    // toString — reemplaza @ToString(exclude="description") de Lombok
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Excluimos 'description' del toString para no saturar los logs con texto largo.
     */
    @Override
    public String toString() {
        return "JobOffer{" +
                "id=" + id +
                ", externalId='" + externalId + '\'' +
                ", source='" + source + '\'' +
                ", title='" + title + '\'' +
                ", company='" + company + '\'' +
                ", location='" + location + '\'' +
                ", url='" + url + '\'' +
                ", tags='" + tags + '\'' +
                ", notified=" + notified +
                ", publishedAt=" + publishedAt +
                ", discoveredAt=" + discoveredAt +
                '}';
    }
}
