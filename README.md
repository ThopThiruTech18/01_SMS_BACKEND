# Student Management System

A beginner-friendly REST API for managing institute student records. It uses Java 21, Spring Boot 3, Spring MVC, Spring Data JPA/Hibernate, MySQL 8, Jakarta Bean Validation, DTOs, and Lombok.

## Architecture

```mermaid
flowchart LR
    Client[Postman / REST client] --> Controller[StudentController]
    Controller --> Service[StudentService / StudentServiceImpl]
    Service --> Repository[StudentRepository]
    Repository --> Hibernate[Hibernate / JPA]
    Hibernate --> MySQL[(MySQL: student_management_db)]
    Controller -. request / response .-> DTO[Student DTOs]
    Controller --> Advice[GlobalExceptionHandler]
```

The controller handles HTTP requests, the service applies business rules, the repository accesses persistence, and DTOs keep JPA entities out of the public API.

The sibling `SMSFrontEnd` React application provides the Dashboard, Students, Add Student, Student Details, Edit Student, Courses, Reports, Profile / Settings, and Login screens. Login is backed by JWT authentication; student and report APIs are not publicly accessible.

## Spring Initializr

Use <https://start.spring.io/> with:

- Project: Maven
- Language: Java
- Spring Boot: 3.4.13
- Group: `in.thirutech`
- Artifact: `student-management`
- Name: `student-management`
- Package: `in.thirutech.studentmanagement`
- Packaging: Jar
- Java: 21
- Dependencies: Spring Web, Spring Data JPA, MySQL Driver, Validation, Lombok

The `pom.xml` below is the complete dependency/build definition; you can also open this folder directly in IntelliJ IDEA or Eclipse as an existing Maven project.

## Project structure

```text
student-management/
├── database/
│   ├── create-database.sql
│   └── sample-data.sql
├── docs/
│   └── Student-Management.postman_collection.json
├── src/
│   ├── main/
│   │   ├── java/in/thirutech/studentmanagement/
│   │   │   ├── StudentManagementApplication.java
│   │   │   ├── config/ApplicationConfig.java
│   │   │   ├── controller/StudentController.java
│   │   │   ├── dto/
│   │   │   │   ├── PageResponseDTO.java
│   │   │   │   ├── StudentRequestDTO.java
│   │   │   │   └── StudentResponseDTO.java
│   │   │   ├── entity/Student.java
│   │   │   ├── exception/
│   │   │   │   ├── ApiErrorResponse.java
│   │   │   │   ├── DuplicateEmailException.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── InvalidRequestException.java
│   │   │   │   └── ResourceNotFoundException.java
│   │   │   ├── repository/StudentRepository.java
│   │   │   └── service/
│   │   │       ├── StudentService.java
│   │   │       └── StudentServiceImpl.java
│   │   └── resources/application.properties
│   └── test/
├── pom.xml
└── README.md
```

## Database setup

Run [`database/create-database.sql`](database/create-database.sql) using MySQL Workbench or the MySQL command line:

```sql
CREATE DATABASE IF NOT EXISTS student_management_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;
```

Hibernate creates/updates the `students` table at startup from the JPA entity. Its columns are `id` (auto-increment BIGINT primary key), `name` (VARCHAR(100), required), `email` (VARCHAR(150), required and unique), `mobile_number` (VARCHAR(15), required), `course` (VARCHAR(100), required), and `joining_date` (DATE, required). For production, use versioned schema migrations such as Flyway instead of `ddl-auto=update`.

Configure credentials in environment variables rather than committing a real password:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-local-mysql-password"
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = Read-Host "Set an administrator password (12-72 characters)"
$env:ADMIN_DISPLAY_NAME = "Administrator"
$env:ADMIN_EMAIL = "admin@example.com"
# Generate a new random signing key for this installation; keep it private and stable across restarts.
$key = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($key)
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String($key)
# Optional override:
$env:DB_URL = "jdbc:mysql://localhost:3306/student_management_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
```

`ADMIN_USERNAME`, `ADMIN_PASSWORD` and `JWT_SECRET_BASE64` are required when the database has no administrator account. The first account is stored in `admin_users` with a BCrypt password hash; public registration is disabled. Hibernate creates the account table. The bootstrap credentials are not reapplied once an account exists. Keep the signing key stable across app restarts or previously issued tokens will stop working. Set `JWT_EXPIRATION_SECONDS` to adjust the default one-hour token lifetime.

## API reference

Base URL: `http://localhost:8080/api`. Authenticate first at `POST /auth/login`, then send the returned access token as `Authorization: Bearer <accessToken>` on all protected requests. Send `Accept: application/json`; for POST and PUT also send `Content-Type: application/json`. GET and DELETE have no request body. IDs are generated by the database. Request fields are all required; email must be valid, mobile number must contain 10–15 digits (optional leading `+`), text lengths must fit the schema, and joining date must be ISO `yyyy-MM-dd`.

### Administrator authentication and settings

`POST /api/auth/login` — no authorization required; **200 OK**:

