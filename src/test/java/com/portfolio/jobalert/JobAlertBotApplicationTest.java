package com.portfolio.jobalert;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Test de integración que verifica la carga completa del contexto de Spring Boot.
 *
 * CONCEPTOS CLAVE:
 * - @SpringBootTest: Levanta el ApplicationContext completo de la aplicación.
 * - @ActiveProfiles("test"): Aplica application-test.yml (H2 en memoria),
 *   evitando depender de un PostgreSQL externo durante las pruebas.
 * - Garantiza que no existan dependencias circulares, beans faltantes o
 *   errores de configuración en las clases del proyecto.
 */
@SpringBootTest
@ActiveProfiles("test")
class JobAlertBotApplicationTest {

    @Test
    @DisplayName("El contexto de Spring Boot debe cargar correctamente con el perfil de test")
    void contextLoads() {
        // Si el contexto levanta sin lanzar excepciones, el test pasa exitosamente.
    }
}
