# Day 17 – Set 3: Learner Progress Service

## Requirements
- JDK 17+
- MySQL 8+
- Maven 3.8+

## 1. Database setup
Run `src/main/resources/schema.sql` in MySQL Workbench.

## 2. Configure credentials
Set environment variables before running (recommended; do not commit passwords):
- `DB_URL` = `jdbc:mysql://localhost:3306/learner_db?serverTimezone=UTC`
- `DB_USER` = your MySQL username
- `DB_PASSWORD` = your MySQL password

The fallback password in code is `change_me`; set `DB_PASSWORD` to your actual password.

## 3. Run
From this project directory:
```bash
mvn clean compile
mvn exec:java
```

## How the assignment tasks are covered
1. `LearnerDao` implements create, findById, updateProgress and delete with `PreparedStatement` and try-with-resources. It receives `DbConnectionFactory` through its constructor.
2. `findAllProgress()` reads `vw_learner_progress` and maps rows to the `Learner` record. `batchUpdateProgress()` uses `addBatch()` and `executeBatch()` for up to 500 IDs.
3. `LearnerService` submits `Callable<Learner>` tasks to an `ExecutorService`; each result is collected through `Future`. The example loads up to 50 learner IDs concurrently.
4. SQL errors are wrapped in `LearnerProgressException`. Transient SQL timeouts are retried with a small backoff; each Future has an 8-second timeout. Credentials and connection strings are never logged.
5. `DbConnectionFactory` uses HikariCP. A pool keeps a limited number of database connections ready for reuse. The DAO obtains a connection per operation and closes it with try-with-resources; with a pool, close returns the connection to the pool instead of physically destroying it.

## Design note: why a connection pool?
Opening a new physical MySQL connection for every task is expensive and can overload the database. HikariCP manages a bounded pool. Each concurrent task borrows its own connection, so tasks do not share one JDBC `Connection` (which is not thread-safe). The pool limits simultaneous connections and reuses them safely.

## Batch benefit measurement
The sample prints elapsed time for the batch operation. To report a meaningful benefit, seed 500+ rows and compare:
- 500 separate `updateProgress()` calls, versus
- one `batchUpdateProgress()` call.

Actual timing depends on database location, indexes, network latency, and JDBC driver settings; do not invent a fixed performance percentage.
