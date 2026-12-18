# Smart Queue API

A REST API for managing a customer queue. Customers can join the queue and check their current position, while operators can call the next person and mark a service as completed.

One of the main things I wanted to handle in this project was concurrent access. If several operators call the next customer at the same time, each request should get a different customer.

## Features

- Add a customer to the queue
- Get the list of waiting customers, ordered by arrival
- Check a customer's details and current queue position
- Remove a customer who is still waiting
- Call the next customer (WAITING → SERVING)
- Mark a customer's service as completed (SERVING → COMPLETED)
- Validate incoming requests and return appropriate HTTP status codes
- Return localized error messages in English, Russian, and Azerbaijani
- Explore the API through Swagger UI
- Run the application and PostgreSQL with Docker Compose
- Manage database changes with Liquibase
- Test concurrent calls to the queue

## Tech stack

- Java 21
- Spring Boot 4.2
- Spring Web MVC
- Spring Data JPA / Hibernate
- Bean Validation
- PostgreSQL 17
- Liquibase
- springdoc-openapi (Swagger UI)
- Docker and Docker Compose
- JUnit 5

## Running the application

### Option 1: Docker Compose

You will need Docker Desktop, or Docker Engine with the Compose plugin.

Run:

```bash
docker compose up --build
```

This starts the application and PostgreSQL in separate containers. Liquibase applies the database migrations when the application starts.

Once you see `Started SmartQueueApplication` in the application logs, the API should be available at:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI specification: http://localhost:8080/v3/api-docs

Some useful Docker commands:

| Command | Description |
|---|---|
| `docker compose up --build` | Build the image and start the containers |
| `docker compose up -d` | Start the containers in the background |
| `docker compose logs -f app` | Follow the application logs |
| `docker compose down` | Stop and remove the containers; database data is kept |
| `docker compose down -v` | Stop the containers and remove their volumes, including database data |

PostgreSQL is exposed on port 5433 on the host and uses port 5432 inside the container. This avoids a conflict if PostgreSQL is already running locally on port 5432.

The credentials in `docker-compose.yml` (`postgres` / `postgres`) are only intended for local development.

### Option 2: Run locally

You will need Java 21 and a running PostgreSQL instance.

1. Create a database named `smart_queue_db`.
2. Set the database password as an environment variable. The password is not stored in the repository.

   Windows PowerShell:

   ```powershell
   $env:DB_PASSWORD="your_password"
   ```

   Linux / macOS:

   ```bash
   export DB_PASSWORD=your_password
   ```

3. Start the application:

   ```bash
   ./gradlew bootRun
   ```

   On Windows, use:

   ```powershell
   gradlew.bat bootRun
   ```

The default database connection settings are in `src/main/resources/application.yaml`. The application connects to `jdbc:postgresql://localhost:5432/smart_queue_db` with the `postgres` user.

## API endpoints

All endpoints use the `/api/queue` base path.

| Method | Endpoint | Description | Success response |
|---|---|---|---|
| `POST` | `/api/queue` | Add a customer to the queue | `201 Created` |
| `GET` | `/api/queue` | Get all waiting customers with their positions | `200 OK` |
| `GET` | `/api/queue/{id}` | Get a customer and their current position | `200 OK` |
| `POST` | `/api/queue/next` | Call the next waiting customer | `200 OK` |
| `POST` | `/api/queue/{id}/complete` | Mark a customer's service as completed | `200 OK` |
| `DELETE` | `/api/queue/{id}` | Remove a customer who is still waiting | `204 No Content` |

### Example requests

#### Add a customer

```http
POST /api/queue
Content-Type: application/json

{
  "name": "Aysel"
}
```

Example response:

```json
{
  "id": 1,
  "name": "Aysel",
  "status": "WAITING",
  "createdAt": "2026-12-17T18:41:29.996270522Z",
  "position": 1
}
```

#### Call the next customer

```http
POST /api/queue/next
```

Example response:

