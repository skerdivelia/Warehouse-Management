# Warehouse Management System

Backend for a warehouse inventory/order/delivery management system, built with
Spring Boot 3, Spring Security (JWT), Spring Data JPA, log4j2, and Swagger/OpenAPI.
Includes a minimal built-in web UI for demoing all three roles.

## Tech stack

- Java 17, Spring Boot 3.3, Maven
- Spring MVC + Spring Data JPA / Hibernate
- Spring Security with JWT (stateless)
- H2 file-based database (zero config) — swap to Postgres by editing `application.yml`
- log4j2 for logging
- springdoc-openapi (Swagger UI)
- JUnit 5 for tests

## Prerequisites

- JDK 17+ (`java -version`)
- Maven 3.9+ (`mvn -version`)

## Step 1 — Build

```bash
cd warehouse-system
mvn clean install
```

This downloads all dependencies from Maven Central and runs the JUnit tests.

## Step 2 — Run

```bash
mvn spring-boot:run
```

The app starts on **http://localhost:8080**.

On first run, `DataInitializer` seeds:

| Username | Password    | Role              |
|----------|-------------|-------------------|
| admin    | admin123    | SYSTEM_ADMIN      |
| manager  | manager123  | WAREHOUSE_MANAGER |
| client   | client123   | CLIENT            |

...plus 2 demo inventory items and 2 demo trucks.

## Step 3 — Try it

- **Web UI**: open http://localhost:8080/ — log in with any seeded account above, the page adapts to the role.
- **Swagger UI**: http://localhost:8080/swagger-ui.html — click "Authorize" and paste the JWT from `/api/auth/login` (no "Bearer " prefix needed, springdoc adds it).
- **H2 console** (inspect the DB directly): http://localhost:8080/h2-console
  JDBC URL: `jdbc:h2:file:./data/warehousedb`, user `sa`, empty password.

## Typical demo flow

1. Login as `client` → create an order (pick items from the dropdown) → Submit it (status becomes `AWAITING_APPROVAL`).
2. Login as `manager` → see it in "All Orders" → Approve it (status becomes `APPROVED`).
3. Still as manager → click "Schedule delivery" on that order → pick one of the suggested available dates and 1+ trucks → Schedule (status becomes `UNDER_DELIVERY`, inventory quantity is deducted).
4. The daily cron job (`DeliveryService.fulfillDueDeliveries`, runs at 01:00 server time) will flip it to `FULFILLED` once the scheduled date arrives. To test this without waiting, temporarily call the method directly in a test, or change the cron expression / add a manual trigger endpoint.
5. Login as `admin` → create/delete users of any role.

## Project structure

```
src/main/java/com/warehouse/
  config/         SecurityConfig, OpenApiConfig, DataInitializer
  security/       JwtUtil, JwtAuthFilter, CustomUserDetailsService
  entity/         User, Order, OrderItem, InventoryItem, Truck, Delivery, SystemConfig
  enums/          Role, OrderStatus
  repository/     Spring Data JPA repositories
  service/        Business logic (OrderService, OrderManagementService,
                   DeliveryService, OrderStateMachine, etc.)
  controller/     REST controllers (Auth, User, Item, Truck, Order, ManagerOrder,
                   Delivery, Config)
  dto/            Request/response payloads
  exception/      Custom exceptions + GlobalExceptionHandler
src/main/resources/
  application.yml, log4j2.xml
  static/index.html   ← minimal UI, served automatically by Spring Boot
src/test/java/...      JUnit tests
```

## Key design decisions

- **Order status state machine** (`OrderStateMachine`) centralizes every legal
  transition (e.g. CREATED → AWAITING_APPROVAL) so rules aren't scattered across
  controllers.
- **Delivery scheduling algorithm** (`DeliveryService`): for each candidate date
  in the admin-configured window (`/api/config/scheduling-window`, capped at 30
  days), it skips weekends, finds trucks not already booked that day, and
  greedily sums their volumes (largest first) to see if they cover the order's
  required volume (sum of each item's cuboid volume × quantity). Scheduling
  itself re-validates everything (weekend, window, truck availability, volume,
  and stock) before committing, deducting inventory and setting the order to
  `UNDER_DELIVERY`.
- **Cron job**: `@Scheduled` method runs daily, flips `UNDER_DELIVERY` orders
  whose scheduled date has arrived to `FULFILLED`.
- **JWT auth**: stateless, role embedded as a claim, checked via
  `@PreAuthorize("hasRole('...')")` at the controller level.

## Known simplifications (documented, not hidden)

- The truck-volume-fitting check is a greedy largest-first heuristic, not a
  full bin-packing solver — adequate for reasonably sized fleets, called out
  here for transparency.
- Password reset (bonus) is not implemented in this pass.
- Order items reference `deadlineDate` per line item, per the spec's data model.

## Running tests only

```bash
mvn test
```

## Switching to PostgreSQL (optional)

In `application.yml`, replace the `datasource` block with:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/warehouse
    username: postgres
    password: yourpassword
  jpa:
    database-platform: org.hibernate.dialect.PostgreSQLDialect
```

## Pushing to GitHub

```bash
git init
git add .
git commit -m "Warehouse management system - initial implementation"
git branch -M main
git remote add origin https://github.com/<your-username>/warehouse-system.git
git push -u origin main
```
