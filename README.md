# Pet Manager

A RESTful CRUD API for managing pets, built with Spring Boot 3 following Clean Architecture and Domain-Driven Design principles.

---

## Requirements

| Requirement | Detail |
|---|---|
| Java | 21 |
| Gradle | Wrapper included (`./gradlew`) |
| Runtime dependencies | None — persistence is in-memory, no database required |

---

## Key Architectural Decisions

### Clean Architecture

The codebase is divided into four strict layers. Dependencies only point inward.

```
web  →  application  →  domain
              ↑
        infrastructure
```

| Layer | Package | Responsibility |
|---|---|---|
| Domain | `domain/` | Rich `Pet` entity, business rules, repository port |
| Application | `application/` | Use-case orchestration, DTOs, pagination utilities |
| Infrastructure | `infrastructure/` | In-memory repository adapter, persistence translation |
| Web | `web/` | HTTP controller, MapStruct mapper, exception handler |

### Rich Domain Model

`Pet` owns all its state transitions — no anemic model, no public setters.

- `Pet.create()` — factory for new pets; generates a **UUID v7** id
- `Pet.reconstitute()` — factory for restoring persisted state; exclusively called by `PetPersistenceMapper`
- `Pet.updateDetails()` — PATCH semantics + optimistic locking
- `Pet.softDelete()` — immediate logical deletion
- `Pet.scheduleDeletion(Instant)` — forward logical deletion; `isDeleted()` only returns `true` when `deletedAt ≤ now`
- `Pet.toString()` — switches over the pet species to branch to the species-specific stringify logic

### Persistence Translation Layer

`PetModel` (infrastructure) and `Pet` (domain) are distinct classes translated by `PetPersistenceMapper`. The domain entity carries no persistence annotations and is never stored directly, making a swap to JPA or MongoDB a contained infrastructure change.

### UUID v7 and Cursor-Based Pagination

Pet ids are **time-ordered UUID v7** (RFC 9562). Because newer UUIDs are lexicographically greater, LIFO ordering is achieved via `UUID.compareTo()` with no explicit timestamp sort column.

`GET /v1/pets` supports cursor pagination:
- `starting_after` — id of the last item on the current page; the next page contains only pets with a smaller (older) UUID
- `limit` — page size, clamped to 1–50, default 20

`PageCollector` uses a `limit + 1` lookahead probe to determine `isLast` without a separate count query.

### Optimistic Locking

Every `Pet` carries a `version` field incremented on each `updateDetails()` call. `PATCH /v1/pets/{id}` requires the client to send the current version; a mismatch returns `409 Conflict`.

### Builder Pattern

All value objects are immutable, ensuring thread safety and state integrity. Mutable setters are absent across the codebase:
- `Pet.Builder`, `PetModel.Builder`, `PetResponseDTO.Builder`, `Page.Builder`
- Request DTOs use `@JsonCreator` + `@JsonProperty` for Jackson deserialization

---

## Running Locally

```bash
./gradlew bootRun
```

The service starts on **http://localhost:8080**.

### Run the tests

```bash
./gradlew test
```

---

## API Reference

### OpenAPI / Swagger UI

| Resource | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

### Endpoints

| Method | Path | Description | Success |
|---|---|---|---|
| `POST` | `/v1/pets` | Create a pet | `201 Created` |
| `GET` | `/v1/pets/{id}` | Fetch a pet by id | `200 OK` |
| `GET` | `/v1/pets` | Search and paginate pets | `200 OK` |
| `PATCH` | `/v1/pets/{id}` | Partially update a pet | `200 OK` |
| `DELETE` | `/v1/pets/{id}` | Soft-delete a pet | `204 No Content` |

### Query Parameters — `GET /v1/pets`

| Parameter | Type | Description |
|---|---|---|
| `name` | `string` | Case-insensitive partial match |
| `species` | `enum` | `DOG`, `CAT`, `RABBIT`, `BIRD`, `FISH`, `OTHER` |
| `age` | `integer` | Exact match |
| `owner_name` | `string` | Case-insensitive partial match |
| `starting_after` | `UUID` | Cursor — id of the last item on the previous page |
| `limit` | `integer` | Page size (1–50, default 20) |

### Response Shape — `GET /v1/pets`

```json
{
  "content": [ { "id": "...", "name": "Buddy", "species": "DOG", ... } ],
  "isLast": false
}
```

When `isLast` is `false`, pass the `id` of the last item in `content` as `starting_after` to fetch the next page.

### Error Responses

All errors follow [RFC 7807 Problem Detail](https://www.rfc-editor.org/rfc/rfc7807):

| Scenario | Status |
|---|---|
| Pet not found | `404 Not Found` |
| Stale optimistic lock version | `409 Conflict` |
| Validation failure | `400 Bad Request` |
