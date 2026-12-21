# API Gateway

A Java 25 Spring Boot API gateway built with Spring Cloud Gateway Server WebMVC. It acts as the single entry point for downstream microservices, routing requests via explicit static routes (Docker DNS or direct URLs) with virtual threads enabled.

## Tech Stack

- **Runtime:** Java 25 (Eclipse Temurin)
- **Framework:** Spring Boot 3.5.10, Spring Cloud 2025.0.0
- **Gateway:** Spring Cloud Gateway Server WebMVC
- **Monitoring & Caching:** Spring Boot Actuator (`health`, `info`), Caffeine 3.2.3
- **Build Tool:** Gradle Wrapper 9.3.0
- **Containerization:** Docker & Docker Compose (`eclipse-temurin:25-jdk-alpine`)
- **CI/CD:** GitHub Actions, Dependabot, Docker Hub, SonarQube Cloud

## Prerequisites

- **JDK 25**
- **Docker** and **Docker Compose** (for production deployment)
- **Git**

*(Gradle does not need to be installed globally — use the included `./gradlew` or `.\gradlew.bat` wrapper.)*

## Project Structure

```text
api-gateway/
├── .agents/skills/                   # Project AI coding skills
├── .github/
│   ├── dependabot.yml                # Weekly Gradle, Actions, and Docker updates
│   └── workflows/ci.yml              # CI build, test, and Docker Hub publish workflow
├── deployment/
│   ├── dev/
│   │   └── .env.example              # Dev environment template (copy to .env)
│   └── prod/
│       ├── .env.example              # Prod environment template (copy to .env)
│       └── docker-compose.yml        # Hardened prod API gateway stack
├── src/
│   └── main/
│       ├── java/com/elleined/api_gateway/
│       │   └── ApiGatewayApplication.java
│       └── resources/
│           └── application.properties
├── build.gradle
├── Dockerfile
├── settings.gradle
├── AGENTS.md
├── BRIEF.md
└── README.md
```

> **Note:** Local `.env` files (`deployment/dev/.env` and `deployment/prod/.env`) are gitignored. Copy them from the corresponding `.env.example` templates before running.

## Configuration & Environment Variables

### Application Variables

| Variable | Dev Default | Prod Example | Description |
| :--- | :--- | :--- | :--- |
| `PORT` | `8090` | `8091` | HTTP port the API Gateway listens on |
| `LOG_LEVEL` | `DEBUG` | `INFO` | Logging level for `com.elleined.api_gateway` |
| `ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:4173,http://localhost:4200,http://localhost:4201,http://localhost:4321,http://localhost:5173,http://localhost:5174,http://localhost:5175,http://localhost:6006,http://localhost:8000,http://localhost:8080,http://localhost:9000` | *(same or prod origins)* | Comma-separated CORS origins (**no spaces after commas**) |

### Docker Compose Variables

| Variable | Prod Default | Description |
| :--- | :--- | :--- |
| `IMAGE_TAG` | `latest` | Docker image tag for `elleined/api-gateway` |
| `CONTAINER_NAME` | `prod-api-gateway` | Container name |
| `TZ` | `Asia/Manila` | Container timezone |
| `UID` | `1000` | Host user ID for non-root container execution (`id -u`) |
| `GID` | `1000` | Host group ID for non-root container execution (`id -g`) |
| `NETWORK_NAME` | `prod-api-gateway-network` | Docker bridge network name |

## Setup & Running in Development Mode

The application provides zero-config defaults in `src/main/resources/application.properties` so it runs cleanly on port `8090` straight from your IDE.

1. **Copy the development environment template:**

   - **macOS / Linux:**
     ```bash
     cp deployment/dev/.env.example deployment/dev/.env
     ```
   - **Windows (PowerShell):**
     ```powershell
     Copy-Item deployment/dev/.env.example deployment/dev/.env
     ```

2. **Run the application from your IDE:**
   - Open the project in IntelliJ IDEA (or your Java IDE).
   - Locate `com.elleined.api_gateway.ApiGatewayApplication`.
   - In your Run Configuration, optionally load `deployment/dev/.env` as environment variables (the defaults match `deployment/dev/.env.example`).
   - Run `ApiGatewayApplication`.

3. **Verify health:**
   ```bash
   curl http://localhost:8090/actuator/health
   ```
   Expected response includes:
   ```json
   {"status":"UP"}
   ```

## Setup & Running in Production Mode (Docker)

1. **Create the production environment file:**
   ```bash
   cp deployment/prod/.env.example deployment/prod/.env
   ```

2. **Review and update `deployment/prod/.env`:**
   - `PORT=8091` (required)
   - `ALLOWED_ORIGINS` (required — comma-separated, **no spaces after commas**)
   - `IMAGE_TAG=latest`
   - `UID` and `GID`: set to match the host user owning any deployed resources (`id -u` and `id -g`) so the non-root, `read_only: true` container runs with proper ownership

3. **Pull image and start the container:**
   ```bash
   docker compose -f deployment/prod/docker-compose.yml --env-file deployment/prod/.env pull
   docker compose -f deployment/prod/docker-compose.yml --env-file deployment/prod/.env up -d
   ```

4. **Check status, logs, and health:**
   ```bash
   docker compose -f deployment/prod/docker-compose.yml ps
   docker compose -f deployment/prod/docker-compose.yml logs -f
   curl http://localhost:8091/actuator/health
   ```
   Expected response includes:
   ```json
   {"status":"UP"}
   ```

5. **Day-2 operations:**
   - Stop the container:
     ```bash
     docker compose -f deployment/prod/docker-compose.yml down
     ```
   - Update to the latest image:
     ```bash
     docker compose -f deployment/prod/docker-compose.yml --env-file deployment/prod/.env pull && docker compose -f deployment/prod/docker-compose.yml --env-file deployment/prod/.env up -d
     ```

## Access API Endpoints Easily

Add explicit routes in `src/main/resources/application.properties` pointing to each downstream service (using `localhost` in dev and Docker DNS container/service names on the shared network in prod):

```properties
spring.cloud.gateway.server.webmvc.routes[0].id=example-service
spring.cloud.gateway.server.webmvc.routes[0].uri=http://${EXAMPLE_SERVICE_HOST:localhost}:${EXAMPLE_SERVICE_PORT:8081}
spring.cloud.gateway.server.webmvc.routes[0].predicates[0]=Path=/example-service/**
spring.cloud.gateway.server.webmvc.routes[0].filters[0]=StripPrefix=1
```

Requests sent to `http://localhost:8090/example-service/<path>` are forwarded to the target service at `/<path>`.

---

## Code Quality

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/quality_gate?project=Elleined_api-gateway)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_api-gateway&metric=reliability_rating)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_api-gateway&metric=sqale_rating)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_api-gateway&metric=security_rating)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
