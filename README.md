# NestPoint — Short-Term Rental & Live Auction Platform

Full-stack short-term property rental platform developed as a BSc thesis project in Practical Computer Science at the University of Gdańsk. Users can list properties, book standard rentals, participate in real-time bidding auctions, chat over WebSockets, and explore listings on an interactive map.

> **Repository Note:** This is a sanitized public portfolio copy of our BSc thesis monorepo (secrets externalized to environment variables and configuration cleaned for public showcase).

---

## Authors & Roles

| Contributor | Primary Scope |
|---|---|
| **Marcin Pniewski** | Backend architecture & implementation (Java 17, Spring Boot 3.4, PostgreSQL, Redis, JWT/RBAC, STOMP WebSockets, `@Scheduled` jobs, Nominatim geocoding, Cloudinary uploads, Docker, JUnit/JaCoCo test suites) |
| **Piotr Stróżyk** | Frontend application (Next.js 15, React 19, TypeScript, NextAuth, Leaflet maps, React Query, Vitest test suites) & backend contributions |

---

## Architecture

```mermaid
flowchart LR
    Browser["Web Browser"] --> FE["Next.js 15 Frontend (:3000)"]
    FE -- "REST API + JWT" --> BE["Spring Boot 3.4 Backend (:8080)"]
    FE -- "STOMP / SockJS WebSockets" --> BE
    BE --> PG[("PostgreSQL 15")]
    BE --> RD[("Redis 7\n(WS session & auction state)")]
    BE --> OSM["OpenStreetMap Nominatim\n(Geocoding & GeoJSON)"]
    BE --> CLD["Cloudinary\n(Image Storage)"]
```

---

## Key Features

- **Role-Based Access Control & Auth:** Stateless JWT authentication with `OWNER`, `TENANT`, and `ADMIN` roles, plus token blacklisting on logout.
- **Standard Rentals & Multi-Criteria Filtering:** Search listings by location, price range, dates, amenities, and auction availability; paginated REST API with OpenAPI/Swagger UI.
- **Real-Time Property Auctions:** Owners schedule bidding windows on a calendar; tenants place live bids over STOMP/SockJS WebSockets backed by Redis, with bid cooldown enforcement and automatic rental creation for winners.
- **Real-Time Chat:** Direct WebSocket messaging unlocked between owner and tenant after booking confirmation.
- **Scheduled Background Jobs (`@Scheduled`):**
  - Daily rental lifecycle transitions (`PENDING` → `ACTIVE` → `COMPLETED`)
  - Payment deadline checks (every 5 minutes) and overdue fee penalties
  - Automatic blocking of accounts with unpaid fines (hourly)
  - Auction activation/completion processing (every 30 seconds) and participant cleanup (hourly)
- **Interactive Maps & Geocoding:** Forward and reverse geocoding with building polygon GeoJSON via OpenStreetMap Nominatim and Leaflet map views.
- **Media & Reviews:** Photo uploads via Cloudinary (with automatic local filesystem fallback when Cloudinary credentials are omitted) and post-stay tenant reviews.

---

## Tech Stack

- **Backend:** Java 17, Spring Boot 3.4, Spring Security, Spring Data JPA, MapStruct, Lombok, Springdoc OpenAPI (Swagger), JJWT, STOMP/SockJS WebSockets, JUnit 5, Mockito, H2 (tests), JaCoCo
- **Frontend:** Next.js 15, React 19, TypeScript, Tailwind CSS, TanStack React Query, NextAuth, Leaflet, Vitest
- **Infrastructure & Data:** PostgreSQL, Redis, Docker (multi-stage builds), Docker Compose

---

## Quick Start (Docker Compose)

1. Create your local environment file:
   ```bash
   cp .env.example .env
   ```
   Edit `.env` to set `POSTGRES_PASSWORD`, `ADMIN_REGISTRATION_SECRET`, `AUTH_SECRET` (min 48 chars), and `NEXTAUTH_SECRET`. **No external API keys are required** — if Cloudinary credentials are left blank, uploaded photos automatically use local storage served from `/uploads/**`.

2. Start all services:
   ```bash
   docker compose up --build
   ```

3. Open the app:
   - **Frontend:** http://localhost:3000
   - **Backend API:** http://localhost:8080
   - **Swagger UI:** http://localhost:8080/swagger-ui/index.html

### Creating an Admin Account

Send a `POST` request to `http://localhost:8080/register-admin` using the `ADMIN_REGISTRATION_SECRET` value configured in your `.env`:

```json
{
  "username": "admin",
  "email": "admin@example.com",
  "password": "your-strong-password",
  "firstName": "Admin",
  "lastName": "User",
  "phone": "123-456-789",
  "secretKey": "<value-of-ADMIN_REGISTRATION_SECRET>"
}
```

---

## Running Tests & Coverage

### Backend (JUnit 5 + JaCoCo)
```bash
cd backend
./mvnw test      # Run unit, controller, and WebSocket integration tests
./mvnw verify    # Generate JaCoCo report at target/site/jacoco/index.html
```

### Frontend (Vitest)
```bash
cd frontend
pnpm install
pnpm run test
pnpm run test:coverage
```

---

## Project Structure

```text
nestpoint/
├── backend/                  # Java 17 / Spring Boot 3.4 API & WebSocket server
│   ├── src/main/java/pl/ug/NestPoint/
│   │   ├── config/           # Redis, WebSocket, Swagger, Cloudinary configs
│   │   ├── controller/       # REST & WebSocket controllers
│   │   ├── domain/           # JPA entities & enums
│   │   ├── dto/              # Request/response & WebSocket DTOs
│   │   ├── mapper/           # MapStruct mappers
│   │   ├── repository/       # Spring Data JPA repositories
│   │   ├── security/         # JWT filter, SecurityConfig, RBAC permissions
│   │   └── service/          # Business logic, scheduled jobs, geocoding
│   ├── src/test/             # Unit, controller, and WebSocket integration tests
│   └── Dockerfile            # Multi-stage Maven + Alpine JRE build
├── frontend/                 # Next.js 15 / TypeScript client
│   ├── src/
│   ├── test/                 # Vitest component & hook tests
│   └── Dockerfile.prod       # Multi-stage production build
├── docker-compose.yml        # Full-stack local orchestration
└── .env.example              # Environment variable template
```
