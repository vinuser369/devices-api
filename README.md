# Devices API

A REST API for creating, updating, finding and deleting devices.

**Built with:** Java 25, Spring Boot 4, Maven, PostgreSQL 18, Flyway, Testcontainers, Docker

## Run with Docker

You only need Docker with Compose.

```bash
docker compose up -d --build --wait
```

This starts PostgreSQL and the API, and returns when both are healthy.

| What | Where |
|---|---|
| API | http://localhost:8080/api/v1/devices |
| API documentation | http://localhost:8080/scalar |
| OpenAPI document | http://localhost:8080/v3/api-docs |
| Health | http://localhost:8080/actuator/health |

```bash
docker compose logs app    # show the API's logs
docker compose down        # stop, and keep the data
docker compose down -v     # stop, and delete the data
```

## Run from source

You need JDK 25, and Docker for the database. The Maven wrapper downloads Maven.

```bash
docker compose up -d --wait postgres
./mvnw spring-boot:run
```

If the API is already running in Docker, stop it first with `docker compose stop app`, because both use port 8080.

## Run the tests

You need JDK 25 and a running Docker. The tests start their own temporary PostgreSQL.

```bash
./mvnw clean verify
```

Unit tests cover the device rules and the service. Integration tests send requests through the whole application to a
real PostgreSQL, so the migrations, queries and error responses are tested as well.

## Settings

| Variable | Default when run from source |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5433/devices` |
| `DB_USERNAME` | `devices` |
| `DB_PASSWORD` | `devices` |

The defaults are for local use only. Compose also reads `DB_USERNAME` and `DB_PASSWORD`. PostgreSQL only applies them
when it first creates its data, so set them before the first start.

## The API

| Method | Path | Purpose | Success |
|---|---|---|---|
| `POST` | `/api/v1/devices` | Create a device | 201 |
| `GET` | `/api/v1/devices/{id}` | Fetch one device | 200 |
| `GET` | `/api/v1/devices` | List devices | 200 |
| `PUT` | `/api/v1/devices/{id}` | Replace the name, brand and state | 200 |
| `PATCH` | `/api/v1/devices/{id}` | Change only the fields that are sent | 200 |
| `DELETE` | `/api/v1/devices/{id}` | Delete a device | 204 |

The list accepts these optional parameters, which can be combined:

| Parameter | Meaning |
|---|---|
| `brand` | The full brand name. Upper and lower case are ignored |
| `state` | `available`, `in-use` or `inactive` |
| `page` | Page number, starting at 0 |
| `size` | Devices per page: 20 by default. Values above 100 are reduced to 100 |

### Examples

Create a device:

```bash
curl -i http://localhost:8080/api/v1/devices \
  -H 'Content-Type: application/json' \
  -d '{"name": "Pixel 10", "brand": "Google", "state": "in-use"}'
```

```json
{
  "id": "0b8f2a52-6d0c-4a39-9a55-0f3a6f0f7c11",
  "name": "Pixel 10",
  "brand": "Google",
  "state": "in-use",
  "creationTime": "2026-01-15T10:30:00.123456Z"
}
```

Fetch it, using the `id` from the response:

```bash
curl http://localhost:8080/api/v1/devices/{id}
```

List devices by brand and state:

```bash
curl 'http://localhost:8080/api/v1/devices?brand=Google&state=in-use&page=0&size=10'
```

Release the device, so that it can be renamed or deleted:

```bash
curl -X PATCH http://localhost:8080/api/v1/devices/{id} \
  -H 'Content-Type: application/json' \
  -d '{"state": "available"}'
```

Replace its name, brand and state:

```bash
curl -X PUT http://localhost:8080/api/v1/devices/{id} \
  -H 'Content-Type: application/json' \
  -d '{"name": "Pixel 10 Pro", "brand": "Google", "state": "inactive"}'
```

Delete it:

```bash
curl -i -X DELETE http://localhost:8080/api/v1/devices/{id}
```

### Rules

- The server sets the creation time, and it never changes.
- The name and brand can't be changed while a device is in use.
- A device in use can't be deleted.

### Errors

Errors use the standard problem format (RFC 9457, `application/problem+json`).

| Status | When |
|---|---|
| 400 | The request is invalid, for example a blank name, an unknown field or state, or a negative page number |
| 404 | The device doesn't exist |
| 409 | The device is in use, so it can't be renamed or deleted, or another request changed it at the same time |
| 500 | Unexpected error. The details are only in the logs |

## Design decisions

- **Rules in the entity.** The in-use rules are in `Device`, so they are in one place and easy to test. An update always
  checks them. Before a delete, the service asks the device whether it can be deleted.
- **Optimistic locking.** Each device has a version number that goes up with every change. If two requests change the
  same device at the same time, the slower one gets 409 instead of overwriting the other or breaking the in-use rules.
- **Flyway owns the database schema.** Hibernate only checks that the entities match it.
- **Indexes match the queries.** Listing by brand or by state, oldest first, can use an index.
- **Lists are always paged**, so a response stays small however many devices there are.
- **Request IDs.** Each API request gets an ID, shown in its log lines and in the `X-Request-Id` response header.
  Clients can also send their own.
- **Health checks.** `/actuator/health/liveness` shows that the application is running.
  `/actuator/health/readiness` also checks the database.
- **Docker image.** It contains only a Java runtime and the application, and doesn't run as root.

## Assumptions

The requirements left these points open:

- A new device is `available` if no state is sent.
- A device in use must be released before it is renamed. Doing both in one request returns 409.
- Sending the current name or brand of a device in use is allowed, because nothing changes.
- Requests that try to set `creationTime`, or contain `id` or any unknown field, return 400 rather than being silently
  ignored. A `creationTime` of `null` is accepted, because it sets nothing.
- In a `PATCH`, a `null` field counts as not sent.
- Several devices can have the same name and brand.

## Known limitations

- **There is no authentication.** Compose therefore only opens the ports on your own computer.
- **Repeating a `POST` creates a second device**, for example when a client retries after a timeout.

## Future improvements

1. A build pipeline that runs the tests on every push
2. Authentication and authorization
3. An idempotency key for safe `POST` retries
4. Keyset pagination, because high page numbers get slower as the table grows
5. Metrics, rate limiting and load tests
6. Caching of single devices, if measurements show that the database is the bottleneck
