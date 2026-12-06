# vms-backend

Spring Boot REST API for the Vehicle Management System (VMS). Frontend: [vms-frontend](https://github.com/SabrinaSultana222/vms-frontend).

## Tech stack
- Java 21, Spring Boot, Spring Data JPA, Spring Security
- PostgreSQL
- JWT authentication (BCrypt-hashed admin password)
- JUnit 5, Mockito, MockMvc

## Features
- JWT login (`POST /api/auth/login`); all other endpoints require a Bearer token
- Vehicle CRUD with unique Vehicle Number (409 on duplicate) and validation
- Vehicle status: ACTIVE, INACTIVE, MAINTENANCE
- Server-side search, filtering, sorting and pagination
- Driver management and driver-vehicle assignment
- Maintenance records and history per vehicle
- Vehicle document upload (PDF/JPG/PNG, max 5 MB) with expiry status (EXPIRED, EXPIRING_SOON, VALID)
- Dashboard summary endpoint (`GET /api/dashboard/summary`)

## Run locally
1. Install JDK 21 and PostgreSQL, and create a database named `vms_db`.
2. Create `src/main/resources/application-local.properties` (it is git-ignored):
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/vms_db
   spring.datasource.username=YOUR_DB_USER
   spring.datasource.password=YOUR_DB_PASSWORD
   spring.jpa.hibernate.ddl-auto=update
   vms.auth.username=admin@vms.com
   vms.auth.password=BCRYPT_HASH_OF_YOUR_PASSWORD
   vms.jwt.secret=A_LONG_RANDOM_STRING_OF_32_OR_MORE_CHARACTERS
   ```
3. Start the app: `./mvnw spring-boot:run` (Windows: `.\mvnw spring-boot:run`)
4. Health check: http://localhost:8080/api/health

## Deployment (Docker / Render)
Build and run with the root `Dockerfile`. Configure the following environment variables in your deployment environment:
- `PORT`
- `CORS_ALLOWED_ORIGINS`
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `VMS_AUTH_USERNAME`
- `VMS_AUTH_PASSWORD`
- `VMS_JWT_SECRET`
- `SPRING_PROFILES_ACTIVE` (optional)

## Tests
`./mvnw test`

## API documentation
See [API.md](API.md) for endpoints, request bodies and error responses.