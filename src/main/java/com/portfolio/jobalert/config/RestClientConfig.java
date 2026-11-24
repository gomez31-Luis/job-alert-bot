package com.portfolio.jobalert.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Configuración de los beans RestClient del proyecto.
 *
 * Tenemos dos clientes HTTP con configuración diferente:
 *
 *  1. jobApiRestClient  → Para consumir APIs de empleo (Remotive, Adzuna...).
 *                         Timeout de lectura largo (10s) porque algunas APIs tardan.
 *
 *  2. discordRestClient → Para enviar Webhooks a Discord.
 *                         Timeout más corto (5s): Discord es rápido y si falla
 *                         queremos saberlo enseguida para reintentar.
 *
 * Por qué dos beans y no uno:
 *   - Configuración diferente (timeouts, headers base).
 *   - Si en el futuro añadimos autenticación (Bearer token) a alguna API,
 *     no queremos que ese header se filtre a las demás peticiones.
 *   - Facilita el testing: podemos mockear solo el cliente que necesitamos.
 */
@Configuration
public class RestClientConfig {

    /**
     * RestClient para las APIs de ofertas de empleo externas.
     * Timeout de lectura generoso (10s) por si las APIs tardan en responder.
     */
    @Bean(name = "jobApiRestClient")
    public RestClient jobApiRestClient(RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(10_000);

        return builder
                .requestFactory(factory)
                .defaultHeader("Accept", "application/json")
                .defaultHeader("User-Agent", "JobAlertBot/1.0 (Portfolio Project)")
                .build();
    }

    /**
     * RestClient dedicado para el Webhook de Discord.
     * Discord espera Content-Type: application/json en el cuerpo del POST.
     * Timeout de 5s: si Discord no responde, reintentaremos en el próximo ciclo.
     *
     * CONCEPTO - Por qué usamos RestClient.Builder directamente (sin inyectar el builder):
     *   Spring Boot autoconfigura un único RestClient.Builder compartido.
     *   Si ya lo usamos en jobApiRestClient(), llamar a .build() sobre él de nuevo
     *   en este bean podría heredar configuración no deseada del bean anterior.
     *   Por eso creamos un Builder fresco con RestClient.builder().
     */
    @Bean(name = "discordRestClient")
    public RestClient discordRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(5_000);

        return RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("User-Agent", "JobAlertBot/1.0 (Portfolio Project)")
                .build();
    }
}

