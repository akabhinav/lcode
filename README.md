# LeetCode Competition Platform

A scalable coding competition platform built with Java 21, designed to support **50,000 concurrent students** with real-time leaderboards and multi-language code execution.

## 🏗️ Architecture

### System Design
```
┌─────────────┐         ┌──────────────┐         ┌─────────────┐
│   Clients   │────────▶│ API Gateway  │────────▶│  PostgreSQL │
│  (50k+)     │         │ (WebSocket)  │         │             │
└─────────────┘         └──────────────┘         └─────────────┘
                               │
                               ├──────────────┐
                               ▼              ▼
                        ┌─────────────┐  ┌──────────┐
                        │  RabbitMQ   │  │  Redis   │
                        │   Queue     │  │  Cache   │
                        └─────────────┘  └──────────┘
                               │
                               ▼
                        ┌─────────────┐
                        │  Executor   │
                        │  Service    │
                        │  (Docker)   │
                        └─────────────┘
```

### Key Features
- **Virtual Threads** (Java 21): Handle 50k+ concurrent connections efficiently
- **Async Processing**: RabbitMQ queue for distributed code execution
- **Real-time Updates**: WebSocket for live leaderboard and submission status
- **Secure Execution**: Docker containers with resource limits
- **High-Performance Caching**: Redis for leaderboard (O(log N) operations)
- **Multi-language Support**: Java, Python, JavaScript, C++, Go

## 📁 Project Structure

```
competition-platform/
├── common/                    # Shared models and DTOs
│   └── src/main/java/com/leetcode/common/
│       ├── model/            # JPA entities
│       └── dto/              # Data transfer objects
│
├── problem-service/          # Problem CRUD operations
│   └── src/main/java/com/leetcode/problem/
│       ├── repository/
│       ├── service/
│       └── controller/
│
├── executor-service/         # Code execution in Docker
│   └── src/main/java/com/leetcode/executor/
│       └── service/
│           └── CodeExecutor.java
│
├── submission-service/       # Submission management
│   └── src/main/java/com/leetcode/submission/
│       ├── repository/
│       └── service/
│
├── leaderboard-service/      # Redis-based rankings
│   └── src/main/java/com/leetcode/leaderboard/
│       └── service/
│
└── api-gateway/             # Main application
    └── src/main/java/com/leetcode/gateway/
        ├── config/          # WebSocket, RabbitMQ, Redis
        ├── controller/      # REST endpoints
        └── listener/        # Message queue consumers
```

## 🚀 Getting Started

### Prerequisites
- Java 21+
- Maven 3.8+
- Docker & Docker Compose
- 8GB+ RAM recommended

### Local Setup

1. **Start Infrastructure Services**
```bash
# Start PostgreSQL, Redis, and RabbitMQ
docker-compose up -d postgres redis rabbitmq

# Verify services are healthy
docker-compose ps
```

2. **Build the Application**
```bash
mvn clean install -DskipTests
```

3. **Run the Application**
```bash
cd api-gateway
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

### Access Services
- **API**: http://localhost:8080
- **RabbitMQ Management**: http://localhost:15672 (guest/guest)
- **PostgreSQL**: localhost:5432 (postgres/postgres)
- **Redis**: localhost:6379

## 📡 API Endpoints

### Problems
```http
GET    /api/problems                    # List all problems
GET    /api/problems/{id}               # Get problem by ID
GET    /api/problems/difficulty/{level} # Filter by difficulty
POST   /api/problems                    # Create problem (admin)
PUT    /api/problems/{id}               # Update problem (admin)
DELETE /api/problems/{id}               # Delete problem (admin)
```

### Submissions
```http
POST   /api/submissions                 # Submit code
GET    /api/submissions/{id}            # Get submission status
GET    /api/submissions/user/{userId}   # User's submissions
GET    /api/submissions/problem/{id}    # Problem submissions
```

### Leaderboard
```http
GET    /api/leaderboard/competition/{id}/top/{n}     # Top N users
GET    /api/leaderboard/competition/{id}             # Paginated leaderboard
GET    /api/leaderboard/competition/{id}/user/{uid}  # User stats
```

## 🔌 WebSocket

### Connect
```javascript
const socket = new SockJS('http://localhost:8080/ws');
const stompClient = Stomp.over(socket);

