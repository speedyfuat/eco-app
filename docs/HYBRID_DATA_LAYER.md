# EcoChain Hybrid Data Layer Implementation

## Architecture Overview

EcoChain implements a **Polyglot Persistence** architecture to handle different data requirements:

```
┌─────────────────────────────────────────────────────────────┐
│                    EcoChain Data Layer                      │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  ┌──────────────────────┐    ┌──────────────────────┐     │
│  │   PostgreSQL        │    │   MongoDB            │     │
│  │   (Relational)       │    │   (Document Store)   │     │
│  │                      │    │                      │     │
│  │  • User              │    │  • EmissionFactor    │     │
│  │  • Organization      │    │  • EmissionFactor    │     │
│  │  • Project           │    │    Updates           │     │
│  │  • AuditLog          │    │                      │     │
│  │                      │    │                      │     │
│  │  ACID Compliance     │    │  Schema Flexibility  │     │
│  │  Foreign Keys        │    │  Dynamic Fields      │     │
│  │  Strict Consistency  │    │  Fast Reads          │     │
│  └──────────────────────┘    └──────────────────────┘     │
│           │                             │                  │
│           └──────────────┬──────────────┘                  │
│                          │                                 │
│                  ┌───────▼───────┐                         │
│                  │     Redis     │                         │
│                  │    (Cache)    │                         │
│                  └───────────────┘                         │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

---

## Database Technologies

### PostgreSQL (Relational)
- **Purpose:** ACID-compliant transactional data
- **Entities:**
  - `users` - User accounts with role-based access
  - `organizations` - Company/Organization data
  - `projects` - Carbon tracking projects
  - `audit_logs` - Comprehensive audit trail
- **Key Features:**
  - Foreign key relationships
  - Complex indexing strategy
  - Full-text search capabilities
  - JSONB support for flexible metadata

### MongoDB (Document Store)
- **Purpose:** Flexible schema for emission factors
- **Collections:**
  - `emission_factors` - Normalized emission factors from various sources
  - `emission_factor_updates` - Change history and versioning
- **Key Features:**
  - Dynamic schema for varying emission factor attributes
  - Support for nested documents (uncertainty ranges, metadata)
  - Flexible querying on array fields (countries, GHG components)
  - Automatic indexing on frequently queried fields

### Redis (Cache)
- **Purpose:** High-speed read access for frequently accessed data
- **Cache Strategy:**
  - 24-hour TTL for emission factors
  - Key-based cache eviction
  - Selective cache clearing per category/source
- **Benefits:**
  - Reduced database load
  - Sub-millisecond query response
  - Improved application performance

---

## Data Models

### PostgreSQL Schema

#### User Entity
```java
@Entity
@Table(name = "users")
public class User {
    @Id
    private Long id;
    
    @Column(unique = true)
    private String email;
    
    @Column(unique = true)
    private String username;
    
    private String firstName;
    private String lastName;
    
    @Enumerated(EnumType.STRING)
    private UserRole role;  // SUPER_ADMIN, ORG_ADMIN, PROJECT_MANAGER, ANALYST, VIEWER
    
    @Enumerated(EnumType.STRING)
    private UserStatus status;  // ACTIVE, INACTIVE, SUSPENDED, PENDING_VERIFICATION, DELETED
    
    @ManyToOne
    private Organization organization;
    
    @ElementCollection
    private Set<String> permissions;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### Organization Entity
```java
@Entity
@Table(name = "organizations")
public class Organization {
    @Id
    private Long id;
    
    @Column(unique = true)
    private String name;
    
    @Column(unique = true)
    private String slug;
    
    private String description;
    private String industrySector;
    
    @Embedded
    private Address address;
    
    @OneToMany(mappedBy = "organization")
    private Set<Project> projects;
    
    @OneToMany(mappedBy = "organization")
    private Set<User> users;
    
    @Enumerated(EnumType.STRING)
    private SubscriptionPlan subscriptionPlan;  // FREE, STARTER, PROFESSIONAL, ENTERPRISE, CUSTOM
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### Project Entity
```java
@Entity
@Table(name = "projects")
public class Project {
    @Id
    private Long id;
    
    @ManyToOne
    private Organization organization;
    
    private String name;
    @Column(unique = true)
    private String slug;
    
