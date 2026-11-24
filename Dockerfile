# ============================================================
# Dockerfile Multi-Stage para Job Alert Bot (Spring Boot 3 + Java 21)
# ============================================================
# Stage 1: Compilación y empaquetado del JAR
# ============================================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copiamos archivos de dependencias y wrapper para aprovechar la caché de capas Docker
COPY .mvn .mvn
COPY mvnw pom.xml ./

# Descarga dependencias sin compilar el código fuente (capa en caché)
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B || true

# Copiamos el código fuente y empaquetamos el JAR excluyendo los tests unitarios
COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# ============================================================
# Stage 2: Imagen de ejecución ligera y segura (JRE)
# ============================================================
FROM eclipse-temurin:21-jre-alpine

LABEL maintainer="Portfolio Project"
LABEL description="Bot de alertas de empleo Java Junior para Discord"

WORKDIR /app

# Creamos un usuario no privilegiado por seguridad (Best Practice)
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copiamos el JAR empaquetado desde la etapa builder
COPY --from=builder /build/target/*.jar app.jar

# Asignamos permisos al usuario no root
RUN chown -R appuser:appgroup /app
USER appuser

# Puerto por defecto de Spring Boot
EXPOSE 8080

# Parámetros JVM optimizados para contenedores
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
