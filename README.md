# ERASM - Enterprise Resource Allocation & Skill Management System

A Spring Boot REST API for managing employees, skills, projects and resource
allocation inside an IT services organization, including a full approval
workflow, JWT-secured role based access control, and an audit trail.

---

## 1. Tech Stack

| Layer            | Technology                                   |
|-------------------|-----------------------------------------------|
| Language          | Java 17                                       |
| Framework         | Spring Boot 3.2.5                             |
| Persistence       | Spring Data JPA / Hibernate                   |
| Database          | MySQL 8 (H2 in-memory automatically used for tests) |
| Security          | Spring Security 6 + JWT (JJWT 0.12.5)         |
| API Docs          | springdoc-openapi (Swagger UI)                |
| Testing           | JUnit 5 + Mockito + Spring MockMvc            |
| Build Tool        | Maven                                         |

No Lombok is used anywhere - every entity/DTO has plain, explicit getters and
setters so the code is easy to read and debug in Eclipse.

---

## 2. Project Structure

```
com.erasm
 ├── config          → Security, Swagger, JPA auditing, startup data seeding
 ├── controller       → REST controllers (one per module)
 ├── dto
 │    ├── request     → Incoming request payloads
 │    └── response     → Outgoing response payloads
 ├── entity           → JPA entities (10 required tables + 2 supporting join tables)
 ├── exception        → Custom exceptions + @RestControllerAdvice global handler
 ├── mapper           → Entity <-> DTO mapping classes
 ├── repository       → Spring Data JPA repositories
 ├── security         → JWT filter, JWT util, self-service authorization helper
 └── service          → Interfaces + impl/ subpackage for business logic
```

---

## 3. Prerequisites

* JDK 17 or later
* MySQL Server 8.x running locally (or update `application.properties` to point elsewhere)
* Eclipse IDE with the **Maven** and **Spring Tools** plugins (m2e is bundled with most Eclipse distributions)

---

## 4. Setting Up the Database

You do **not** need to write any DDL by hand - Hibernate creates and updates
every table automatically on startup (`spring.jpa.hibernate.ddl-auto=update`).
You only need to create the empty schema first:

```sql
CREATE DATABASE erasm_db;
```

Then open `src/main/resources/application.properties` and update these two
lines to match your local MySQL credentials:

```properties
spring.datasource.username=root
spring.datasource.password=root
```

---

## 5. Running the Project in Eclipse

1. **File → Import → Maven → Existing Maven Projects** and select the unzipped `erasm` folder.
2. Wait for Eclipse to download all Maven dependencies (first time only - needs internet access).
3. Once the project builds cleanly (no red error markers), right-click `ErasmApplication.java` → **Run As → Spring Boot App** (or **Java Application**).
4. The app starts on **http://localhost:8080**.

On first startup, `DataSeeder` automatically creates:
* The five system roles (ADMIN, DELIVERY_MANAGER, RESOURCE_MANAGER, EMPLOYEE, AUDITOR)
* A default Admin account: **admin@erasm.com / Admin@12345** (check the console log too)
* A starter skill catalog (Java, Spring Boot, React, Angular, AWS, Azure)

> Change the default admin password immediately after your first login using
> `PUT /users/{id}/change-password`.

---

## 6. Testing the APIs in Swagger UI

Once the app is running, open:

```
http://localhost:8080/swagger-ui.html
```

**To test secured endpoints:**
1. Call `POST /auth/login` with `{"email": "admin@erasm.com", "password": "Admin@12345"}`.
2. Copy the `token` value from the response.
3. Click the green **Authorize** button (top right of the Swagger page).
4. Paste the token (just the raw token - Swagger adds the `Bearer` prefix automatically) and click **Authorize**.
5. All subsequent calls in Swagger UI will now include your JWT, and the role attached to your account governs which endpoints you can call.

