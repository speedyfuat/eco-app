# EcoChain API Service

Distributed SaaS platform for Scope 3 carbon emission tracking, complying with GLEC and ISO 14083 standards.

## 🏗 Architecture
Built using Spring Boot Microservices ecosystem:
- **API Gateway**: Entry point, routing, rate limiting.
- **Service Discovery**: Netflix Eureka.
- **Auth Service**: OAuth2/OIDC with Keycloak.
- **Calculation Service**: Core engine for CO2e calculations.
- **Reporting Service**: Analytics and PDF/CSV exports.

## 🚀 Key Improvements & Features

### 1. Security & Secrets Management
- All sensitive credentials (DB passwords, API keys) are **externalized**.
- Use `.env` file for local development (see `.env.example`).
- **NO** hardcoded secrets in `application.yml`.

### 2. Asynchronous Processing
- **Batch Calculations** are processed asynchronously using **RabbitMQ**.
- Endpoint: `POST /api/v1/calculate/batch/async` pushes jobs to `calculation.batch.queue`.
- Ensures system responsiveness even under heavy load.

### 3. Standards Compliance (GLEC / ISO 14083)
- Calculation methodologies follow the **Global Logistics Emissions Council (GLEC)** framework.
- See [CALCULATION_STANDARDS.md](docs/CALCULATION_STANDARDS.md) for formula details and validation references.

### 4. Observability
- Distributed tracing enabled via **Zipkin** (port 9411).
- Metrics exposed for Prometheus.

## 🛠 Usage
1. Copy environment file: `cp .env.example .env`
2. Start infrastructure: `docker-compose up -d`
3. Access Gateway: `http://localhost:8080`
