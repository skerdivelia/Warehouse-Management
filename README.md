# Warehouse Management System

Inventory and order management for a warehouse, with three roles: `CLIENT`, `WAREHOUSE_MANAGER`
and `SYSTEM_ADMIN`.

- `warehouse-system` — Spring Boot 3 backend (REST API, JPA/Hibernate, Spring Security + JWT, log4j2, Swagger)
- `warehouse-frontend` — Angular single-page application

## Run with Docker

Nothing to install beyond Docker itself.

```bash
docker compose up --build
```

| | |
|---|---|
| Application | http://localhost |
| Swagger UI | http://localhost:8082/swagger-ui.html |
| H2 console | http://localhost:8082/h2-console |

nginx serves the frontend and proxies `/api` to the backend, so the browser only ever talks
to one origin. The H2 database and the logs live in named Docker volumes and survive
`docker compose down` — use `docker compose down -v` to start from a clean database.

## Run without Docker

Requires JDK 17+, Maven and Node 20+.

```bash
# terminal 1 - backend on :8082
cd warehouse-system
mvn spring-boot:run

# terminal 2 - frontend on :4200
cd warehouse-frontend
npm install
npm start
```

In this mode the app runs at http://localhost:4200 and calls the backend at
`http://localhost:8082/api` directly (see `src/environments/environment.ts`).

## Demo accounts

Seeded on first startup by `DataInitializer`, only while the user table is empty.

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | SYSTEM_ADMIN |
| `manager` | `manager123` | WAREHOUSE_MANAGER |
| `client` | `client123` | CLIENT |

## Tests

```bash
cd warehouse-system  && mvn test          # 20 tests
cd warehouse-frontend && npm test         # 2 tests
```

## Configuration

Backend settings live in `warehouse-system/src/main/resources/application.yml`. Two worth
knowing about:

| Key | Default | Meaning |
|---|---|---|
| `app.jwt.secret` | placeholder | JWT signing key. Override with the `APP_JWT_SECRET` environment variable — the compose file already does. |
| `app.scheduling.default-window-days` | `7` | How far ahead a delivery can be scheduled. A `SYSTEM_ADMIN` can change it at runtime via `PUT /api/config/scheduling-window`, capped at 30 days. |

## Notes

- Passwords are reset through a two-step token flow. There is no mail server, so
  `POST /api/auth/forgot-password` writes the single-use token to the backend log; paste it
  into the reset form. The token is valid for 15 minutes and cannot be reused.
- A scheduled job runs daily at 01:00 and marks orders `FULFILLED` once their delivery date
  has passed.
