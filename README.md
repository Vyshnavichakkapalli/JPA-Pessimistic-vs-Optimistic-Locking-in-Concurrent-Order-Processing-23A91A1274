# JPA Pessimistic vs Optimistic Locking in Concurrent Order Processing

A comprehensive Spring Boot application demonstrating and comparing pessimistic and optimistic locking strategies for managing concurrent access to shared database resources in an order processing system.

## Overview

This project implements a practical example of database concurrency control mechanisms, addressing critical challenges in high-throughput systems like e-commerce platforms, booking engines, and financial applications. Two primary locking strategies are implemented and compared:

### Pessimistic Locking
- Assumes conflicts are likely and proactively locks database records when read
- Prevents other transactions from modifying locked records until the current transaction completes
- Implemented using JPA's `@Lock(LockModeType.PESSIMISTIC_WRITE)` annotation
- Safer for high-contention scenarios but may reduce throughput due to lock waits

### Optimistic Locking
- Assumes conflicts are rare
- Uses a versioning mechanism where each record has a version number that increments on updates
- A transaction reads a record's version and checks it during update
- If the version has changed, an `OptimisticLockException` is raised
- Implemented using JPA's `@Version` annotation
- Higher throughput but requires retry logic to handle conflicts

## Project Structure

```
.
├── src/
│   ├── main/
│   │   ├── java/com/example/jpalocking/
│   │   │   ├── JpaLockingApplication.java          # Main Spring Boot application
│   │   │   ├── controller/
│   │   │   │   ├── OrderController.java             # REST endpoints
│   │   │   │   └── GlobalExceptionHandler.java      # Global exception handling
│   │   │   ├── service/
│   │   │   │   ├── OrderService.java                # Business logic with locking
│   │   │   │   ├── ProductService.java              # Product management
│   │   │   │   └── OrderStatsService.java           # Statistics tracking
│   │   │   ├── entity/
│   │   │   │   ├── Product.java                     # JPA entity with @Version
│   │   │   │   └── Order.java                       # Order records
│   │   │   ├── repository/
│   │   │   │   ├── ProductRepository.java           # Data access
│   │   │   │   └── OrderRepository.java
│   │   │   └── dto/
│   │   │       ├── OrderRequest.java
│   │   │       ├── OrderResponse.java
│   │   │       ├── ProductResponse.java
│   │   │       └── StatsResponse.java
│   │   └── resources/
│   │       └── application.properties               # Configuration
│   └── test/                                        # Unit and integration tests
├── docker-compose.yml                               # Docker Compose configuration
├── Dockerfile                                       # Spring Boot application Docker image
├── db/
│   └── init.sql                                     # Database initialization script
├── concurrent-test.sh                               # Bash script for concurrency testing
├── concurrent-test.ps1                              # PowerShell script for concurrency testing
├── .env.example                                     # Environment variables template
├── pom.xml                                          # Maven build configuration
└── README.md                                        # This file
```

## Prerequisites

- **Docker and Docker Compose**: For containerized deployment
- **Git**: For version control
- **cURL** or **PowerShell**: For running concurrent test scripts
- **Maven 3.9.0+** and **Java 17+**: For local development

## Quick Start

### Using Docker Compose (Recommended)

1. **Clone and navigate to the project:**
   ```bash
   cd JPA-Pessimistic-vs-Optimistic-Locking-in-Concurrent-Order-Processing
   ```

2. **Configure environment variables (optional):**
   ```bash
   cp .env.example .env
   # Edit .env if you want to change database credentials or port
   ```

3. **Start the entire stack:**
   ```bash
   docker-compose up --build
   ```
   The database will initialize automatically with the seeding script, and the application will be available at `http://localhost:8080`.

4. **Verify the application is running:**
   ```bash
   curl http://localhost:8080/actuator/health
   ```

### Local Development

1. **Start PostgreSQL locally** (or use Docker):
   ```bash
   docker run -d --name postgres-jpa \
     -e POSTGRES_USER=user \
     -e POSTGRES_PASSWORD=password \
     -e POSTGRES_DB=orders_db \
     -p 5432:5432 \
     postgres:15-alpine
   ```

2. **Apply the database seed script:**
   ```bash
   psql -U user -d orders_db -h localhost -f db/init.sql
   ```

3. **Build and run the application:**
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

## API Endpoints

### Create Order - Pessimistic Locking

**POST** `/api/orders/pessimistic`

