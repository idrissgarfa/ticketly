# Ticketly auth-service: public sign up and sign in

## Why
A new user should be able to create an account and get a token from Swagger, without the Keycloak
admin console or a curl command. Keycloak stays the identity provider: Ticketly never stores passwords.

## Goals
- `POST /api/auth/register` and `POST /api/auth/login`, both public (no token).
- A signed-up user can book seats immediately (role USER).
- Survives a Keycloak reset: everything Keycloak needs lives in `keycloak/ticketly-realm.json`.

## Non-goals
Password reset, email verification, refresh tokens, logout, signing up as admin.

## Approaches
- **A. New `ticketly-auth-service` (picked).** One job per service; registers in Eureka, reached through the gateway.
- B. Endpoints inside an existing service (booking). Rejected: mixes account handling with bookings.

## Design
- Module `ticketly-auth-service`, port 8086, package `com.app.ticketly.auth`, same layout as the other
  services: config from Config Server (`ticketly-auth-service.properties`), Eureka client, Swagger.
- No database, no Flyway, no Spring Security: both endpoints are public; Keycloak does the checking.
- `POST /api/auth/register` body `RegisterRequest {username, email, firstName, lastName, password}`:
  - 400 when a field is blank or the password is under 8 characters (checked before calling Keycloak);
  - gets an admin token for the Keycloak administrator (master realm, client `admin-cli`);
  - `POST /admin/realms/ticketly-realm/users` with the password set, enabled, email verified,
    then maps the realm role `USER` to the new user (deleted again if that step fails);
  - Keycloak 201 → 201 "Account created"; Keycloak 409 → 409 "Username or email already taken";
    other Keycloak 400 (for example a bad email) → 400 with Keycloak's message; Keycloak down → 503.
- `POST /api/auth/login` body `LoginRequest {username, password}`:
  - `password` grant on public client `ticketly-client` (the one the services already trust);
  - 200 → `TokenResponse {access_token, expires_in, token_type}`; Keycloak 400/401 → 401 "Wrong username or password".
- Responses are indented JSON. Errors: `{"status", "error", "message"}` (`ErrorResponse`).
  Sign up 201: `{"message", "username", "email", "firstName", "lastName", "role"}` (`RegisterResponse`, never the password).
- Realm file: unchanged.
- Keycloak URL, realm, client id and admin credentials are properties in the config file.

## Changes made while building (rulings)
- A dedicated confidential client with a service account was planned. Keycloak 26.0 refuses to start
  when such a client is imported ("Session not bound to a realm"), so the service uses the Keycloak
  administrator from docker-compose instead. Wider rights than needed; acceptable for a local demo.
- A realm default role was planned. Its import also fails, so the service maps `USER` itself after
  creating the user. Side benefit: the admin account does not gain the USER role.
- Port 8085 is taken by another Docker container on this machine, so the service runs on 8086.

## Testing
Live, through the gateway (`/ticketly-auth-service/api/auth/...`): register 201, same username 409,
short password 400, login 200 with a token, wrong password 401, then book with that token (201 → CONFIRMED).

## Left to the builder
HTTP client choice (Spring `RestClient`), class names inside the service.
