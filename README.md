# Job Tracker

Free, open-source tracker for job applications: which resume you used, and status updates from email.
You always apply manually.

**Status:** early development.

## Run the backend

Requires Java 21, Maven and Docker.

1. Copy `.env.example` to `.env` and set a password.
2. From the project root: `docker compose up -d`
3. From `backend/`: `mvn spring-boot:run`
4. Open http://localhost:8080/actuator/health