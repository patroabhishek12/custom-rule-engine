# Rule Engine Platform

Enterprise-grade, horizontally scalable Rule Engine platform with GenAI integration.

## Features

- **Rule Definition**: DSL-based rule authoring with JSON format
- **Multiple Rule Types**: Simple, Cross-Fact, Aggregation, Temporal, Cascading
- **Execution Modes**: Stateless, Stateful (session-based), Streaming (Kafka)
- **Conflict Resolution**: Priority, Recency, Activation Groups, Ruleflow
- **Rule Lifecycle**: Draft → Testing → Simulation → Approval → Deployment → Rollback
- **Multi-Tenant Isolation**: Complete tenant separation with namespace isolation
- **High Performance**: <5ms p99 latency target, 10K+ TPS per node
- **Observability**: Execution traces, why-triggered/why-not explanations
- **GenAI Integration**: NL-to-DSL, rule optimization, impact analysis

## Tech Stack

- Java 21
- Spring Boot 3.3
- PostgreSQL (rule storage)
- Redis (distributed cache)
- Apache Kafka (event streaming)
- MVEL / SpEL (expression engines)
- Caffeine (in-memory cache)
- Micrometer + Prometheus (metrics)

## Project Structure

```
src/main/java/com/ruleengine/
├── RuleEngineApplication.java          # Main application
├── api/
│   ├── controller/                     # REST controllers
│   ├── dto/                            # Request/Response DTOs
│   └── exception/                      # Exception handling
├── config/                             # Configuration classes
├── domain/model/                       # Domain entities
├── engine/
│   ├── cache/                          # Rule caching
│   ├── compiler/                       # Rule compilation
│   ├── executor/                       # Rule execution
│   ├── expression/                     # Expression parsers
│   ├── resolver/                       # Conflict resolution
│   └── trace/                          # Execution tracing
├── infrastructure/
│   ├── genai/                          # GenAI integration
│   └── kafka/                          # Kafka consumers/producers
├── repository/                         # Data repositories
└── service/                            # Business services
```

## Quick Start

### Prerequisites

- JDK 21+
- Maven 3.9+
- Docker (for dependencies)

### Run with Docker Compose

```bash
# Start dependencies (PostgreSQL, Redis, Kafka)
docker-compose up -d

# Run the application
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Development Mode

```bash
# Run with H2 in-memory database
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Access

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- H2 Console: http://localhost:8080/h2-console (dev mode)
- Actuator: http://localhost:8080/actuator

## API Examples

### Create a Rule

```bash
curl -X POST http://localhost:8080/api/v1/rules \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -u admin:admin \
  -d '{
    "ruleId": "R1001",
    "name": "Premium Customer Surcharge",
    "priority": 10,
    "ruleType": "SIMPLE",
    "conditionExpression": "amount > 10000 && segment == \"PREMIUM\"",
    "actionExpression": "applyFee(2.5)"
  }'
```

### Execute Rules

```bash
curl -X POST http://localhost:8080/api/v1/execute \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -u admin:admin \
  -d '{
    "fact": {
      "factType": "transaction",
      "attributes": {
        "amount": 15000,
        "segment": "PREMIUM",
        "userId": "user-123"
      }
    },
    "enableTrace": true
  }'
```

### Simulate Rules (Dry-Run)

```bash
curl -X POST http://localhost:8080/api/v1/execute/simulate \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -u admin:admin \
  -d '{
    "fact": {
      "factType": "transaction",
      "attributes": {
        "amount": 25000,
        "segment": "STANDARD"
      }
    }
  }'
```

### Convert Natural Language to DSL

```bash
curl -X POST http://localhost:8080/api/v1/genai/nl-to-dsl \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: tenant-1" \
  -u admin:admin \
  -d '{
    "naturalLanguage": "If premium customer spends more than 20k in a week give 5% cashback"
  }'
```

## Configuration

Key configuration properties in `application.yml`:

```yaml
rule-engine:
  cache:
    max-size: 10000
    expire-after-write-hours: 1
  execution:
    max-rules-per-request: 1000
    trace-enabled: true
  compiler:
    expression-language: MVEL
```

## Performance Targets

| Metric | Target |
|--------|--------|
| Latency (p99) | < 5 ms |
| Throughput | 10K+ TPS per node |
| Cold start rule load | < 500 ms |
| Rule update propagation | < 5 sec |

## Testing

```bash
# Run unit tests
./mvnw test

# Run integration tests
./mvnw verify

# Run with coverage
./mvnw test jacoco:report
```

## License

MIT License
