# Job Tracker dashboard

Angular dashboard with sign-in, registration, email verification, resend, and sign-in help screens.

## Local development

1. Start the Spring Boot backend on port 8080.
2. From `dashboard/`, run `npm ci`.
3. Run `npm start` and open http://localhost:5173.

The development proxy forwards `/api` requests to the backend. The backend's `FRONTEND_URL` should match the dashboard origin for verification links.

## Checks

Run `npm run typecheck` for Angular template and TypeScript checks and `npm run build` for a production bundle.

## Integration notes

The UI uses the four endpoints exposed by the current backend. The signed-in account is held in memory and is cleared on a page refresh. The backend currently has no password reset or social sign-in endpoints, so the help screen directs users to sign in or resend verification. Preview cards illustrate planned application features.