    private Integer reportingYear;
    private Integer baselineYear;
    
    @Enumerated(EnumType.STRING)
    private ProjectStatus status;  // DRAFT, ACTIVE, ON_HOLD, COMPLETED, ARCHIVED, DELETED
    
    private String baseCurrency;
    private Double targetReductionPercentage;
    
    @OneToMany(mappedBy = "project")
    private Set<AuditLog> auditLogs;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### AuditLog Entity
```java
@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id
    private Long id;
    
    @ManyToOne
    private Project project;
    
    @ManyToOne
    private User user;
    
    @ManyToOne
    private Organization organization;
    
    private String action;  // CREATE, UPDATE, DELETE, LOGIN, etc.
    private String entityType;
    private String entityId;
    
    @Column(columnDefinition = "TEXT")
    private String changes;
    
    @Column(columnDefinition = "JSONB")
    private String additionalInfo;
    
    private LocalDateTime timestamp;
}
```

### MongoDB Schema

#### EmissionFactor Document
```java
@Document(collection = "emission_factors")
public class EmissionFactor {
    @Id
    private String id;
    
    private String factorName;
    private String categoryCode;
    private String categoryName;
    private String subCategory;
    
    @Indexed
    private DataSource dataSource;  // EPA, ADEME, DEFRA, IPCC, CUSTOM, OPEN_EMISSION_FACTORS
    
    private String sourceId;
    private String sourceUrl;
    
    @Indexed
    private Double factorValue;
    
    private String unitNumerator;  // kg_CO2e
    private String unitDenominator;  // km, kWh, USD
    private String displayUnit;
    
    private Uncertainty uncertainty;  // Nested document
    private Map<String, Object> metadata;  // Dynamic fields
    
    private LocalDate validFrom;
    private LocalDate validTo;
    private String region;
    private List<String> countries;
    
    private String methodology;
    private String ghgType;
    private List<String> ghgComponents;
    
    @DBRef(lazy = true)
    private List<EmissionFactorUpdate> updateHistory;
    
    private Boolean isActive;
    private Boolean isDeprecated;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### EmissionFactorUpdate Document
```java
@Document(collection = "emission_factor_updates")
public class EmissionFactorUpdate {
    @Id
    private String id;
    
    private String emissionFactorId;
    private UpdateType updateType;
    
    private Double oldValue;
    private Double newValue;
    
    private String fieldName;
    private String updatedBy;
    private LocalDateTime timestamp;
    
    private Map<String, Object> previousState;
    private Map<String, Object> newState;
}
```

---

## ETL Pipeline

### Data Sources

1. **US EPA** - Annual emission factor inventory
2. **ADEME (France)** - Base Carbone database
3. **DEFRA (UK)** - UK emission factors
4. **IPCC** - Global guidelines

### Normalization Rules

All emission factors are normalized to a standard structure:

```json
{
  "factorValue": 0.052,
  "unitNumerator": "kg_CO2e",
  "unitDenominator": "kWh",
  "dataSource": "ADEME",
  "categoryCode": "ELECTRICITY_GRID",
  "validFrom": "2023-01-01",
  "validTo": "2023-12-31"
}
```

### ETL Process

1. **Extract**: Read CSV/JSON files from data sources
2. **Transform**: 
   - Normalize units (kWh, km, kg, USD, etc.)
   - Generate category codes
   - Parse factor values
   - Extract metadata
3. **Validate**: 
   - Factor value range (0.0 - 1,000,000.0)
   - Required fields check
   - Duplicate detection
4. **Load**: Insert/update MongoDB collection

### Scheduling

- **Frequency**: Daily at 2:00 AM
- **Batch Size**: 1000 records per chunk
- **Error Handling**: Skip malformed rows (max 100 per job)

---

## Caching Strategy

### Redis Configuration

```yaml
spring:
  redis:
    host: localhost
    port: 6379
  cache:
    type: redis
    redis:
      time-to-live: 86400000  # 24 hours
      key-prefix: "emission-factor:"
```

### Cache Keys

- `emission-factor:{id}` - Single factor
- `emission-factor:category:{code}` - Category-based
- `emission-factor:valid_date:{date}` - Date-based
- `emission-factor:source:{dataSource}` - Source-based

### Cache Eviction

- TTL-based (24 hours)
- Manual eviction on ETL completion
- Selective clearing by category/source

---

## Configuration Files

### application.yml (User Service - PostgreSQL)

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ecochain_users
    username: ecochain
    password: ecochain123
    driver-class-name: org.postgresql.Driver
  
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
  
  liquibase:
    enabled: true
    change-log: classpath:db/changelog/db.changelog-master.sql
```

### application.yml (Emission Factor Service - MongoDB)

```yaml
spring:
  data:
    mongodb:
      uri: mongodb://localhost:27017/ecochain_emission_factors
      database: ecochain_emission_factors
      auto-index-creation: true
  
  redis:
    host: localhost
    port: 6379
  
  cache:
    type: redis
    redis:
      time-to-live: 86400000
```

### docker-compose.yml

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    environment:
      - POSTGRES_DB=ecochain
      - POSTGRES_USER=ecochain
      - POSTGRES_PASSWORD=ecochain123
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./init-scripts:/docker-entrypoint-initdb.d
    networks:
      - ecochain-network

