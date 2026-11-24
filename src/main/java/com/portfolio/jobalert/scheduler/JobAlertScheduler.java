package com.portfolio.jobalert.scheduler;

import com.portfolio.jobalert.service.JobProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Componente que ejecuta automáticamente la búsqueda y notificación de ofertas
 * en intervalos programados.
 *
 * CONCEPTOS CLAVE:
 * - @Component: Registra la clase como un bean gestionado por Spring.
 * - @Scheduled: Permite ejecutar un método periódicamente sin gestionar hilos manuales.
 *   Requiere que la aplicación tenga @EnableScheduling (configurado en JobAlertBotApplication).
 * - Expresión Cron en Spring:
 *   Patrón de 6 campos: (segundos minutos horas día-del-mes mes día-de-la-semana).
 *   Ejemplo: "0 0 9,15 * * MON-FRI" -> A las 9:00 y a las 15:00 de Lunes a Viernes.
 * - @ConditionalOnProperty:
 *   Permite encender o apagar el scheduler completo desde application.yml sin tocar código:
 *   job-alert.scheduler.enabled=false
 */
@Component
@ConditionalOnProperty(name = "job-alert.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class JobAlertScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobAlertScheduler.class);

    private final JobProcessingService jobProcessingService;

    /**
     * Constructor explícito — reemplaza @RequiredArgsConstructor de Lombok
     * para que el IDE de Antigravity resuelva los campos sin errores.
     */
    public JobAlertScheduler(JobProcessingService jobProcessingService) {
        this.jobProcessingService = jobProcessingService;
    }

    /**
     * Tarea programada principal.
     * Se ejecuta según la expresión cron configurada en application.yml.
     */
    @Scheduled(cron = "${job-alert.scheduler.cron:0 0 9,15 * * MON-FRI}")
    public void executeJobAlertScan() {
        log.info("⏰ [SCHEDULER] Iniciando ciclo automático de escaneo y alertas...");
        long startTime = System.currentTimeMillis();

        try {
            int notifiedCount = jobProcessingService.processAndNotifyNewOffers();
            long duration = System.currentTimeMillis() - startTime;
            log.info("⏰ [SCHEDULER] Ciclo completado en {} ms. {} oferta(s) notificada(s) a Discord.",
                    duration, notifiedCount);
        } catch (Exception e) {
            log.error("⏰ [SCHEDULER] Error inesperado en el ciclo automático: {}", e.getMessage(), e);
        }
    }
}
