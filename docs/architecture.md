# Architecture

## Purpose

Job Tracker records job applications and the resume used for each, then updates their status from recruiter emails. Users always apply manually. It runs as one public website.

## Current state

| Part | Technology | Status |
| --- | --- | --- |
| Backend API | Java 21, Spring Boot 4.1 | Authentication written, not yet verified |
| Database | PostgreSQL 17, Flyway | Users and auth tokens |
| Dashboard | Angular 19 | Planned |
| Chrome extension | TypeScript, Manifest V3 | Planned |
| Gmail reader | Google Apps Script | Planned |

## How the parts connect

```mermaid
flowchart LR
    D[Dashboard] --> API[Backend API]
    E[Chrome extension] --> API
    G[Apps Script in user's Gmail] --> API
    API --> DB[(PostgreSQL)]
    API --> F[(Resume storage)]
    API --> SMTP[Email provider]
    API <--> Google[Google sign-in]
```

## Backend packages

The backend is a single application, grouped by feature.

| Package | Responsibility |
| --- | --- |
| `config` | Security setup |
| `auth` | Registration, verification, login, tokens, Google sign-in |
| `user`, `resume`, `application` (planned) | Profile, resume files, applications |
| `email`, `review` (planned) | Email classification, matching, unclear cases |

## Data

- `users`: name, email, password hash (empty for Google-only accounts), verification state, Google ID.
- `auth_tokens`: hashed single-use tokens for verification, refresh and Google sign-in codes.
- `api_tokens`: reserved for the extension and script.
- Planned: `resumes`, `applications`, `status_events`, `processed_emails`.

## Authentication flows

**Email:** register → verification link by email → user enters password to confirm → login.

**Google:** `/oauth2/authorization/google` → Google → redirect to dashboard with a one-minute code → code exchanged for tokens.

**Sessions:** access tokens (JWT) last 15 minutes. Refresh tokens last 30 days and are replaced on each use.

## Planned flows

- **Capture:** the extension reads the job page, the user confirms, and the API saves the application with a resume snapshot.
- **Email update:** the script sends job emails, the API classifies and matches them, and unclear cases go to review. Automatic updates never move a status backwards.

## Key decisions

- **No auto-apply:** protects users' job-site accounts.
- **One backend, no microservices:** enough for this size.
- **Apps Script for Gmail:** avoids the website requesting Gmail access.