  mongodb:
    image: mongo:7.0
    environment:
      - MONGO_INITDB_ROOT_USERNAME=ecochain
      - MONGO_INITDB_ROOT_PASSWORD=ecochain123
      - MONGO_INITDB_DATABASE=ecochain_emission_factors
    ports:
      - "27017:27017"
    volumes:
      - mongodb_data:/data/db
    networks:
      - ecochain-network

  redis:
    image: redis:7.2-alpine
    ports:
      - "6379:6379"
    volumes:
      - redis_data:/data
    networks:
      - ecochain-network

volumes:
  postgres_data:
  mongodb_data:
  redis_data:

networks:
  ecochain-network:
    driver: bridge
```

---

## Repository Layer

### PostgreSQL Repositories

```java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    List<User> findByOrganizationId(Long organizationId);
    Page<User> searchUsers(String keyword, Pageable pageable);
}

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Optional<Organization> findBySlug(String slug);
    Page<Organization> searchOrganizations(String keyword, Pageable pageable);
}

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByOrganizationId(Long organizationId);
    Optional<Project> findByOrganizationIdAndSlug(Long organizationId, String slug);
}

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByUserIdOrderByTimestampDesc(Long userId);
    List<AuditLog> findByProjectIdOrderByTimestampDesc(Long projectId);
}
```

### MongoDB Repositories

```java
@Repository
public interface EmissionFactorRepository extends MongoRepository<EmissionFactor, String> {
    Optional<EmissionFactor> findBySourceId(String sourceId);
    List<EmissionFactor> findByCategoryCode(String categoryCode);
    List<EmissionFactor> findByCategoryCodeAndDate(String categoryCode, LocalDate date);
    Page<EmissionFactor> fullTextSearch(String keyword, Pageable pageable);
    List<EmissionFactor> findValidFactorsOnDate(LocalDate date);
}
```

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+
- Docker & Docker Compose
- PostgreSQL 15+
- MongoDB 7.0+
- Redis 7.2+

### Setup Steps

1. **Clone Repository**
   ```bash
   git clone <repository-url>
   cd eco-app
   ```

2. **Start Infrastructure**
   ```bash
   docker-compose up -d postgres mongodb redis
   ```

3. **Run Database Migrations**
   ```bash
   cd user-service
   mvn spring-boot:run -Dspring-boot.run.profiles=dev
   ```

4. **Start Services**
   ```bash
   # Terminal 1: User Service
   cd user-service
   mvn spring-boot:run

   # Terminal 2: Emission Factor Service
   cd emission-factor-service
   mvn spring-boot:run
   ```

5. **Run ETL Job**
   ```bash
   curl -X POST http://localhost:8084/api/emission-factors/admin/etl/trigger
   ```

---

## API Endpoints

### User Service

```
POST   /api/users/register
GET    /api/users/{id}
GET    /api/users/organization/{organizationId}
PUT    /api/users/{id}
DELETE /api/users/{id}

POST   /api/organizations
GET    /api/organizations/{id}
GET    /api/organizations/slug/{slug}
PUT    /api/organizations/{id}