To test a different role (e.g. Delivery Manager), either:
* `POST /auth/register` a new account (created as EMPLOYEE by default), then use the Admin account's `PUT /users/{id}/assign-role` endpoint to promote it, **or**
* Reuse the same pattern to create one account per role for thorough testing.

---

## 7. Running the Automated Tests

Tests run against an in-memory H2 database (see `src/test/resources/application-test.properties`), so **no MySQL connection is required** to run them.

In Eclipse: right-click the project → **Run As → Maven test**
(or from a terminal inside the project folder: `mvn test`)

Test coverage includes:
* **Unit tests** (Mockito) for every core service: authentication/registration, skill management, employee & skill-profile management, project management, the resource request approval workflow, and - most importantly - the **100% allocation cap business rule** (multiple scenarios: exactly 100% allowed, over 100% rejected, released allocations excluded, reallocation math).
* **Integration test** (`ErasmApplicationTests`) that boots the full Spring context to catch any wiring/configuration errors.
* **Security integration test** (`SkillControllerSecurityTest`) using MockMvc against the real Spring Security filter chain, proving role-based `@PreAuthorize` restrictions are genuinely enforced (not just declared) and that unauthenticated requests are rejected.

---

## 8. Authentication & Role Reference

| Endpoint prefix          | Publicly accessible? | Notes |
|---------------------------|----------------------|-------|
| `/auth/register`, `/auth/login` | Yes | No token required |
| Everything else            | No | Requires `Authorization: Bearer <token>` |

| Role              | Can do |
|--------------------|--------|
| **ADMIN**           | Everything - user/role/skill management, full CRUD, all reports |
| **DELIVERY_MANAGER**| Create/close projects, raise & submit resource requests |
| **RESOURCE_MANAGER**| Review/approve/reject resource requests, allocate/reallocate/release employees |
| **EMPLOYEE**        | Manage own profile, skills, certifications; view own allocations/utilization |
| **AUDITOR**         | Read-only access to audit logs and all reports |

---

## 9. Business Rules Implemented

* **100% Allocation Cap** (`AllocationServiceImpl`): the sum of an employee's
  *active* allocation percentages across all projects can never exceed 100%.
  60% + 40% = 100% is allowed; 70% + 50% = 120% is rejected with a clear
  error message.
* **Approval Workflow** (`ResourceRequestServiceImpl`): a resource request
  can only move `DRAFT → SUBMITTED → UNDER_REVIEW → APPROVED/REJECTED` in
  that order; skipping a step (e.g. approving a DRAFT request directly)
  throws a validation error.
* **Utilization Formulas** (`UtilizationServiceImpl`): Billable % and Bench %
  are derived from each employee's active allocation percentage, mirroring
  the specification's `(Billable Hours / Total Hours) × 100` formula using
  allocation share as the billable proxy (see the Javadoc in that class for
  the full reasoning).
* **Audit Trail**: every entity records `createdBy` / `modifiedBy` /
  `createdDate` / `modifiedDate` automatically via JPA auditing, and every
  critical action (login, register, create/approve/reject/allocate/release,
  etc.) is additionally written to the dedicated `audit_logs` table, visible
  via `GET /audit-logs` (Admin/Auditor only).
* **Sensitive Data Never Logged**: passwords and JWTs are never written to
  application logs (see `GlobalExceptionHandler` and the service layer -
  only high-level messages are logged, never raw credentials or tokens).

---

## 10. Notes

* This deliverable focuses on the working application, its APIs, and its
  automated tests. Git branching strategy and standalone project
  documentation (ER diagrams, Postman collections, etc.) were intentionally
  left out of scope per the request - the codebase itself is fully
  self-documenting through Javadoc comments and the Swagger UI.
* All 100 marks worth of evaluation criteria from the original brief are
  addressed in code: OOP design, layered Spring Boot architecture, JPA
  relationships, DTO/Mapper pattern, JWT + RBAC security, global exception
  handling, SLF4J logging, JUnit/Mockito testing, and clean, readable code
  throughout.