Request body:
```json
{
  "productId": 1,
  "quantity": 2,
  "userId": 123
}
```

Success response (201 Created):
```json
{
  "orderId": "550e8400-e29b-41d4-a716-446655440000",
  "productId": 1,
  "quantity": 2,
  "remainingStock": 18
}
```

Out of stock response (400 Bad Request):
```json
{
  "error": "Not enough stock available"
}
```

### Create Order - Optimistic Locking

**POST** `/api/orders/optimistic`

Request body:
```json
{
  "productId": 1,
  "quantity": 2,
  "userId": 123
}
```

Success response (201 Created):
```json
{
  "orderId": "550e8400-e29b-41d4-a716-446655440000",
  "productId": 1,
  "quantity": 2,
  "remainingStock": 18
}
```

Conflict response (409 Conflict):
```json
{
  "error": "Conflict detected. Please try again."
}
```

### Get Product Details

**GET** `/api/products/{id}`

Response (200 OK):
```json
{
  "id": 1,
  "name": "Sample Product",
  "stock": 20,
  "version": 3
}
```

Response for non-existent product (404 Not Found):
```json
{
  "error": "Product not found"
}
```

### Reset System State

**POST** `/api/products/reset`

Response (200 OK):
```json
{
  "status": "success",
  "message": "System has been reset to initial state."
}
```

Resets:
- Product stock to initial value (20)
- Product version to 0
- All in-memory statistics to 0

### Get Statistics

**GET** `/api/orders/stats`

Response (200 OK):
```json
{
  "successfulOrdersPessimistic": 5,
  "successfulOrdersOptimistic": 3,
  "failedOrdersOutOfStock": 2,
  "failedOrdersConflict": 1,
  "averageLockWaitTimeMs": -1
}
```

## Concurrency Testing

### Using Bash (Linux/macOS)

```bash
# Test pessimistic locking with 10 concurrent requests
./concurrent-test.sh http://localhost:8080/api/orders/pessimistic 1 1 10

# Test optimistic locking with 15 concurrent requests
./concurrent-test.sh http://localhost:8080/api/orders/optimistic 1 1 15
```

### Using PowerShell (Windows)

```powershell
# Test pessimistic locking
.\concurrent-test.ps1 -Url "http://localhost:8080/api/orders/pessimistic" -ProductId 1 -Quantity 1 -Requests 10

# Test optimistic locking
.\concurrent-test.ps1 -Url "http://localhost:8080/api/orders/optimistic" -ProductId 1 -Quantity 1 -Requests 15
```

## Database Schema

### Products Table

| Column  | Type    | Constraints                |
|---------|---------|---------------------------|
| id      | BIGINT  | PRIMARY KEY, NOT NULL     |
| name    | VARCHAR | NOT NULL                  |
| stock   | INT     | NOT NULL, CHECK (>= 0)    |
| version | BIGINT  | NOT NULL, DEFAULT 0       |

### Orders Table

| Column            | Type      | Constraints           |
|-------------------|-----------|-----------------------|
| id                | VARCHAR   | PRIMARY KEY           |
| product_id        | BIGINT    | FOREIGN KEY           |
| quantity          | INT       | NOT NULL              |
| user_id           | BIGINT    | NOT NULL              |
| locking_strategy  | VARCHAR   | NOT NULL              |
| created_at        | TIMESTAMP | NOT NULL, DEFAULT NOW |

## Configuration

### Environment Variables

Edit `.env` file or set environment variables:

```
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/orders_db
SPRING_DATASOURCE_USERNAME=user
SPRING_DATASOURCE_PASSWORD=password
SERVER_PORT=8080
```

### Application Properties

Key configurations in `application.properties`:

- **JPA**: Hibernate dialect for PostgreSQL, SQL formatting, batch processing
- **DataSource**: Connection pooling with HikariCP (max 10 connections)
- **Transaction**: Lazy load configuration

## Key Implementation Details

