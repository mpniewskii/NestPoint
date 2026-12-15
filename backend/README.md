# NestPoint Backend

Java 17 / Spring Boot 3.4 backend for the NestPoint short-term rental and live auction platform.

See the root [README.md](../README.md) for architecture overview, full-stack Docker Compose setup, and environment variable configuration.

## Standalone Commands

```bash
# Run unit & integration tests (uses H2 in-memory DB)
./mvnw test

# Run tests with JaCoCo coverage report (target/site/jacoco/index.html)
./mvnw verify

# Run backend + PostgreSQL + Redis only (requires ../.env or local .env)
docker compose --env-file ../.env up --build
```