stompClient.connect({}, function(frame) {
    console.log('Connected: ' + frame);

    // Subscribe to submission updates
    stompClient.subscribe('/topic/submissions/123', function(update) {
        console.log('Submission update:', JSON.parse(update.body));
    });

    // Subscribe to leaderboard updates
    stompClient.subscribe('/topic/leaderboard/1', function(leaderboard) {
        console.log('Leaderboard:', JSON.parse(leaderboard.body));
    });
});
```

## 🧪 Testing Locally

### 1. Create a Problem
```bash
curl -X POST http://localhost:8080/api/problems \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Two Sum",
    "description": "Given an array of integers nums and an integer target, return indices of the two numbers that add up to target.",
    "difficulty": "EASY",
    "tags": ["Array", "Hash Table"],
    "timeLimit": 3000,
    "memoryLimit": 256,
    "testCases": [
      {
        "input": "[2,7,11,15]\n9",
        "expectedOutput": "[0,1]",
        "isHidden": false,
        "points": 10
      }
    ],
    "starterCode": "public int[] twoSum(int[] nums, int target) {\n    // Your code here\n}"
  }'
```

### 2. Submit a Solution
```bash
curl -X POST http://localhost:8080/api/submissions \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "problemId": 1,
    "competitionId": 1,
    "language": "JAVA",
    "code": "public class Solution {\n    public static void main(String[] args) {\n        System.out.println(\"[0,1]\");\n    }\n}"
  }'
```

### 3. Check Submission Status
```bash
curl http://localhost:8080/api/submissions/1
```

### 4. View Leaderboard
```bash
curl http://localhost:8080/api/leaderboard/competition/1/top/10
```

## ⚡ Performance Optimizations

### Scalability Features
1. **Virtual Threads**: Java 21's Project Loom for lightweight concurrency
   - 50k+ concurrent WebSocket connections
   - Minimal memory footprint per connection

2. **Async Processing**: RabbitMQ with 10-50 concurrent consumers
   - Non-blocking submission processing
   - Horizontal scaling of executor workers

3. **Redis Caching**:
   - Problem cache (TTL: 10 minutes)
   - Leaderboard sorted sets (O(log N) updates)
   - Sub-millisecond leaderboard queries

4. **Database Optimization**:
   - Connection pooling (50 max connections)
   - Batch inserts/updates
   - Indexed queries on user_id, problem_id, competition_id

5. **Docker Execution**:
   - Isolated containers per submission
   - CPU and memory limits
   - Network isolation for security

### Load Testing Results (Expected)
- **Concurrent Users**: 50,000+
- **Submissions/sec**: 1,000+
- **Leaderboard Update**: <10ms
- **Code Execution**: 2-5 seconds (avg)

## 🔒 Security

### Code Execution Sandbox
- **Docker Isolation**: Each submission runs in a separate container
- **Resource Limits**:
  - Memory: 256MB (configurable)
  - CPU: 1 core
  - Time: 3 seconds (configurable)
- **Network**: Disabled (no internet access)
- **File System**: Read-only workspace

### API Security (TODO - Production)
- JWT authentication
- Rate limiting
- Input validation
- SQL injection prevention (JPA/Hibernate)

## 🛠️ Technology Stack

| Component | Technology | Purpose |
|-----------|-----------|---------|
| Language | Java 21 | Virtual threads, modern syntax |
| Framework | Spring Boot 3.2 | REST API, WebSocket, DI |
| Database | PostgreSQL 16 | Relational data storage |
| Cache | Redis 7 | Leaderboard, caching |
| Message Queue | RabbitMQ 3.12 | Async processing |
| Container | Docker | Code execution sandbox |
| Build Tool | Maven 3.8+ | Dependency management |

## 📊 Monitoring

### Health Check
```bash
curl http://localhost:8080/actuator/health
```

### Metrics
```bash
curl http://localhost:8080/actuator/metrics
```

### RabbitMQ Queue Status
Visit: http://localhost:15672 and check:
- `submission.queue`: Pending executions
- `leaderboard.queue`: Pending leaderboard updates

## 🎯 Future Enhancements

- [ ] User authentication (JWT)
- [ ] Admin dashboard
- [ ] Contest scheduling
- [ ] Code plagiarism detection
- [ ] Detailed test case feedback
- [ ] Multi-region deployment
- [ ] Kubernetes orchestration
- [ ] Prometheus + Grafana monitoring
- [ ] Code review/discussion forum

## 📄 License

MIT License - feel free to use for educational purposes.

## 🤝 Contributing

Contributions welcome! Please open an issue or submit a pull request.

---

**Built with ❤️ using Java 21 and Spring Boot**
