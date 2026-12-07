# BloodLink

Urgent blood-needs network: microservices platform (ING-A2-GL, TP Développement Avancé 2026-2027).

## Versions (identical in every module)
- Spring Boot 4.0.9 (parent of every pom)
- Spring Cloud 2025.1.5 (property `spring-cloud.version`, imported as BOM)
- Spring Cloud Contract 5.0.3 (explicit version on dependency and plugin)
- JJWT 0.13.0
- Java 17 in the pom, run with JDK 21

Maven group id: `tn.tp.dev`. Git: branches `member-a`, `member-b`, merge into `main` on merge day.

## Running (Member B modules)
1. `docker compose up -d` (Kafka 9092, RabbitMQ 5672 / UI 15672, Mailpit SMTP 1025 / UI 8025)
2. `mvn -DskipTests install` at the repo root (root pom lists the modules; created for real on merge day)
3. Start: discovery-server (8761), auth-service (8081), donor-service (8082), notification-service (8085)

| Email | Password | Role / status | Id |
|---|---|---|---|
| admin@bloodlink.tn | admin123 | ADMIN | 1 |
| chu.tunis@bloodlink.tn | hospital123 | HOSPITAL / ACTIVE | 2 |
| clinique.sfax@bloodlink.tn | hospital123 | HOSPITAL / PENDING | 3 |
| donor1@bloodlink.tn (Sami) | donor123 | DONOR | 4 |
| donor2@bloodlink.tn (Ines) | donor123 | DONOR | 5 |
| donor3@bloodlink.tn (Karim) | donor123 | DONOR | 6 |

Postman collection: `postman/BloodLink.postman_collection.json`. Tests: `mvn test` (the contract tests generate the stubs jar on `mvn install` of donor-service).
