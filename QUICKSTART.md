# Quick Start Guide

Get the LeetCode Competition Platform running locally in 5 minutes!

## Prerequisites

- ✅ Java 21 or higher
- ✅ Maven 3.8+
- ✅ Docker Desktop (running)
- ✅ 8GB+ RAM available
- ✅ Terminal/Command Prompt

## Step 1: Start Infrastructure (2 minutes)

```bash
# Clone the repository (if not already cloned)
git clone <repository-url>
cd lcode

# Start PostgreSQL, Redis, and RabbitMQ
docker-compose up -d postgres redis rabbitmq

# Verify services are running
docker-compose ps
```

Expected output:
```
NAME                  STATUS
leetcode-postgres     Up (healthy)
leetcode-redis        Up (healthy)
leetcode-rabbitmq     Up (healthy)
```

## Step 2: Build the Application (2 minutes)

```bash
# Build all modules
mvn clean install -DskipTests

# This will build:
# - common
# - problem-service
# - executor-service
# - submission-service
# - leaderboard-service
# - api-gateway
```

## Step 3: Run the Application (1 minute)

```bash
# Run from the api-gateway module
cd api-gateway
mvn spring-boot:run

# Or run the JAR directly
java -jar target/api-gateway-1.0.0.jar
```

Wait for the application to start. You should see:
```
Started CompetitionPlatformApplication in X seconds
```

## Step 4: Verify Everything Works

### Check Application Health
```bash
curl http://localhost:8080/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "redis": { "status": "UP" },
    "rabbit": { "status": "UP" }
  }
}
```

### Create Your First Problem
```bash
curl -X POST http://localhost:8080/api/problems \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Hello World",
    "description": "Print Hello World to the console",
    "difficulty": "EASY",
    "tags": ["Basics"],
    "timeLimit": 3000,
    "memoryLimit": 256,
    "testCases": [
      {
        "input": "",
        "expectedOutput": "Hello World",
        "isHidden": false,
        "points": 10
      }
    ]
  }'
```

### Submit a Solution
```bash
curl -X POST http://localhost:8080/api/submissions \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "problemId": 1,
    "competitionId": 1,
    "language": "JAVA",
    "code": "public class Solution { public static void main(String[] args) { System.out.println(\"Hello World\"); } }"
  }'
```

You'll get a submission ID. Check its status:
```bash
curl http://localhost:8080/api/submissions/1
```

## Step 5: Load Sample Data (Optional)

```bash
# Connect to PostgreSQL
docker exec -i leetcode-postgres psql -U postgres -d leetcode_db < sample-data.sql

# Verify
curl http://localhost:8080/api/problems
```

## Step 6: Run API Tests (Optional)

```bash
# Make the script executable
chmod +x test-api.sh

# Run all tests
./test-api.sh
```

## Access the Services

| Service | URL | Credentials |
|---------|-----|-------------|
| **API** | http://localhost:8080 | - |
| **RabbitMQ Management** | http://localhost:15672 | guest / guest |
| **PostgreSQL** | localhost:5432 | postgres / postgres |
| **Redis** | localhost:6379 | - |

## WebSocket Testing

Create an HTML file to test WebSocket:

```html
<!DOCTYPE html>
<html>
<head>
    <title>LeetCode Platform - WebSocket Test</title>
    <script src="https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/stompjs@2.3.3/lib/stomp.min.js"></script>
</head>
<body>
    <h1>WebSocket Test</h1>
    <div id="messages"></div>

    <script>
        const socket = new SockJS('http://localhost:8080/ws');
        const stompClient = Stomp.over(socket);

        stompClient.connect({}, function(frame) {
            console.log('Connected: ' + frame);

            // Subscribe to submission updates
            stompClient.subscribe('/topic/submissions/1', function(message) {
                const update = JSON.parse(message.body);
                document.getElementById('messages').innerHTML +=
                    '<p>Submission Update: ' + JSON.stringify(update, null, 2) + '</p>';
            });

            // Subscribe to leaderboard
            stompClient.subscribe('/topic/leaderboard/1', function(message) {
                const leaderboard = JSON.parse(message.body);
                document.getElementById('messages').innerHTML +=
                    '<p>Leaderboard Update: ' + JSON.stringify(leaderboard, null, 2) + '</p>';
            });
        });
    </script>
</body>
</html>
```

## Troubleshooting

### Problem: Application won't start
**Solution**: Check if ports 8080, 5432, 6379, 5672 are available
```bash
lsof -i :8080  # macOS/Linux
netstat -ano | findstr :8080  # Windows
```

### Problem: Docker services not healthy
**Solution**:
```bash
# Check logs
docker-compose logs postgres
docker-compose logs redis
docker-compose logs rabbitmq

# Restart services
docker-compose restart
```

### Problem: Code execution not working
**Solution**: Ensure Docker daemon is running
```bash
docker ps  # Should list running containers

# If Docker is not running:
# - Start Docker Desktop (macOS/Windows)
# - Start Docker daemon (Linux): sudo systemctl start docker
```

### Problem: Out of memory
**Solution**: Increase Docker memory limit
- Docker Desktop → Settings → Resources → Memory → 8GB+

## Next Steps

1. **Explore the API**: Check out the full API documentation in README.md
2. **Create a competition**: Use the Competition endpoints
3. **Build a frontend**: Connect via REST API and WebSocket
4. **Load test**: Use tools like Apache JMeter or k6
5. **Deploy**: Use Docker Compose or Kubernetes

## Key Endpoints

### Problems
- `GET /api/problems` - List problems
- `GET /api/problems/{id}` - Get problem details
- `POST /api/problems` - Create problem

### Submissions
- `POST /api/submissions` - Submit code
- `GET /api/submissions/{id}` - Get submission status
- `GET /api/submissions/user/{userId}` - User's submissions

### Leaderboard
- `GET /api/leaderboard/competition/{id}/top/{n}` - Top N users
- `GET /api/leaderboard/competition/{id}/user/{userId}` - User stats

## Performance Tips

For better local testing performance:

1. **Reduce log verbosity**: In `application.properties`
   ```properties
   logging.level.root=WARN
   logging.level.com.leetcode=INFO
   ```

2. **Increase connection pools**:
   ```properties
   spring.datasource.hikari.maximum-pool-size=100
   spring.rabbitmq.listener.simple.max-concurrency=100
   ```

3. **Pre-pull Docker images**:
   ```bash
   docker pull openjdk:21-slim
   docker pull python:3.11-slim
   docker pull node:20-slim
   docker pull gcc:11
   docker pull golang:1.21
   ```

## Support

- 📖 **Full Documentation**: See README.md
- 🏗️ **Architecture**: See ARCHITECTURE.md
- 🐛 **Issues**: Create a GitHub issue
- 💬 **Questions**: Check the FAQ section

---

**Happy Coding! 🚀**
