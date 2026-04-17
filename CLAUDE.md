# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Monorepo Structure

```
/
├── backend/    # Spring Boot API
├── frontend/   # React + Vite
└── compose.yaml
```

## Build & Run Commands

### Backend

```bash
cd backend

# Run the application
./mvnw spring-boot:run

# Build
./mvnw clean package

# Run all tests
./mvnw test

# Run a single test class
./mvnw test -Dtest=JobApplicationTests

# Run a single test method
./mvnw test -Dtest=JobApplicationTests#contextLoads
```

### Frontend

```bash
cd frontend

# Install dependencies
npm install

# Dev server (http://localhost:5173)
npm run dev

# Production build
npm run build

# Preview production build
npm run preview
```

## Local Development Dependencies

Start PostgreSQL and Redis before running the backend:

```bash
docker compose up -d
```

- PostgreSQL on port 5432
- Redis on port 6379
- Backend API on port 8080
- Frontend dev server on port 5173

## Architecture

**Spring Boot 4.0.5 / Java 21** job portal backend + **React 19 / Vite** frontend.

### Domain Model

`User` is the central entity implementing Spring Security's `UserDetails`. Each user has a `Role` (STUDENT, COMPANY, ADMIN) and `UserStatus` (ACTIVE, SUSPENDED, PENDING_VERIFICATION). Account enabled state is derived from status — suspended accounts are locked.

Users have optional one-to-one relationships with profile entities:
- `StudentProfile` — linked to a STUDENT-role user, holds name fields
- `CompanyProfile` — linked to a COMPANY-role user

### Technology Stack

| Concern | Technology |
|---|---|
| Web | Spring MVC (servlet) |
| Persistence | JPA/Hibernate + PostgreSQL |
| Security | Spring Security |
| Session | Spring Session JDBC |
| Caching | Spring Data Redis Reactive |
| Code gen | Lombok |
| Frontend | React 19 + Vite |

### Backend Package Structure

All code lives under `com.badsector.job`:
- `entity/` — JPA entities and enums
- `repository/` — Spring Data repositories (to be added)
- Services, controllers, DTOs not yet implemented