# API Kotlin ktor

This project was created using the [Ktor Project Generator](https://start.ktor.io).

Here are some useful links to get you started:
 * [Ktor Documentation](https://ktor.io/docs/home.html)
 * [Ktor GitHub page](https://github.com/ktorio/ktor)
 * [Ktor Slack chat](https://app.slack.com/client/T09229ZC6/C0A974TJ9). [Request an invite](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up).

# Offline-First POS Transaction Synchronization Service

This project implements a backend service for synchronizing Point of Sale (POS) transactions with an **offline-first** architecture.

In distributed systems, edge terminals (such as POS devices) often face intermittent networks or complete disconnections. This service resolves the tension between fast local execution and global consistency (eventual consistency) by accepting payloads from the client and securely managing versioning, conflicts, and network retries.

## Architecture and Core Patterns

The system was designed following strict guidelines for distributed systems:

1. **State Machine Lifecycle**: Transactions safely transition through 4 states (`PENDING`, `SYNCING`, `SYNCED`, `CONFLICT`) to prevent data corruption or double processing.
2. **Idempotent Writes**: By leveraging unique IDs generated at the edge of the network as primary keys in the database, the server prevents duplicate writes even in case of accidental payload resends from clients.
3. **Optimistic Version Validation**: To resolve concurrent write conflicts and ensure integrity, the system validates client version numbers against server records. Discrepancies automatically isolate the transaction in the `CONFLICT` state.
4. **Jittered Exponential Backoff**: The internal processor implements an *Equal Jitter* retry policy. In case of database or network instability, retry attempts are exponentially delayed and randomly distributed over time to avoid flooding the system (retry storms).

## Tech Stack

The service is built on a lightweight, non-blocking architecture:
* **Kotlin & Coroutines**: For asynchronous operations and structured concurrency.
* **Ktor Server**: High-performance REST HTTP engine based on Netty.
* **Koin**: Lightweight dependency injection resolved at startup (no reflection).
* **Couchbase (NoSQL)**: Fast JSON document persistence via native Kotlin SDK.
* **JUnit 5 & MockK**: Unit test suite with interface mocking.
* **kotlinx-coroutines-test**: For virtual time manipulation (Time Travel) during asynchronous tests.

## How to Run the Project Locally

The infrastructure is fully containerized, including both the NoSQL database and the Ktor backend.

### 1. Environment Variables Setup
Create a file named `.env` in the project root (not tracked by Git for security) with the database credentials:
```env
CBUSER=Administrator
CBPSW=ASuperSecretPassword
DBHOST=couchbase
```

### 2. Start Containers
Launch the local cluster and backend service using Docker Compose:

```bash
docker compose up --build
```

The Ktor server will listen on `http://localhost:8080`.
The database admin console is accessible at `http://localhost:8091`.

### 3. API Testing
You can send a test JSON payload using cURL or Postman:

```bash
curl -X POST http://localhost:8080/api/sync/transactions \
-H "Content-Type: application/json" \
-d '{
  "id": "TX-12345",
  "version": 1,
  "state": "PENDING",
  "payload": "{ \"amount\": 25.50, \"currency\": \"EUR\" }"
}'
```

## Testing
The test suite verifies integration, error recovery, and conflict resolution systems. Thanks to the TestCoroutineScheduler, we test functions that simulate seconds of waiting (like Exponential Backoff) in just a few milliseconds by manipulating the virtual clock, ensuring fast and deterministic tests.

To run the test suite inside an isolated container (without installing Gradle/Java on your host):

```bash
docker run --rm -v "${PWD}:/home/gradle/src" -w /home/gradle/src gradle:8-jdk21 gradle test
```

(Note for Windows cmd users: replace `${PWD}` with `%cd%`).

