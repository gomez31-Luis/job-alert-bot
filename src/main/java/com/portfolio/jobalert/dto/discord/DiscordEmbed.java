package com.portfolio.jobalert.dto.discord;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tarjeta enriquecida (Embed) de Discord.
 *
 * ESTRUCTURA VISUAL EN DISCORD:
 * ┌─────────────────────────────────┐
 * │ [barra de color] Título │
 * │ Descripción │
 * │ Campo1 Campo2 Campo3 │
 * │ ─────────────────────────────── │
 * │ 🤖 Footer text timestamp│
 * └─────────────────────────────────┘
 *
 * Clase normal con Builder manual (sin @Builder de Lombok ni @Singular)
 * para compatibilidad con el IDE de Antigravity.
 *
 * Reemplaza @Singular con método addField() que permite añadir campos uno a
 * uno.
 */
public class DiscordEmbed {

    @JsonProperty("title")
    private final String title;

    @JsonProperty("url")
    private final String url;

    @JsonProperty("description")
    private final String description;

    /** Color de la barra lateral izquierda. Verde = #2ECC71 = 3066993 en decimal */
    @JsonProperty("color")
    private final int color;

    @JsonProperty("fields")
    private final List<DiscordEmbedField> fields;

    @JsonProperty("footer")
    private final DiscordEmbedFooter footer;

    /**
     * Fecha en formato ISO-8601. Discord la formatea según el timezone del usuario.
     */
    @JsonProperty("timestamp")
    private final String timestamp;

    private DiscordEmbed(Builder b) {
        this.title = b.title;
        this.url = b.url;
        this.description = b.description;
        this.color = b.color;
        this.fields = Collections.unmodifiableList(new ArrayList<>(b.fields));
        this.footer = b.footer;
        this.timestamp = b.timestamp;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }

    public String getDescription() {
        return description;
    }

    public int getColor() {
        return color;
    }

    public List<DiscordEmbedField> getFields() {
        return fields;
    }

    public DiscordEmbedFooter getFooter() {
        return footer;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder manual que reemplaza @Builder + @Singular de Lombok.
     *
     * Para añadir campos uno a uno:
     * DiscordEmbed.builder()
     * .title("...")
     * .field(DiscordEmbedField.builder().name("x").value("y").build())
     * .field(DiscordEmbedField.builder().name("a").value("b").build())
     * .build()
     *
     * También acepta una lista completa con .fields(lista).
     */
    public static class Builder {
        private String title;
        private String url;
        private String description;
        private int color;
        private List<DiscordEmbedField> fields = new ArrayList<>();
        private DiscordEmbedFooter footer;
        private String timestamp;

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder color(int color) {
            this.color = color;
            return this;
        }

        public Builder footer(DiscordEmbedFooter f) {
            this.footer = f;
            return this;
        }

        public Builder timestamp(String timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        /** Añade un campo al embed (equivalente a @Singular .field()). */
        public Builder field(DiscordEmbedField field) {
            if (field != null)
                this.fields.add(field);
            return this;
        }

        /** Reemplaza toda la lista de campos. */
        public Builder fields(List<DiscordEmbedField> fields) {
            this.fields = fields != null ? new ArrayList<>(fields) : new ArrayList<>();
            return this;
        }

        public DiscordEmbed build() {
            return new DiscordEmbed(this);
        }
    }
}