```json
{
  "username": "admin",
  "password": "the-password-configured-for-this-installation"
}
```

Response (the token is required for every other API call):

```json
{
  "accessToken": "<signed-jwt>",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "user": {
    "username": "admin",
    "displayName": "Administrator",
    "email": "admin@example.com"
  }
}
```

Invalid credentials return **401 Unauthorized**. Unauthenticated or expired-token requests return **401**. The frontend keeps the token in tab-scoped `sessionStorage` and removes it on sign out. Changing the administrator password invalidates previously issued tokens; otherwise JWTs remain valid until their configured expiration.

- `GET /api/auth/me` — **200 OK**; returns the signed-in administrator profile.
- `PUT /api/auth/me` — **200 OK**; update display name and email using `{"displayName":"Institute Admin","email":"admin@example.com"}`.
- `PUT /api/auth/password` — **200 OK** with an empty body; send `{"currentPassword":"...","newPassword":"at-least-12-characters"}`. The new password must contain at least 12 characters and fit within BCrypt's 72-byte UTF-8 limit. A wrong current password or reusing the current password returns **400**.
- `GET /api/courses` — **200 OK**; returns each course and its student count.
- `GET /api/reports/summary` — **200 OK**; returns the overall student count, course breakdown, and five most recent joining dates. Dashboard and Reports use this database aggregate instead of counting only the first page of students.

### Create a student

`POST /api/students` — **201 Created**, with a `Location` header.

```json
{
  "name": "Thirumalesh",
  "email": "thiru@gmail.com",
  "mobileNumber": "9876543210",
  "course": "Java Full Stack",
  "joiningDate": "2026-12-24"
}
```

Response body:

```json
{
  "id": 1,
  "name": "Thirumalesh",
  "email": "thiru@gmail.com",
  "mobileNumber": "9876543210",
  "course": "Java Full Stack",
  "joiningDate": "2026-12-24"
}
```

### List students, with pagination and sorting

`GET /api/students?page=0&size=10&sortBy=name&direction=asc` — **200 OK**. Page is zero-based; size is 1–100. Allowed sort fields: `name`, `email`, `joiningDate`; direction: `asc` or `desc`.

```json
{
  "content": [
    {
      "id": 1,
      "name": "Thirumalesh",
      "email": "thiru@gmail.com",
      "mobileNumber": "9876543210",
      "course": "Java Full Stack",
      "joiningDate": "2026-12-24"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "empty": false
}
```

### Retrieve, update, and delete

`GET http://localhost:8080/api/students/1` — no request body; **200 OK**:

```json
{
  "id": 1,
  "name": "Thirumalesh",
  "email": "thiru@gmail.com",
  "mobileNumber": "9876543210",
  "course": "Java Full Stack",
  "joiningDate": "2026-12-24"
}
```

An unknown ID returns **404 Not Found** with the common error JSON shown below.

`PUT http://localhost:8080/api/students/1` — send the complete create JSON from above; **200 OK**, response is the updated student in the same JSON shape as GET. An unknown ID returns **404**; using an email owned by a different student returns **409 Conflict**. Keeping the same student's email is allowed.

`DELETE http://localhost:8080/api/students/1` — no request body; **204 No Content**, empty response body. An unknown ID returns **404 Not Found**.

### Search and filter

`GET http://localhost:8080/api/students/search?name=Thiru` — no request body; **200 OK**, JSON array, case-insensitive partial match:

```json
[
  {
    "id": 1,
    "name": "Thirumalesh",
    "email": "thiru@gmail.com",
    "mobileNumber": "9876543210",
    "course": "Java Full Stack",
    "joiningDate": "2026-12-24"
  }
]
```

`GET http://localhost:8080/api/students/search?email=thiru%40gmail.com` — no request body; **200 OK**, JSON array with zero or one matching student (same item shape as above).

`GET http://localhost:8080/api/students/course/Java%20Full%20Stack` — no request body; **200 OK**, JSON array of matching students (same item shape as above); no matches returns `[]`.

- Supply exactly one of `name` or `email`; neither or both returns **400 Bad Request**.

All `/api/students/**`, `/api/courses`, and `/api/reports/**` endpoints require a valid bearer token.

### Error response

All errors use this JSON shape. Validation errors include field-level messages:

```json
{
  "timestamp": "2026-12-24T03:46:19Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/students",
  "validationErrors": {
    "email": "Email must be a valid email address",
    "name": "Name is required"
  }
}
```

Status codes: `201` create; `200` reads/updates; `204` delete; `400` malformed or invalid input; `404` unknown student ID; `409` duplicate email; `500` unexpected server error. Internal error responses do not disclose exception details.

### Repository basics

`StudentRepository` extends `JpaRepository<Student, Long>`. Spring Data supplies ready-to-use operations such as `save`, `findById`, `findAll(Pageable)`, `delete`, and `existsById`, so basic CRUD does not require hand-written SQL. The method names `findByEmail`, `existsByEmail`, `findByCourse`, and `findByNameContainingIgnoreCase` are parsed by Spring Data into queries.

