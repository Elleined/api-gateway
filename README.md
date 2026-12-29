# API Gateway

A Java 25 Spring Boot API gateway built with Spring Cloud Gateway Server WebMVC. It acts as the single entry point for downstream microservices, routing requests via explicit static routes (Docker DNS or direct URLs) with virtual threads enabled.

## Overview

### What It Does

`api-gateway` sits in front of your microservices as the **single public HTTP entry point**. It receives incoming requests from clients (such as web or mobile frontends), applies centralized CORS rules (`CORSConfig`), and forwards matching requests to the appropriate downstream service.

It also exposes read-only Actuator endpoints (`/actuator/health` and `/actuator/info`) for monitoring and container health checks. It intentionally contains **no business logic, database/persistence layer, or OpenAPI aggregation**.

### Why We Need It

- **Single Entry Point for Clients:** Frontends talk to one base URL instead of tracking separate hosts and ports for every microservice.
- **Controlled Exposure:** Only explicitly routed paths are reachable from outside; internal services stay private inside the Docker network.
- **Centralized CORS:** Allowed origins, methods, headers, and credentials are configured once via `ALLOWED_ORIGINS` instead of being duplicated in every service.
- **Simpler Infrastructure:** Uses explicit static routes backed by Docker Compose bridge DNS (and `localhost` in dev), avoiding the operational overhead of a separate service discovery server.

### How It Works

```text
Client / Frontend
       │
       ▼
  API Gateway (dev :8090 / prod :8091)
   ├─ 1. Applies CORS rules (allowed origins, credentials, preflight cache)
   ├─ 2. Matches request against explicit static routes
   └─ 3. Forwards request on Java 25 virtual threads (WebMVC gateway)
       │
       ├──► Downstream Service A (e.g. http://service-a:port or localhost)
       └──► Downstream Service B (e.g. http://service-b:port or localhost)
```

1. **Zero-Config Dev vs. Env-Backed Prod:** Properties in `src/main/resources/application.properties` use `${VAR:default}` placeholders so the gateway runs locally on port `8090` straight from an IDE, while production overrides values through `deployment/prod/.env` on port `8091`.
2. **Explicit Static Routing:** Downstream services are wired through explicit `spring.cloud.gateway.server.webmvc.routes` rules in `application.properties` (or `RouterFunction` beans) pointing to environment-backed URLs.
3. **Shared Network in Production:** In Docker, downstream containers must share the `prod-api-gateway-network` (or an external shared network) so the gateway can reach them by container/service name.
4. **High-Concurrency Forwarding:** Runs Spring Cloud Gateway Server WebMVC with `spring.threads.virtual.enabled=true` to keep forwarding lightweight and straightforward.

## Tech Stack

- **Runtime:** Java 25 (Eclipse Temurin)
- **Framework:** Spring Boot 4.2.1, Spring Cloud 2026.0.1
- **Gateway:** Spring Cloud Gateway Server WebMVC
- **Monitoring:** Spring Boot Actuator (`health`, `info`)
- **Build Tool:** Gradle Wrapper 9.9.4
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
│   ├── main/
│   │   ├── java/com/elleined/api_gateway/
│   │   │   ├── ApiGatewayApplication.java
│   │   │   └── CORSConfig.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/com/elleined/api_gateway/
│           ├── ApiGatewayApplicationTests.java
│           └── CORSConfigTest.java
├── build.gradle
├── gradle.properties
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

1. **Copy the development environment template** (from inside `deployment/dev/`):

   - **macOS / Linux:**
     ```bash
     cp .env.example .env
     ```
   - **Windows (PowerShell):**
     ```powershell
     Copy-Item .env.example .env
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

Run these commands from inside `deployment/prod/`.

1. **Create the production environment file:**
   ```bash
   cp .env.example .env
   ```

2. **Review and update `.env`:**
   - `PORT=8091` (required)
   - `ALLOWED_ORIGINS` (required — comma-separated, **no spaces after commas**)
   - `IMAGE_TAG=latest`
   - `UID` and `GID`: set to match the host user owning any deployed resources (`id -u` and `id -g`) so the non-root, `read_only: true` container runs with proper ownership

3. **Pull image and start the container:**
   ```bash
   docker compose pull
   docker compose up -d
   ```

4. **Check status, logs, and health:**
   ```bash
   docker compose ps
   docker compose logs -f
   curl http://localhost:8091/actuator/health
   ```
   Expected response includes:
   ```json
   {"status":"UP"}
   ```

5. **Day-2 operations:**
   - Stop the container:
     ```bash
     docker compose down
     ```
   - Update to the latest image:
     ```bash
     docker compose pull && docker compose up -d
     ```

## Code Quality

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/quality_gate?project=Elleined_api-gateway)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_api-gateway&metric=reliability_rating)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_api-gateway&metric=sqale_rating)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_api-gateway&metric=security_rating)](https://sonarcloud.io/summary/overall?id=Elleined_api-gateway)