```json
{
  "id": 1,
  "name": "Aysel",
  "status": "SERVING",
  "createdAt": "2026-12-17T18:41:29.996270522Z"
}
```

The `position` field is included only while a customer has `WAITING` status. It is not returned for customers who are being served or whose service is completed.

## Queue model and statuses

Each queue entry contains an `id`, `name`, `status`, and `createdAt` timestamp.

The status changes follow this flow:

```
WAITING  --(POST /next)-->  SERVING  --(POST /{id}/complete)-->  COMPLETED
```

| Status | Meaning |
|---|---|
| `WAITING` | The customer is in the queue and waiting to be called |
| `SERVING` | An operator has called the customer and is serving them |
| `COMPLETED` | The service has been finished |

### How queue positions work

A customer's position is calculated when requested; it is not stored in the database.

```
position = number of WAITING customers with a smaller id + 1
```

The repository uses `countByStatusAndIdLessThan` for this calculation. Since IDs increase as customers are added, a smaller ID means the customer joined earlier.

For example, imagine Aysel, Murad, and Nargiz are waiting with IDs 1, 2, and 3. Their positions are 1, 2, and 3.

When an operator calls Aysel, her status changes to `SERVING`. She is no longer counted among waiting customers, so Murad moves to position 1 and Nargiz to position 2. There is no need to update the positions of the other customers in the database.

Customers whose status is `SERVING` or `COMPLETED` do not have a queue position.

## Database

The project uses PostgreSQL, and Liquibase manages the database schema through migrations in `src/main/resources/db.changelog/`.

Hibernate is configured with `ddl-auto: validate`. This means Hibernate checks that the entity mappings match the database schema, but it does not create or modify tables. Schema changes are made through Liquibase migrations.

The `queue_entries` table contains:

| Column | Type | Notes |
|---|---|---|
| `id` | `BIGINT` | Primary key, auto-increment |
| `name` | `VARCHAR(100)` | Required |
| `status` | `VARCHAR(20)` | Required; `WAITING`, `SERVING`, or `COMPLETED` |
| `created_at` | `TIMESTAMP WITH TIME ZONE` | Required; stored in UTC |

There is also an index named `idx_queue_entries_status_id` on `(status, id)`. It helps with queries that find the first waiting customer or count how many waiting customers are ahead of a particular customer.

## Handling concurrent requests to `/next`

This was an important part of the project.

Imagine two operators press the Next button at almost the same time. Both requests could try to select Aysel, the first customer in the queue. Without database-level protection, both operators might receive the same customer.

To avoid this, the `/api/queue/next` operation runs inside a transaction (`@Transactional`) and uses a pessimistic row lock with PostgreSQL's `FOR UPDATE SKIP LOCKED`:

```sql
SELECT * FROM queue_entries
WHERE status = 'WAITING'
ORDER BY id
LIMIT 1
FOR UPDATE SKIP LOCKED;
```

Here's what happens:

1. `FOR UPDATE` locks the selected row until the transaction finishes.
2. If another transaction already holds a lock on that row, `SKIP LOCKED` skips it instead of waiting.
3. PostgreSQL then returns the next available waiting customer.
4. If there are no waiting customers available, the API returns `404` with a message that the queue is empty.
5. The selected customer's status is changed to `SERVING`. When the transaction commits, the lock is released.

This way, concurrent requests can process different customers without waiting for the same row to become available.

### Why use pessimistic locking?

I chose pessimistic locking because calling the next customer is a situation where requests can naturally compete for the same record.

With optimistic locking using `@Version`, two requests could read the same customer, but one would fail when trying to save after the other request has updated the record. The application would then need to retry the operation.

Using `SKIP LOCKED` is a better fit here: a request can skip a customer already being handled by another transaction and move on to the next available one.

### Why not use `synchronized`?

Java's `synchronized` only coordinates threads inside a single application instance. If the application is running in multiple instances, it does not protect the shared database records across those instances.

A database lock works across application instances because all of them use the same database.

### Locks for other operations