## Postman testing

Import [`docs/Student-Management.postman_collection.json`](docs/Student-Management.postman_collection.json) into Postman. Set its `baseUrl` collection variable to `http://localhost:8080`. All requests that send JSON include `Content-Type: application/json`.

Run **Login administrator** first. The collection stores the returned JWT in `accessToken` automatically; subsequent requests inherit collection-level bearer authentication.

| Test | Method and URL | Body | Expected |
|---|---|---|---|
| Test | Method and complete URL | Headers / request body | Expected response and status |
|---|---|---|---|
| Create | `POST http://localhost:8080/api/students` | `Accept: application/json`, `Content-Type: application/json`; valid sample JSON above | Student JSON with generated `id`; **201** |
| List first page | `GET http://localhost:8080/api/students?page=0&size=10&sortBy=name&direction=asc` | `Accept: application/json`; no body | Paginated JSON object shown above; **200** |
| Get existing | `GET http://localhost:8080/api/students/1` | `Accept: application/json`; no body | Student JSON shown above; **200** |
| Update existing | `PUT http://localhost:8080/api/students/1` | `Accept` and `Content-Type: application/json`; complete valid student JSON | Updated student JSON; **200** |
| Search name | `GET http://localhost:8080/api/students/search?name=Thiru` | `Accept: application/json`; no body | JSON array shown above; **200** |
| Search email | `GET http://localhost:8080/api/students/search?email=thiru%40gmail.com` | `Accept: application/json`; no body | Array with matching student or `[]`; **200** |
| Filter course | `GET http://localhost:8080/api/students/course/Java%20Full%20Stack` | `Accept: application/json`; no body | Array of matching student objects or `[]`; **200** |
| Delete existing | `DELETE http://localhost:8080/api/students/1` | `Accept: application/json`; no body | Empty response body; **204** |
| Duplicate email | `POST http://localhost:8080/api/students` | JSON headers; repeat a previously-created email in otherwise valid JSON | Common error JSON with status `409`; **409** |
| Invalid fields | `POST http://localhost:8080/api/students` | JSON headers; `{"name":"","email":"not-an-email","mobileNumber":"12","course":"","joiningDate":null}` | Common error JSON with field details; **400** |
| Missing student | `GET http://localhost:8080/api/students/999999` | `Accept: application/json`; no body | Common error JSON; **404** |
| Update missing student | `PUT http://localhost:8080/api/students/999999` | JSON headers; complete valid student JSON | Common error JSON; **404** |
| Delete missing student | `DELETE http://localhost:8080/api/students/999999` | `Accept: application/json`; no body | Common error JSON; **404** |
| Invalid page | `GET http://localhost:8080/api/students?page=-1` | `Accept: application/json`; no body | Common error JSON; **400** |
| Search missing selector | `GET http://localhost:8080/api/students/search` | `Accept: application/json`; no body | Common error JSON; **400** |

For create/update, use the sample JSON and change the email for each successful create. To seed ten records instead, start the app once so Hibernate creates the table, then run [`database/sample-data.sql`](database/sample-data.sql). Do not run that seed script repeatedly: email values are unique.

## Run the application

1. Install a JDK 21 distribution and configure `JAVA_HOME` and `PATH`. Confirm `java -version` reports 21.
2. Install MySQL 8 and start the MySQL service.
3. Execute `database/create-database.sql` (or allow the configured JDBC URL to create the database if the MySQL user has that permission).
4. Open this directory as a Maven project in IntelliJ IDEA or Eclipse. Enable Lombok annotation processing/plugin support in the IDE.
5. Set the database, administrator, and JWT environment variables shown above in the same terminal before running Maven. For existing installations with an `admin_users` row, bootstrap username/password variables are needed only when creating the first account.
6. From the backend project root, run `mvn clean test` and then `mvn spring-boot:run`. Or run `StudentManagementApplication` from the IDE with the same environment variables.
7. Check application startup logs for a successful datasource connection. Hibernate creates/updates `students` and `admin_users`; verify with `USE student_management_db; SHOW TABLES; DESCRIBE students; DESCRIBE admin_users;`.
8. Start the React frontend from a second terminal: `Set-Location ..\SMSFrontEnd`, then `npm install` and `npm run dev`. Its default backend URL is `http://localhost:8080/api`; override it with `VITE_API_BASE_URL` if needed.
9. Sign in using the bootstrap administrator credentials. Import the Postman collection and run **Login administrator** before the protected requests.

### Key annotations, briefly

- `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, and `@Column` map the Java entity to the MySQL table.
- `@Valid` runs Jakarta validation on request DTO fields before service logic.
- `@RestController` and mapping annotations expose methods as HTTP endpoints.
- `@RestControllerAdvice` converts expected and unexpected exceptions into consistent JSON.
- `@Transactional` groups service operations into database transactions; read methods are marked read-only.
- Lombok generates the entity's getters, setters, and no-argument constructor during compilation.
# 01_SMS_BACKEND
