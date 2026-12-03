# PawCare

A single-clinic veterinary practice SaaS starter with a responsive Angular workspace, Spring Boot API, Google OpenID Connect sign-in, PostgreSQL persistence, and Stripe subscription checkout.

## Features

- Google sign-in and logout, with a configurable platform administrator account.
- Email/password veterinarian registration with expiring email-verification links and secure password hashing.
- Veterinarian accounts are provisioned on first sign-in and must activate a Stripe subscription before accessing the workspace.
- Dashboard pages for appointments, patients, medical records, billing, inventory, and reports.
- PostgreSQL-backed create, list, and delete workflows for appointments, patients, medical records, invoices, and inventory items.
- Responsive layouts tuned for desktop first and mobile second.

## Local setup

Requirements: Java 25, Maven 3.9+, Node.js 24+, and npm 11+. Docker is not required for local development.

1. Start the backend with Maven:

   ```sh
   cd backend
   mvn spring-boot:run
   ```

   The local profile uses a persistent H2 database at `backend/data/pawcare`, so no database server or environment file is needed. Email verification links are shown in the registration response and backend log. Verified local accounts get an active demo subscription so the workspace can be exercised without Stripe.
2. In another terminal, start Angular:

   ```sh
   cd frontend
   npm install
   npm start
   ```

3. Open `http://localhost:4200`. Angular's development proxy forwards `/api`, `/login`, `/logout`, and OAuth routes to the API on port `8080`.

Google OAuth and Stripe are external integrations and require real credentials outside local development. For deployment, explicitly activate a non-local profile with `spring.profiles.active=production`, then configure standard Spring Boot properties (`spring.datasource.*`, `spring.mail.*`, `spring.security.oauth2.client.registration.google.*`, `stripe.*`, and `app.*`) through command-line arguments, deployment configuration, or a secret manager. Set `app.auth.google-enabled=true`, `app.mail.delivery=smtp`, `app.mail.expose-verification-link=false`, and `app.billing.local-active=false`; do not commit secrets. Serve the Angular app and proxy its API/OAuth paths through the same HTTPS origin.

Run backend tests with `cd backend && mvn test`.

## Application structure

- Angular API access is grouped into one injectable per concern under `frontend/src/app/core/`, `frontend/src/app/records/`, and `frontend/src/app/billing/`; pages delegate HTTP work to these services.
- Spring Boot code is grouped by feature under `backend/src/main/java/com/pawcare/`; controllers handle HTTP and authorization while services handle persistence and business operations.

## Notes

- Spring Boot manages Spring Security 7.x through its dependency BOM.
- The record API stores MVP workflow entries as typed practice records. Clinical production use should add a formal data-retention policy, audit history, normalized clinical entities, and a reviewed privacy/security posture before storing real patient data.
- The dashboard overview contains illustrative summary metrics. The CRUD list pages persist their records in PostgreSQL.
