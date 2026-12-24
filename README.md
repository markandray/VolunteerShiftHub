# Volunteer Shift Hub — Lab 03

A Spring Boot REST API for maintaining a directory of volunteer organizers
and the shifts they list. Each shift belongs to an existing organizer,
and both resources can be searched by complete cause tags.

- **Author:** Markandray Rathod
- **Milestone:** Spring Boot Lab 03
- **Language:** Java 17
- **Database:** PostgreSQL

## Scope

Lab 03 extends the Lab 02 implementation while preserving the existing
application entry point, resource models, REST routes and service method names.

### Implemented features

- Organizer profile creation, retrieval, replacement and partial updates.
- Volunteer shift creation, retrieval, replacement and partial updates.
- Required organizer ownership for every volunteer shift.
- Case-insensitive exact tag searching.
- Jakarta Bean Validation for request bodies and nested collection elements.
- Strict JSON string and integer type validation.
- Path variable and query parameter validation.
- Pagination for all five collection endpoints.
- Deterministic ascending ID ordering.
- Centralized exception handling and standardized JSON error responses.
- Case-insensitive organizer email conflict detection.
- Database uniqueness enforcement and transaction rollback.
- Automated Maven and Postman regression testing.
- PostgreSQL persistence verification across application restarts.

Authentication, authorization, event publishing, capacity enforcement,
volunteer sign-ups and cancellations are outside the current milestone.

### Previous milestone

