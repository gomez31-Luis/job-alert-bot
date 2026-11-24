package com.portfolio.jobalert.dto.response;

/**
 * DTO de respuesta para el endpoint POST /api/offers/scan.
 * Informa del resultado de un escaneo manual.
 */
public record ScanResultDto(
        String provider,
        int newOffersFound,
        int notifiedCount,
        String message
) {
    public static ScanResultDto of(String provider, int newOffers, int notified) {
        String msg = newOffers == 0
                ? "No se encontraron ofertas nuevas en este ciclo."
                : newOffers + " oferta(s) nueva(s) detectada(s) y " + notified + " enviada(s) a Discord.";
        return new ScanResultDto(provider, newOffers, notified, msg);
    }

    public static ScanResultDto of(String provider, int count) {
        return of(provider, count, 0);
    }
}

