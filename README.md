# Patient Management — Microservices (Spring Boot)

A microservices system built to practice production-style patterns: an API gateway with
JWT authentication, gRPC service-to-service calls, Kafka event streaming, PostgreSQL
persistence, Docker images, and AWS CDK infrastructure (validated on LocalStack).

## Architecture

                    Client
                      |
         :4004  [ api-gateway ]  (Spring Cloud Gateway, reactive/WebFlux)
             /auth/**          -> auth-service            (StripPrefix=1)
             /api/v1/patients  -> patient-service         (JwtValidation filter -> auth /validate)
             /api-docs/auth     -> auth-service /v3/api-docs
             /api-docs/patients -> patient-service /v3/api-docs
                      |
+------------------+-------------------------------+
|                  |                               |
:4005 auth-service   :4000 patient-service        :4001/:9001 billing-service
(PostgreSQL          (PostgreSQL                    (gRPC server)
auth-service-db)     patient-service-db)
|        \
gRPC  |         \  Kafka topic "patient" (protobuf bytes)
v          v
billing :9001     :4002 analytics-service (Kafka consumer)

## Services

| Service | Port(s) | Stack | Responsibility |
|---|---|---|---|
| api-gateway | 4004 | Spring Cloud Gateway (WebFlux) | Routing, JWT validation filter |
| auth-service | 4005 | Spring MVC, Security, JPA, JJWT | Login, token issue/validation, users |
| patient-service | 4000 | Spring MVC, JPA, gRPC client, Kafka producer | Patient CRUD, billing call, event publish |
| billing-service | 4001 / 9001 | Spring MVC + gRPC server | Billing account creation (gRPC) |
| analytics-service | 4002 | Spring Kafka | Consumes patient events |

## Tech stack

- Java 21, Spring Boot 4.x, Spring Cloud Gateway
- PostgreSQL, Spring Data JPA, Hibernate
- gRPC (grpc-java) + Protobuf
- Apache Kafka (KRaft mode)
- Docker (multi-stage builds), AWS CDK (Java) + LocalStack
- REST Assured + JUnit 5 integration tests

## Getting started

### Prerequisites
- JDK 21 (infrastructure/integration-tests use JDK 25), Docker, Maven (or the bundled mvnw)

### Running
Containers run on a shared Docker network named `internal`, built from each service's Dockerfile.
Start order: databases -> kafka -> billing-service, auth-service, analytics-service -> patient-service -> api-gateway.

### Environment variables (never committed — inject at runtime)

| Service | Variable | Example / purpose |
|---|---|---|
| auth-service | JWT_SECRET | Base64 signing secret for JWTs |
| auth-service | SPRING_DATASOURCE_URL | jdbc:postgresql://auth-service-db:5432/db |
| auth-service | SPRING_DATASOURCE_USERNAME / _PASSWORD | admin_user / password |
| auth-service | SPRING_JPA_HIBERNATE_DDL_AUTO | update |
| auth-service | SPRING_SQL_INIT_MODE | always |
| patient-service | SPRING_DATASOURCE_URL | jdbc:postgresql://patient-service-db:5432/db |
| patient-service | SPRING_DATASOURCE_USERNAME / _PASSWORD | admin_user / password |
| patient-service | SPRING_KAFKA_BOOTSTRAP_SERVERS | kafka:9092 |
| patient-service | BILLING_SERVICE_ADDRESS | billing-service |
| patient-service | BILLING_SERVICE_GRPC_PORT | 9001 |
| analytics-service | SPRING_KAFKA_BOOTSTRAP_SERVERS | kafka:9092 |
| api-gateway | AUTH_SERVICE_URL | http://auth-service:4005 |

Default local credentials: testuser@test.com / password123.

## Testing
Integration tests run against the gateway and expect the full stack up:
mvn -pl integration-tests test

## Infra (LocalStack)
infrastructure/ contains an AWS CDK app (LocalStack.java) synthesizing VPC, RDS, MSK,
ECS/Fargate, and an ALB. Deploy locally with ./localstack-deploy.sh.

## Security notes
- Secrets (DB passwords, JWT_SECRET) are injected via environment variables and never committed.
- Local/dev-oriented; hardening (secrets manager, token refresh, service-edge validation,
  circuit breakers, event idempotency) is on the roadmap.