### Pessimistic Locking Implementation

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Product p WHERE p.id = :id")
Optional<Product> findByIdWithPessimisticLock(Long id);
```

When a product is fetched with this method, the database locks the row, preventing concurrent access until the transaction completes.

### Optimistic Locking Implementation

```java
@Entity
public class Product {
    @Version
    private Long version;
    // ...
}
```

The `@Version` annotation tells JPA to manage version numbers automatically. When the product is updated, JPA checks that the version hasn't changed by another transaction. If it has, an `OptimisticLockingFailureException` is thrown.

### Transaction Management

Both approaches use `@Transactional` annotation with Spring's transaction management. The transaction isolation level is set to `READ_COMMITTED`, which is suitable when using explicit JPA locks.

### Exception Handling

- `InsufficientStockException`: Thrown when stock is insufficient (HTTP 400)
- `OptimisticLockConflictException`: Thrown when version conflict occurs (HTTP 409)
- Global exception handler catches and translates exceptions to appropriate HTTP responses

### Statistics Tracking

In-memory statistics are tracked using thread-safe `AtomicLong` counters:
- Successful orders (pessimistic)
- Successful orders (optimistic)
- Failed orders (out of stock)
- Failed orders (conflicts)

## Testing

### Manual Testing Scenarios

1. **Verify initial state:**
   ```bash
   curl http://localhost:8080/api/products/1
   ```

2. **Create a pessimistic order:**
   ```bash
   curl -X POST http://localhost:8080/api/orders/pessimistic \
     -H "Content-Type: application/json" \
     -d '{"productId": 1, "quantity": 5, "userId": 1}'
   ```

3. **Test out-of-stock condition:**
   ```bash
   # Reset first
   curl -X POST http://localhost:8080/api/products/reset
   
   # Try to order more than available
   curl -X POST http://localhost:8080/api/orders/pessimistic \
     -H "Content-Type: application/json" \
     -d '{"productId": 1, "quantity": 25, "userId": 1}'
   ```

4. **View statistics:**
   ```bash
   curl http://localhost:8080/api/orders/stats
   ```

5. **Reset system:**
   ```bash
   curl -X POST http://localhost:8080/api/products/reset
   ```

### Concurrent Load Testing

Run concurrent tests to observe locking behavior differences:

```bash
# Pessimistic - Will block waiting for locks (slower but no conflicts)
./concurrent-test.sh http://localhost:8080/api/orders/pessimistic 1 1 30

# Reset and test optimistic
curl -X POST http://localhost:8080/api/products/reset

# Optimistic - May have conflicts but faster throughput
./concurrent-test.sh http://localhost:8080/api/orders/optimistic 1 1 30
```

## Monitoring

### Health Check

The application exposes a health endpoint:

```bash
curl http://localhost:8080/actuator/health
```

#### Docker Logs

View application logs:

```bash
docker-compose logs -f app
docker-compose logs -f db
```

## Design Decisions

1. **PostgreSQL**: Chosen for strong ACID compliance and good concurrency control support
2. **Maven**: Standard Java build tool with clear dependency management
3. **UUID for Order IDs**: Ensures globally unique order identifiers without database coordination
4. **Pessimistic WRITE Lock**: Full exclusivity - prevents both reads and writes
5. **Optimistic Locking with Retry**: Implements exponential backoff (10ms * attempt) to handle conflicts
6. **Stateless Statistics**: In-memory counters are sufficient for this demonstration

## Performance Considerations

### Pessimistic Locking
- **Advantages**: Guaranteed consistency, no conflicts, predictable behavior under high contention
- **Disadvantages**: Lock waits reduce throughput, higher latency, potential for deadlocks
- **Best for**: High-contention scenarios, critical data integrity needs

### Optimistic Locking
- **Advantages**: Higher throughput, no lock waits, better scalability
- **Disadvantages**: Conflict handling requires retry logic, unpredictable at high contention
- **Best for**: Low-contention scenarios, high-throughput requirements

## Troubleshooting

### Database Connection Issues

Check connectivity:

```bash
docker-compose logs db
```

Ensure PostgreSQL is healthy:

```bash
docker-compose ps
```

### Application Won't Start

Check logs for missing dependencies:

```bash
docker-compose logs app
```

Verify environment variables are set correctly in `.env`.

### Concurrency Tests Not Showing Conflicts

Conflicts are stochastic. To increase likelihood:
- Increase the number of concurrent requests
- Reduce the initial stock (fewer successful orders allowed)
- Ensure transactional method is kept short

## License

This project is provided as an educational example.

## References

- [JPA @Lock Documentation](https://jakarta.ee/specifications/persistence/)
- [Spring Data JPA](https://spring.io/projects/spring-data-jpa)
- [PostgreSQL Locking](https://www.postgresql.org/docs/current/explicit-locking.html)
- [Database Concurrency Control](https://en.wikipedia.org/wiki/Concurrency_control)