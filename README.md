# KrishiSaarthi – Farmer Advisory & Scheme-Access Copilot

KrishiSaarthi is an experimental modular monolith for farmer advisory and scheme-access workflows. It currently provides JWT-based farmer authentication, farmer profiles, conversation session management, a weather summary endpoint, a React-based multilingual chat interface, and a PM-KISAN domain/rule-metadata module. It is **not a production-ready product** and does not yet provide a complete assistant backend, PM-KISAN eligibility evaluation, evidence storage, or deployment pipeline.

> **Documentation baseline:** This README is written primarily against `origin/develop` (`d8d6bf2`). Branch differences are documented explicitly in [B. Project Status](#b-project-status). The PM-KISAN module is not currently on `develop`; it is documented in [K. PM-KISAN Module](#k-pm-kisan-module) from the feature branch/working-tree lineage.

## Table of Contents

- [A. Project Introduction](#a-project-introduction)
- [B. Project Status](#b-project-status)
- [C. Features](#c-features)
- [D. Technology Stack](#d-technology-stack)
- [E. System Architecture](#e-system-architecture)
- [F. Repository Structure](#f-repository-structure)
- [G. Database Design](#g-database-design)
- [H. API Documentation](#h-api-documentation)
- [I. Authentication and Authorization](#i-authentication-and-authorization)
- [J. External Integrations](#j-external-integrations)
- [K. PM-KISAN Module](#k-pm-kisan-module)
- [L. Environment Configuration](#l-environment-configuration)
- [M. Installation and Local Setup](#m-installation-and-local-setup)
- [N. Testing](#n-testing)
- [O. Development Workflow](#o-development-workflow)
- [P. Troubleshooting](#p-troubleshooting)
- [Q. Limitations and Roadmap](#q-limitations-and-roadmap)
- [R. Contribution and Project Information](#r-contribution-and-project-information)

---

## A. Project Introduction

### Project name

KrishiSaarthi

### One-line description

A Spring Boot and React application for farmer advisory, farmer profiles, conversation history, weather summaries, and PM-KISAN scheme metadata.

### Problem statement

Farmers often need reliable, local-language information about government schemes such as PM-KISAN, weather conditions, and farm practices. Scheme rules are complex, source-dependent, and easy to misinterpret. Advisory systems also need authentication, farmer context, conversation history, weather data, and clear separation between eligibility, evidence, payment, and administrative states.

### Why this project is needed

KrishiSaarthi explores a modular platform for these needs. It currently provides the foundational backend and frontend pieces: farmer accounts, JWT authentication, profiles, conversation session management, weather aggregation, a multilingual chat UI, and a PM-KISAN domain/rule-metadata model.

### Target users

- Farmers and farmer-facing advisory users.
- Developers and evaluators working on agricultural advisory systems.
- Contributors building PM-KISAN or weather advisory features.

### Main objectives

- Provide secure farmer registration and login.
- Store farmer profiles and location context.
- Persist conversation sessions and messages.
- Aggregate weather forecasts and alerts by farmer location.
- Model PM-KISAN facts, uncertainty, and source-linked rule metadata.
- Provide a multilingual frontend chat experience.

### Core value proposition

KrishiSaarthi separates user-facing advisory workflows from scheme-rule metadata and external data. It is designed as a modular monolith with clear package boundaries, standard API envelopes, Flyway-managed PostgreSQL schema, and documented limitations.

---

## B. Project Status

### Current development stage

KrishiSaarthi is in an early/experimental stage. It has implemented backend modules and a frontend chat interface, but it is not a complete end-to-end product. There is no assistant backend endpoint, no PM-KISAN eligibility evaluator, no evidence storage, and no production deployment configuration.

### Primary documented branch

This README uses `origin/develop` (`d8d6bf2`) as the primary baseline because it is the most integrated branch available. It includes authentication, farmer profiles, conversation sessions, weather, and the frontend chat UI.

### Important branch differences

| Branch / ref | Backend | Frontend | PM-KISAN | Java / port |
|---|---|---|---|---|
| `origin/develop` (`d8d6bf2`) | Auth, common, config, farmer, conversation, weather; Flyway V1–V4 | React Router chat UI, mock mode | Not present | Java 21 / 8080 |
| `origin/main` (`12653c6`) | Auth, common, config, farmer, conversation; Flyway V1–V4 | Vite starter, no router/API client | Not present | Java 21 / 8080 |
| Working tree `appmod/java-upgrade-...` (`6d270cd`) | Auth, common, config; Flyway V1/V2; PM-KISAN domain/rules | Vite starter | Domain records and rule metadata | Java 25 / 8081 |
| `origin/feature/member-3-pm-kisan` (`dc43431`) | Auth plus PM-KISAN domain and later evidence-normalization work | Not audited in detail | Domain/rules and evidence work | Not fully audited |

Do not assume that features listed for one branch are available together on another branch. In particular, PM-KISAN is not currently on `develop`, and the weather/chat frontend is not on `main`.

The current working tree is on `appmod/java-upgrade-20261228132901` (`6d270cd`), not on `develop`. Therefore, the working tree's Java 25 target, port 8081, Flyway V1/V2, and PM-KISAN domain/rules do not describe the `develop` baseline. Use Java 21 and port 8080 when documenting or running `main`/`develop`; use Java 25 and port 8081 only for the Java-upgrade working branch.

### Implemented features

- Farmer registration and login.
- JWT bearer authentication with BCrypt password hashing.
- Role-based access control for FARMER, AGRICULTURE_EXPERT, and ADMIN.
- Farmer profile create/get/update.
- Conversation session create/list/get/rename/archive.
- Paginated conversation message reading.
- Weather summary endpoint using WeatherAPI.com.
- Multilingual frontend chat UI on `develop`.
- PM-KISAN domain model and source-linked rule metadata on the feature/working-tree lineage.

### Partially implemented features

- Conversation messaging: sessions are persisted, but there is no HTTP endpoint to send messages.
- Assistant chat UI: the frontend calls `/api/v1/assistant/chat`, but no backend controller implements it.
- Weather: endpoint and mapping are implemented, but only one unit test exists and no frontend consumption was found.
- PM-KISAN: domain and metadata are implemented, but there is no evaluator, case API, persistence, or farmer-facing recommendation.

### Experimental modules

- Frontend chat UI on `develop` uses mock responses unless `VITE_USE_MOCK=true`.
- PM-KISAN rule metadata uses draft research labels and empty effective dates.
- Weather client uses a free-plan 3-day forecast and a provider-specific error mapping.

### Planned functionality

- Assistant backend endpoint and RAG/LLM integration.
- PM-KISAN eligibility evaluation, case management, evidence handling, and audit.
- File/evidence storage and scanning.
- Deployment automation, CI, and production operations.
- Refresh tokens, password reset, email verification, MFA, and account-security controls.

---

## C. Features

### 1. Authentication and accounts

- **What it does:** Registers farmers, authenticates credentials, and issues JWT access tokens.
- **Why it is needed:** All protected features require a verified farmer identity.
- **User interaction:** `POST /api/v1/auth/register` and `POST /api/v1/auth/login`.
- **Implementation:** `auth/controller/AuthController.java`, `auth/service/AuthService.java`, `auth/security/*`, `auth/entity/User.java`, `auth/entity/Role.java`.
- **Status:** Core registration/login implemented. No refresh, logout, password reset, email verification, or MFA.

### 2. Farmer profiles

- **What it does:** Stores and updates a farmer’s name, phone number, preferred language, state, district, and village.
- **Why it is needed:** Profiles provide user context and location input for weather and future advisory features.
- **User interaction:** `POST`, `GET`, and `PUT /api/v1/farmers/me/profile`.
- **Implementation:** `farmer/controller/FarmerProfileController.java`, `farmer/service/FarmerProfileService.java`, `farmer/entity/FarmerProfile.java`, `farmer/dto/*`, migration V3.
- **Status:** Implemented on `main`/`develop`. Own-profile access only; admin access is forbidden; cross-user access returns 404.

### 3. Conversation sessions

- **What it does:** Creates, lists, retrieves, renames, and archives conversation sessions.
- **Why it is needed:** Provides persistent conversation history and session lifecycle management.
- **User interaction:** `/api/v1/assistant/sessions` and related endpoints.
- **Implementation:** `conversation/controller/ConversationSessionController.java`, `conversation/service/ConversationSessionService.java`, `conversation/entity/ConversationSession.java`, `conversation/dto/*`, migration V4.
- **Status:** Session management implemented. There is no HTTP endpoint to send messages.

### 4. Conversation messages

- **What it does:** Reads paginated messages for a session and supports internal append methods for user/assistant messages.
- **Why it is needed:** Stores conversation content and metadata.
- **User interaction:** `GET /api/v1/assistant/sessions/{sessionId}/messages`.
- **Implementation:** `conversation/controller/ConversationMessageController.java`, `conversation/service/ConversationMessageService.java`, `conversation/entity/ChatMessage.java`, `conversation/dto/ChatMessageResponse.java`.
- **Status:** Read-only HTTP API. Message creation is not exposed through a controller.

### 5. Weather summary

- **What it does:** Returns current weather, 3-day forecast, alerts, source, attribution, and retrieval time for the authenticated farmer’s saved district/state.
- **Why it is needed:** Weather context is important for farm advisory.
- **User interaction:** `GET /api/v1/weather/summary`.
- **Implementation:** `weather/controller/WeatherController.java`, `weather/service/WeatherService.java`, `weather/client/WeatherApiClient.java`, `weather/config/*`, `weather/dto/*`, `weather/exception/*`.
- **Status:** Implemented on `develop` only. Requires a farmer profile and a valid WeatherAPI key. Only one unit test exists.

### 6. Multilingual frontend chat UI

- **What it does:** Provides a React chat interface with English, Hindi, and Marathi UI copy, example prompts, typing indicator, citation list, escalation banner, and status badge.
- **Why it is needed:** Gives users a simple advisory interface.
- **User interaction:** Browser chat interface at the frontend root route.
- **Implementation:** `frontend/src/pages/ChatPage.jsx`, `frontend/src/components/*`, `frontend/src/hooks/useChat.js`, `frontend/src/context/*`, `frontend/src/api/assistant.js`.
- **Status:** UI only. It calls a nonexistent backend endpoint and uses mock responses when `VITE_USE_MOCK=true`.

### 7. PM-KISAN domain and rule metadata

- **What it does:** Models case facts, uncertainty, family, land, interests, ownership events, and source-linked PM-KISAN rule metadata.
- **Why it is needed:** PM-KISAN eligibility is complex and must preserve uncertainty, source references, and historical limitations.
- **User interaction:** None currently; no HTTP API exists.
- **Implementation:** `schemes/pmkisan/domain/*`, `schemes/pmkisan/rules/*`, `pmkisan/rules.tsv`, `pmkisan/sources.tsv`, `DomainFoundationTest`, `RuleCatalogueTest`.
- **Status:** Domain and metadata only. No evaluator, case API, persistence, or farmer-facing recommendation.

---

## D. Technology Stack

| Category | Technology | Version / detail | Evidence |
|---|---|---|---|
| Backend language | Java | 21 on `main`/`develop`; 25 on working-tree HEAD | `pom.xml` `java.version` |
| Backend framework | Spring Boot | 4.2.1 | `pom.xml` parent |
| Backend build | Maven | 3.10.2 via wrapper | `mvnw`, `.mvn/wrapper/maven-wrapper.properties` |
| Web | Spring MVC, Springdoc OpenAPI | 3.3.1 | `pom.xml`, `config/OpenApiConfig.java` |
| Security | Spring Security, OAuth2 resource server, JWT HS256, BCrypt | — | `auth/security/*` |
| Data access | Spring Data JPA, Hibernate, PostgreSQL driver, Flyway, Lombok | — | `pom.xml`, entities, migrations |
| Database | PostgreSQL with pgvector | Image `pgvector/pgvector:pg17` | `docker-compose.yml`, V1 |
| Caching | Caffeine | `weatherForecast` cache | `weather/config/WeatherCacheConfig.java` |
| HTTP client | Spring `RestClient` | — | `weather/client/WeatherApiClient.java` |
| Frontend language | JavaScript/JSX | — | `frontend/src/*` |
| Frontend framework | React | 19.3.1 | `frontend/package.json` |
| Frontend routing | React Router | 7.18.8 on `develop` | `develop:frontend/package.json` |
| Frontend build | Vite | 8.4.5 | `frontend/package.json` |
| Frontend lint | Oxlint | 1.98.0 | `frontend/package.json` |
| Testing | JUnit 5, Spring Boot test, MockMvc, Mockito | — | Test sources |
| Deployment/container | Docker Compose for PostgreSQL only | — | `docker-compose.yml` |
| CI | None found | — | No tracked `.github/workflows` |

---

## E. System Architecture

KrishiSaarthi is a modular monolith. The frontend is a separate SPA that calls the backend over JSON. There is no API gateway, message queue, object store, vector database usage beyond the pgvector extension, or separate AI service.

```mermaid
flowchart LR
    Browser[Browser / React SPA] --> Frontend[React + Vite]
    Frontend -->|JSON REST| Backend[Spring Boot modular monolith]
    Backend --> DB[(PostgreSQL 17 + pgvector)]
    Backend --> WeatherAPI[WeatherAPI.com]
    Backend -. planned .-> Assistant[Assistant / RAG / LLM]
    Backend -. planned .-> Storage[Object storage / evidence audit]
    Frontend -. mock mode .-> Mock[Mock assistant responses]
```

### Layers

- **Frontend:** React SPA, routing, chat UI, API client, mock responses.
- **Controller layer:** REST controllers and request validation.
- **Service layer:** business logic, transactions, ownership checks, external integration orchestration.
- **Persistence layer:** Spring Data JPA repositories and Hibernate entities.
- **Database:** PostgreSQL with Flyway migrations.
- **External integrations:** WeatherAPI.com. Planned integrations include LLM/RAG and object storage.

### Request flow

1. The browser sends an HTTP request to the frontend or backend.
2. The frontend calls the backend through `fetch` or Vite dev proxy.
3. Spring Security validates the JWT when required.
4. A controller validates the request DTO.
5. A service performs business logic inside a transaction.
6. A repository reads or writes PostgreSQL.
7. The controller returns `ApiResponse<T>` or `ApiErrorResponse`.

### Registration and login flow

```mermaid
sequenceDiagram
    participant C as Client
    participant AC as AuthController
    participant AS as AuthService
    participant UR as UserRepository
    participant TS as TokenService
    C->>AC: POST /api/v1/auth/register or /login
    AC->>AS: register(request) or login(request)
    AS->>UR: findByEmail / existsByEmail
    AS->>AS: BCrypt hash or verify password
    AS->>UR: save user
    AS->>TS: generateAccessToken(user)
    TS-->>AS: JWT
    AS-->>AC: AuthResponse
    AC-->>C: ApiResponse<AuthResponse>
```

### Weather flow

```mermaid
sequenceDiagram
    participant C as Client
    participant WC as WeatherController
    participant WS as WeatherService
    participant FR as FarmerProfileRepository
    participant WAC as WeatherApiClient
    participant EXT as WeatherAPI.com
    C->>WC: GET /api/v1/weather/summary
    WC->>WS: getWeatherSummary(userId)
    WS->>FR: findByUser_Id(userId)
    FR-->>WS: FarmerProfile
    WS->>WAC: getForecast(location, 3)
    WAC->>EXT: GET /forecast.json
    EXT-->>WAC: JSON
    WAC-->>WS: JsonNode
    WS-->>WC: WeatherSummaryResponse
    WC-->>C: ApiResponse<WeatherSummaryResponse>
```

### Conversation flow

```mermaid
sequenceDiagram
    participant C as Client
    participant CC as ConversationSessionController
    participant CS as ConversationSessionService
    participant CR as ConversationSessionRepository
    C->>CC: POST /api/v1/assistant/sessions
    CC->>CS: createSession(userId, request)
    CS->>CR: save(session)
    CR-->>CS: ConversationSession
    CS-->>CC: ConversationSessionResponse
    CC-->>C: ApiResponse<ConversationSessionResponse>
```

Conversation messages are currently read through `GET /api/v1/assistant/sessions/{sessionId}/messages`. There is no HTTP endpoint to send messages.

---

## F. Repository Structure

```text
/
├── README.md
├── .env.example
├── .gitignore
├── docker-compose.yml
├── docs/
│   ├── api-guidelines.md
│   └── member-3/
│       ├── M0_REPOSITORY_ASSESSMENT.md
│       ├── M0_SHARED_PLATFORM_CONTRACT.md
│       ├── M0_INTEGRATION_DECISION_REGISTER.md
│       ├── M0_GAP_AND_DEPENDENCY_REPORT.md
│       ├── M0_COMPLETION_REPORT.md
│       ├── M1_COMPLETION_REPORT.md
│       ├── M1_DOMAIN_MODEL.md
│       ├── M1_RULE_MODELLING_SPECIFICATION.md
│       └── M1_RULE_TRACEABILITY_MATRIX.md
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   ├── .mvn/wrapper/maven-wrapper.properties
│   └── src/
│       ├── main/java/com/krishisaarthi/backend/
│       │   ├── BackendApplication.java
│       │   ├── auth/
│       │   ├── common/
│       │   ├── config/
│       │   ├── farmer/
│       │   ├── conversation/
│       │   ├── weather/
│       │   └── schemes/pmkisan/       # feature/working-tree lineage
│       │       ├── domain/
│       │       └── rules/
│       ├── main/resources/
│       │   ├── application.properties
│       │   ├── db/migration/V1__enable_pgvector_extension.sql
│       │   ├── db/migration/V2__create_users_table.sql
│       │   ├── db/migration/V3__create_farmer_profiles_table.sql
│       │   ├── db/migration/V4__create_conversation_tables.sql
│       │   └── pmkisan/rules.tsv, sources.tsv
│       └── test/java/
└── frontend/
    ├── package.json
    ├── package-lock.json
    ├── vite.config.js
    ├── index.html
    └── src/
        ├── App.jsx
        ├── main.jsx
        ├── api/
        ├── components/
        ├── context/
        ├── hooks/
        └── pages/
```

### Important files and directories

- `README.md`: project documentation (this file).
- `.env.example`: root environment template.
- `docker-compose.yml`: PostgreSQL 17 with pgvector only.
- `docs/api-guidelines.md`: shared API conventions.
- `docs/member-3/`: PM-KISAN audit, domain, rule, and traceability documentation.
- `backend/pom.xml`: Maven dependencies and Java target.
- `backend/src/main/resources/application.properties`: backend configuration.
- `backend/src/main/resources/db/migration/`: Flyway migrations.
- `backend/src/main/resources/pmkisan/`: PM-KISAN rule and source TSV files.
- `frontend/src/App.jsx`: frontend entry component.
- `frontend/vite.config.js`: Vite configuration and dev proxy.

Generated or local-only folders such as `node_modules`, `target`, `.kilo`, `.vscode`, `.claude`, and `.github/modernize` are not part of the tracked repository structure.

---

## G. Database Design

### Database technology

PostgreSQL 17 with the pgvector extension. Flyway manages migrations, and Hibernate uses `ddl-auto=validate`.

### Migration strategy

Flyway runs on startup from `classpath:db/migration`. Migrations must be additive; applied migrations must not be edited or renamed. Hibernate validates the schema against entities but does not create it.

### Implemented tables

| Table | Purpose | Key constraints |
|---|---|---|
| `users` | Authenticated platform users | UUID PK; unique lowercased email; role check; timestamps |
| `farmer_profiles` | Farmer profile and location | UUID PK; unique `user_id`; FK to `users` with cascade; language check |
| `conversation_sessions` | Conversation sessions | UUID PK; FK to `users`; status check; language check; indexes |
| `chat_messages` | Stored messages | UUID PK; FK to `conversation_sessions`; sender/content checks; JSONB metadata; indexes |

There are no PM-KISAN tables, no vector columns, no evidence tables, and no audit tables.

### Relationships

```mermaid
erDiagram
    users ||--o| farmer_profiles : "has"
    users ||--o{ conversation_sessions : "owns"
    conversation_sessions ||--o{ chat_messages : "contains"

    users {
        uuid id PK
        varchar email
        varchar password_hash
        varchar role
        boolean enabled
        timestamptz created_at
        timestamptz updated_at
    }

    farmer_profiles {
        uuid id PK
        uuid user_id FK
        varchar full_name
        varchar phone_number
        varchar preferred_language
        varchar state
        varchar district
        varchar village
        timestamptz created_at
        timestamptz updated_at
    }

    conversation_sessions {
        uuid id PK
        uuid user_id FK
        varchar title
        varchar status
        varchar language_code
        timestamptz created_at
        timestamptz updated_at
        timestamptz last_message_at
    }

    chat_messages {
        uuid id PK
        uuid session_id FK
        varchar sender
        text content
        jsonb metadata
        timestamptz created_at
    }
```

### Database connection

The backend connects to `jdbc:postgresql://localhost:5432/krishisaarthi` using `DB_USER` and `DB_PASSWORD`. The database name is hardcoded in `application.properties`; Docker Compose creates the database using `DB_NAME`. These values must match. The pgvector extension is enabled by V1, but no vector columns are used.

---

## H. API Documentation

All paths are under `/api/v1` unless noted. Successful responses use `ApiResponse<T>`. Errors use `ApiErrorResponse`.

### Authentication

| Method | Endpoint | Auth | Request | Success | Errors |
|---|---|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | `{ "email": "...", "password": "..." }` | 201 `AuthResponse` | 400 validation, 409 duplicate email |
| POST | `/api/v1/auth/login` | Public | `{ "email": "...", "password": "..." }` | 200 `AuthResponse` | 400 validation, 401 invalid credentials |

`AuthResponse` contains `userId`, `email`, `role`, `accessToken`, `tokenType` (`"Bearer"`), and `expiresAt`.

### Farmer profile

| Method | Endpoint | Auth | Request | Success | Errors |
|---|---|---|---|---|---|
| POST | `/api/v1/farmers/me/profile` | FARMER | `FarmerProfileRequest` | 201 `FarmerProfileResponse` | 400 validation, 403 wrong role, 409 duplicate profile |
| GET | `/api/v1/farmers/me/profile` | FARMER | — | 200 `FarmerProfileResponse` | 403 wrong role, 404 missing profile |
| PUT | `/api/v1/farmers/me/profile` | FARMER | `FarmerProfileRequest` | 200 `FarmerProfileResponse` | 400 validation, 403 wrong role, 404 missing profile |

`FarmerProfileRequest` fields: `fullName` (1–120), `phoneNumber` (optional, valid phone format), `preferredLanguage`, `state` (1–100), `district` (1–100), `village` (1–120).

### Conversation sessions

| Method | Endpoint | Auth | Request | Success | Errors |
|---|---|---|---|---|---|
| POST | `/api/v1/assistant/sessions` | Authenticated | `{ "title": "...", "languageCode": "en" }` | 201 `ConversationSessionResponse` | 400 validation |
| GET | `/api/v1/assistant/sessions?page=0&size=10` | Authenticated | Query params | 200 `PageResponse<ConversationSessionResponse>` | 400 invalid page/size |
| GET | `/api/v1/assistant/sessions/{sessionId}` | Authenticated | Path param | 200 `ConversationSessionResponse` | 404 not found/owner mismatch |
| PATCH | `/api/v1/assistant/sessions/{sessionId}` | Authenticated | `{ "title": "..." }` | 200 `ConversationSessionResponse` | 400 validation, 404 not found/owner mismatch |
| POST | `/api/v1/assistant/sessions/{sessionId}/archive` | Authenticated | — | 200 `ConversationSessionResponse` | 404 not found/owner mismatch |

Pagination defaults: sessions page 0, size 10, max 50; messages page 0, size 20, max 50.

### Conversation messages

| Method | Endpoint | Auth | Request | Success | Errors |
|---|---|---|---|---|---|
| GET | `/api/v1/assistant/sessions/{sessionId}/messages?page=0&size=20` | Authenticated | Query params | 200 `PageResponse<ChatMessageResponse>` | 400 invalid page/size, 404 not found/owner mismatch |

There is **no POST message endpoint**. `ConversationMessageService` has internal append methods but no controller exposes them.

### Weather

| Method | Endpoint | Auth | Request | Success | Errors |
|---|---|---|---|---|---|
| GET | `/api/v1/weather/summary` | Authenticated | — | 200 `WeatherSummaryResponse` | 404 missing profile, 422 location not found, 502 provider failure, 503 quota/unavailable |

### Other routes

| Path | Access | Notes |
|---|---|---|
| `/api/v1/assistant/chat` | Intended only | **No backend controller exists**; frontend calls it |
| `/api/v1/admin/**` | ADMIN | No controllers currently |
| `/api/v1/expert/**` | AGRICULTURE_EXPERT or ADMIN | No controllers currently |
| `/actuator/health/**` | Public | Other Actuator endpoints require authentication |
| `/v3/api-docs/**`, `/swagger-ui/**` | Public | Swagger UI and OpenAPI JSON |

### API examples

Example values in this section are placeholders and must be replaced. Do not use them as real credentials or tokens.

Register:

```json
POST /api/v1/auth/register
Content-Type: application/json

{
  "email": "farmer@example.com",
  "password": "FarmSecure123"
}
```

Successful response:

```json
{
  "success": true,
  "message": "Registration successful",
  "data": {
    "userId": "00000000-0000-0000-0000-000000000000",
    "email": "farmer@example.com",
    "role": "FARMER",
    "accessToken": "<jwt>",
    "tokenType": "Bearer",
    "expiresAt": "2027-01-02T15:30:00Z"
  },
  "timestamp": "2027-01-02T15:15:00Z"
}
```

Error response:

```json
{
  "timestamp": "2027-01-02T15:15:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/v1/auth/register",
  "fieldErrors": {
    "email": "Enter a valid email address"
  }
}
```

### OpenAPI

Swagger UI is available at `/swagger-ui.html` and OpenAPI JSON at `/v3/api-docs` when security permits. Controller-level operation descriptions are limited in the current code.

---

## I. Authentication and Authorization

### Registration and login flow

1. The client posts credentials to `/api/v1/auth/register` or `/api/v1/auth/login`.
2. `AuthService` trims and lowercases the email.
3. Registration checks for an existing email, hashes the password with BCrypt, creates a `FARMER` user, and saves it.
4. Login uses Spring `AuthenticationManager` and `CustomUserDetailsService` to verify the password.
5. `TokenService` creates a JWT with issuer, subject (user UUID), email, role, JWT ID, issued-at, and 15-minute expiry.
6. The client sends `Authorization: Bearer <token>` on protected requests.

### Token and session handling

- Authentication is stateless.
- There are no refresh tokens, logout endpoints, token revocation, or key rotation.
- JWT secret must be Base64 with at least 32 decoded bytes.
- Issuer is validated as `krishisaarthi`.
- No audience claim is set or validated.

### Role-based access control

- `FARMER`: farmer profile endpoints.
- `AGRICULTURE_EXPERT` or `ADMIN`: `/api/v1/expert/**` (no controllers currently).
- `ADMIN`: `/api/v1/admin/**` (no controllers currently).
- Any authenticated user: conversation and weather endpoints.

### Object-level authorization

- Farmer profile uses the JWT subject.
- Conversation sessions use `findByIdAndUser_Id`, so another user’s session returns 404.
- Weather uses the caller’s farmer profile.
- There is no tenant, State, case, or reviewer authorization model.

### Security limitations

- No MFA, email verification, password reset, or account lockout.
- No rate limiting.
- No refresh tokens.
- No explicit `AuthenticationEntryPoint` or `AccessDeniedHandler`, so filter-chain 401/403 responses may not use `ApiErrorResponse`.
- CSRF is disabled because authentication is stateless bearer-token based.
- No TLS/HTTPS or security-headers configuration is present in the repository.
- CORS allows one configured origin and does not allow credentials.

---

## J. External Integrations

### WeatherAPI.com

- **Purpose:** Provide weather summary, forecast, and alerts for a farmer’s saved location.
- **Communication:** `WeatherService` loads the farmer profile, builds `"<district>, <state>, India"`, and calls `WeatherApiClient.getForecast`, which uses Spring `RestClient` to call `/forecast.json` with 3 days, AQI off, and alerts on.
- **Configuration:** `app.integrations.weatherapi.base-url`, `app.integrations.weatherapi.api-key=${WEATHER_API_KEY}`, connect timeout 3s, read timeout 8s.
- **Environment loading:** `WEATHER_API_KEY` must be available to the backend process. Spring Boot does not automatically read the root `.env` file, so export it in the shell or provide it through another supported configuration mechanism.
- **Caching:** Caffeine cache `weatherForecast`, 500 entries, 30-minute expiry.
- **Failure behavior:** Missing profile returns 404. Provider code 1006 returns 422. Quota/limit or 429/5xx returns 503. Other provider failures return 502.
- **Status:** Implemented on `develop` only. One unit test covers missing profile. No frontend consumption was found.

### Frontend mock assistant

- **Purpose:** Provide canned advisory responses in the frontend.
- **Communication:** Local mock data in `frontend/src/api/mock.js`.
- **Configuration:** `VITE_USE_MOCK=true`.
- **Status:** Mock only. It does not call the backend and does not perform retrieval.

### PM-KISAN source documents

- **Purpose:** Provide source references and limitations for PM-KISAN rule metadata.
- **Communication:** Static TSV files loaded by `RuleCatalogue.load()`.
- **Status:** Reference data only. The sources include limitations such as unverified PDF identity, undated FAQ text, and dated portal observations.

### Not implemented

- LLM/RAG/vector retrieval. The pgvector extension is enabled, but no vector columns or retrieval code exists.
- Object storage/evidence upload, scanning, quarantine, retention, or audit.
- Payment, bank, NPCI, state land-record, e-KYC, or portal integrations.
- Email, SMS, maps, or other external services.

---

## K. PM-KISAN Module

The PM-KISAN work is not currently on `develop`. It exists on the feature branch/working-tree lineage and should be treated as experimental metadata/domain modelling, not a farmer-facing scheme recommendation.

### Purpose

Model PM-KISAN case facts and uncertainty, preserve evidence references, and provide source-linked rule metadata. It does not calculate eligibility, persist cases, or expose an API.

### Domain concepts

- `Applicant`: a person reference without platform-account mapping.
- `FarmerFamily`: recorded members and roles; duplicate members are rejected.
- `LandParcel`: parcel and reported classification, with uncertainty.
- `LandInterest`: recorded holder and record-entry date.
- `OwnershipEvent`: asserted event type, date, and linked interests.
- `SchemeCase`: applicant plus family observation; no registration/approval claim.
- `Fact<T>`: known value or unresolved state with evidence references.
- `KnowledgeState`: `KNOWN`, `NOT_PROVIDED`, `UNAVAILABLE`, `INCOMPLETE`, `CONFLICTING`, `STALE`, `NOT_APPLICABLE`.
- `EligibilityOutcome`: `ELIGIBLE`, `INELIGIBLE`, `CONDITIONAL`, `MANUAL_REVIEW_REQUIRED`, `INSUFFICIENT_EVIDENCE`.

Only `KNOWN` facts carry a value. A known false value is a value, not a missing fact. Outcome vocabulary is separate from knowledge state.

### Rule metadata

- `RuleDefinition` stores master ID, original ID, title, category, dimension, input `FactKey`s, source documents, locator, provision, applicability, notes, version, and optional effective dates.
- `RuleCatalogue.load()` reads `pmkisan/rules.tsv` and `pmkisan/sources.tsv`, validates IDs/sources/dimensions, and returns an immutable catalogue.
- 84 master IDs and 84 original IDs.
- Dimensions: 25 SUBSTANTIVE, 22 ADMINISTRATIVE, 23 PAYMENT, 14 TECHNICAL.
- 19 source registry entries.
- Effective dates are empty. `research-1` is a draft metadata version, not an approved policy release.

### Implementation status

- Domain records and rule metadata are implemented and tested.
- No evaluator, aggregation, case API, persistence, evidence upload, or review workflow exists.
- `RuleCatalogue.load()` has no runtime caller in the audited code; it is used only by `RuleCatalogueTest`.
- Research files referenced by the docs are absent from shared branches; source limitations remain.

### Outcomes

- `ELIGIBLE`: substantive outcome label only.
- `INELIGIBLE`: substantive outcome label only.
- `CONDITIONAL`: substantive outcome label only.
- `MANUAL_REVIEW_REQUIRED`: substantive outcome label only.
- `INSUFFICIENT_EVIDENCE`: substantive outcome label only.

These labels are vocabulary. No code currently converts facts or rules into an eligibility decision.

---

## L. Environment Configuration

### Required environment variables

| Variable | Required | Used by | Notes |
|---|---|---|---|
| `DB_NAME` | Yes for Compose | `docker-compose.yml` | Compose creates the database; Spring hardcodes `krishisaarthi` |
| `DB_USER` | Yes for Compose; default `krishi_user` in Spring | Compose and Spring | Must match the database user |
| `DB_PASSWORD` | Yes | Compose and Spring | No Spring default |
| `JWT_SECRET` | Yes | Spring | Base64, at least 32 decoded bytes; placeholder is invalid |
| `WEATHER_API_KEY` | Only for weather | Weather properties | Missing from root `.env.example` |
| `VITE_API_BASE` | Optional | Frontend API client | Empty by default; Vite proxy handles `/api` on develop |
| `VITE_USE_MOCK` | Optional | Frontend chat | `"true"` enables mock responses |

### `.env.example` template (matches develop)

```env
DB_NAME=krishisaarthi
DB_USER=krishi_user
DB_PASSWORD=replace_with_a_secure_local_password
JWT_SECRET=replace_with_base64_encoded_32_byte_secret
WEATHER_API_KEY=weather_api_key
```

Frontend `.env.example` on `develop`:

```env
VITE_API_BASE=
VITE_USE_MOCK=false
```

### Important configuration notes

- Docker Compose reads root `.env` for the database container.
- Spring Boot does not automatically load a root `.env` file. The backend must receive `DB_USER`, `DB_PASSWORD`, and `JWT_SECRET` as process environment variables or through another supported Spring configuration mechanism.
- `DB_NAME` must equal `krishisaarthi` unless `spring.datasource.url` is also changed.
- The backend port is hardcoded: 8080 on `main`/`develop`, 8081 on the working tree.
- CORS defaults to `http://localhost:5173` and does not allow credentials.
- `app.cors.allowed-origin` can be changed, but only one origin is supported.

---

## M. Installation and Local Setup

### Prerequisites

- JDK 21 for `main`/`develop`, or JDK 25 for the working-tree HEAD.
- Maven 3.10.2 via the wrapper.
- Node.js compatible with Vite 8; no `engines` field is defined.
- Docker Desktop/Engine and Docker Compose v2.
- PostgreSQL 17 with pgvector through Docker Compose.
- Git.

### Backend and database setup

1. Clone the repository and enter it.
2. Create `.env` from the template and fill in real values. Generate a Base64 JWT secret of at least 32 bytes; do not use the placeholder.
3. Start PostgreSQL:

```powershell
docker compose up -d db
```

4. Ensure the backend environment variables are available. On Windows PowerShell, you can set them for the current session:

```powershell
$env:DB_USER="krishi_user"
$env:DB_PASSWORD="replace_with_a_secure_local_password"
$env:JWT_SECRET="replace_with_base64_encoded_32_byte_secret"
```

5. Run the backend from `backend`:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
cd backend
./mvnw spring-boot:run
```

6. Alternatively, build and run the jar:

```powershell
cd backend
.\mvnw.cmd clean package
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

7. Flyway applies migrations on startup. Ensure the database is empty or consistent; `ddl-auto=validate` will fail if entities and migrations disagree.

### Frontend setup

1. Enter the frontend directory:

```powershell
cd frontend
```

2. Install dependencies:

```powershell
npm ci
```

3. Start the development server:

```powershell
npm run dev
```

4. Recommended: set `VITE_USE_MOCK=true` to explore the existing chat UI without a backend assistant endpoint. The default `VITE_USE_MOCK=false` calls `/api/v1/assistant/chat`, which has no backend controller, and the frontend does not attach a bearer token. Alternatively, implement the missing assistant endpoint and authentication flow.
5. Build the frontend:

```powershell
npm run build
```

6. Lint the frontend:

```powershell
npm run lint
```

### Opening the application

- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080` on `main`/`develop`; `http://localhost:8081` on the working tree.
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

### Common setup problems

- **Connection refused to PostgreSQL:** start the Compose database first and ensure port 5432 is free.
- **Flyway or JPA startup failure:** check that migrations match entities and that the database is clean.
- **JWT startup failure:** `JWT_SECRET` must be valid Base64 and at least 32 decoded bytes.
- **Weather failure:** requires `WEATHER_API_KEY` and a farmer profile.
- **Frontend cannot reach backend:** use the develop Vite proxy, set `VITE_API_BASE`, or align ports and CORS.
- **Chat calls fail:** no assistant backend endpoint exists; use mock mode or implement the endpoint.

---

## N. Testing

### Backend tests

Run all backend tests:

```powershell
cd backend
.\mvnw.cmd test
```

On Linux/macOS:

```bash
cd backend
./mvnw test
```

Pure domain/rule tests can be selected:

```powershell
cd backend
.\mvnw.cmd test -Dtest=DomainFoundationTest,RuleCatalogueTest
```

### Backend test requirements

- `BackendApplicationTests`, auth integration tests, farmer profile integration tests, and weather-related context tests require PostgreSQL.
- `DomainFoundationTest` and `RuleCatalogueTest` are pure tests and do not require a database.
- No Testcontainers or embedded database is configured.

### Frontend tests

There is no frontend test runner or test script. Available checks:

```powershell
cd frontend
npm run lint
npm run build
```

### Known test limitations

- No CI or automated test pipeline is configured.
- No frontend tests.
- No PM-KISAN evaluator or integration tests.
- No weather client contract tests.
- `ConversationMessageService` contains suspicious static imports from AspectJ and Hibernate dialect classes. Until compilation and tests are verified, do not assume the conversation module works.
- Local untracked build output previously showed `DomainFoundationTest` and `RuleCatalogueTest` passing, while `BackendApplicationTests` failed because PostgreSQL was not running. This is build evidence, not a committed test result.

---

## O. Development Workflow

### Branch structure

- `main`: farmer profile and conversation APIs with starter frontend.
- `develop`: `main` plus weather and frontend chat UI.
- `feature/member-3-pm-kisan`: PM-KISAN domain, rules, evidence work, and documentation.
- Working tree: PM-KISAN domain/rules plus a Java 25 upgrade and port 8081 change.

### Git workflow

1. Branch from the appropriate integration branch.
2. Use a descriptive feature branch name.
3. Make focused changes.
4. Run backend and frontend checks.
5. Open a pull request with scope and test evidence.
6. Do not edit applied Flyway migrations; add a new migration.

### Adding a new API

1. Add a controller under the appropriate package.
2. Add request/response DTOs with Jakarta validation.
3. Add a service with transaction boundaries.
4. Reuse `ApiResponse` and `GlobalExceptionHandler`.
5. Add authorization checks.
6. Add tests and update OpenAPI documentation.

### Adding a frontend feature

1. Add components under `frontend/src/components`.
2. Add pages or hooks under `frontend/src/pages` or `frontend/src/hooks`.
3. Use the shared API client.
4. Add routing in `App.jsx`.
5. Run `npm run lint` and `npm run build`.
6. Add tests if a test framework is introduced.

### Database migration workflow

1. Add a new file under `backend/src/main/resources/db/migration`.
2. Use the next version number after the latest applied migration.
3. Never edit or rename applied migrations.
4. Update entities and validation.
5. Run the backend against a clean database.
6. Document constraints and rollback/forward-fix expectations.

---

## P. Troubleshooting

### Java and Maven

- **Maven wrapper not found:** run from `backend`, not the repository root.
- **Unsupported Java version:** use Java 21 for `main`/`develop` or Java 25 for the working tree.
- **Compilation failure in conversation module:** verify the static imports in `ConversationMessageService`.

### Node and npm

- **Module resolution errors:** run `npm ci` in `frontend`.
- **Lint failures:** run `npm run lint` and fix Oxlint findings.
- **Build failures:** ensure Node and Vite versions are compatible.

### PostgreSQL

- **Connection refused:** start Docker Compose and ensure port 5432 is free.
- **Migration failure:** inspect Flyway error, reset the local database if safe, and rerun.
- **Schema validation failure:** align entities with migrations.

### Environment variables

- **Missing `DB_PASSWORD` or `JWT_SECRET`:** set them in the shell or backend environment.
- **Invalid JWT secret:** generate a Base64 secret of at least 32 bytes.
- **Weather not working:** set `WEATHER_API_KEY` and complete a farmer profile.

### Port conflicts

- **Backend 8080/8081 in use:** stop the conflicting process or change the configured port.
- **Frontend 5173 in use:** stop the conflicting process or configure Vite.
- **PostgreSQL 5432 in use:** stop the local instance or change the Compose mapping.

### API connection failures

- **Frontend cannot reach backend:** check `VITE_API_BASE`, Vite proxy, backend port, and CORS.
- **401 responses:** provide a valid JWT in `Authorization: Bearer <token>`.
- **403 responses:** ensure the user has the required role.
- **404 for profile or conversation:** create the resource first or use the owning account.

### External API failures

- **Weather 422:** the saved location is unavailable to WeatherAPI.
- **Weather 503:** quota exceeded or provider unavailable.
- **Weather 502:** provider returned an unexpected failure.
- **Mock mode:** set `VITE_USE_MOCK=true` to avoid backend assistant calls.

---

## Q. Limitations and Roadmap

### Current limitations

- No assistant backend endpoint; frontend chat is UI-only or mock.
- No PM-KISAN eligibility evaluation, case API, persistence, evidence storage, or audit.
- No frontend authentication flow or bearer-token handling.
- No refresh tokens, logout, password reset, email verification, MFA, or rate limiting.
- No CI, deployment automation, Dockerfile, or production operations.
- No frontend tests.
- Conversation messages cannot be created through an HTTP endpoint.
- Weather is develop-only and has limited tests.
- PM-KISAN source limitations and effective dates are unresolved.
- Branch divergence means features are not available together in one integrated application.

### Architectural gaps

- No tenant/State/case authorization model.
- No evidence storage or audit sink.
- pgvector is enabled but unused.
- No request/correlation ID, idempotency, or standardized pagination contract beyond conversation-specific handling.
- No explicit authentication entry point or access-denied handler for filter-chain responses.

### Planned improvements

- Implement assistant backend and RAG/LLM integration.
- Implement PM-KISAN evaluation, case management, evidence handling, and audit.
- Add frontend authentication and profile/weather integration.
- Add account security features and rate limiting.
- Add CI, Docker images, deployment manifests, and operational runbooks.
- Reconcile branch differences and standardize Java version, port, and environment variables.
- Add comprehensive backend and frontend tests.

---

## R. Contribution and Project Information

### Contribution guidelines

1. Fork or branch from the appropriate integration branch.
2. Keep changes focused and scoped.
3. Run backend tests with PostgreSQL and frontend lint/build.
4. Add tests for behavior changes, especially authorization and external failures.
5. Do not commit secrets or real credentials.
6. Do not edit applied Flyway migrations.
7. Update documentation for API, configuration, or workflow changes.
8. Open a pull request with a clear description and verification notes.

### Git workflow

Use descriptive feature branches and pull requests into the integration branch. Observed branches include `feature/member-1-core-backend`, `feature/member-3-pm-kisan`, and `feature/rag-module`.

### Project status

Experimental. The repository contains implemented modules, partial modules, mock UI, and planned functionality. It should not be represented as a complete or production-ready product.

### License

No license file was found in the repository. The `pom.xml` license section is empty. Add a license before public distribution.

### Documentation index

- `docs/api-guidelines.md`: API conventions and module ownership.
- `docs/member-3/`: PM-KISAN audit, domain, rule, and traceability documentation.

### Relevant links

- Repository: `https://github.com/atharva9282/krishiSarthi.git`
- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`
- Health endpoint: `/actuator/health`
", filePath="C:\Users\Sarthak Walunj\Desktop\krishiSarthi\README.md")
