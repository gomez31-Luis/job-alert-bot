package com.portfolio.jobalert.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inicializador automático de base de datos PostgreSQL.
 *
 * CONCEPTOS CLAVE:
 * - ApplicationContextInitializer se ejecuta ANTES de que el pool de conexiones
 *   (HikariCP) y Hibernate intenten conectarse a la base de datos destino.
 * - Si la base de datos (ej. 'jobalertdb') no existe aún en PostgreSQL, se conecta
 *   temporalmente a la base de datos de administración del sistema ('postgres')
 *   y ejecuta 'CREATE DATABASE "jobalertdb"' automáticamente.
 * - En perfiles de prueba (ej. 'test' con H2 en memoria), se omite para no interferir.
 */
public class DatabaseAutoInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = LoggerFactory.getLogger(DatabaseAutoInitializer.class);
    private static final Pattern DB_NAME_PATTERN = Pattern.compile("jdbc:postgresql://[^/]+/([^?]+)");

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        Environment env = context.getEnvironment();

        // Omitir en tests con base de datos en memoria (H2)
        if (Arrays.asList(env.getActiveProfiles()).contains("test")) {
            return;
        }

        String datasourceUrl = env.getProperty("spring.datasource.url");
        if (datasourceUrl == null || !datasourceUrl.contains("postgresql")) {
            return;
        }

        String username = env.getProperty("spring.datasource.username", "postgres");
        String password = env.getProperty("spring.datasource.password", "1234");

        ensureDatabaseExists(datasourceUrl, username, password);
    }

    /**
     * Comprueba si la base de datos existe en el servidor PostgreSQL y la crea si falta.
     */
    public static void ensureDatabaseExists(String datasourceUrl, String username, String password) {
        try {
            Matcher matcher = DB_NAME_PATTERN.matcher(datasourceUrl);
            if (!matcher.find()) {
                return;
            }
            String targetDbName = matcher.group(1);

            // Construimos la URL apuntando a la base de datos del sistema 'postgres'
            String adminUrl = datasourceUrl.substring(0, matcher.start(1)) + "postgres";
            if (datasourceUrl.contains("?")) {
                adminUrl += datasourceUrl.substring(datasourceUrl.indexOf("?"));
            }

            log.info("Verificando existencia de la base de datos '{}' en PostgreSQL...", targetDbName);

            try (Connection conn = DriverManager.getConnection(adminUrl, username, password);
                 Statement stmt = conn.createStatement()) {

                String checkQuery = "SELECT 1 FROM pg_database WHERE datname = '" + targetDbName + "'";
                try (ResultSet rs = stmt.executeQuery(checkQuery)) {
                    if (!rs.next()) {
                        log.info("Base de datos '{}' no encontrada. Creándola automáticamente...", targetDbName);
                        stmt.executeUpdate("CREATE DATABASE \"" + targetDbName + "\"");
                        log.info("¡Base de datos '{}' creada exitosamente!", targetDbName);
                    } else {
                        log.info("Base de datos '{}' ya existe y está lista para conexiones.", targetDbName);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Verificación de base de datos finalizada: {}", e.getMessage());
        }
    }
}
