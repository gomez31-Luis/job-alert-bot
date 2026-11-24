package com.portfolio.jobalert.domain;

/**
 * Enum que centraliza los proveedores de ofertas de empleo disponibles.
 */
public enum JobSource {

    ADZUNA("Adzuna"),
    REMOTIVE("Remotive"),
    ARBEITNOW("Arbeitnow"),
    JSEARCH("JSearch via RapidAPI");

    /** Nombre legible para usar en logs y en los mensajes de Discord. */
    private final String displayName;

    JobSource(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
