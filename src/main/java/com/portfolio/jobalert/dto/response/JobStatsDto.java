package com.portfolio.jobalert.dto.response;

import java.util.Objects;

/**
 * DTO de respuesta para el endpoint GET /api/offers/stats.
 * Ofrece una visión rápida del estado del bot:
 * - totalOffers: total de ofertas en la base de datos
 * - pendingNotification: ofertas pendientes de enviar a Discord
 * - discoveredToday: ofertas descubiertas hoy
 * - status: estado del bot ("Activo" o "Sin datos aun")
 *
 * Implementado como clase Java estándar (con getters tradicionales y estilo record)
 * para máxima compatibilidad con el Language Server del IDE de Antigravity.
 */
public class JobStatsDto {

    private final long totalOffers;
    private final long pendingNotification;
    private final long discoveredToday;
    private final String status;

    public JobStatsDto() {
        this(0, 0, 0, "Sin datos aun");
    }

    public JobStatsDto(long totalOffers, long pendingNotification, long discoveredToday, String status) {
        this.totalOffers = totalOffers;
        this.pendingNotification = pendingNotification;
        this.discoveredToday = discoveredToday;
        this.status = status;
    }

    public static JobStatsDto of(long total, long pending, long today, String status) {
        return new JobStatsDto(total, pending, today, status);
    }

    // Getters estilo Bean (getCampo)
    public long getTotalOffers() {
        return totalOffers;
    }

    public long getPendingNotification() {
        return pendingNotification;
    }

    public long getDiscoveredToday() {
        return discoveredToday;
    }

    public String getStatus() {
        return status;
    }

    // Accessors estilo record (campo()) para compatibilidad total
    public long totalOffers() {
        return totalOffers;
    }

    public long pendingNotification() {
        return pendingNotification;
    }

    public long discoveredToday() {
        return discoveredToday;
    }

    public String status() {
        return status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        JobStatsDto that = (JobStatsDto) o;
        return totalOffers == that.totalOffers &&
                pendingNotification == that.pendingNotification &&
                discoveredToday == that.discoveredToday &&
                Objects.equals(status, that.status);
    }

    @Override
    public int hashCode() {
        return Objects.hash(totalOffers, pendingNotification, discoveredToday, status);
    }

    @Override
    public String toString() {
        return "JobStatsDto{" +
                "totalOffers=" + totalOffers +
                ", pendingNotification=" + pendingNotification +
                ", discoveredToday=" + discoveredToday +
                ", status='" + status + '\'' +
                '}';
    }
}