The delete and complete operations also use row-level locking through `findByIdForUpdate` with `PESSIMISTIC_WRITE`.

This helps prevent conflicting operations from happening at the same time. For example, a customer should not be removed while an operator is calling that customer.

### Concurrency test

`QueueConcurrencyTest` checks this behavior with an integration test. It adds 10 customers, starts 10 threads that call `/next` at the same time, and verifies that all 10 calls return different customers.

I also tested the behavior without `FOR UPDATE SKIP LOCKED`. In that case, the test failed: it expected 10 different customers but got only 1. With the locking in place, the test passes.

## Error handling

Errors are returned in a consistent JSON format. For example:

```json
{
  "status": 404,
  "message": "Queue entry not found: 999",
  "timestamp": "2026-12-17T13:29:23.095420400Z"
}
```

The API uses the following HTTP status codes:

| Status | When it is returned | Example |
|---|---|---|
| `400 Bad Request` | The request is invalid | Empty name, or `GET /api/queue/abc` |
| `404 Not Found` | The requested customer or resource does not exist | `GET /api/queue/999`, or calling `/next` when the queue is empty |
| `405 Method Not Allowed` | The HTTP method is not supported for the endpoint | `PUT /api/queue` |
| `409 Conflict` | The requested action is not allowed for the customer's current status | Deleting a `SERVING` customer or completing a `WAITING` customer |
| `500 Internal Server Error` | An unexpected server-side error occurs | Database unavailable |

Error messages support English, Russian, and Azerbaijani. Use the `Accept-Language` header with `en`, `ru`, or `az`. English is the default.

## Design decisions

A few decisions were made to keep the queue behavior clear and predictable:

- **Separate `COMPLETED` status.** Calling `/next` changes a customer's status to `SERVING`; it does not finish the service. Completion is a separate operation. This matters when several operators are working, because `/next` cannot know which customer belongs to which operator.
- **Empty queue response.** If there are no waiting customers, `/next` returns `404` with a clear error message.
- **Removing customers.** Only customers with `WAITING` status can be removed. Other attempts return `409 Conflict`.
- **Names do not have to be unique.** Two customers can have the same name, so each queue entry is identified by its ID.
- **Positions are calculated when needed.** They are not stored, which avoids having to update other customers' positions every time someone leaves the queue or gets called.
- **Separate application layers.** The controller handles HTTP requests, the service contains business logic and transaction boundaries, and the repository handles database access. Request and response DTOs are separate from the JPA entity. `QueueMapper` handles object conversion, keeping that code out of the service. I wrote the mapper manually because the model has only a few fields, and the position is calculated separately. For a larger model, MapStruct could be a good option.
- **Liquibase manages the schema.** Database changes are applied through migrations, while Hibernate only validates the schema.
- **Database credentials.** The password is read from the `DB_PASSWORD` environment variable instead of being committed to the repository.

## Project structure

```
src/main/java/com/nvpl/smartqueue
├── controller   REST controller (QueueController)
├── service      QueueService, MessageService
├── repository   QueueRepository (Spring Data JPA)
├── model        QueueEntity
├── enums        QueueStatus
├── dto          QueueRequest, QueueResponse
├── mapper       QueueMapper
├── exception    GlobalExceptionHandler, custom exceptions, ExceptionResponse
└── config       MessageConfig

src/main/resources
├── db.changelog                 Liquibase migrations
├── messages*.properties         Error messages (en, ru, az)
└── ValidationMessages*.properties
                                 Validation messages (en, ru, az)
```

## Tests

`QueueConcurrencyTest` is an integration test and uses a separate database, so it does not affect development data.

To run the tests:

1. Create an empty database named `smart_queue_test_db`.
2. Make sure the `DB_PASSWORD` environment variable is set.
3. Run:

   ```bash
   ./gradlew test
   ```

   On Windows:

   ```powershell
   gradlew.bat test
   ```

Liquibase creates the required table in the test database. The test clears the table before and after each run.

## Postman

The `postman/` folder contains a Postman collection with requests for both successful and error scenarios.
