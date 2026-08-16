# Bindwell

Bindwell is a Spring Boot API for tracking bookbinding studio commissions. Log client, binding style, paper, and page count, then move each job from quoted through sewing, covering, and finishing to delivered.

## Stack

- Java 21
- Spring Boot 4
- Bean Validation
- In-memory service layer
- Maven Wrapper (`mvnw`)

## Features

- CRUD for binding jobs
- Status workflow: `QUOTED` → `SEWING` → `COVERING` → `FINISHING` → `DELIVERED`
- Dedicated sew, cover, finish, and deliver actions
- Binding styles: `case`, `coptic`, `longstitch`, `limp`, `fine`
- Optional notes and tags
- Filter by status, binding style, tag, or free-text query
- Problem Details responses for validation and not-found errors
- Seeded demo jobs on startup

## Architecture

```
Client
  │
  ▼
JobController / HealthController
  │
  ▼
JobService
  │
  └── ConcurrentHashMap store
```

## Project layout

```
bindwell/
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
├── LICENSE
├── requests.http
└── src/
    ├── main/java/com/bindwell/
    │   ├── job/
    │   ├── error/
    │   └── health/
    └── test/java/com/bindwell/
```

## Requirements

- JDK 21+

Maven is optional — use the included wrapper.

## Setup

```bash
git clone https://github.com/<your-username>/bindwell.git
cd bindwell
```

## Run

```bash
# Windows
.\mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

- Health: http://localhost:8080/health
- Jobs: http://localhost:8080/api/v1/jobs

## API overview

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/health` | Liveness check |
| `GET` | `/api/v1/jobs` | List jobs (`status`, `bindingStyle`, `tag`, `q`, `limit`, `offset`) |
| `POST` | `/api/v1/jobs` | Create a job |
| `GET` | `/api/v1/jobs/{id}` | Get one job |
| `PUT` | `/api/v1/jobs/{id}` | Update a job |
| `DELETE` | `/api/v1/jobs/{id}` | Delete a job |
| `POST` | `/api/v1/jobs/{id}/sew` | Move quoted → sewing |
| `POST` | `/api/v1/jobs/{id}/cover` | Move sewing → covering |
| `POST` | `/api/v1/jobs/{id}/finish` | Move covering → finishing |
| `POST` | `/api/v1/jobs/{id}/deliver` | Move finishing → delivered |

### Example

```bash
# Create a quoted job
curl -X POST http://localhost:8080/api/v1/jobs \
  -H "Content-Type: application/json" \
  -d "{\"title\":\"Studio Sketchbook\",\"clientName\":\"Sam Ortega\",\"bindingStyle\":\"longstitch\",\"paperType\":\"cartridge\",\"pageCount\":96,\"dueOn\":\"2026-09-01\",\"status\":\"QUOTED\",\"tags\":[\"sketch\"]}"

# Start sewing
curl -X POST http://localhost:8080/api/v1/jobs/<job-id>/sew

# Filter covering case bindings
curl "http://localhost:8080/api/v1/jobs?status=COVERING&bindingStyle=case"
```

## Tests

```bash
# Windows
.\mvnw.cmd test

# macOS / Linux
./mvnw test
```

## License

MIT
