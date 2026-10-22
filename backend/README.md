# SkinCare AI — Backend (Spring Boot)

REST API for authentication (local + Google OAuth2), AI skin analysis, chatbot, forum, product catalog and
administration. See [`../PLAN.md`](../PLAN.md) for the overall architecture.

## Requirements
- JDK 17+
- PostgreSQL 16 (or Docker: `docker compose up -d postgres` from the repository root)

## Running locally

```bash
cd backend
./mvnw spring-boot:run
```

Without a local PostgreSQL, `./mvnw spring-boot:test-run` starts the app on an embedded PostgreSQL 16
(port 54329, data kept in `target/dev-postgres`).

Defaults (override with environment variables, see `../.env.example`):

| Variable | Default |
|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/skincare` / `skincare` / `skincare` |
| `AI_MOCK` | `true` — built-in mock AI, no Python service needed |
| `AI_SERVICE_URL` | `http://localhost:8000` (used when `AI_MOCK=false`) |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | `admin@skincare.local` / `Admin123!` — created at first start |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | placeholders — set them to enable Google login |
| `JWT_SECRET` | dev key — **must** be changed outside local development |
| `FRONTEND_URL` | `http://localhost:5173` (target of the Google login redirect) |

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

## Tests

```bash
./mvnw test
```

Integration tests run on H2 (PostgreSQL mode) with the mock AI; `PostgresSchemaTest` additionally runs the Flyway
migrations and Hibernate schema validation on an embedded PostgreSQL.

## Authentication
- **Local:** `POST /api/auth/register` or `POST /api/auth/login` → `{ accessToken, user, ... }`.
- **Google:** the frontend navigates to `http://localhost:8080/oauth2/authorization/google`. After consent the
  backend redirects to `{FRONTEND_URL}/oauth2/callback#token=<jwt>` (or `?error=...`). An existing local account
  with the same verified email is linked automatically.
- Send the token as `Authorization: Bearer <jwt>` on every request.
- Google Cloud Console redirect URI: `http://localhost:8080/login/oauth2/code/google`.

## AI service contract
When `AI_MOCK=false`, the backend calls the FastAPI service:
- `POST /api/v1/analyze` (multipart field `file`) → `{skin_type, skin_type_confidence, conditions[{name, confidence}], recommendations[], model_version}`
- `POST /api/v1/chat` `{messages[{role, content}], user_context{skin_type, concerns[]}}` → `{reply}`

## Package layout
```
com.skincareai
├── admin      stats, users, report moderation, content visibility, product CRUD
├── ai         AiClient (HTTP to FastAPI + mock)
├── analysis   skin analyses, image storage
├── auth       register / login / me
├── chat       conversations and messages
├── common     errors (ProblemDetail), paging
├── config     security, properties, OpenAPI, startup data
├── forum      posts, comments, likes, reports
├── product    product catalog used for recommendations
├── security   JWT, principal, Google OAuth2 handlers
├── skin       SkinType / SkinConcern enums
└── user       users and profile
```
