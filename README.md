# 🚀 Job Alert Bot - Portfolio Project

Bot automatizado desarrollado con **Spring Boot 3** y **Java 21** para rastreo, filtrado inteligente y notificación en tiempo real de ofertas laborales para desarrolladores **Java Junior** directamente a un canal de **Discord**.

---

## 📌 Características Principales

- **Consumo de APIs Externas:** Integración con la API pública de **Remotive** utilizando el moderno `RestClient` de Spring 6/Boot 3.
- **Filtrado Inteligente de 2 Niveles:**
  - *Nivel 1 (Seniority):* Detección de palabras clave (`junior`, `jr`, `trainee`, `entry level`).
  - *Nivel 2 (Tecnología):* Coincidencia estricta de tecnología (`java`, `spring`, etc.) en título, descripción o etiquetas.
- **Persistencia y Deduplicación:** Base de datos **PostgreSQL** con Spring Data JPA. Evita notificaciones duplicadas mediante claves externas e índices indexados.
- **Alertas Enriquecidas en Discord:** Generación de Discord Embeds con colores corporativos, enlaces directos, salario, ubicación y etiquetas formateadas, con control de *rate limiting*.
- **Automatización con Scheduler:** Tarea programada mediante expresiones Cron (`@Scheduled`) configurable sin tocar código.
- **API REST (Patrón MVC):** Endpoints para escaneo manual bajo demanda, consulta paginada de ofertas y métricas del sistema.
- **Suite de Pruebas Robusta:** 50 pruebas automatizadas (unitarias, slice tests con `@DataJpaTest` y `@WebMvcTest`, e integración completa con `@SpringBootTest`).
- **Containerización con Docker:** `Dockerfile` multi-stage optimizado y `docker-compose.yml` para levantar la aplicación y PostgreSQL en segundos.

---

## 🏗️ Arquitectura y Patrones

El proyecto sigue una arquitectura en capas limpia (**Controller - Service - Repository - Client**):

```
┌─────────────────────────────────────────────────────────────┐
│                       Discord Webhook                       │
└──────────────────────────────▲──────────────────────────────┘
                               │ (Notificaciones Embeds)
┌──────────────────────────────┴──────────────────────────────┐
│                  JobAlertBotApplication                      │
│                                                             │
│   ┌──────────────────┐             ┌────────────────────┐   │
│   │ REST Controller  │             │   Cron Scheduler   │   │
│   │ (/api/offers)    │             │   (@Scheduled)     │   │
│   └────────┬─────────┘             └─────────┬──────────┘   │
│            │                                 │              │
│            ▼                                 ▼              │
│       ┌──────────────────────────────────────────┐          │
│       │           JobProcessingService           │          │
│       └────┬─────────────────┬────────────────┬──┘          │
│            │                 │                │             │
│            ▼                 ▼                ▼             │
│   ┌─────────────────┐ ┌─────────────┐ ┌──────────────────┐  │
│   │ RemotiveClient  │ │ JobFilter   │ │  JobOfferRepo    │  │
│   │ (JobProvider)   │ │  Service    │ │ (PostgreSQL/H2)  │  │
│   └────────┬────────┘ └─────────────┘ └────────┬─────────┘  │
└────────────┼───────────────────────────────────┼────────────┘
             │                                   │
             ▼                                   ▼
    [ Remotive Public API ]             [ PostgreSQL Database ]
```

---

## 🔌 Endpoints de la API REST

Base URL: `http://localhost:8080/api/offers`

| Método | Endpoint | Descripción | Parámetros |
|---|---|---|---|
| `GET` | `/api/offers` | Lista paginada de todas las ofertas registradas | `page`, `size`, `sort` |
| `GET` | `/api/offers/latest` | Obtiene las 10 ofertas más recientes | Ninguno |
| `GET` | `/api/offers/stats` | Estadísticas globales (totales, hoy, pendientes) | Ninguno |
| `POST` | `/api/offers/scan` | Dispara escaneo manual inmediato y notifica a Discord | `?notify=true/false` |

---

## 🛠️ Requisitos Previos

- **JDK 21** o superior instalado.
- **Antigravity IDE** o cualquier entorno compatible con Maven/Java.
- **PostgreSQL** local o **Docker** instalado.
- Un Webhook de Discord generado en los ajustes de tu canal.

---

## 🚀 Cómo Ejecutar en Antigravity IDE

El proyecto incluye el wrapper de Maven (`mvnw` / `mvnw.cmd`), por lo que no requieres instalar Maven de forma global.

### 1. Configurar Base de Datos PostgreSQL
Crea la base de datos en tu PostgreSQL local:
```sql
CREATE DATABASE jobalertdb;
```

### 2. Configurar Variables de Entorno
Edita `src/main/resources/application.yml` o define la variable de entorno `DISCORD_WEBHOOK_URL` con tu webhook.

### 3. Ejecutar las Pruebas Automatizadas
Desde la terminal integrada de Antigravity:
```powershell
.\mvnw.cmd test
```

### 4. Iniciar la Aplicación
```powershell
.\mvnw.cmd spring-boot:run
```

---

## 🐳 Ejecución con Docker Compose

Si prefieres no instalar PostgreSQL localmente:

1. Copia el archivo de entorno:
   ```bash
   cp .env.example .env
   ```
2. Asigna tu `DISCORD_WEBHOOK_URL` en `.env`.
3. Levanta todos los servicios:
   ```bash
   docker-compose up --build -d
   ```
4. Para consultar los logs:
   ```bash
   docker-compose logs -f app
   ```

---

## 🧪 Estrategia de Testing

| Tipo de Test | Anotación / Herramienta | Qué se valida |
|---|---|---|
| **Context Load** | `@SpringBootTest`, `@ActiveProfiles("test")` | Arranque íntegro de la aplicación con H2 en memoria |
| **Capa Web (MVC)** | `@WebMvcTest`, `MockMvc` | Serialización JSON, status HTTP, enrutamiento |
| **Capa de Persistencia** | `@DataJpaTest` | Consultas JPA, índices, deduplicación con rollback automático |
| **Lógica de Negocio** | `JUnit 5`, `Mockito 5.23` | Orquestación, manejo de excepciones y stubs |
| **Propiedades Tipadas** | `Bean Validation (JSR-380)` | Validación Fail-Fast de configuración requerida |
