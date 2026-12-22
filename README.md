# Campus Equipment Lending (Lab 02)

Spring Boot REST API for managing campus lending desk profiles (`LendingDeskProfile`) and individual equipment listings (`EquipmentItem`).

- **Base package:** `edu.sst.campusequipmentlending`
- **Entry point:** `CampusEquipmentLendingApplication`
- **Java / Spring Boot:** Java 21 (compiled & tested on JDK 24), Spring Boot 3.5.0, Maven (`./mvnw`)

---

## Setup & Database Instructions

### Default: File-backed H2 Relational Database (Zero Setup)
By default, `src/main/resources/application.properties` uses a file-backed H2 database at `./data/campus_equipment_lending`, so records survive application restarts without external database setup.

Run the application:
```bash
./mvnw spring-boot:run
```

H2 Console (when running locally): `http://localhost:8080/h2-console`  
JDBC URL: `jdbc:h2:file:./data/campus_equipment_lending` | Username: `sa` | Password: *(empty)*

### Optional: PostgreSQL Profile (Docker Compose)
A `docker-compose.yml` and `postgres` Spring profile (`src/main/resources/application-postgres.properties`) are included for PostgreSQL 17:

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

Override defaults with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` if needed.

### Run Tests
```bash
./mvnw test
```

---

## DTO & Update Design Decisions

- **Separate DTOs per operation** in `edu.sst.campusequipmentlending.dto`:
  - `LendingDeskProfileCreateRequest`, `LendingDeskProfileReplaceRequest`, `LendingDeskProfilePatchRequest`, `LendingDeskProfileResponse`
  - `EquipmentItemCreateRequest`, `EquipmentItemReplaceRequest`, `EquipmentItemPatchRequest`, `EquipmentItemResponse`
- **Entity isolation:** JPA entities (`LendingDeskProfile`, `EquipmentItem`) never cross controller boundaries; all controller inputs and outputs use DTOs.
- **PUT vs. PATCH:**
  - `PUT` replaces the full editable state of the resource while preserving the generated `id`. All fields are required.
  - `PATCH` tracks which JSON fields were explicitly supplied (`*Provided` flags in the patch DTO). Unsupplied fields remain unchanged.
- **Explicit `null` handling in `PATCH`:**
  - Because `name`, `email`, `description`, `tags`, and `ownerId` are required domain attributes, supplying an explicit `null` in a `PATCH` payload (e.g., `{"name": null}`) is rejected with **`400 Bad Request`**.
- **Tag normalization & search:**
  - Tags are trimmed and deduplicated case-insensitively on write.
  - `searchByTag` uses custom JPQL with bound parameters (`LOWER(t) = LOWER(:tag)`) and `DISTINCT` so mixed-case queries match complete tags without duplicates.
- **Status codes:**
  - `201 Created` on `POST`
  - `200 OK` on `GET`, `PUT`, and `PATCH` (empty lists/searches return `[]`)
  - `400 Bad Request` on invalid input or explicit `null` in `PATCH`
  - `404 Not Found` on missing profile/listing or unknown `ownerId` (including `/api/listings/by-owner/{ownerId}`)
  - `409 Conflict` on duplicate contact email (case-insensitive)

---

## API Endpoints & Examples

### Lending Desk Profiles (`/api/profiles`)

| Method | Path | Controller Method | Description |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | Create a lending desk profile (`201`) |
| `GET` | `/api/profiles` | `findAll` | List all profiles (`200`) |
| `GET` | `/api/profiles/{id}` | `findById` | Get profile by ID (`200` / `404`) |
| `PUT` | `/api/profiles/{id}` | `replace` | Replace full editable state (`200` / `404` / `409`) |
| `PATCH` | `/api/profiles/{id}` | `patch` | Partial update (`200` / `400` / `404` / `409`) |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | Case-insensitive tag search (`200`) |

### Equipment Listings (`/api/listings`)

| Method | Path | Controller Method | Description |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | Create an equipment listing (`201` / `404` if owner missing) |
| `GET` | `/api/listings` | `findAll` | List all listings (`200`) |
| `GET` | `/api/listings/{id}` | `findById` | Get listing by ID (`200` / `404`) |
| `PUT` | `/api/listings/{id}` | `replace` | Replace full editable state (`200` / `404`) |
| `PATCH` | `/api/listings/{id}` | `patch` | Partial update (`200` / `400` / `404`) |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | Case-insensitive tag search (`200`) |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | List items owned by a profile (`200` / `404` if owner missing) |

### Sample Walkthrough (`curl`)

```bash
# 1. Create Media Lab Lending Desk (201 Created)
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Media Lab Lending Desk",
    "email": "media-desk@example.test",
    "description": "Camera and audio equipment",
    "tags": ["media"]
  }'

# 2. Create Camera CAM-014 under that profile (201 Created)
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Camera CAM-014",
    "description": "Mirrorless camera kit with battery and bag",
    "tags": ["camera"],
    "ownerId": 1
  }'

# 3. Mixed-case tag searches (200 OK)
curl "http://localhost:8080/api/profiles/search?tag=MeDiA"
curl "http://localhost:8080/api/listings/search?tag=CaMeRa"

# 4. Retrieve listing through its owner (200 OK)
curl http://localhost:8080/api/listings/by-owner/1
```

A ready-to-import Postman collection is included at [`postman_collection.json`](postman_collection.json).

---

## Verification Results

1. **Automated Integration Tests (`./mvnw test`):**
   - `CampusEquipmentLendingIntegrationTest`: **3/3 tests passed** (`0` failures, `0` errors, `0` skipped).
   - Verified full CRUD, sample walkthrough, mixed-case tag search, empty search results (`[]`), `PUT` full replacement, `PATCH` partial update preservation, explicit `null` in `PATCH` (`400`), invalid input (`400`), missing profile/listing (`404`), unknown owner (`404`), and duplicate contact email (`409`).
2. **Restart Persistence Check (Packaged JAR + File-backed H2):**
   - Created `Media Lab Lending Desk` (`POST /api/profiles` -> `201`) and `Camera CAM-014` (`POST /api/listings` -> `201`).
   - Stopped the JVM, restarted `target/campus-equipment-lending-0.0.1-SNAPSHOT.jar`, and confirmed `GET /api/profiles`, `GET /api/listings`, and `GET /api/listings/by-owner/1` all returned `200 OK` with the persisted DTO records.
