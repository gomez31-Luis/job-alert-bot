package com.portfolio.jobalert.dto.discord;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Campo individual del Embed de Discord.
 *
 * Campo name:   nombre del campo (encabezado en negrita)
 * Campo value:  contenido del campo
 * Campo inline: si true, el campo se muestra en la misma fila que otros inline=true
 *
 * Clase normal con Builder manual (sin Lombok) para compatibilidad con el IDE de Antigravity.
 */
public class DiscordEmbedField {

    @JsonProperty("name")
    private final String name;

    @JsonProperty("value")
    private final String value;

    @JsonProperty("inline")
    private final boolean inline;

    private DiscordEmbedField(Builder b) {
        this.name   = b.name;
        this.value  = b.value;
        this.inline = b.inline;
    }

    public String getName()   { return name; }
    public String getValue()  { return value; }
    public boolean isInline() { return inline; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String  name;
        private String  value;
        private boolean inline;

        public Builder name(String name)     { this.name = name; return this; }
        public Builder value(String value)   { this.value = value; return this; }
        public Builder inline(boolean v)     { this.inline = v; return this; }
        public DiscordEmbedField build()     { return new DiscordEmbedField(this); }
    }
}
