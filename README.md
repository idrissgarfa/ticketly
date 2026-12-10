# Ticketly: concert ticketing with Spring Boot microservices

Customers book seats for concerts. Seats are reserved with a **synchronous** call (OpenFeign), and payment and confirmation happen **asynchronously** through RabbitMQ. Keycloak issues the **JWT**, **Flyway** builds every database, and every service is documented with **Swagger**.

## Architecture

![Ticketly architecture](docs/architecture.svg)

| Service | Port | Role |
|---|---|---|
| ticketly-discovery-service | 8761 | Eureka server: every service registers here |
| ticketly-config-service | 9999 | Config Server (native): shared settings in `src/main/resources/config/` |
| ticketly-gateway-service | 8888 | Single entry point: `/<service-name>/**` is routed through Eureka |
| ticketly-concert-service | 8082 | Entity **Concert**: list, add (ADMIN), reserve seats |
| ticketly-booking-service | 8083 | Entity **Booking**, **DTO pattern**, Feign client, RabbitMQ producer and consumer |
| ticketly-payment-service | 8084 | Entity **Payment**, RabbitMQ consumer and producer |
| ticketly-auth-service | 8086 | Public **sign up** and **sign in**: creates the user in Keycloak, returns the JWT (no database) |
| Keycloak | 8180 | Issues the JWT (8080 is used by another app on this machine) |

## Start everything

Order matters: the services read their configuration from ticketly-config-service at startup.

**In IntelliJ:** open the `ticketly` folder. The root `pom.xml` lists the 7 modules, so IntelliJ imports them all, and each one appears in the Services tab.

**Port 3306 busy?** If a local MySQL (XAMPP, WAMP or a MySQL service) is running, stop it first: the Docker MySQL needs port 3306.

```bash
docker compose up -d
```

Wait about 30 s for Keycloak, then start each service from IntelliJ (Services tab) or a terminal, in this order: **ticketly-discovery-service → ticketly-config-service → ticketly-concert-service → ticketly-booking-service → ticketly-payment-service → ticketly-auth-service → ticketly-gateway-service**.

```bash
cd ticketly-discovery-service && ./mvnw spring-boot:run
```

Useful pages:
- Eureka: http://localhost:8761
- Swagger: http://localhost:8082/swagger-ui.html, http://localhost:8083/swagger-ui.html, http://localhost:8084/swagger-ui.html, http://localhost:8086/swagger-ui.html (sign up / sign in)
- RabbitMQ: http://localhost:15672 (guest / guest)
- Keycloak admin console: http://localhost:8180 (admin / admin)

Users in the realm: **user1 / user1234**, **sara / sara1234**, **youssef / youssef1234** (role USER → `ticketly_user`) and **admin / admin1234** (role ADMIN → `ticketly_admin`). The databases start with demo data: 7 concerts, 8 confirmed bookings and their payments.

## Demo (through the gateway)

1. Create an account and get a JWT (both public, no token needed). Sign up gives the new user the role USER:

