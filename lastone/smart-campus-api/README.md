# Smart Campus Sensor & Room Management API

JAX-RS (Jersey) RESTful API built for the **5COSC022W Client-Server Architectures** coursework.
Runs on an embedded **Grizzly** HTTP server — no external app server required.
All data is held in thread-safe in-memory `ConcurrentHashMap` / `ArrayList` (no database).

## Tech Stack
- Java 11
- Maven
- JAX-RS 2.1 (Jersey 2.41)
- Jackson (JSON)
- Grizzly embedded HTTP server

## Build & Run

```bash
mvn clean package
java -jar target/smart-campus-api.jar
```

The server starts at: **http://localhost:8080/api/v1**

(Alternative dev run: `mvn exec:java -Dexec.mainClass=com.smartcampus.app.Main`)

## Endpoints Overview

| Method | Path                                          | Description                          |
|--------|-----------------------------------------------|--------------------------------------|
| GET    | `/api/v1`                                     | Discovery / HATEOAS root             |
| GET    | `/api/v1/rooms`                               | List all rooms                       |
| POST   | `/api/v1/rooms`                               | Create a room                        |
| GET    | `/api/v1/rooms/{roomId}`                      | Get one room                         |
| DELETE | `/api/v1/rooms/{roomId}`                      | Delete a room (409 if has sensors)   |
| GET    | `/api/v1/sensors?type=CO2`                    | List sensors (optional type filter)  |
| GET    | `/api/v1/sensors/{sensorId}`                  | Get one sensor                       |
| POST   | `/api/v1/sensors`                             | Create sensor (422 if room missing)  |
| DELETE | `/api/v1/sensors/{sensorId}`                  | Delete a sensor                      |
| GET    | `/api/v1/sensors/{sensorId}/readings`         | List readings for a sensor           |
| POST   | `/api/v1/sensors/{sensorId}/readings`         | Add reading (403 if MAINTENANCE)     |

## Sample curl Commands

```bash
# 1. Discovery
curl http://localhost:8080/api/v1

# 2. List rooms (seeded with LIB-301, LAB-101)
curl http://localhost:8080/api/v1/rooms

# 3. Create a new room
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"LAB-202","name":"AI Lab","capacity":25}'

# 4. Filter sensors by type
curl "http://localhost:8080/api/v1/sensors?type=CO2"

# 5. Add a reading for an active sensor
curl -X POST http://localhost:8080/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":22.4}'

# 6. Try to delete a room that still has sensors -> 409 Conflict
curl -i -X DELETE http://localhost:8080/api/v1/rooms/LIB-301

# 7. Try to register a sensor in a nonexistent room -> 422
curl -i -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"type":"Temperature","status":"ACTIVE","roomId":"NOPE-999"}'

# 8. Add a reading to a MAINTENANCE sensor -> 403 Forbidden
curl -i -X POST http://localhost:8080/api/v1/sensors/OCC-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":1}'
```

## Postman

Import `postman/SmartCampus.postman_collection.json` into Postman. The collection covers
every endpoint plus the error scenarios (409, 422, 403, 404, 500).

---

## Conceptual Report (Coursework Questions)

### Part 1.1 — JAX-RS Resource Lifecycle
By default, JAX-RS creates a **new instance of the resource class for every incoming request** (per-request lifecycle). Because state is not preserved between requests, any data that must outlive a single request must live outside the resource — typically in a singleton (here, `DataStore`). Since multiple worker threads invoke the resource concurrently, the shared collections must be thread-safe; we use `ConcurrentHashMap` to prevent race conditions and lost updates that plain `HashMap`/`ArrayList` would suffer under concurrent mutation.

### Part 1.2 — HATEOAS
HATEOAS (Hypermedia As The Engine Of Application State) embeds **navigation links** inside each response so the client can discover available actions/resources at runtime instead of hard-coding URIs from static documentation. This decouples client and server: the server can move endpoints, version paths, or expose new actions without breaking the client, and new developers can explore the API simply by following links.

### Part 2.1 — IDs vs Full Objects in Lists
Returning **only IDs** keeps payloads small (low bandwidth, fast over mobile), but forces the client into N+1 follow-up requests to hydrate each item. Returning **full objects** is heavier on the wire but lets the client render lists immediately with no extra round trips. The right answer depends on use case; many APIs offer both via a `?fields=` or `?expand=` parameter.

### Part 2.2 — Idempotency of DELETE
`DELETE` is **idempotent**: calling it once or many times leaves the server in the same final state (the room is gone). In our implementation the **first** request returns `204 No Content`; subsequent identical requests return `404 Not Found`, but the server-side state does not change further — which is exactly what idempotency requires.

### Part 3.1 — `@Consumes(APPLICATION_JSON)`
If a client posts `text/plain` or `application/xml`, JAX-RS rejects the request before the handler runs and returns **HTTP 415 Unsupported Media Type**. The container compares the request's `Content-Type` to the values declared in `@Consumes`; on mismatch no `MessageBodyReader` is selected and the resource method is never invoked.

### Part 3.2 — `@QueryParam` vs Path Filtering
Query parameters are designed for **filtering, sorting and pagination on a single collection resource**. They compose freely (`?type=CO2&status=ACTIVE`), are optional, and don't change the resource's identity. Putting the filter in the path (`/sensors/type/CO2`) implies a **different resource**, prevents combining filters cleanly, and breaks caching/bookmarking conventions.

### Part 4.1 — Sub-Resource Locator Benefits
Sub-resource locators **delegate** nested paths to dedicated classes. This keeps each resource class small and focused (single responsibility), simplifies testing, and lets the locator inject runtime context (here, the `sensorId`) into the sub-resource. A monolithic controller defining every nested path becomes unreadable and entangles unrelated concerns.

### Part 5.2 — 422 vs 404
`404 Not Found` means the **request URL itself** does not map to any resource. When the URL is valid but the **JSON body references** a resource that doesn't exist, the request was syntactically correct but semantically invalid — exactly what `422 Unprocessable Entity` is for. It tells the client "I understood your request, but a referenced thing inside it is wrong," which is far more actionable.

### Part 5.4 — Risks of Leaking Stack Traces
Stack traces expose **library versions, package structure, file paths, framework internals, and sometimes secrets or query fragments**. An attacker can fingerprint vulnerable library versions (CVE matching), discover internal class names worth attacking, learn the OS/file layout, or even see SQL/business logic on validation errors. A generic 500 response with no detail is the safe default; details belong in server-side logs only.

### Part 5.5 — Filters vs Inline Logging
Filters apply **once, in one place**, to every request/response — a textbook cross-cutting concern. Sprinkling `Logger.info()` calls in every method is repetitive, easy to forget, inconsistent across developers, and pollutes business logic. Filters guarantee uniform observability, are trivial to disable/swap, and keep resource methods focused on their actual job.