The original Lab 02 implementation and documentation are preserved in the
[`lab-02-submission`](https://github.com/markandray/VolunteerShiftHub/tree/lab-02-submission)
Git tag.

## Technology and prerequisites

| Technology | Version or purpose |
| --- | --- |
| Java | 17 |
| Spring Boot | 4.2.1 |
| Spring MVC | REST controllers and HTTP request handling |
| Spring Data JPA | Repository abstraction and pagination |
| Hibernate | Object-relational mapping and persistence |
| Jakarta Bean Validation | Request and parameter validation |
| Jackson | JSON serialization and deserialization |
| PostgreSQL | Tested with 19.0 |
| Maven Wrapper | Build, testing and packaging |
| JUnit and Mockito | Automated application testing |
| Postman | API regression collection |
| Newman | Tested with 6.2.3 |
| Python | Optional collection generation |
| Git | Version control |

The application uses port 8080 and PostgreSQL on localhost:5432 by default.
A global Maven installation is not required.

Newman and Python are optional for running the application. Newman executes
the Postman collection from the command line, while Python regenerates the
collection from its source generator.

## Setup and run

### 1. Clone

```bash
git clone https://github.com/markandray/VolunteerShiftHub.git
cd VolunteerShiftHub
java -version
./mvnw -version
```

If needed on macOS/Linux, run `chmod +x mvnw`.

### 2. Prepare PostgreSQL

Start your local PostgreSQL service. For the tested Homebrew installation:

```bash
brew services start postgresql@19
pg_isready
```

Connect as a local PostgreSQL administrator (the example assumes the current macOS account has admin access):

```bash
psql -d postgres
```

Create the following role and database **only if they do not already exist**:

```sql
CREATE ROLE volunteershifthub_user WITH LOGIN;
\password volunteershifthub_user
CREATE DATABASE volunteershifthub OWNER volunteershifthub_user;
\q
```

The password prompt is interactive. Use your own local password; no database password is stored in the repository. Verify connectivity:

```bash
psql -h localhost -p 5432 -U volunteershifthub_user -d volunteershifthub -W
```

Exit with `\q`.

The application properties configure:

| Setting | Value |
| --- | --- |
| Application name | Volunteer Shift Hub |
| Server port | 8080 |
| JDBC URL | jdbc:postgresql://localhost:5432/volunteershifthub |
| Database user | volunteershifthub_user |
| Password | `VOLUNTEER_DB_PASSWORD` environment variable |
| Hibernate schema management | update |
| Open EntityManager in View | false |

Hibernate creates or updates the required tables on startup. It does not require a manual schema creation script.

### 3. Supply the password and start the application

On macOS with zsh:

```zsh
read -rs "VOLUNTEER_DB_PASSWORD?Enter database password: "
echo
export VOLUNTEER_DB_PASSWORD
./mvnw spring-boot:run
```

On Bash, use `read -rs -p "Enter database password: " VOLUNTEER_DB_PASSWORD` instead of the zsh read command, then export the variable as above. Set it in each new terminal session as needed. On Windows the equivalent wrapper is `mvnw.cmd` and the password can be set as a session environment variable.

Check the application:

```bash
curl -i http://localhost:8080/api/profiles
curl -i http://localhost:8080/api/listings
```

An empty database returns HTTP 200 with the following pagination
response for either collection endpoint:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Pagination applies to collection endpoints only. Individual resource
lookups and successful write operations continue to return a single
resource response object.

## Project structure

```text
src/main/java/edu/sst/volunteershifthub/
├── controller/
│   ├── OrganizerProfileController.java
│   └── VolunteerShiftController.java
├── dto/
│   ├── ErrorResponse.java
│   ├── OrganizerProfileCreateRequest.java
│   ├── OrganizerProfilePageResponse.java
│   ├── OrganizerProfilePatchRequest.java
│   ├── OrganizerProfileReplaceRequest.java
│   ├── OrganizerProfileResponse.java
│   ├── StrictLongDeserializer.java
│   ├── StrictStringDeserializer.java
│   ├── VolunteerShiftCreateRequest.java
│   ├── VolunteerShiftPageResponse.java
│   ├── VolunteerShiftPatchRequest.java
│   ├── VolunteerShiftReplaceRequest.java
│   └── VolunteerShiftResponse.java
├── entity/
│   ├── OrganizerProfile.java
│   └── VolunteerShift.java
├── exception/
│   ├── DuplicateOrganizerProfileEmailException.java
│   ├── GlobalExceptionHandler.java
│   ├── InvalidRequestException.java
│   ├── OrganizerProfileNotFoundException.java
│   └── VolunteerShiftNotFoundException.java
├── repository/
│   ├── OrganizerProfileRepository.java
│   └── VolunteerShiftRepository.java
├── service/
│   ├── OrganizerProfileService.java
│   ├── PaginationSupport.java
│   └── VolunteerShiftService.java
└── VolunteerShiftHubApplication.java
```

### Layer responsibilities

| Layer | Responsibility |
| --- | --- |
| Controller | HTTP routes, request validation and response statuses |
| DTO | Request contracts, response contracts and JSON type validation |
| Entity | Persistent database models and relationships |
| Repository | JPA persistence, filtering and paginated queries |
| Service | Business rules, transactions and DTO mapping |
| Exception | Domain exceptions and centralized HTTP error handling |

The application contains 28 production Java source files and 13 automated
test classes.

Tests are organized under `src/test/java/edu/sst/volunteershifthub/`
and cover controllers, DTOs, repositories, services, exception handling
and application startup.

### Postman resources

```text
postman/
├── VolunteerShiftHub_Lab02.postman_collection.json
├── VolunteerShiftHub_Lab03.postman_collection.json
├── generate_lab03_collection.py
└── reset_lab03_test_data.sql
```

The Lab 02 collection is retained for historical reference. Use the Lab 03
collection with the current application because pagination, validation and
error response contracts have changed.

## Database design

The application uses PostgreSQL with Hibernate-managed persistence.

### Tables

| Table | Purpose |
| --- | --- |
| organizer_profiles | Organizer profile records |
| organizer_causes | Organizer cause collections |
| volunteer_shifts | Volunteer shift records |
| volunteer_shift_tags | Volunteer shift cause-tag collections |

### Entity relationships

```text
OrganizerProfile (1)
    |
    | One-to-many logical relationship
    |
    +---- VolunteerShift (many)

OrganizerProfile
    +---- causes (element collection)

VolunteerShift
    +---- causeTags (element collection)
```

Each volunteer shift has a required many-to-one relationship with
an existing organizer profile.

The `owner_id` foreign key references `organizer_profiles.id`.

The organizer entity does not require a bidirectional collection
of shifts. Shifts are retrieved through repository queries.

Both entities use database-generated identity primary keys.

Cause collections are persisted using `@ElementCollection`
and separate collection tables.

### Database integrity

- Primary keys uniquely identify persisted resources.
- Foreign keys enforce valid resource relationships.
- Required database columns use non-null constraints.
- Organizer email has a database uniqueness constraint.
- Service transactions protect write operations.
- Entity collections use sets to avoid duplicate stored tags.

Organizer email values are normalized to lowercase before API writes.
The service also performs case-insensitive duplicate email checks.

The database uniqueness constraint protects exact stored email values,
including concurrent attempts to store the same normalized email.

Direct SQL writes bypassing service normalization are not covered
by the same case-insensitive API validation guarantees.

### Database isolation for testing

Three separate databases are used for development and verification:

| Database | Purpose |
| --- | --- |
| volunteershifthub | Normal application development and persisted data |
| volunteershifthub_test | Isolated Maven integration testing |
| volunteershifthub_postman | Isolated live HTTP regression testing |

The test databases are additional development safeguards, not
additional application requirements.

The normal application uses Hibernate schema management `update`.

Maven integration tests use `create-drop` only against the dedicated
test database.

Postman testing uses `update` against its dedicated database so that
persistence can be verified across application restarts.

Never run destructive test cleanup or create-drop schema management
against the normal application database.

## REST endpoints

Base URL: `http://localhost:8080`

All write endpoints accept JSON with `Content-Type: application/json`.

### OrganizerProfile

| HTTP | Path | Method | Success | Response |
| --- | --- | --- | --- | --- |
| POST | `/api/profiles` | create | 201 | OrganizerProfileResponse |
| GET | `/api/profiles` | findAll | 200 | OrganizerProfilePageResponse |
| GET | `/api/profiles/{id}` | findById | 200 | OrganizerProfileResponse |
| PUT | `/api/profiles/{id}` | replace | 200 | OrganizerProfileResponse |
| PATCH | `/api/profiles/{id}` | patch | 200 | OrganizerProfileResponse |
| GET | `/api/profiles/search?tag=environment` | searchByTag | 200 | OrganizerProfilePageResponse |

### VolunteerShift

| HTTP | Path | Method | Success | Response |
| --- | --- | --- | --- | --- |
| POST | `/api/listings` | create | 201 | VolunteerShiftResponse |
| GET | `/api/listings` | findAll | 200 | VolunteerShiftPageResponse |
| GET | `/api/listings/{id}` | findById | 200 | VolunteerShiftResponse |
| PUT | `/api/listings/{id}` | replace | 200 | VolunteerShiftResponse |
| PATCH | `/api/listings/{id}` | patch | 200 | VolunteerShiftResponse |
| GET | `/api/listings/search?tag=cleanup` | searchByTag | 200 | VolunteerShiftPageResponse |
| GET | `/api/listings/by-owner/{ownerId}` | findByOwnerId | 200 | VolunteerShiftPageResponse |

All 13 Lab 02 routes remain available. Lab 03 changes the five
collection responses to paginated objects while preserving individual
resource and successful write response contracts.

## Request validation

Jakarta Bean Validation is applied to request DTOs, nested collection
elements, path variables and query parameters. All POST, PUT and PATCH
request bodies use `@Valid`.

### Organizer profile fields

| Field | JSON type | Validation |
| --- | --- | --- |
| organizationName | String | Required, nonblank, 2-100 characters |
| email | String | Required, valid email, maximum 254 characters |
| mission | String | Required, nonblank, 5-1000 characters |
| causes | Array of strings | Required, 0-10 entries |
| Each cause | String | Nonblank, 1-40 characters |

### Volunteer shift fields

| Field | JSON type | Validation |
| --- | --- | --- |
| title | String | Required, nonblank, 2-100 characters |
| description | String | Required, nonblank, 5-1000 characters |
| causeTags | Array of strings | Required, 0-10 entries |
| Each cause tag | String | Nonblank, 1-40 characters |
| ownerId | Integer | Required, positive, references an existing organizer |

Required fields must be present for POST and PUT requests.

String values are trimmed before validation. Organizer emails are
normalized to lowercase. Volunteer shift tags are also normalized
to lowercase.

Request collections use lists so that the maximum of ten entries is
validated before duplicate values are removed during persistence.

### POST, PUT and PATCH semantics

| Operation | Behavior |
| --- | --- |
| POST | Creates a resource with a generated ID |
| PUT | Replaces all editable fields and preserves the resource ID |
| PATCH | Updates only supplied fields and preserves omitted fields |

For PATCH requests:

- Omitted fields remain unchanged.
- Supplied fields must satisfy their validation constraints.
- Explicit JSON null values are rejected with HTTP 400.
- An empty causes or causeTags array clears that collection.
- An empty JSON object is a valid no-op update.
- Changing ownerId requires an existing organizer.

### Strict JSON type validation

`StrictStringDeserializer` rejects numeric and boolean values supplied
where JSON strings are expected.

`StrictLongDeserializer` requires ownerId to be a JSON integer.
Quoted integers, decimal values, booleans, arrays and objects are rejected.

These deserializers prevent automatic JSON type coercion from accepting
invalid request values.

### Path and query parameters

| Parameter | Validation |
| --- | --- |
| id | Positive integer |
| ownerId | Positive integer |
| page | Integer, minimum 0, default 0 |
| size | Integer, 1-100, default 10 |
| tag | Required, trimmed, nonblank, 1-40 characters |

Malformed JSON, missing required values, invalid parameter types and
constraint violations return HTTP 400.

A valid positive ID that does not identify an existing resource
returns HTTP 404 instead.

## Pagination and filtering

Pagination is available on all five collection endpoints:

- GET /api/profiles
- GET /api/profiles/search
- GET /api/listings
- GET /api/listings/search
- GET /api/listings/by-owner/{ownerId}

### Pagination parameters

| Parameter | Default | Allowed values |
| --- | ---: | --- |
| page | 0 | Nonnegative integer |
| size | 10 | Integer from 1 to 100 |

Page numbering starts at zero. All collection results are ordered
by ascending resource ID.

### Example requests

```bash
curl -i 'http://localhost:8080/api/profiles?page=0&size=2'

curl -i 'http://localhost:8080/api/listings?page=1&size=2'

curl -i 'http://localhost:8080/api/profiles/search?tag=environment&page=0&size=5'

curl -i 'http://localhost:8080/api/listings/search?tag=cleanup&page=0&size=5'
```

For owner-filtered pagination, replace 1 with an existing organizer ID:

```bash
curl -i 'http://localhost:8080/api/listings/by-owner/1?page=0&size=5'
```

### Paginated response contract

Illustrative organizer response:

```json
{
  "content": [
    {
      "id": 1,
      "organizationName": "River Cleanup Collective",
      "email": "river-team@example.test",
      "mission": "Organizes riverside cleanups",
      "causes": ["environment"]
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 3,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

| Property | Type | Meaning |
| --- | --- | --- |
| content | Array | Resources on the requested page |
| page | Integer | Requested zero-based page number |
| size | Integer | Requested page size |
| totalElements | Long | Total number of matching resources |
| totalPages | Integer | Total number of matching pages |
| first | Boolean | Whether this is the first page |
| last | Boolean | Whether this is the last page or beyond it |

An empty result returns HTTP 200 with empty content, zero totalElements,
zero totalPages and both first and last set to true.

An out-of-range page returns HTTP 200 with empty content while
preserving the correct matching totals and requested page metadata.

An existing organizer with no shifts returns an empty page.
A nonexistent organizer returns HTTP 404.

### Repository implementation

The repositories extend `JpaRepository` and use its inherited
`findAll(Pageable)` method.

Additional organizer repository methods:

- `findByEmailIgnoreCase(String email)`
- `findDistinctByTag(String tag, Pageable pageable)`

Additional volunteer shift repository methods:

- `findDistinctByTag(String tag, Pageable pageable)`
- `findByOwner_Id(Long ownerId, Pageable pageable)`

Tag searches use bound JPQL parameters and case-insensitive equality,
not substring matching.

Distinct queries and distinct count queries prevent duplicate resources
from affecting page content or matching totals.

Filtering occurs in the database before pagination. Services create
`PageRequest` instances with ascending ID ordering and map repository
pages to the corresponding page response DTO.

`PaginationSupport` also handles out-of-range requests whose calculated
offset exceeds the integer offset supported by JPA.

## Centralized exception handling

`GlobalExceptionHandler` uses `@RestControllerAdvice` and
`@ExceptionHandler` to produce consistent JSON error responses.

### Domain exceptions

| Exception | HTTP status | Purpose |
| --- | --- | --- |
| OrganizerProfileNotFoundException | 404 | Missing organizer or shift owner |
| VolunteerShiftNotFoundException | 404 | Missing volunteer shift |
| DuplicateOrganizerProfileEmailException | 409 | Conflicting organizer email |
| InvalidRequestException | 400 | Invalid service-level request parameters |

### HTTP status behavior

| Status | Meaning |
| --- | --- |
| 200 OK | Successful retrieval or update |
| 201 Created | Successful creation |
| 400 Bad Request | Invalid input, malformed JSON or invalid parameters |
| 404 Not Found | Requested organizer, shift or owner does not exist |
| 405 Method Not Allowed | Unsupported HTTP method |
| 409 Conflict | Duplicate organizer email |
| 415 Unsupported Media Type | Unsupported request content type |
| 500 Internal Server Error | Unexpected server failure |

### Error response contract

All handled errors use the `ErrorResponse` DTO:

| Property | Type | Meaning |
| --- | --- | --- |
| status | Integer | HTTP status code |
| message | String | Human-readable error message |
| path | String | Request URI path |
| errors | Object | Field or parameter validation messages |

Illustrative validation error:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "organizationName": "must not be blank"
  }
}
```

Validation errors identify affected fields or parameters when available.
Errors without field-specific information return an empty errors object.

Unexpected exceptions are logged on the server and return the generic
message `Internal server error`. Internal stack traces and exception
details are not exposed to API clients.

### Transaction and integrity behavior

Service-level transactions protect database writes.

Organizer emails are normalized and checked case-insensitively before
creation or modification. A database uniqueness constraint also protects
against duplicate stored email values.

Recognized email uniqueness violations are translated to HTTP 409.
Unrelated database integrity failures are not incorrectly classified
as duplicate email conflicts.

Owner existence is checked before creating a shift or applying an
ownership change.

Invalid requests and rejected writes must leave existing persisted
resource values unchanged.

## Example workflow

The following matches the lab's sample. Run it on a fresh database or reuse the existing organizer if the sample email already exists (creating it again would correctly return 409).

### Create an organizer

```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H 'Content-Type: application/json' \
  -d '{
    "organizationName": "River Cleanup Collective",
    "email": "river-team@example.test",
    "mission": "Organizes riverside cleanups",
    "causes": ["environment"]
  }'
```

Expected: 201 Created, with a generated `id` and all profile DTO fields.

### Create a shift for that organizer

Use the generated organizer ID from the response. In this example, replace the value 1 with the actual ID:

```bash
OWNER_ID=1
curl -i -X POST http://localhost:8080/api/listings \
  -H 'Content-Type: application/json' \
  -d "{
    \"title\": \"Riverside sorting shift\",
    \"description\": \"Saturday 09:00 at the east entrance\",
    \"causeTags\": [\"cleanup\"],
    \"ownerId\": $OWNER_ID
  }"
```

Example response (IDs are illustrative):

```json
{
  "id": 1,
  "title": "Riverside sorting shift",
  "description": "Saturday 09:00 at the east entrance",
  "causeTags": ["cleanup"],
  "ownerId": 1
}
```

### Find by tag and owner

```bash
curl -i 'http://localhost:8080/api/profiles/search?tag=ENVIRONMENT'
curl -i 'http://localhost:8080/api/listings/search?tag=cleanup'
curl -i "http://localhost:8080/api/listings/by-owner/$OWNER_ID"
```

### Replace and patch operations

Use the generated shift ID (1 below is an example):

```bash
SHIFT_ID=1
curl -i -X PUT "http://localhost:8080/api/listings/$SHIFT_ID" \
  -H 'Content-Type: application/json' \
  -d "{
    \"title\": \"Riverside sorting shift\",
    \"description\": \"Sunday 10:00 at the west entrance\",
    \"causeTags\": [\"cleanup\"],
    \"ownerId\": $OWNER_ID
  }"

curl -i -X PATCH "http://localhost:8080/api/listings/$SHIFT_ID" \
  -H 'Content-Type: application/json' \
  -d '{"description":"Sunday 11:00 at the west entrance"}'
```

PUT replaces all editable fields; PATCH changes only supplied valid fields. Omitted fields remain unchanged. A request such as `{"causeTags":[]}` clears the tags, while `{"causeTags":null}` returns HTTP 400. An empty JSON object is a valid no-op PATCH request.

## DTO design decisions

| Design decision | Reason |
| --- | --- |
| Separate create, replace and patch DTOs | Different required-field and partial-update contracts |
| Separate response DTOs | Avoid exposing persistence entities directly |
| Separate page response DTOs | Stable pagination metadata and resource content |
| ErrorResponse DTO | Consistent error response structure |
| List-based request collections | Validate raw input count before deduplication |
| Set-based entity collections | Prevent duplicate persisted tags |
| Strict JSON deserializers | Reject inappropriate automatic type coercion |
| Jackson null handling for PATCH | Distinguish omitted fields from explicit null values |
| ownerId in shift responses | Avoid unnecessary nested entity serialization |
| Transactional DTO mapping | Access lazy relationships within service transactions |

The create and replace DTOs do not expose client-assigned database IDs.
Generated resource IDs are preserved during PUT and PATCH operations.

`@NotBlank`, `@NotNull`, `@Size`, `@Email`, `@Positive`,
`@Pattern`, `@Min` and `@Max` express the applicable validation rules.

`@Valid` triggers request-body validation, including nested collection
element constraints. Spring MVC method validation checks constrained
path and query parameters.

PATCH DTOs use optional fields together with validation constraints
that permit omission. Jackson rejects explicit JSON null values.

The application disables Open EntityManager in View. Service-level
transactions support mapping lazy entity relationships and collections
before returning response DTOs.

## Automated verification

Lab 03 includes automated DTO, controller, repository, service,
exception-handling and application integration tests.

Live HTTP behavior is additionally verified using the Lab 03
Postman collection and Newman.

### Prepare isolated test databases

Connect to PostgreSQL as a local administrator:

```bash
psql -d postgres
```

Create the following databases only if they do not already exist.
The application role must already exist.

```sql
CREATE DATABASE volunteershifthub_test
    OWNER volunteershifthub_user;

CREATE DATABASE volunteershifthub_postman
    OWNER volunteershifthub_user;
```

Exit psql using `\q`.

Set the `VOLUNTEER_DB_PASSWORD` environment variable using the
interactive password instructions in the setup section.

### Maven tests

Run the complete test suite against the isolated Maven test database:

```bash
SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/volunteershifthub_test" \
SPRING_DATASOURCE_USERNAME="volunteershifthub_user" \
SPRING_DATASOURCE_PASSWORD="$VOLUNTEER_DB_PASSWORD" \
SPRING_JPA_HIBERNATE_DDL_AUTO="create-drop" \
./mvnw clean verify
```

This command compiles the application, executes the automated
tests and builds the executable Spring Boot JAR.

The expected artifact is:

```text
target/volunteershifthub-0.0.1-SNAPSHOT.jar
```

WARNING: Hibernate create-drop is destructive. Use it only with
the dedicated Maven test database.

### Maven test coverage

| Test class | Coverage |
| --- | --- |
| DtoValidationTests | DTO constraints and normalization |
| OrganizerProfileValidationTests | Organizer HTTP request validation |
| VolunteerShiftValidationTests | Shift HTTP request validation |
| StrictJsonTypeValidationTests | Incorrect JSON value types |
| ControllerPaginationTests | Pagination parameters and response contracts |
| GlobalExceptionHandlerTests | 17 tests covering standardized errors, specific framework handlers and unexpected failures |
| RepositoryIntegrationTests | Persistence and repository queries |
| RepositoryPaginationIntegrationTests | Paged queries and distinct counts |
| OrganizerProfileServiceIntegrationTests | Organizer business rules and integrity |
| VolunteerShiftServiceIntegrationTests | Shift business rules and ownership |
| ServicePaginationIntegrationTests | Service-level pagination and filtering |
| DatabaseIntegrityIntegrationTests | Unique constraints and transaction rollback |
| VolunteerShiftHubApplicationTests | Application context startup |

### Start the isolated Postman application

Stop any other application using port 8080 before starting this
instance.

In a terminal with the database password configured:

```bash
SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/volunteershifthub_postman" \
SPRING_DATASOURCE_USERNAME="volunteershifthub_user" \
SPRING_DATASOURCE_PASSWORD="$VOLUNTEER_DB_PASSWORD" \
SPRING_JPA_HIBERNATE_DDL_AUTO="update" \
SERVER_ADDRESS="127.0.0.1" \
SERVER_PORT="8080" \
java -jar target/volunteershifthub-0.0.1-SNAPSHOT.jar
```

The Postman database must be empty before the complete collection
is executed.

Check both collection endpoints:

```bash
curl -i http://127.0.0.1:8080/api/profiles
curl -i http://127.0.0.1:8080/api/listings
```

Both should report zero totalElements.

### Postman collection

Import the following collection into Postman:

```text
postman/VolunteerShiftHub_Lab03.postman_collection.json
```

The collection uses `http://127.0.0.1:8080` as its default base URL.

Run the complete collection in folder order using Collection Runner.
The collection creates its own fixtures and captures generated IDs.

Individual requests may depend on fixtures created by earlier requests.

The collection contains eight folders:

| Folder | Requests |
| --- | ---: |
| 01 - Baseline checks | 5 |
| 02 - Organizer operations | 20 |
| 03 - Volunteer shift operations | 28 |
| 04 - Pagination and filtering | 51 |
| 05 - Organizer validation | 74 |
| 06 - Volunteer shift validation | 102 |
| 07 - Parameter and framework validation | 103 |
| 08 - Failed-write integrity verification | 13 |
| **Total** | **396** |

Folder descriptions above summarize the corresponding test groups.

### Newman command-line execution

Install Newman using npm if it is not already installed:

```bash
npm install -g newman@6
newman --version
```

Run the complete collection:

```bash
newman run postman/VolunteerShiftHub_Lab03.postman_collection.json \
  --bail --color off
```

The bail option stops the run when an assertion fails.

### Repeatable Postman testing

The collection intentionally leaves its generated fixtures in the
database for subsequent integrity and persistence verification.

Before repeating a complete collection run, confirm that the
application is connected to volunteershifthub_postman.

The following read-only PostgreSQL query can help verify the
application database connections:

```sql
SELECT datname, state, COUNT(*)
FROM pg_stat_activity
WHERE usename = 'volunteershifthub_user'
GROUP BY datname, state
ORDER BY datname, state;
```

Use the guarded cleanup script only on the dedicated Postman database:

```bash
psql -X -d volunteershifthub_postman \
  -v ON_ERROR_STOP=1 \
  -f postman/reset_lab03_test_data.sql
```

The script verifies the target database name, checks that existing
organizer records match the expected test fixture pattern, checks
shift ownership and removes test records in foreign-key-safe order
within a transaction.

It refuses to clean an unexpected database or unrecognized data.

The script does not reset generated ID sequences. Tests capture
actual generated IDs rather than assuming fixed values.

Never use the cleanup script against the normal application database.

### Regenerate the collection

The committed Postman JSON is ready to import and run.

Python is required only when regenerating it from the generator:

```bash
python3 postman/generate_lab03_collection.py
```

The generator uses the Python standard library and does not require
additional Python packages.

Regeneration was verified to produce an identical collection file
using SHA-256 checksum comparison.

### Recorded results

The final Lab 03 implementation achieved the following results
using Java 17, PostgreSQL 19.0 and Newman 6.2.3.

| Verification | Result |
| --- | --- |
| Maven clean verify | BUILD SUCCESS |
| Maven tests executed | 458 |
| Maven test classes | 13 |
| Maven build duration | 20.921 seconds |
| Maven test failures | 0 |
| Maven test errors | 0 |
| Maven tests skipped | 0 |
| Postman collection folders | 8 |
| Newman HTTP requests executed | 396 |
| Newman assertions passed | 1,139 |
| Newman assertion failures | 0 |
| Newman pending assertions | 0 |
| Newman exit code | 0 |
| Newman execution duration | 8.3 seconds |
| Average HTTP response time | 5 ms |
| Minimum HTTP response time | 2 ms |
| Maximum HTTP response time | 132 ms |
| API endpoints covered | 13 |
| Pagination endpoints covered | 5 |
| Post-restart response comparisons | 13/13 identical |
| Collection reproducibility | Passed |

The Maven suite includes 17 centralized exception-handling tests.

Specific exception handlers preserve HTTP 405 and 415 statuses
and their framework-provided response headers. Framework
ErrorResponseException instances retain their HTTP status.

The catchAll handler logs unexpected exceptions and returns
HTTP 500 with the safe message `Internal server error`, without
exposing stack traces or internal exception details.

The tests also verify HTTP 406 and 503 status preservation
for ResponseStatusException, explicit framework handler
annotations and unconditional HTTP 500 behavior when
catchAll is invoked directly.

The live HTTP collection verifies successful requests, invalid
requests, missing resources, duplicate email conflicts, pagination,
strict JSON validation and framework error statuses.

After the negative request tests, additional read-only requests
verify that existing resource fields, tags, ownership relationships
and collection totals remain unchanged.

### Live HTTP status distribution

| HTTP status | Requests |
| --- | ---: |
| 200 OK | 110 |
| 201 Created | 6 |
| 400 Bad Request | 262 |
| 404 Not Found | 11 |
| 405 Method Not Allowed | 2 |
| 409 Conflict | 3 |
| 415 Unsupported Media Type | 2 |
| **Total** | **396** |

Expected error responses are successful test outcomes when their
status and response contracts match the assertions.

### Persistence verification

Persistence was verified using the isolated Postman database
before the final framework exception-handler correction.
The complete Maven and Newman regression suites were rerun
successfully after that correction.

The verification procedure was:

1. Complete the full Postman regression collection.
2. Capture six individual resource responses and seven collection
   responses, including tag searches and owner filters.
3. Stop the Spring Boot application completely.
4. Confirm PostgreSQL remains available and the records remain stored.
5. Restart the application using the same database and schema update mode.
6. Capture the same 13 API responses again.
7. Compare the normalized JSON snapshots and their SHA-256 checksums.

All 13 responses were identical before and after the application
restart.

The database retained the following records:

| Table | Records |
| --- | ---: |
| organizer_profiles | 3 |
| organizer_causes | 5 |
| volunteer_shifts | 3 |
| volunteer_shift_tags | 5 |
| **Total** | **16** |

The original development database retained its existing record counts
throughout isolated testing.

This verifies persistence across an application restart. A PostgreSQL
server restart was not part of this verification.

## Repository

https://github.com/markandray/VolunteerShiftHub

The submission commit is the final pushed commit containing the implementation, README and Postman collection.