```bash
curl -X POST -H "Content-Type: application/json" -d '{"username":"lina","email":"lina@ticketly.local","firstName":"Lina","lastName":"Haddad","password":"lina12345"}' http://localhost:8888/ticketly-auth-service/api/auth/register
TOKEN=$(curl -s -X POST -H "Content-Type: application/json" -d '{"username":"lina","password":"lina12345"}' http://localhost:8888/ticketly-auth-service/api/auth/login | python3 -c "import json,sys; print(json.load(sys.stdin)['access_token'])")
```

   Or ask Keycloak directly, as the auth-service does:

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/ticketly-realm/protocol/openid-connect/token -d grant_type=password -d client_id=ticketly-client -d username=user1 -d password=user1234 | python3 -c "import json,sys; print(json.load(sys.stdin)['access_token'])")
```

2. Without the token you get 401; with it, you get the concerts:

```bash
curl -i http://localhost:8888/ticketly-concert-service/api/concerts
```

```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8888/ticketly-concert-service/api/concerts
```

3. Book 2 seats. The response is a `BookingDTO` with status **PENDING**:

```bash
curl -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"concertId":1,"quantity":2}' http://localhost:8888/ticketly-booking-service/api/bookings
```

4. A second later the booking is **CONFIRMED**: ticketly-payment-service received the event, saved a payment and sent the reply.

```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8888/ticketly-booking-service/api/bookings/my
```

5. Asynchronous demo: stop ticketly-payment-service, book again (the booking stays PENDING and the message waits in `booking.created.queue`), start ticketly-payment-service again, and the booking becomes CONFIRMED.

6. Synchronous errors: concert 3 has only 2 seats, so `{"concertId":3,"quantity":5}` returns **409**. An unknown concert returns **404**, and when ticketly-concert-service is stopped you get **503**.

7. Roles: `POST /ticketly-concert-service/api/concerts` with user1's token returns **403**; with admin's token it returns **201**.

8. Internal endpoints: `PUT /ticketly-concert-service/api/concerts/1/reserve?quantity=1` (and `/release`) through the gateway return **403**. Only ticketly-booking-service may reserve or give back seats; it calls ticketly-concert-service directly through Eureka, not through the gateway. The gateway is the only public entry point: the services' own ports (8082 to 8084) are open here only for Swagger during development.

9. Ownership: a user only sees his own bookings (`GET /api/bookings/{id}`) and payments (`GET /api/payments/booking/{bookingId}`); anybody else's id returns **404**. ADMIN lists everything with `GET /api/bookings` and `GET /api/payments`.

## Where each topic lives in the code

| Topic | Files |
|---|---|
| **JWT / Keycloak** | `*/security/KeycloakJwtTokenConverter.java` (client roles → `ROLE_ticketly_user`), `*/security/GlobalSecurityConfiguration.java` (STATELESS, resource server), `*/security/TokenConverterProperties.java`, `keycloak/ticketly-realm.json`, `@PreAuthorize` in the controllers, `GET /profile` shows the token's identity and roles |
| **Sign up / sign in** | `ticketly-auth-service/.../service/ServiceAuth.java` (login: Keycloak token endpoint; sign up: Keycloak admin API creates the user and maps the role USER), `controller/AuthController.java` (400 / 401 / 409 / 503) |
| **Swagger** | `*/configuration/OpenApiConfig.java` (Bearer Authorize button), `@ApiResponses` on every action |
| **Flyway** | `*/src/main/resources/db/migration/V1__...sql`, `V2__insert_concerts.sql` (data), `ticketly-payment-service` `V2__add_username_to_payment.sql` (a column added to a table that already has rows, with a `DEFAULT`), `ddl-auto=validate` in the shared config, table `flyway_schema_history` in each database |
| **Synchronous call** | `ticketly-booking-service/.../client/ConcertClient.java` (OpenFeign), `configuration/FeignAuthInterceptor.java` (forwards the JWT), `ticketly-concert-service` `PUT /api/concerts/{id}/reserve` with one atomic `UPDATE` in `ConcertRepository` (two bookings at once can't take the same last seats). If saving the booking or publishing the event fails, `ServiceBooking.addBooking` deletes the booking and calls `PUT /api/concerts/{id}/release` to give the seats back |
| **Asynchronous call** | `*/configuration/RabbitConfig.java` (both services declare `booking.created.queue`, so no message is lost before ticketly-payment-service first starts), retry settings in `ticketly-config-service/.../config/application.properties` (3 tries, then the message is dropped), `*/event/*Event.java`, `ticketly-booking-service/.../service/ServiceBooking.java` (publish), `ticketly-payment-service/.../listener/BookingCreatedListener.java`, `ticketly-booking-service/.../listener/PaymentCompletedListener.java` |
| **DTO pattern** | `ticketly-booking-service/.../dto/BookingDTO.java`, `dto/BookingRequest.java`, `mapper/BookingMapper.java`; `ticketly-concert-service/.../dto/ConcertRequest.java` (create a concert without `id` or `availableSeats`); `ticketly-auth-service/.../dto/` (JSON answers, including `ErrorResponse`) |
| **Gateway / Discovery / Config** | `ticketly-gateway-service/.../application.properties` (dynamic routes, and a route that blocks `/reserve` from outside), `ticketly-discovery-service` (`@EnableEurekaServer`), `ticketly-config-service` (`@EnableConfigServer`, `config/*.properties`) |

## Reset

`docker compose down -v` deletes the databases. Flyway recreates them at the next start.
