# Legends Trump Cards

A server-authoritative cricket trump-card game built with React, Vite, TypeScript, Spring Boot, Java 21, PostgreSQL, and Flyway.

## Local development

```powershell
docker compose up -d postgres

cd backend
.\gradlew bootRun

cd ../frontend
npm run dev
```

## Verification

```powershell
cd backend
.\gradlew test

cd ../frontend
npm run build
```
