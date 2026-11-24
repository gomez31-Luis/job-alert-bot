package com.portfolio.jobalert.client;

import com.portfolio.jobalert.domain.JobOffer;
import com.portfolio.jobalert.dto.discord.DiscordEmbed;
import com.portfolio.jobalert.dto.discord.DiscordEmbedField;
import com.portfolio.jobalert.dto.discord.DiscordEmbedFooter;
import com.portfolio.jobalert.dto.discord.DiscordWebhookPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente que envía notificaciones de ofertas de empleo al canal de Discord
 * mediante un Webhook (sin necesidad de crear un bot con token de sesión).
 *
 * CÓMO FUNCIONA UN WEBHOOK DE DISCORD:
 *   1. En Discord: Ajustes del canal → Integraciones → Crear Webhook → Copiar URL.
 *   2. La URL tiene el formato: https://discord.com/api/webhooks/{id}/{token}
 *   3. Hacemos POST a esa URL con un JSON que contiene el mensaje.
 *   4. Discord lo publica en el canal automáticamente.
 *   Sin autenticación de usuario, sin WebSocket, sin librería JDA.
 *
 * ESTRUCTURA DEL MENSAJE:
 *   Usamos "Embeds" de Discord: tarjetas enriquecidas con:
 *   - Título clicable (enlaza a la oferta)
 *   - Descripción corta
 *   - Campos inline (empresa, ubicación, salario)
 *   - Color de barra lateral (verde = nueva oferta)
 *   - Footer con la fuente y timestamp
 *
 * RATE LIMIT DE DISCORD:
 *   Discord permite ~30 mensajes/minuto por webhook.
 *   Si enviamos muchas ofertas a la vez, esperamos 2 segundos entre mensajes
 *   para evitar el error HTTP 429 (Too Many Requests).
 *
 * CONCEPTO - Código de respuesta 204:
 *   Discord devuelve HTTP 204 No Content cuando el webhook se procesa
 *   correctamente. No devuelve cuerpo. 200 sería incorrecto esperarlo.
 */
@Component
public class DiscordNotificationClient {

    private static final Logger log = LoggerFactory.getLogger(DiscordNotificationClient.class);

    // Verde Discord (#2ECC71). Convierte hex a decimal: Integer.parseInt("2ECC71", 16)
    private static final int COLOR_GREEN   = 0x2ECC71;
    // Número máximo de embeds por mensaje que permite Discord
    private static final int MAX_EMBEDS    = 10;
    // Pausa entre mensajes para respetar el rate limit del webhook
    private static final long RATE_LIMIT_MS = 2_000L;

    private static final DateTimeFormatter DISCORD_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final RestClient restClient;

    @Value("${job-alert.discord.webhook-url:https://discord.com/api/webhooks/test/token}")
    private String webhookUrl;

