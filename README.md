# Smart Campus Sensor & Room Management API

A JAX-RS RESTful API built with Jersey 2.41 and an embedded Grizzly HTTP server for the University of Westminster's 5COSC022W Client-Server Architectures module.

---

## API Design Overview

The API manages two primary resources — **Rooms** and **Sensors** — and maintains a historical log of **Sensor Readings**. All data is stored in-memory using `ConcurrentHashMap` and `ArrayList`; no database is used.

| Resource | Base Path |
|---|---|
| Discovery | `GET /api/v1/` |
| Rooms | `/api/v1/rooms` |
| Sensors | `/api/v1/sensors` |
| Sensor Readings | `/api/v1/sensors/{sensorId}/readings` |

### Resource Models

```
Room          { id, name, capacity, sensorIds[] }
Sensor        { id, type, status, currentValue, roomId }
SensorReading { id, timestamp, value }
```

Sensor `status` is one of: `ACTIVE`, `MAINTENANCE`, or `OFFLINE`.

### Design Decisions

- Versioned API root via `@ApplicationPath("/api/v1")`.
- Resource-oriented URIs with nested sub-resource for historical readings:
  - `/api/v1/rooms`
  - `/api/v1/sensors`
  - `/api/v1/sensors/{sensorId}/readings`
- In-memory shared data store (no database), using thread-safe maps.
- Custom exception mapping for domain failures (`403`, `409`, `422`) and global `500`.
- Request/response logging implemented as JAX-RS filters.

---

## Build and Run (Step-by-Step)

### Prerequisites

- Java 11 or higher
- Apache Maven 3.6+

### 1) Build the project

```bash
mvn clean package
```

This produces a self-contained fat JAR at:

```
target/smart-campus-api.jar
```

### 2) Run the server

```bash
java -jar target/smart-campus-api.jar
```

The server starts on **port 8080**. The discovery endpoint is available at:

```
http://localhost:8080/api/v1/
```

### 3) Verify the API is running

```bash
curl -i http://localhost:8080/api/v1/
```

Expected: `HTTP/1.1 200 OK` with API metadata JSON.

Stop the server with `Ctrl+C`.

---

