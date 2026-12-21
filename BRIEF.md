# Project Brief: API Gateway

## Purpose & Scope

`api-gateway` is a lightweight Spring Boot + Spring Cloud Gateway (WebMVC) service that acts as the single public entry point for Elleined microservices. It forwards requests to downstream services using explicit static routes (Docker DNS in production, `localhost` in development) without running a separate Eureka discovery server. It does not implement business logic, persistence, or OpenAPI documentation aggregation.

## Core Flows & Endpoints

- **Explicit Static Routing:** Downstream services are exposed via explicit `spring.cloud.gateway.server.webmvc.routes` rules (or `RouterFunction` beans) in `application.properties`, keeping only intentionally routed endpoints reachable.
- **Health & Metadata:** Actuator exposes read-only `health` (with details) and `info` endpoints at `/actuator/health` and `/actuator/info`. No custom context path is configured.

## Key Design Decisions

- **No Eureka Dependency:** Docker Compose bridge DNS handles service resolution directly, avoiding an extra discovery JVM container, startup chain, and automatic exposure of internal services.
- **Spring Cloud Gateway Server WebMVC + Virtual Threads:** Uses the servlet-based WebMVC gateway paired with `spring.threads.virtual.enabled=true` for simple, high-concurrency forwarding on Java 25.
- **Zero-Config Local Dev:** `application.properties` uses `${VAR:default}` placeholders so developers can launch `ApiGatewayApplication` directly from an IDE on port `8090` without loading `.env`.
- **Hardened Production Container:** Production Compose (`deployment/prod/docker-compose.yml`) runs `prod-api-gateway` non-root with a read-only filesystem, dropped Linux capabilities, `no-new-privileges`, `/tmp` tmpfs, resource limits, and rotated JSON logs.
- **Automated Hygiene:** Weekly grouped Dependabot PRs cover Gradle, GitHub Actions, and Docker with semver-major updates ignored; CI builds with `./gradlew build --no-daemon` and publishes `elleined/api-gateway:latest` on pushes to `main`.

## Operations Snapshot

- **Development:** Port `8090` (IDE run of `ApiGatewayApplication`).
- **Production:** Port `8091` via `deployment/prod/docker-compose.yml` with `deployment/prod/.env` (copied from `.env.example`), requiring `PORT` and `ALLOWED_ORIGINS`.
- **Known Gotchas:**
  - `ALLOWED_ORIGINS` must have no spaces after commas.
  - Local `.env` files are gitignored; keep changes synchronized with `.env.example`.
  - Downstream containers in prod must share the `prod-api-gateway-network` (or an external shared network) to be reachable by container/service name.
