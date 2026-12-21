# Volunteer Shift Hub — Lab 02

A Spring Boot REST API for maintaining a directory of volunteer organizers and the shifts they list. Each shift belongs to an existing organizer, and both resources can be searched by complete cause tags.

**Author:** Markandray Rathod  
**Milestone:** Spring Boot Lab 02

## Scope

This milestone implements two persisted modules: `OrganizerProfile` and `VolunteerShift`, with separate request/response DTOs, services, REST controllers, and JPA repositories. Authentication, pagination, global error handling, event publishing, capacity enforcement, sign-ups and cancellations are outside Lab 02.

## Technology and prerequisites

- Java 17
- Spring Boot 4.2.1
- Spring MVC, Spring Data JPA, Hibernate and Jakarta Bean Validation
- PostgreSQL (tested with 19.0)
- Maven Wrapper (global Maven installation not required)
- Git and Postman

The application uses port 8080 and the database defaults to PostgreSQL on localhost:5432.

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

An empty database returns HTTP 200 with `[]` for either list.

## Project structure

```text
src/main/java/edu/sst/volunteershifthub/
├── VolunteerShiftHubApplication.java
├── controller/
│   ├── OrganizerProfileController.java
│   └── VolunteerShiftController.java
├── dto/
│   ├── OrganizerProfileCreateRequest.java
│   ├── OrganizerProfileReplaceRequest.java
│   ├── OrganizerProfilePatchRequest.java
│   ├── OrganizerProfileResponse.java
│   ├── VolunteerShiftCreateRequest.java
│   ├── VolunteerShiftReplaceRequest.java
│   ├── VolunteerShiftPatchRequest.java
│   └── VolunteerShiftResponse.java
├── entity/
│   ├── OrganizerProfile.java
│   └── VolunteerShift.java
├── repository/
│   ├── OrganizerProfileRepository.java
│   └── VolunteerShiftRepository.java
└── service/
    ├── OrganizerProfileService.java
    └── VolunteerShiftService.java
```

The controller handles HTTP mapping, validation and response status; the service handles business rules, transactions and DTO mapping; the repository handles persistence and queries.

## Database design

| Table | Purpose |
| --- | --- |
| organizer_profiles | Generated ID, organization name, unique email, mission |
| organizer_causes | Organizer foreign key and cause (composite primary key) |
| volunteer_shifts | Generated ID, title, description and required owner foreign key |
| volunteer_shift_tags | Shift foreign key and tag (composite primary key) |

One organizer can own multiple shifts. Each shift uses a required lazy JPA `@ManyToOne` relationship to its organizer. Causes and cause tags are `Set<String>` collections persisted using `@ElementCollection`. Repeated tags are not meaningful and set iteration order is not guaranteed.

## REST endpoints

Base URL: `http://localhost:8080`

### OrganizerProfile

| HTTP | Path | Controller/service method | Success |
| --- | --- | --- | --- |
| POST | /api/profiles | create | 201 |
| GET | /api/profiles | findAll | 200 |
| GET | /api/profiles/{id} | findById | 200 |
| PUT | /api/profiles/{id} | replace | 200 |
| PATCH | /api/profiles/{id} | patch | 200 |
| GET | /api/profiles/search?tag=environment | searchByTag | 200 |

### VolunteerShift

| HTTP | Path | Controller/service method | Success |
| --- | --- | --- | --- |
| POST | /api/listings | create | 201 |
| GET | /api/listings | findAll | 200 |
| GET | /api/listings/{id} | findById | 200 |
| PUT | /api/listings/{id} | replace | 200 |
| PATCH | /api/listings/{id} | patch | 200 |
| GET | /api/listings/search?tag=cleanup | searchByTag | 200 |
| GET | /api/listings/by-owner/{ownerId} | findByOwnerId | 200 |

### Status and validation behavior

- **201 Created:** successful POST.
- **200 OK:** successful read or update; lists and searches return an empty array when there are no matches.
- **400 Bad Request:** invalid DTO input or blank search tag.
- **404 Not Found:** nonexistent organizer, shift or owner. Owner lookup checks existence before querying listings.
- **409 Conflict:** conflicting organizer email, including a different letter case.
- All write endpoints accept JSON; use `Content-Type: application/json`.

