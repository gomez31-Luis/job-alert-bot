package com.portfolio.jobalert;

import com.portfolio.jobalert.config.DatabaseAutoInitializer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Punto de entrada principal de la aplicación Job Alert Bot.
 *
 * CONCEPTOS CLAVE:
 *
 * @SpringBootApplication
 *   Combinación de tres anotaciones en una:
 *   - @Configuration      → esta clase puede declarar @Bean
 *   - @EnableAutoConfiguration → Spring Boot configura automáticamente beans
 *                                según las dependencias en el classpath
 *   - @ComponentScan      → Spring escanea todos los @Component, @Service,
 *                           @Repository, @Controller en este paquete y subpaquetes
 *
 * @EnableScheduling
 *   Activa el soporte de tareas programadas (@Scheduled).
 *   Sin esta anotación los métodos @Scheduled en JobAlertScheduler
 *   nunca se ejecutarán, aunque estén correctamente anotados.
 *
 * DatabaseAutoInitializer
 *   Inicializador que corre ANTES de que HikariCP intente conectarse.
 *   Crea automáticamente la base de datos 'jobalertdb' en PostgreSQL
 *   si todavía no existe, evitando el error "no existe la base de datos".
 */
@SpringBootApplication
@EnableScheduling
public class JobAlertBotApplication {

    public static void main(String[] args) {
        // Creamos la aplicación de forma programática para poder registrar
        // el ApplicationContextInitializer ANTES de que Spring arranque.
        SpringApplication app = new SpringApplication(JobAlertBotApplication.class);
        app.addInitializers(new DatabaseAutoInitializer());
        app.run(args);
    }
}