POST   /api/projects
GET    /api/projects/{id}
GET    /api/projects/organization/{organizationId}
PUT    /api/projects/{id}

GET    /api/audit-logs/user/{userId}
GET    /api/audit-logs/project/{projectId}
```

### Emission Factor Service

```
GET    /api/emission-factors/{id}
GET    /api/emission-factors/source/{sourceId}
GET    /api/emission-factors/category/{categoryCode}
GET    /api/emission-factors/search?keyword={keyword}
GET    /api/emission-factors/valid/{date}
POST   /api/emission-factors
PUT    /api/emission-factors/{id}

POST   /api/emission-factors/admin/etl/trigger
GET    /api/emission-factors/admin/etl/status
```

---

## Performance Optimization

### PostgreSQL

- **Indexes**: Compound indexes on foreign keys and frequently queried columns
- **Query Optimization**: Use `@EntityGraph` for eager loading optimization
- **Connection Pooling**: HikariCP with optimized settings
- **Batch Operations**: Enable JDBC batching for bulk inserts

### MongoDB

- **Indexes**: 
  - Compound index on `(dataSource, categoryCode)`
  - Compound index on `(categoryCode, subCategory)`
  - Index on `validFrom`, `validTo`, `isActive`
- **Query Optimization**: Use projection to limit returned fields
- **Read Preference**: Use secondary read replicas for read-heavy workloads

### Redis

- **TTL Strategy**: 24-hour TTL for emission factors
- **Cache Warming**: Pre-load frequently accessed factors
- **Sharding**: Consider Redis Cluster for large-scale deployments

---

## Monitoring & Observability

### Metrics

- Database connection pool usage
- Query execution times
- Cache hit/miss ratio
- ETL job performance
- Memory and CPU usage

### Logging

- Structured JSON logging
- Log levels: DEBUG, INFO, WARN, ERROR
- Request/response logging for API endpoints
- ETL job execution logs

### Health Checks

```bash
# User Service Health
curl http://localhost:8082/actuator/health

# Emission Factor Service Health
curl http://localhost:8084/actuator/health

# Database Health
curl http://localhost:8082/actuator/health/db

# Redis Health
curl http://localhost:8084/actuator/health/redis
```

---

## Security

### Authentication

- JWT tokens for service-to-service communication
- Keycloak integration for user authentication
- Role-based access control (RBAC)

### Authorization

- `@PreAuthorize` annotations on service methods
- Permission-based access control
- Organization-level data isolation

### Data Protection

- Encrypted connections (SSL/TLS)
- Password encryption (bcrypt)
- Sensitive data masking in logs
- Audit trail for all operations

---

## Troubleshooting

### Common Issues

**Issue**: MongoDB connection timeout
```
Solution: Check MongoDB is running on port 27017
docker ps | grep mongo
```

**Issue**: PostgreSQL connection refused
```
Solution: Verify PostgreSQL is running and credentials are correct
docker logs postgres
```

**Issue**: Redis cache not working
```
Solution: Check Redis is running and accessible
docker exec -it redis redis-cli ping
```

**Issue**: ETL job failing
```
Solution: Check ETL logs and validate input file format
tail -f logs/emission-factor-service.log
```

---

## Future Enhancements

1. **GraphQL API**: Alternative to REST for flexible queries
2. **Event Sourcing**: Capture all domain events
3. **CQRS**: Separate read/write models for performance
4. **Multi-tenancy**: Enhanced organization isolation
5. **Data Federation**: Query across PostgreSQL and MongoDB
6. **Real-time Updates**: WebSockets for live data updates
7. **Machine Learning**: Predictive emission factor recommendations
8. **Data Lineage**: Track data transformations

---

## Documentation

- [ETL Strategy](docs/ETL_STRATEGY.md)
- [API Documentation](docs/API.md)
- [Database Schema](docs/DATABASE_SCHEMA.md)
- [Deployment Guide](docs/DEPLOYMENT.md)

---

## Support

For issues or questions, please contact:
- **Database Team**: db-team@ecochain.com
- **DevOps Team**: devops@ecochain.com
- **GitHub Issues**: https://github.com/ecochain/ecochain/issues

---

**Version**: 1.0.0  
**Last Updated**: January 9, 2026  
**Maintained By**: EcoChain Data Engineering Team