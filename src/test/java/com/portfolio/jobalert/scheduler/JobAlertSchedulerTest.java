package com.portfolio.jobalert.scheduler;

import com.portfolio.jobalert.service.JobProcessingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

/**
 * Tests unitarios para JobAlertScheduler con Mockito.
 */
@ExtendWith(MockitoExtension.class)
class JobAlertSchedulerTest {

    @Mock
    private JobProcessingService jobProcessingService;

    @InjectMocks
    private JobAlertScheduler jobAlertScheduler;

    @Test
    @DisplayName("executeJobAlertScan invoca el servicio de procesamiento y notificación")
    void executeJobAlertScan_invokesProcessingService() {
        when(jobProcessingService.processAndNotifyNewOffers()).thenReturn(3);

        jobAlertScheduler.executeJobAlertScan();

        verify(jobProcessingService, times(1)).processAndNotifyNewOffers();
    }

    @Test
    @DisplayName("executeJobAlertScan captura excepciones sin propagar el error")
    void executeJobAlertScan_whenExceptionThrown_handlesGracefully() {
        when(jobProcessingService.processAndNotifyNewOffers())
                .thenThrow(new RuntimeException("Simulated error"));

        // No debe lanzar excepción
        jobAlertScheduler.executeJobAlertScan();

        verify(jobProcessingService, times(1)).processAndNotifyNewOffers();
    }
}
