# 🚀 QueueCTL - CLI-Based Background Job Queue

A lightweight, Spring Boot-powered CLI tool for managing background job execution with retry logic, exponential backoff, and Dead Letter Queue (DLQ) support. Think of it as a simplified job queue system similar to Sidekiq or Bull, but built entirely in Java with Spring Shell.

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.7-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Shell](https://img.shields.io/badge/Spring%20Shell-3.1.2-blue.svg)](https://spring.io/projects/spring-shell)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## 📋 Table of Contents

- [Features](#-features)
- [Technology Stack](#-technology-stack)
- [Setup Instructions](#-setup-instructions)
- [Usage Examples](#-usage-examples)
- [Architecture Overview](#-architecture-overview)
- [Assumptions & Trade-offs](#-assumptions--trade-offs)
- [Testing Instructions](#-testing-instructions)
- [Commands Summary](#-commands-summary)

---

## ✨ Features

- 📥 **Job Submission**: Submit shell commands as background jobs
- 👷 **Worker Management**: Start/stop multiple worker threads dynamically
- 🔄 **Automatic Retries**: Exponential backoff retry mechanism for failed jobs
- 💀 **Dead Letter Queue**: Isolate permanently failed jobs for manual intervention
- 📊 **Job Tracking**: List and filter jobs by state (PENDING, PROCESSING, COMPLETED, FAILED, DEAD)
- ⚙️ **Configurable**: Adjust max retries and backoff intervals on the fly
- 💾 **Dual Persistence**: In-memory queue for speed + H2 database for durability
- 🖥️ **Interactive CLI**: Powered by Spring Shell for a smooth command-line experience

---

## 🛠️ Technology Stack

| Component | Technology |
|-----------|-----------|
| **Language** | Java 21 |
| **Framework** | Spring Boot 3.5.7 |
| **CLI** | Spring Shell 3.1.2 |
| **Database** | H2 (In-Memory) |
| **ORM** | Spring Data JPA |
| **Build Tool** | Maven |
| **Utilities** | Lombok, SLF4J |

---

## 🔧 Setup Instructions

### Prerequisites

- **Java 21** or higher
- **Maven 3.6+** (or use the included Maven wrapper)

### Installation Steps

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd QueueCTL
   ```

2. **Build the project**
   ```bash
   ./mvnw clean install
   ```
   
   On Windows:
   ```cmd
   mvnw.cmd clean install
   ```

3. **Run the application**
   ```bash
   ./mvnw spring-boot:run
   ```
   
   On Windows:
   ```cmd
   mvnw.cmd spring-boot:run
   ```

4. **Start the Spring Shell session**
   
   Once the application starts, you'll see the Spring Shell prompt:
   ```
   shell:>
   ```

### Alternative: Run as JAR

```bash
./mvnw clean package
java -jar target/QueueCTL-0.0.1-SNAPSHOT.jar
```

---

## 💡 Usage Examples

### 1️⃣ Submit a Job

Submit a shell command to be executed asynchronously:

```bash
shell:> queuectl enqueue "echo Hello World"
```

**Example Output:**
```
Job enqueued successfully with ID: 1
```

Submit a job that will fail (for testing retry logic):

```bash
shell:> queuectl enqueue "exit 1"
```

### 2️⃣ Start Workers

Start worker threads to process jobs from the queue:

```bash
shell:> queuectl worker start
```

**Example Output:**
```
Workers are working.
```

Start multiple workers (e.g., 3 workers):

```bash
shell:> queuectl worker start 3
```

### 3️⃣ Stop Workers

Gracefully stop all running workers:

```bash
shell:> queuectl worker stop
```

**Example Output:**
```
Ruk gya ky sb
```

### 4️⃣ Check System Status

View the current state of the queue system:

```bash
shell:> queuectl status
```

**Example Output:**
```json
{
  "activeWorkers": 2,
  "pendingJobs": 5,
  "processingJobs": 2,
  "completedJobs": 15,
  "failedJobs": 3,
  "deadJobs": 1,
  "maxRetries": 3,
  "baseBackoff": 1000
}
```

### 5️⃣ List Jobs by State

Filter and view jobs by their current state:

**List pending jobs:**
```bash
shell:> queuectl list --status PENDING
```

**List completed jobs:**
```bash
shell:> queuectl list --status COMPLETED
```

**List failed jobs:**
```bash
shell:> queuectl list --status FAILED
```

**Example Output:**
```json
[
  {
    "id": 1,
    "command": "echo Hello World",
    "state": "COMPLETED",
    "attempts": 1,
    "maxRetries": 3,
    "createdAt": "2025-11-14T10:30:00",
    "updatedAt": "2025-11-14T10:30:05"
  },
  {
    "id": 2,
    "command": "sleep 5",
    "state": "COMPLETED",
    "attempts": 1,
    "maxRetries": 3,
    "createdAt": "2025-11-14T10:31:00",
    "updatedAt": "2025-11-14T10:31:05"
  }
]
```

### 6️⃣ Dead Letter Queue (DLQ) Operations

**List all dead jobs:**
```bash
shell:> queuectl dlq list
```

**Example Output:**
```json
[
  {
    "id": 7,
    "command": "exit 1",
    "state": "DEAD",
    "attempts": 4,
    "maxRetries": 3,
    "createdAt": "2025-11-14T10:35:00",
    "updatedAt": "2025-11-14T10:35:30"
  }
]
```

**Retry a specific dead job:**
```bash
shell:> queuectl dlq retry 7
```

**Example Output:**
```
Job 7 has been moved from DLQ back to PENDING state for retry.
```

**Retry all dead jobs:**
```bash
shell:> queuectl dlq retry-all
```

**Example Output:**
```
Successfully retried 3 job(s) from DLQ.
```

### 7️⃣ Configuration Management

**Set max retries:**
```bash
shell:> queuectl config set max-retries 5
```

**Example Output:**
```
✓ Updated config: max-retries = 5
```

**Set base backoff (in milliseconds):**
```bash
shell:> queuectl config set base-backoff 2000
```

**Example Output:**
```
✓ Updated config: base-backoff = 2000
```

**View current configuration:**
```bash
shell:> queuectl config get
```

**Example Output:**
```json
{
  "max-retries": 3,
  "base-backoff": 1000
}
```

---

## 🏗️ Architecture Overview

### Job Lifecycle

Jobs in QueueCTL follow a well-defined state machine:

```mermaid
graph LR
    A[PENDING] --> B[PROCESSING]
    B --> C[COMPLETED]
    B --> D[FAILED]
    D --> B
    D --> E[DEAD]
    E --> A
    
    style A fill:#90EE90
    style B fill:#FFD700
    style C fill:#87CEEB
    style D fill:#FFA07A
    style E fill:#FF6347
```

**State Descriptions:**

| State | Description |
|-------|-------------|
| **PENDING** | Job is queued and waiting for a worker to pick it up |
| **PROCESSING** | Job is currently being executed by a worker thread |
| **COMPLETED** | Job executed successfully (exit code 0) |
| **FAILED** | Job execution failed but retries remain |
| **DEAD** | Job exceeded max retries and moved to DLQ |

### System Components

```
┌─────────────────────────────────────────────────────────┐
│                    Spring Shell CLI                      │
│                   (JobCommands.java)                     │
└────────────────────┬────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────┐
│                  Service Layer                           │
│  ┌──────────────────┐      ┌──────────────────┐        │
│  │ CommandService   │      │  WorkerService   │        │
│  │ (Job Management) │      │ (Thread Pool)    │        │
│  └──────────────────┘      └──────────────────┘        │
└────────────────────┬────────────────┬───────────────────┘
                     │                │
                     ▼                ▼
┌─────────────────────────────────────────────────────────┐
│              Data Layer                                  │
│  ┌──────────────────┐      ┌──────────────────┐        │
│  │ JobQueueStore    │      │  JobRepository   │        │
│  │ (In-Memory Queue)│      │  (H2 Database)   │        │
│  └──────────────────┘      └──────────────────┘        │
└─────────────────────────────────────────────────────────┘
```

### Data Persistence Strategy

QueueCTL uses a **hybrid persistence model**:

1. **In-Memory Queue** (`JobQueueStore`)
   - Fast job retrieval for workers
   - Implemented using `ConcurrentLinkedQueue`
   - Volatile - cleared on application restart

2. **Database Persistence** (H2 + JPA)
   - Durable storage for all job metadata
   - Tracks job state, attempts, timestamps
   - Survives application restarts (if using file-based H2)

**Flow:**
- Jobs are submitted → saved to DB → added to in-memory queue
- Workers poll from in-memory queue → execute → update DB
- On startup, pending jobs can be reloaded from DB to queue

### Worker Thread Execution

Workers operate in a continuous loop:

```java
while (workerRunning) {
    Job job = queue.poll();
    if (job != null) {
        job.setState("PROCESSING");
        updateDatabase(job);
        
        boolean success = executeCommand(job.getCommand());
        
        if (success) {
            job.setState("COMPLETED");
        } else {
            job.setAttempts(job.getAttempts() + 1);
            
            if (job.getAttempts() >= job.getMaxRetries()) {
                job.setState("DEAD");
            } else {
                job.setState("FAILED");
                scheduleRetry(job);
            }
        }
        updateDatabase(job);
    }
}
```

### Preventing Duplicate Processing

To prevent race conditions where multiple workers process the same job, QueueCTL uses:

1. **Pessimistic Locking**: When fetching jobs from the database, a `PESSIMISTIC_WRITE` lock is acquired:
   ```java
   @Lock(LockModeType.PESSIMISTIC_WRITE)
   @Query("SELECT j FROM Job j WHERE j.state = 'PENDING' ORDER BY j.createdAt ASC")
   List<Job> findPendingJobsWithLock(Pageable pageable);
   ```

2. **Transactional Processing**: Job state updates are wrapped in `@Transactional` to ensure atomicity

3. **Thread-Safe Queue**: `ConcurrentLinkedQueue` ensures thread-safe polling from the in-memory queue

### Exponential Backoff Logic

Failed jobs are retried with increasing delays:

```
Retry Delay = baseBackoff ^ attempts (in seconds)
```

**Example** (baseBackoff = 2):
- Attempt 1 fails → wait 2^1 = 2 seconds
- Attempt 2 fails → wait 2^2 = 4 seconds
- Attempt 3 fails → wait 2^3 = 8 seconds
- Attempt 4 fails → wait 2^4 = 16 seconds

**Note**: The default baseBackoff is 1000ms (1 second), so:
- Attempt 1 fails → wait 1000^1 = 1000 seconds (configurable)

For practical use, set baseBackoff to 2 or 3 for reasonable exponential growth:
```bash
queuectl config set base-backoff 2
```

This prevents overwhelming external systems and gives transient failures time to resolve.

### Dead Letter Queue (DLQ)

Jobs that exceed `maxRetries` are moved to the DLQ:

- **Purpose**: Isolate permanently failed jobs for manual inspection
- **State**: `DEAD`
- **Operations**:
  - `dlq list`: View all dead jobs
  - `dlq retry <jobId>`: Reset job to PENDING and re-enqueue
  - `dlq retry all`: Bulk retry all dead jobs (if implemented)

### Configuration Management

The `QueueConfigStore` allows runtime configuration:

```java
@Component
public class QueueConfigStore {
    private int maxRetries = 3;      // Default: 3 attempts
    private int baseBackoff = 1000;  // Default: 1 second
}
```

**Note**: Current implementation uses default values. Future enhancements could add CLI commands like:
```bash
queuectl config set max-retries 5
queuectl config set base-backoff 2000
```

---

## ⚖️ Assumptions & Trade-offs

### Design Assumptions

1. **Single-Node Execution**
   - QueueCTL runs on a single JVM instance
   - No distributed coordination (no Zookeeper, etcd, etc.)
   - Suitable for development, testing, or low-scale production

2. **In-Memory Queue**
   - Jobs in the queue are lost if the application crashes before processing
   - Trade-off: Speed vs. durability
   - Mitigation: Database persistence allows recovery on restart

3. **Blocking Sleep for Backoff**
   - Uses `Thread.sleep()` for retry delays
   - Blocks worker threads during backoff period
   - Alternative: Scheduled executor or delay queue (future improvement)

4. **Shell Command Execution**
   - Jobs are executed as OS-level shell commands
   - Security risk if accepting untrusted input
   - No sandboxing or resource limits

5. **H2 In-Memory Database**
   - Data is lost on application restart (unless configured for file persistence)
   - Suitable for demos and testing
   - Production use case: Switch to PostgreSQL/MySQL

### Trade-offs vs. Distributed Queues

| Feature | QueueCTL | Kafka/RabbitMQ/Redis |
|---------|----------|----------------------|
| **Setup Complexity** | ✅ Simple (single JAR) | ❌ Complex (multiple services) |
| **Scalability** | ❌ Single node only | ✅ Horizontal scaling |
| **Durability** | ⚠️ Hybrid (DB + memory) | ✅ Replicated storage |
| **Throughput** | ⚠️ Moderate | ✅ Very high |
| **Latency** | ✅ Low (in-memory) | ⚠️ Network overhead |
| **Use Case** | Dev/test, small apps | Production, microservices |

### Known Limitations

1. **No Job Prioritization**: Jobs are processed FIFO
2. **No Job Cancellation**: Once submitted, jobs can't be cancelled
3. **No Job Scheduling**: No support for delayed/scheduled jobs (e.g., "run at 3 PM")
4. **No Observability**: Limited metrics and monitoring
5. **No Distributed Locking**: Race conditions possible with multiple instances
6. **No Rate Limiting**: Workers process jobs as fast as possible

### Future Improvements

- 🔐 Add authentication/authorization for CLI commands
- 📊 Integrate with Prometheus/Grafana for metrics
- ⏰ Add scheduled job support (cron-like)
- 🎯 Implement job prioritization
- 🔒 Add distributed locking for multi-instance support
- 🐳 Docker containerization
- 🌐 REST API alongside CLI
- 📝 Job result storage and retrieval
- 🚦 Rate limiting and circuit breakers

---

## 🧪 Testing Instructions

### Manual Testing

#### Test 1: Basic Job Submission and Execution

1. Start the application
2. Start a worker:
   ```bash
   shell:> queuectl worker start
   ```
3. Submit a simple job:
   ```bash
   shell:> queuectl enqueue "echo Testing QueueCTL"
   ```
4. Check status:
   ```bash
   shell:> queuectl status
   ```
5. List completed jobs:
   ```bash
   shell:> queuectl list --status COMPLETED
   ```

**Expected**: Job should complete successfully within seconds.

#### Test 2: Retry Logic with Failing Jobs

1. Submit a job that always fails:
   ```bash
   shell:> queuectl enqueue "exit 1"
   ```
2. Watch the logs for retry attempts with exponential backoff
3. After max retries, check DLQ:
   ```bash
   shell:> queuectl dlq list
   ```

**Expected**: Job should appear in DLQ after exhausting retries.

#### Test 3: DLQ Retry Mechanism

1. Find a dead job ID from DLQ list
2. Retry the job:
   ```bash
   shell:> queuectl dlq retry <jobId>
   ```
3. Check if it moved back to PENDING:
   ```bash
   shell:> queuectl list --status PENDING
   ```

**Expected**: Job should be re-enqueued and processed again.

#### Test 4: Multiple Workers

1. Start multiple workers:
   ```bash
   shell:> queuectl worker start 5
   ```
2. Submit multiple jobs quickly:
   ```bash
   shell:> queuectl enqueue "sleep 2"
   shell:> queuectl enqueue "sleep 2"
   shell:> queuectl enqueue "sleep 2"
   ```
3. Check status to see parallel processing:
   ```bash
   shell:> queuectl status
   ```

**Expected**: Multiple jobs should be in PROCESSING state simultaneously.

#### Test 5: Worker Stop and Restart

1. Start workers and submit jobs
2. Stop workers mid-execution:
   ```bash
   shell:> queuectl worker stop
   ```
3. Check that processing jobs complete gracefully
4. Restart workers:
   ```bash
   shell:> queuectl worker start
   ```

**Expected**: Pending jobs should resume processing.

### Sample Failing Jobs

Use these commands to test retry and DLQ behavior:

```bash
# Always fails (exit code 1)
queuectl enqueue "exit 1"

# Command not found
queuectl enqueue "nonexistentcommand"

# Timeout simulation (if timeout implemented)
queuectl enqueue "sleep 300"

# Permission denied (platform-specific)
queuectl enqueue "cat /etc/shadow"
```

### Running Unit Tests

Execute the test suite with Maven:

```bash
./mvnw test
```

On Windows:
```cmd
mvnw.cmd test
```

View test results in `target/surefire-reports/`.

### Observing Job Lifecycle in Logs

Enable debug logging by adding to `application.properties`:

```properties
logging.level.com.QueueCTL=DEBUG
```

Watch the console for log messages like:

```
[Worker-1] Job 5 picked from queue
[Worker-1] Executing command: echo Hello
[Worker-1] Job 5 completed successfully
[Worker-2] Job 6 failed, attempt 1/3
[Worker-2] Scheduling retry with backoff: 1000ms
```

---

## 📚 Commands Summary

| Command | Description | Example |
|---------|-------------|---------|
| `queuectl enqueue "<command>"` | Submit a new job | `queuectl enqueue "echo Hello"` |
| `queuectl worker start [count]` | Start worker threads | `queuectl worker start 3` |
| `queuectl worker stop` | Stop all workers | `queuectl worker stop` |
| `queuectl status` | Show system status | `queuectl status` |
| `queuectl list --status <STATE>` | List jobs by state | `queuectl list --status PENDING` |
| `queuectl dlq list` | List dead jobs | `queuectl dlq list` |
| `queuectl dlq retry <jobId>` | Retry a dead job | `queuectl dlq retry 7` |
| `queuectl dlq retry-all` | Retry all dead jobs | `queuectl dlq retry-all` |
| `queuectl config set <key> <value>` | Set configuration | `queuectl config set max-retries 5` |
| `queuectl config get` | View current config | `queuectl config get` |

**Valid Job States**: `PENDING`, `PROCESSING`, `COMPLETED`, `FAILED`, `DEAD`

**Valid Config Keys**: `max-retries`, `base-backoff`

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

---

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

## 📧 Contact

For questions or feedback, please open an issue on GitHub.

---

**Built with ❤️ using Spring Boot and Spring Shell**
