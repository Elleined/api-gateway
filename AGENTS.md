# AGENTS.md

Operational instructions for AI coding agents working in `api-gateway`.

## Stack & Commands

- **Language / Runtime:** Java 25 (Eclipse Temurin toolchain in `build.gradle`)
- **Framework:** Spring Boot 3.5.10, Spring Cloud 2025.0.0 (`spring-cloud-starter-gateway-server-webmvc`)
- **Other Libraries:** `spring-boot-starter-actuator`, `com.github.ben-manes.caffeine:caffeine:3.2.3`
- **Build Wrapper:** Gradle 9.3.0
  - Linux/macOS: `./gradlew build --no-daemon`
  - Windows: `.\gradlew.bat build --no-daemon`
- **Static Analysis:** No Error Prone / NullAway plugin is configured in `build.gradle`; code quality is tracked via SonarQube Cloud (`Elleined_api-gateway`).

## Architecture & Conventions

- Single-module Spring Boot app under package `com.elleined.api_gateway`.
- Entry point: `ApiGatewayApplication` annotated with `@SpringBootApplication` (no Eureka discovery client).
- Virtual threads are enabled (`spring.threads.virtual.enabled=true`).
- Routes should be declared explicitly via `spring.cloud.gateway.server.webmvc.routes` (or a `RouterFunction` bean) pointing to env-backed URLs (Docker DNS names in prod, `localhost` defaults in dev).
- Prefer constructor injection and concise Spring Boot configuration when adding filters, routes, or beans.
- Keep all environment-backed properties in `src/main/resources/application.properties` with dev-ready `${VAR:default}` fallbacks (`PORT:8090`, `LOG_LEVEL:DEBUG`).

## Critical Invariants & Security

- **Never commit `.env` files.** Only `.env.example` templates belong in Git.
- **No spaces in `ALLOWED_ORIGINS`.** Keep comma-separated origins tight without spaces after commas.
- **Production Docker hardening:** Keep `deployment/prod/docker-compose.yml` running non-root (`UID`/`GID`), `read_only: true`, `no-new-privileges:true`, `cap_drop: [ALL]`, `tmpfs: [/tmp:size=64m]`, `restart: unless-stopped`, memory/CPU limits, and `json-file` log rotation.
- **Healthcheck format:** Use `wget -q -O /dev/null http://127.0.0.1:${PORT}/actuator/health` (never `wget --spider` against container names).
- **Actuator exposure:** Keep only `health,info` exposed and `management.endpoints.access.default=read_only`.

## Testing & Skills

- Test runner: JUnit Platform (`useJUnitPlatform()`). Add unit and Spring Boot integration tests under `src/test/java/com/elleined/api_gateway/`.
- Do not add empty placeholder overrides (`PORT=`, `LOG_LEVEL=`) in `src/test/resources/application.properties`; rely on defaults in main properties or set explicit test values.
- Installed project skills in `.agents/skills/`:
  - `java-springboot`
  - `spring-boot-testing`
  - `java-junit`
  - `springboot-security`
  - `standardizing-spring-boot-repo`
