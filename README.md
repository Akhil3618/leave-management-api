# Leave Management API

A REST API where employees apply for leave and managers approve, reject or cancel requests. Approved leave is deducted from the employee's leave balance.

Built with Java 21, Spring Boot 4, Spring Data JPA, Bean Validation, H2 and springdoc OpenAPI. Tested with JUnit, Mockito and MockMvc.

## Features

- CRUD for employees, with paging, sorting and a department filter
- Apply for leave, then approve, reject or cancel it
- Business rules enforced in the service and entity layer
  - a request cannot be longer than the employee's remaining balance
  - a request cannot overlap another pending or approved request of the same employee
  - only pending requests can be approved, rejected or cancelled
  - the balance is checked again at approval time and reduced when the request is approved
  - an employee with leave history cannot be deleted
- Input validation with Jakarta Bean Validation (`@NotBlank`, `@Email`, `@FutureOrPresent`, a custom `@AssertTrue` date range check)
- One global exception handler that returns RFC 9457 problem details for every error
- OpenAPI docs and Swagger UI
- Sample employees loaded at startup from `data.sql`

## Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/api/employees` | Create an employee (leave balance defaults to 20) |
| GET | `/api/employees?department=&page=&size=&sort=` | List employees |
| GET | `/api/employees/{id}` | Get one employee |
| PUT | `/api/employees/{id}` | Update name, email, department |
| DELETE | `/api/employees/{id}` | Delete an employee with no leave history |
| POST | `/api/leave-requests` | Apply for leave |
| GET | `/api/leave-requests?employeeId=&status=` | List leave requests |
| GET | `/api/leave-requests/{id}` | Get one leave request |
| POST | `/api/leave-requests/{id}/approve` | Approve a pending request |
| POST | `/api/leave-requests/{id}/reject` | Reject a pending request |
| POST | `/api/leave-requests/{id}/cancel` | Cancel a pending request |

### Example

```bash
curl -X POST http://localhost:8080/api/leave-requests \
  -H "Content-Type: application/json" \
  -d '{"employeeId": 2, "startDate": "2027-01-11", "endDate": "2027-01-12", "type": "SICK", "reason": "Fever"}'
```

```json
{
  "id": 1,
  "employeeId": 2,
  "employeeName": "Riya Sharma",
  "startDate": "2027-01-11",
  "endDate": "2027-01-12",
  "days": 2,
  "type": "SICK",
  "reason": "Fever",
  "status": "PENDING",
  "createdAt": "2026-12-10T21:46:43.363Z"
}
```

A validation error looks like this:

```json
{
  "type": "about:blank",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid",
  "instance": "/api/employees",
  "errors": {
    "email": "must be a well-formed email address"
  }
}
```

## How to run

You need JDK 21 or newer. Maven is downloaded by the wrapper.

```bash
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd spring-boot:run`. Then open:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

The database is in memory, so data resets on every restart.

## Tests

```bash
./mvnw verify
```

| Test class | Type | What it checks |
|---|---|---|
| `LeaveRequestServiceTest` | Unit, Mockito | Balance check, overlap check, approval deducts balance, status rules |
| `EmployeeServiceTest` | Unit, Mockito | Duplicate email, default balance, update keeps balance, delete rules |
| `EmployeeControllerTest` | `@WebMvcTest` slice | Status codes, Location header, validation errors, problem detail format |
| `LeaveRequestRepositoryTest` | `@DataJpaTest` | The JPQL overlap query and the search query against H2 |
| `LeaveFlowIntegrationTest` | `@SpringBootTest` | Full flow over HTTP: create employee, apply, approve, check balance |

## Project structure

```
src/main/java/com/akhil/leavemanagement
├── employee      Employee entity, repository, service, controller, DTOs
├── leave         LeaveRequest entity, repository, service, controller, DTOs
├── exception     Custom exceptions and GlobalExceptionHandler
├── common        PageResponse wrapper for paged results
└── config        OpenAPI metadata
```

The code is organised by feature rather than by layer, so everything about leave requests lives in one package.

## Design notes

- **DTOs are Java records** and entities are never returned from controllers. That keeps the API stable when the database model changes.
- **Business rules live in the domain.** `LeaveRequest.approve()` checks the status and `Employee.deductLeave()` checks the balance, so the rules cannot be skipped by another service method.
- **Transactions.** Services are `@Transactional(readOnly = true)` by default and write methods override that. Changes to managed entities are saved by dirty checking, so `approve` does not need an explicit `save`.
- **No N+1 queries** when listing leave requests: the search query uses `join fetch` to load the employee in the same select.
- **`open-in-view` is off**, so lazy loading cannot happen silently during JSON rendering.

## Possible next steps

- Separate balances per leave type and count only working days
- Spring Security with employee and manager roles
- PostgreSQL with Flyway migrations instead of H2
