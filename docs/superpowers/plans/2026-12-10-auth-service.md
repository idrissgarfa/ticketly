# Auth-service Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Public sign up and sign in endpoints for Ticketly, backed by Keycloak.

**Architecture:** A new Spring Boot module `ticketly-auth-service` (port 8086) with no database and no Spring Security. It calls Keycloak over HTTP: the token endpoint for login, the admin REST API (with its own service-account token) for registration.

**Tech Stack:** Spring Boot 4.2.0, Spring Cloud 2026.0.0, Java 17, Spring `RestClient`, springdoc 3.2.1, Keycloak 26.

**Spec:** `docs/superpowers/specs/2026-12-10-auth-service-design.md`

## Global Constraints

- Teacher's code style: same layout as payment-service (`configuration/`, `controller/`, `service/` with `IService…` interface, `dto/`), Lombok, comments in plain English.
- Package `com.app.ticketly.auth`, artifactId `ticketly-auth-service`, port 8086.
- Realm `ticketly-realm`, public client `ticketly-client`, new confidential client `ticketly-auth-client`.
- No commits: the user reviews first (user's CLAUDE.md). "Commit" steps are replaced by leaving the change in place.
- The project has no unit-test suite; each task's test is a live HTTP check written first and seen failing.

## Review Focus

1. Keycloak reset (container recreated): client, secret and default role must come back from `ticketly-realm.json` → covered by Task 1's check after a recreate.
2. Username with different case ("Lol" vs "lol"): Keycloak lowercases, so the second sign up must be 409, not 201 → Task 3 check.
3. Invalid email ("abc"): Keycloak rejects it; the user must get 400 with a message, not 500 → Task 3 check.
4. Keycloak down: register and login must answer 503, not a 500 stack trace → Task 3 check (stop container briefly).
5. Admin must not lose admin rights after the default-role change: `POST /api/concerts` as admin still 201 → Task 1 check.

---

### Task 1: Keycloak client and default role

**Files:**
- Modify: `keycloak/ticketly-realm.json`

**Interfaces:**
- Produces: client `ticketly-auth-client`, secret `ticketly-auth-secret`, service account with `realm-management: manage-users`; realm default role `default-roles-ticketly-realm` = `offline_access`, `uma_authorization`, `USER`.

- [ ] **Step 1: Write the failing check**
```bash
curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8180/realms/ticketly-realm/protocol/openid-connect/token -d grant_type=client_credentials -d client_id=ticketly-auth-client -d client_secret=ticketly-auth-secret
```
- [ ] **Step 2: Run it.** Expected: `401` (client does not exist).
- [ ] **Step 3: Edit the realm file.** Add the client (`publicClient:false`, `serviceAccountsEnabled:true`, `standardFlowEnabled:false`, `directAccessGrantsEnabled:false`, `secret`), a user `service-account-ticketly-auth-client` with `serviceAccountClientId` and `clientRoles.realm-management:["manage-users"]`, and the `defaultRole` with its composites. Recreate the Keycloak container (`docker compose up -d --force-recreate keycloak`).
- [ ] **Step 4: Run the check again.** Expected: `200`. Also: admin token → `POST /api/concerts` on 8082 still `201`; user1 `GET /profile` still `ROLE_ticketly_user`.

### Task 2: auth-service module with login

**Files:**
- Create: `ticketly-auth-service/` (pom copied from payment-service without JPA, Flyway, MySQL, RabbitMQ, Security, OAuth2 starters), `AuthServiceApplication.java`, `configuration/OpenApiConfig.java` (no security scheme), `configuration/KeycloakProperties.java` (`@ConfigurationProperties("keycloak")`: `serverUrl`, `realm`, `clientId`, `adminClientId`, `adminClientSecret`), `dto/LoginRequest`, `dto/RegisterRequest`, `dto/TokenResponse`, `service/IServiceAuth`, `service/ServiceAuth`, `controller/AuthController.java`, `src/main/resources/application.properties`
- Create: `ticketly-config-service/src/main/resources/config/ticketly-auth-service.properties` (`server.port=8085`, `keycloak.*`)
- Modify: root `pom.xml` (add module, "7 modules")

**Interfaces:**
- Produces: `TokenResponse login(LoginRequest request)` in `IServiceAuth`; throws `HttpClientErrorException` from Keycloak on bad credentials. `TokenResponse` fields `access_token`, `expires_in`, `token_type` (JSON names as in Keycloak).

- [ ] **Step 1: Write the failing check**
```bash
curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8888/ticketly-auth-service/api/auth/login -H "Content-Type: application/json" -d '{"username":"user1","password":"user1234"}'
```
- [ ] **Step 2: Run it.** Expected: `404`/`503` (service unknown).
- [ ] **Step 3: Implement** `POST /api/auth/login`: form-post `grant_type=password` with `client_id=ticketly-client` to `{serverUrl}/realms/{realm}/protocol/openid-connect/token`; 200 with `TokenResponse`; Keycloak 4xx → 401 "Wrong username or password"; blank fields → 400.
- [ ] **Step 4: Build, start, run again.** Expected: `200` with a token; wrong password → `401`; that token on `GET /ticketly-booking-service/api/bookings/my` → `200`.

### Task 3: register

**Files:**
- Modify: `IServiceAuth`, `ServiceAuth`, `AuthController`

**Interfaces:**
- Consumes: `KeycloakProperties`, `RegisterRequest {username, email, firstName, lastName, password}`.
- Produces: `void register(RegisterRequest request)`.

- [ ] **Step 1: Write the failing checks** (through the gateway): register `demo1` → expect 201; again → 409; `Demo1` → 409; password `short` → 400; email `abc` → 400; then login as demo1 and `POST /api/bookings {"concertId":4,"quantity":1}` → 201, CONFIRMED a second later.
- [ ] **Step 2: Run them.** Expected: register returns 404/405.
- [ ] **Step 3: Implement:** validate (all fields non-blank, password ≥ 8) → 400; `client_credentials` token for `ticketly-auth-client`; `POST {serverUrl}/admin/realms/{realm}/users` with `enabled`, `emailVerified`, credentials `{type:password, value, temporary:false}`; map Keycloak 409 → 409 "Username or email already taken", other 4xx → 400 with Keycloak's `errorMessage`, connection refused → 503 "Keycloak is not reachable".
- [ ] **Step 4: Run the checks.** Expected as in Step 1. Stop Keycloak, register → 503, login → 503; start it again. Remove test users afterwards (Keycloak recreate) and test bookings.

### Task 4: docs

**Files:**
- Modify: `README.md` (start order, auth-service row, sign up section), brief `docs/demo-brief.html` (outside repo), slides `architecture`, `stack`, `security`.

- [ ] **Step 1:** Update text; republish brief and slides.
- [ ] **Step 2:** Check the README start list matches the real start command for 7 services.