    public DiscordNotificationClient(
            @Qualifier("discordRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    // ─────────────────────── API pública ─────────────────────────────────────

    /**
     * Envía una sola oferta de empleo a Discord como Embed.
     *
     * @param offer La oferta a notificar.
     * @return true si Discord aceptó el mensaje (HTTP 204), false si falló.
     */
    public boolean sendJobAlert(JobOffer offer) {
        log.info("Enviando oferta a Discord: '{}'", offer.getTitle());

        DiscordWebhookPayload payload = DiscordWebhookPayload.builder()
                .username("🤖 Job Alert Bot")
                .embed(buildEmbed(offer))
                .build();

        return postToDiscord(payload);
    }

    /**
     * Envía una lista de ofertas a Discord, agrupadas en lotes de 10 embeds
     * (límite de Discord por mensaje). Pausa 2 segundos entre lotes.
     *
     * @param offers Lista de ofertas a notificar.
     * @return Número de ofertas enviadas con éxito.
     */
    public int sendJobAlerts(List<JobOffer> offers) {
        if (offers.isEmpty()) return 0;

        log.info("Enviando {} oferta(s) a Discord...", offers.size());
        int sent = 0;

        // Partimos la lista en sublistas de MAX_EMBEDS elementos (lotes)
        List<List<JobOffer>> batches = partition(offers, MAX_EMBEDS);

        for (List<JobOffer> batch : batches) {
            DiscordWebhookPayload.Builder payloadBuilder =
                    DiscordWebhookPayload.builder().username("🤖 Job Alert Bot");

            batch.forEach(offer -> payloadBuilder.embed(buildEmbed(offer)));

            boolean ok = postToDiscord(payloadBuilder.build());
            if (ok) {
                sent += batch.size();
                log.info("✓ Lote de {} oferta(s) enviado a Discord.", batch.size());
            } else {
                log.error("✗ Falló el envío de un lote de {} oferta(s) a Discord.", batch.size());
            }

            // Pausa entre lotes para no superar el rate limit
            if (batches.size() > 1) {
                sleepQuietly(RATE_LIMIT_MS);
            }
        }

        log.info("Notificación completada: {}/{} ofertas enviadas a Discord.", sent, offers.size());
        return sent;
    }

    // ─────────────────────── Construcción del Embed ───────────────────────────

    /**
     * Construye el Embed de Discord a partir de una JobOffer.
     * El resultado es el bloque visual que aparecerá en el canal.
     */
    private DiscordEmbed buildEmbed(JobOffer offer) {

        // Título: "Junior Java Developer @ Acme Corp" (clicable)
        String title = offer.getTitle() +
                (offer.getCompany() != null ? " @ " + offer.getCompany() : "");

        // Descripción: primeros 200 caracteres de la descripción para no saturar
        String description = truncate(offer.getDescription(), 200);

        // Timestamp para Discord (ISO-8601)
        String timestamp = offer.getPublishedAt() != null
                ? offer.getPublishedAt().format(DISCORD_TIMESTAMP)
                : offer.getDiscoveredAt() != null
                ? offer.getDiscoveredAt().format(DISCORD_TIMESTAMP)
                : null;

        // Construimos los campos del embed
        List<DiscordEmbedField> fields = buildFields(offer);

        return DiscordEmbed.builder()
                .title(title)
                .url(offer.getUrl())
                .description(description)
                .color(COLOR_GREEN)
                .fields(fields)
                .footer(DiscordEmbedFooter.builder()
                        .text("🤖 Job Alert Bot • " + capitalize(offer.getSource()))
                        .build())
                .timestamp(timestamp)
                .build();
    }

    /**
     * Construye los campos (key-value) del embed mostrando los datos relevantes.
     * Solo incluimos campos que tienen valor para evitar "N/A" en blanco.
     */
    private List<DiscordEmbedField> buildFields(JobOffer offer) {
        List<DiscordEmbedField> fields = new ArrayList<>();

        if (hasValue(offer.getCompany())) {
            fields.add(field("🏢 Empresa", offer.getCompany(), true));
        }
        if (hasValue(offer.getLocation())) {
            fields.add(field("📍 Ubicación", offer.getLocation(), true));
        }
        if (hasValue(offer.getSalaryRange())) {
            fields.add(field("💰 Salario", offer.getSalaryRange(), true));
        }
        if (hasValue(offer.getTags())) {
            // Ponemos tags en su propia línea (inline=false) porque puede ser largo
            fields.add(field("🏷️ Tecnologías", offer.getTags(), false));
        }

        return fields;
    }

    // ─────────────────────── HTTP + Utilidades ────────────────────────────────

    /**
     * Realiza el POST al Webhook de Discord y verifica el código de respuesta.
     * Discord devuelve HTTP 204 No Content en caso de éxito.
     */
    private boolean postToDiscord(DiscordWebhookPayload payload) {
        try {
            var response = restClient
                    .post()
                    .uri(webhookUrl)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();  // No esperamos cuerpo en la respuesta (204)

            boolean success = response.getStatusCode() == HttpStatus.NO_CONTENT
                           || response.getStatusCode().is2xxSuccessful();

            if (!success) {
                log.warn("Discord respondió con código inesperado: {}", response.getStatusCode());
            }
            return success;

        } catch (Exception e) {
            log.error("Error al enviar webhook a Discord: {}", e.getMessage(), e);
            return false;
        }
    }

    /** Divide una lista en sublistas de tamaño máximo 'size'. */
    private <T> List<List<T>> partition(List<T> list, int size) {
        List<List<T>> partitions = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            partitions.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return partitions;
    }

    /** Construye un DiscordEmbedField de forma concisa. */
    private DiscordEmbedField field(String name, String value, boolean inline) {
        return DiscordEmbedField.builder().name(name).value(value).inline(inline).build();
    }

    /** Trunca un texto a maxLength caracteres añadiendo "..." si se recorta. */
    private String truncate(String text, int maxLength) {
        if (text == null || text.isBlank()) return null;
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "...";
    }

    /** Capitaliza la primera letra de una cadena. */
    private String capitalize(String s) {
        if (s == null || s.isBlank()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Verifica si un campo tiene contenido real. */
    private boolean hasValue(String value) {
        return value != null && !value.isBlank();
    }

    /** Pausa el hilo actual sin propagar InterruptedException. */
    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
