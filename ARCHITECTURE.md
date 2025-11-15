# Architecture Documentation

## System Overview

The LeetCode Competition Platform is designed as a **modular monolith** with clear service boundaries, allowing easy transition to microservices if needed. The architecture prioritizes:

1. **Scalability**: Support for 50,000+ concurrent users
2. **Performance**: Low-latency leaderboard updates and real-time notifications
3. **Security**: Isolated code execution in Docker containers
4. **Extensibility**: Easy to add new languages and features

## High-Level Architecture

```
┌────────────────────────────────────────────────────────────┐
│                        Client Layer                         │
│  (Web Browser / Mobile App / CLI)                          │
└─────────────────┬──────────────────────────────────────────┘
                  │
                  │ HTTP/WebSocket
                  ▼
┌────────────────────────────────────────────────────────────┐
│                     API Gateway                             │
│  - REST Controllers                                         │
│  - WebSocket Handlers                                       │
│  - Request Validation                                       │
│  - Virtual Thread Pool (50k+ connections)                   │
└─────────────────┬──────────────────────────────────────────┘
                  │
        ┌─────────┼─────────┬──────────┐
        ▼         ▼         ▼          ▼
   ┌─────────┐ ┌──────┐ ┌──────┐ ┌──────────┐
   │ Problem │ │Submis│ │Leader│ │ Executor │
   │ Service │ │sion  │ │board │ │ Service  │
   │         │ │Svc   │ │Svc   │ │          │
   └────┬────┘ └──┬───┘ └──┬───┘ └────┬─────┘
        │         │        │           │
        ▼         ▼        ▼           ▼
   ┌──────────────────────────────────────┐
   │        Infrastructure Layer          │
   ├──────────┬──────────┬────────────────┤
   │PostgreSQL│  Redis   │   RabbitMQ     │
   │          │          │                │
   │- Problems│- Cache   │- Submission    │
   │- Submis. │- Leader. │  Queue         │
   │- Compet. │- Pub/Sub │- Leaderboard   │
   │          │          │  Queue         │
   └──────────┴──────────┴────────────────┘
```

## Component Details

### 1. API Gateway (api-gateway)
**Responsibility**: Entry point for all client requests

**Key Features**:
- REST API endpoints
- WebSocket connections for real-time updates
- Request routing to appropriate services
- Virtual threads for high concurrency

**Technologies**:
- Spring Boot 3.2
- Spring WebSocket (STOMP protocol)
- Java 21 Virtual Threads

**Scalability**:
- Virtual threads allow 50k+ concurrent connections with minimal memory
- Stateless design enables horizontal scaling
- Connection pooling to database and Redis

### 2. Problem Service (problem-service)
**Responsibility**: Manage coding problems and test cases

**Operations**:
- CRUD operations for problems
- Filter by difficulty, tags
- Retrieve problems for competitions
- Cache frequently accessed problems

**Caching Strategy**:
- Redis cache with 10-minute TTL
- Cache invalidation on updates
- Cache keys: `problems:{id}`, `problemsList:{page}`

**Database Schema**:
```sql
problems
  - id (PK)
  - title
  - description
  - difficulty (ENUM)
  - time_limit
  - memory_limit
  - starter_code
  - created_at, updated_at

test_cases
  - id (PK)
  - problem_id (FK)
  - input
  - expected_output
  - is_hidden
  - points
```

### 3. Submission Service (submission-service)
**Responsibility**: Handle code submissions and results

**Flow**:
1. Accept submission request
2. Create submission record (status: PENDING)
3. Publish to RabbitMQ queue
4. Return submission ID to client
5. Listener picks up from queue
6. Executor runs code
7. Update submission with results
8. Broadcast via WebSocket
9. Update leaderboard if ACCEPTED

**Async Processing**:
- RabbitMQ queue with 10-50 concurrent consumers
- Priority queue support for VIP users
- Dead letter queue for failed submissions

**Database Schema**:
```sql
submissions
  - id (PK)
  - user_id
  - problem_id
  - competition_id
  - code (TEXT)
  - language (ENUM)
  - status (ENUM)
  - execution_time
  - memory_used
  - score
  - passed_tests, total_tests
  - submitted_at, completed_at
```

### 4. Executor Service (executor-service)
**Responsibility**: Execute user code in isolated environments

**Security Measures**:
- Docker container per execution
- No network access (`--network=none`)
- CPU limit: 1 core
- Memory limit: 256MB (configurable)
- Time limit: 3 seconds (configurable)
- Read-only file system

**Execution Flow**:
```
1. Receive submission from queue
2. Create temporary directory
3. Write code to file
4. Create Docker container with limits
5. Start container and run code
6. Collect stdout/stderr
7. Compare with expected output
8. Calculate score
9. Clean up container
10. Return execution result
```

**Supported Languages**:
| Language   | Docker Image        | Execution Command           |
|------------|---------------------|-----------------------------|
| Java       | openjdk:21-slim     | javac + java                |
| Python     | python:3.11-slim    | python                      |
| JavaScript | node:20-slim        | node                        |
| C++        | gcc:11              | g++ + ./executable          |
| Go         | golang:1.21         | go run                      |

**Scalability**:
- Horizontal scaling: Add more executor instances
- Container pooling for faster execution
- Parallel test case execution (future enhancement)

### 5. Leaderboard Service (leaderboard-service)
**Responsibility**: Real-time competition rankings

**Data Structure**: Redis Sorted Set
- Key: `leaderboard:competition:{id}`
- Score: `totalScore * 1000000 - submissionTime`
- Member: `userId`

