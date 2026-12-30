# Contributing Guide

See the root [CONTRIBUTING.md](../CONTRIBUTING.md) for the full branch, PR, CODEOWNERS review, status-check, and merge policy.

## Quick Verification Commands
- **Backend:** `cd backend && .\gradlew.bat test`
- **Frontend:** `cd frontend && npm run lint && npm test && npm run build`

## CI Pipeline (`.github/workflows/ci.yml`)
- `Backend tests`: `./gradlew test` (Testcontainers PostgreSQL)
- `Frontend build`: `npm ci`, `npm run lint`, `npm test`, `npm run build`
- `Docker build & seed integrity`: verifies 60+60 CSV rows and builds both Docker images
