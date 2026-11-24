package com.portfolio.jobalert.client;

import com.portfolio.jobalert.domain.JobOffer;
import java.util.List;

/**
 * Interfaz que define el contrato para cualquier proveedor de ofertas de empleo.
 *
 * CONCEPTOS CLAVE - Patrón Strategy:
 * El Patrón Strategy define una familia de algoritmos (aquí: "estrategias de búsqueda
 * de empleo"), los encapsula en clases separadas e intercambiables, y los hace
 * independientes del cliente que los usa.
 *
 * En nuestro caso:
 *  - Interfaz (Strategy):        JobProvider
 *  - Implementaciones concretas: RemotiveJobClient, AdzunaJobClient (Fase futura)
 *  - Cliente que los usa:        JobProcessingService (Fase 3)
 *
 * Beneficios en este proyecto:
 *  1. El servicio de procesamiento NO sabe qué API está usando.
 *     Solo llama a provider.fetchJobs() y recibe una lista.
 *  2. Añadir una nueva fuente (ej. LinkedIn, Arbeitnow) = crear una nueva clase
 *     que implemente esta interfaz. Sin tocar nada más.
 *  3. Los tests pueden usar un mock de esta interfaz sin hacer llamadas HTTP reales.
 *
 * SOLID: Este diseño aplica el Principio Abierto/Cerrado (Open/Closed Principle):
 * el sistema está abierto a extensión (nuevos providers) y cerrado a modificación
 * (el código existente no cambia al añadir uno nuevo).
 */
public interface JobProvider {

    /**
     * Obtiene las ofertas de empleo del proveedor externo.
     *
     * @return Lista de JobOffer ya mapeadas al dominio. Nunca null (retorna lista vacía si falla).
     * @throws com.portfolio.jobalert.client.JobProviderException si hay un error irrecuperable.
     */
    List<JobOffer> fetchJobs();

    /**
     * Nombre único del proveedor. Usado para logs, métricas y en la columna 'source' de BD.
     * Ej: "remotive", "adzuna", "arbeitnow"
     *
     * @return identificador en minúsculas sin espacios.
     */
    String getProviderName();
}