**Why Sorted Sets?**
- O(log N) insertion and update
- O(log N + M) range queries (M = number of results)
- Automatic sorting by score
- Support for rank queries

**Operations**:
- `ZADD`: Update user score (O(log N))
- `ZREVRANGE`: Get top N users (O(log N + M))
- `ZREVRANK`: Get user rank (O(log N))

**Real-time Updates**:
- WebSocket broadcast on every update
- Clients subscribe to `/topic/leaderboard/{competitionId}`
- Efficient: Only top 100 sent to clients

**Scalability**:
- Redis handles millions of operations/sec
- Separate sorted set per competition
- Pagination support for large leaderboards

## Data Flow: Code Submission

```
┌──────┐     ┌──────────┐     ┌──────────┐     ┌──────────┐
│Client│────▶│   API    │────▶│ Submis.  │────▶│ RabbitMQ │
└──────┘     │ Gateway  │     │ Service  │     │  Queue   │
             └──────────┘     └──────────┘     └──────────┘
                  │                                   │
                  │ 3. Return submission ID           │
                  ▼                                   ▼
             ┌──────────┐                      ┌──────────┐
             │ Client   │                      │Submission│
             │          │                      │ Listener │
             └──────────┘                      └──────────┘
                  │                                   │
                  │ 4. Subscribe to updates          │
                  │    /topic/submissions/{id}       │
                  ▼                                   ▼
             ┌──────────┐                      ┌──────────┐
             │WebSocket │◀─────────────────────│ Executor │
             └──────────┘  8. Broadcast result │ Service  │
                                               └──────────┘
                                                     │
                                                     ▼
                                               ┌──────────┐
                                               │  Docker  │
                                               │Container │
                                               └──────────┘
```

## Scalability Analysis

### Concurrent Users: 50,000

**Calculations**:
1. **Memory per Virtual Thread**: ~1 KB
   - Total: 50,000 * 1 KB = ~50 MB

2. **WebSocket Connections**: 50,000
   - Idle connections: ~10 KB each = ~500 MB
   - Active (messaging): Handled by virtual threads

3. **Database Connections**: HikariCP pool
   - Max: 50 connections
   - Sufficient for 50k users due to async processing

4. **Redis Connections**: Lettuce pool
   - Max: 50 connections
   - Multiplexed over single connection

5. **RabbitMQ Throughput**:
   - Consumers: 10-50 concurrent
   - Throughput: ~1000 submissions/sec
   - Queue depth: Auto-scales

**Total Memory Estimate** (Application):
- JVM Heap: 2 GB
- Virtual Threads: 50 MB
- WebSocket: 500 MB
- Cached Data: 500 MB
- **Total**: ~3-4 GB

**Hardware Requirements**:
- **Development**: 8 GB RAM, 4 cores
- **Production (50k users)**: 16 GB RAM, 8 cores
- **Database**: 8 GB RAM, 4 cores, SSD
- **Redis**: 4 GB RAM, 2 cores
- **RabbitMQ**: 4 GB RAM, 2 cores

## Future Enhancements

### 1. Microservices Split
If needed, split into separate deployments:
- API Gateway (Nginx + Spring Cloud Gateway)
- Problem Service
- Submission + Executor Service
- Leaderboard Service

### 2. Kubernetes Deployment
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: executor-service
spec:
  replicas: 10  # Auto-scale based on queue depth
  template:
    spec:
      containers:
      - name: executor
        image: leetcode/executor:latest
        resources:
          requests:
            memory: "1Gi"
            cpu: "500m"
          limits:
            memory: "2Gi"
            cpu: "1000m"
```

### 3. Multi-Region
- PostgreSQL replication (read replicas)
- Redis Cluster with replication
- RabbitMQ federation
- CDN for static assets

### 4. Advanced Features
- Machine learning for plagiarism detection
- Code complexity analysis
- Automated difficulty rating
- Personalized problem recommendations

## Monitoring & Observability

### Metrics to Track
1. **Application**:
   - Requests per second
   - Response time (p50, p95, p99)
   - Error rate
   - Active WebSocket connections

2. **RabbitMQ**:
   - Queue depth
   - Message rate
   - Consumer utilization

3. **Redis**:
   - Cache hit rate
   - Memory usage
   - Commands per second

4. **Database**:
   - Connection pool usage
   - Query latency
   - Slow queries

5. **Code Execution**:
   - Average execution time
   - Container creation time
   - Success/failure rate

### Tools
- **Metrics**: Prometheus + Grafana
- **Logging**: ELK Stack (Elasticsearch, Logstash, Kibana)
- **Tracing**: Jaeger / Zipkin
- **APM**: Spring Boot Actuator + Micrometer

## Security Considerations

### Code Execution
- ✅ Docker isolation
- ✅ No network access
- ✅ Resource limits (CPU, memory, time)
- ✅ Read-only file system
- ⚠️ TODO: AppArmor/SELinux profiles

### API Security
- ⚠️ TODO: JWT authentication
- ⚠️ TODO: Rate limiting (Spring Cloud Gateway + Redis)
- ✅ Input validation (Jakarta Validation)
- ✅ SQL injection prevention (JPA/Hibernate)
- ⚠️ TODO: HTTPS/TLS

### Data Security
- ⚠️ TODO: Encryption at rest (database)
- ⚠️ TODO: Encryption in transit (TLS)
- ⚠️ TODO: Secrets management (HashiCorp Vault)

---

This architecture is designed to be **simple, scalable, and extensible** - ready for 50k concurrent users while maintaining clean code and clear separation of concerns.
