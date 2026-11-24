package com.portfolio.jobalert.dto.discord;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Payload raíz enviado al Webhook de Discord.
 *
 * Discord acepta hasta 10 embeds por mensaje.
 *
 * JSON enviado:
 * {
 *   "username": "🤖 Job Alert Bot",
 *   "embeds":   [ { ... }, { ... } ]
 * }
 *
 * Clase normal con Builder manual (sin @Builder de Lombok ni @Singular)
 * para compatibilidad con el IDE de Antigravity.
 */
public class DiscordWebhookPayload {

    @JsonProperty("username")
    private final String username;

    @JsonProperty("embeds")
    private final List<DiscordEmbed> embeds;

    private DiscordWebhookPayload(Builder b) {
        this.username = b.username;
        this.embeds   = Collections.unmodifiableList(new ArrayList<>(b.embeds));
    }

    public String getUsername()          { return username; }
    public List<DiscordEmbed> getEmbeds() { return embeds; }

    public static Builder builder() { return new Builder(); }

    /**
     * Builder manual que reemplaza @Builder + @Singular de Lombok.
     *
     * Para añadir embeds uno a uno:
     *   DiscordWebhookPayload.builder()
     *       .username("🤖 Job Alert Bot")
     *       .embed(embed1)
     *       .embed(embed2)
     *       .build()
     *
     * También acepta una lista completa con .embeds(lista).
     */
    public static class Builder {
        private String username;
        private List<DiscordEmbed> embeds = new ArrayList<>();

        public Builder username(String username) { this.username = username; return this; }

        /** Añade un embed al payload (equivalente a @Singular .embed()). */
        public Builder embed(DiscordEmbed embed) {
            if (embed != null) this.embeds.add(embed);
            return this;
        }

        /** Reemplaza toda la lista de embeds. */
        public Builder embeds(List<DiscordEmbed> embeds) {
            this.embeds = embeds != null ? new ArrayList<>(embeds) : new ArrayList<>();
            return this;
        }

        public DiscordWebhookPayload build() { return new DiscordWebhookPayload(this); }
    }
}