The repositories use `JpaRepository` inherited operations. The additional required methods are:

- OrganizerProfileRepository: `findByEmailIgnoreCase`, `findDistinctByTag`.
- VolunteerShiftRepository: `findDistinctByTag`, `findByOwner_Id`.

Tag searches use bound JPQL parameters and case-insensitive equality, not substring matching. DISTINCT avoids duplicate matching records.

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

PUT replaces all editable fields; PATCH changes only supplied non-null fields. A request such as `{"causeTags":[]}` clears the tags, while `{"causeTags":null}` leaves them unchanged.

## DTO design decisions

- The create and replace DTOs validate the required editable fields. They do not accept client-assigned database IDs.
- Patch DTOs permit omitted or null fields, treating both as unchanged. Non-null supplied fields are validated.
- An empty causes/tags array is allowed and clears the collection when supplied for an update.
- Responses expose the generated ID and resource fields. VolunteerShiftResponse uses `ownerId` instead of a nested organizer entity.
- Services preserve generated IDs during PUT and PATCH, check that owners exist and map entities to DTOs within transactional service operations.
- Email conflicts are checked case-insensitively, and the email column also has a database uniqueness constraint.
- The open-in-view setting is disabled; service-level transactions support mapping lazy relationships and collections before returning responses.

## Automated verification

### Maven tests

Run tests against a separate PostgreSQL database to avoid affecting development data. After exporting `VOLUNTEER_DB_PASSWORD`:

```bash
TEST_DB="volunteershifthub_test_$(date +%Y%m%d%H%M%S)"
createdb -O volunteershifthub_user "$TEST_DB"

SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/$TEST_DB" \
./mvnw clean test
```

Do not proceed if database creation fails. The URL override applies only to this command. Test reports are located in `target/surefire-reports/`.

### Postman

Import [VolunteerShiftHub_Lab02.postman_collection.json](postman/VolunteerShiftHub_Lab02.postman_collection.json). Start the app on port 8080, run both folders sequentially from their first request, once, with no environment selected. The collection variable `baseUrl` defaults to `http://localhost:8080`.

The combined collection contains 62 requests (24 organizer requests and 38 shift requests). The two component collections and the combined collection were executed successfully. The final combined run executed 62 requests with 110 assertions passed, zero failures, zero errors and zero skipped assertions. Total execution time was 2.334 seconds.

The test workflow generates unique fixture emails/tags and dynamically captures IDs. It does not issue DELETE requests or modify pre-existing records. Each successful full run leaves three test organizer records and one test shift, restored to their fixture values. Do not run concurrently, reorder requests or run against a production database.

### Recorded results

Verified on 21 December 2026 using Java 17, Spring Boot 4.2.1 and PostgreSQL 19.0:

| Suite | Passed | Failed |
| --- | ---: | ---: |
| Application context (Maven) | 1 | 0 |
| Repository integration (Maven) | 10 | 0 |
| DTO validation (Maven) | 31 | 0 |
| OrganizerProfile Postman assertions | 42 | 0 |
| VolunteerShift Postman assertions | 68 | 0 |
| **Total across suites** | **152** | **0** |

The final Maven run compiled all 17 application source files and reported BUILD SUCCESS: 42 tests, zero failures, errors or skips. Both separately executed Postman collections reported zero failures, errors or skips.

Verified scenarios included create, list, lookup, full replace, partial patch, explicit null handling, clearing tags, case-insensitive exact tag matching, no matches, duplicate email, invalid fields, missing records, missing owners, owner with no listings, ownership reassignment and preservation of original records.

### Persistence verification

A successful restart test retrieved organizer IDs 19 and 22 and listing ID 13 before and after restarting Spring Boot. The listing retained its title, description, both tags, and owner ID 22; owner lookup returned that same listing. Tag array order changed because tags are stored as a set, but membership was unchanged. Those IDs are from the local test run and are not required for a fresh installation.

## Repository

https://github.com/markandray/VolunteerShiftHub

The submission commit is the final pushed commit containing the implementation, README and Postman collection.
