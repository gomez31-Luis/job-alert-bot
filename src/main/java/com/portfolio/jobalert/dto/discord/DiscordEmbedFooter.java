package com.portfolio.jobalert.dto.discord;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Footer del Embed de Discord.
 *
 * Aparece en la parte inferior del embed con texto e icono opcional.
 * Clase normal con Builder manual (sin Lombok) para compatibilidad con el IDE de Antigravity.
 */
public class DiscordEmbedFooter {

    @JsonProperty("text")
    private final String text;

    @JsonProperty("icon_url")
    private final String iconUrl;

    private DiscordEmbedFooter(Builder b) {
        this.text    = b.text;
        this.iconUrl = b.iconUrl;
    }

    public String getText()    { return text; }
    public String getIconUrl() { return iconUrl; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String text;
        private String iconUrl;

        public Builder text(String text)       { this.text = text; return this; }
        public Builder iconUrl(String iconUrl) { this.iconUrl = iconUrl; return this; }
        public DiscordEmbedFooter build()      { return new DiscordEmbedFooter(this); }
    }
}
