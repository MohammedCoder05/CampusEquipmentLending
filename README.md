# Campus Equipment Lending (Lab 02 & Lab 03)

Spring Boot REST API for managing campus lending desk profiles (`LendingDeskProfile`) and individual equipment listings (`EquipmentItem`), extended in Lab 03 with Bean Validation, database-backed pagination, custom domain exceptions, and centralized error handling.

- **Base package:** `edu.sst.campusequipmentlending`
- **Entry point:** `CampusEquipmentLendingApplication`
- **Java / Spring Boot:** Java 21 (compiled & tested on JDK 24), Spring Boot 3.5.0, Maven (`./mvnw`)

---

## Setup & Database Instructions

### Default: File-backed H2 Relational Database (Zero Setup)
By default, `src/main/resources/application.properties` uses a file-backed H2 database at `./data/campus_equipment_lending`, so records survive application restarts without external database setup.

```bash
./mvnw spring-boot:run
```

H2 Console (when running locally): `http://localhost:8080/h2-console`  
JDBC URL: `jdbc:h2:file:./data/campus_equipment_lending` | Username: `sa` | Password: *(empty)*

### Optional: PostgreSQL Profile (Docker Compose)
```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

### Run Tests
```bash
./mvnw test
```

---

## Lab 03 Features Implemented

### 1. Request Validation
- **DTOs** (`CreateRequest`, `ReplaceRequest`, `PatchRequest`) enforce Jakarta Bean Validation + custom `@TrimmedLength`:
  - `name`: required, nonblank, 2 to 100 characters after trimming
  - `email`: required, valid email format, at most 254 characters
  - `description`: required, nonblank, 5 to 1000 characters after trimming
  - `tags`: required array, 0 to 10 tags, each nonblank and 1 to 40 characters after trimming
  - `ownerId`: required for listing create/replace, positive integer
- **PATCH semantics:** omitted fields stay unchanged, `{}` is a valid no-op, `[]` clears tags, and explicit `null` for required fields returns `400 Bad Request`.
- **Path & query validation (`@Validated`):**
  - `{id}` and `{ownerId}` must be positive integers.
  - `page` defaults to `0` (minimum `0`); `size` defaults to `10` (range `1` to `100`).
  - `tag` on search routes is required, nonblank, and 1 to 40 characters after trimming.

### 2. Database Pagination
- Page response DTOs: `LendingDeskProfilePageResponse` and `EquipmentItemPageResponse` with fields:
  `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`.
- All 5 collection endpoints sort consistently by `id` ascending and paginate in the database via Spring Data JPA `Pageable` (including `DISTINCT` tag queries with `countQuery`):
  - `GET /api/profiles?page=0&size=10`
  - `GET /api/profiles/search?tag=...&page=0&size=10`
  - `GET /api/listings?page=0&size=10`
  - `GET /api/listings/search?tag=...&page=0&size=10`
  - `GET /api/listings/by-owner/{ownerId}?page=0&size=10`
- Empty results return `totalElements: 0`, `totalPages: 0`, `first: true`, `last: true`. Out-of-range pages return `200 OK` with empty `content` and accurate totals.

### 3. Custom Exceptions & Global Error Handling
- Custom exceptions in `edu.sst.campusequipmentlending.exception`:
  - `LendingDeskProfileNotFoundException` (`404`)
  - `EquipmentItemNotFoundException` (`404`)
  - `DuplicateLendingDeskProfileEmailException` (`409`)
  - `InvalidRequestException` (`400`)
- `GlobalExceptionHandler` (`@RestControllerAdvice`) returns `ErrorResponse` (`status`, `message`, `path`, `errors`), including field/parameter error maps on validation failures, `400` on malformed JSON / type mismatch / missing parameters, preserved framework statuses (`405`, `415`, `404`), and a safe `500` `"Internal server error"` via `catchAll`.

---

## Verification Results

1. **Automated Tests (`./mvnw test`):**
   - `CampusEquipmentLendingIntegrationTest`: **3/3 passed** (all 5 paginated routes, out-of-range & empty pages, `PUT`/`PATCH` no-op & tag clearing, validation errors, malformed requests, `404`/`409`/`405`/`415`).
   - `GlobalExceptionHandlerCatchAllTest`: **1/1 passed** (simulated unexpected `RuntimeException` returning safe `500` `ErrorResponse`).
   - Total: **4/4 tests passed**, `0` failures, `0` errors, `0` skipped.

A ready-to-import Postman collection is included at [`postman_collection.json`](postman_collection.json).