## API Endpoints

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/` | Discovery — API metadata and resource links |
| GET | `/api/v1/rooms` | List all rooms |
| POST | `/api/v1/rooms` | Create a new room |
| GET | `/api/v1/rooms/{roomId}` | Get a specific room |
| DELETE | `/api/v1/rooms/{roomId}` | Delete a room (fails with 409 if sensors assigned) |
| GET | `/api/v1/sensors` | List all sensors (optional `?type=` filter) |
| POST | `/api/v1/sensors` | Register a new sensor (validates roomId) |
| GET | `/api/v1/sensors/{sensorId}` | Get a specific sensor |
| GET | `/api/v1/sensors/{sensorId}/readings` | List reading history for a sensor |
| POST | `/api/v1/sensors/{sensorId}/readings` | Append a new reading (fails with 403 if MAINTENANCE) |

---

## Sample curl Commands (Assessment Evidence)

The commands below demonstrate successful interactions across different API areas and include expected HTTP outcomes.

### 1. Discovery endpoint
```bash
curl -i http://localhost:8080/api/v1/
```
Expected: `200 OK`

### 2. Create a new room
```bash
curl -i -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"HALL-01","name":"Main Hall","capacity":200}'
```
Expected: `201 Created` (+ `Location` header)

### 3. List all sensors filtered by type
```bash
curl -i "http://localhost:8080/api/v1/sensors?type=CO2"
```
Expected: `200 OK`

### 4. Register a new sensor (with a valid roomId)
```bash
curl -i -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-002","type":"Temperature","status":"ACTIVE","currentValue":21.0,"roomId":"ENG-205"}'
```
Expected: `201 Created` (+ `Location` header)

### 5. Post a sensor reading (updates parent sensor's currentValue)
```bash
curl -i -X POST http://localhost:8080/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":24.3}'
```
Expected: `201 Created` (+ `Location` header)

### 6. Retrieve reading history for a sensor
```bash
curl -i http://localhost:8080/api/v1/sensors/TEMP-001/readings
```
Expected: `200 OK`

### 7. Attempt to delete a room that still has sensors (expect HTTP 409)
```bash
curl -i -X DELETE http://localhost:8080/api/v1/rooms/LIB-301
```
Expected: `409 Conflict`

### 8. Register a sensor with a non-existent roomId (expect HTTP 422)
```bash
curl -i -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"BAD-001","type":"CO2","status":"ACTIVE","currentValue":0,"roomId":"FAKE-999"}'
```
Expected: `422 Unprocessable Entity`

### 9. Post a reading to a MAINTENANCE sensor (expect HTTP 403)
```bash
curl -i -X POST http://localhost:8080/api/v1/sensors/OCC-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":5.0}'
```
Expected: `403 Forbidden`

---

## Conceptual Report — Question Answers

### Part 1.1 — JAX-RS Resource Lifecycle

In JAX-RS, resource classes are request-scoped by default, so a new object is created for each request. For this reason, data is not kept inside resource class fields. Instead, a shared `DataStore` with `ConcurrentHashMap` is used so data remains available across requests and is safer under concurrent access.

---

### Part 1.2 — Hypermedia (HATEOAS)

HATEOAS helps clients discover the API from responses, not from hardcoded URLs. In this implementation, the discovery endpoint provides links to main resources, so clients can navigate from one entry point. This reduces tight coupling and makes future URL changes easier to handle.

---

### Part 2.1 — Returning IDs vs Full Room Objects

If only room IDs are returned, the response is smaller, but clients need extra calls to get room details. If full room objects are returned, the payload is bigger but clients get everything in one request. Full objects are used here because this is more practical for dashboards and reduces extra round-trips.

---

### Part 2.2 — DELETE Idempotency

Yes, this DELETE is idempotent. The first call on an existing deletable room returns `204` and removes it. Repeating the same call returns `404` because it is already gone. Even though the status code changes, the final server state is the same (the room does not exist).

---

### Part 3.1 — @Consumes and Media Type Mismatch

`@Consumes(MediaType.APPLICATION_JSON)` means the endpoint accepts JSON only. If a client sends another type such as `text/plain`, Jersey rejects it before the method executes and returns `415 Unsupported Media Type`.

---

### Part 3.2 — @QueryParam vs Path Segment for Filtering

`@QueryParam` is better for filtering because it keeps the resource the same (`/sensors`) and only changes the view (`?type=CO2`). It is optional and easy to combine with more filters. Using path segments for filters is less flexible and less natural for search.

---

### Part 4.1 — Sub-Resource Locator Pattern

The sub-resource locator keeps the API cleaner by delegating `/sensors/{sensorId}/readings` to a separate class. This separates sensor logic from reading-history logic and avoids one large controller class. It also passes `sensorId` context cleanly to the reading resource.

---

### Part 5.2 — HTTP 422 vs HTTP 404 for Missing References

`422` is more accurate here because the endpoint (`POST /sensors`) exists and the JSON format is valid, but the `roomId` reference is logically invalid. `404` would suggest the URL itself is wrong, which is not the real issue.

---

### Part 5.4 — Security Risks of Exposing Stack Traces

Showing stack traces to clients is risky because it leaks internal details like class names, package paths, and framework usage. Attackers can use that information to target known weaknesses. A global mapper that returns a generic `500` message helps prevent this information leak.

---

### Part 5.5 — Filter-Based Logging vs Manual Logging

Logging is a cross-cutting concern, so filters are the right place for it. With request/response filters, logging is done once for all endpoints, instead of repeating logger code in every method. This keeps resource classes cleaner and makes logging changes easier later.
