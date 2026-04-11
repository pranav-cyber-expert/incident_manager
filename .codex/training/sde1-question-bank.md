# SDE1 Question Bank

This section is intentionally beginner friendly. These are the kinds of questions that test understanding of code structure, Java, Spring Boot, and straightforward design choices.

## Java Basics

### Q1. What is a POJO and where do we use it here?

Answer:
A POJO is a plain Java object. In this project, entities and DTOs are plain objects with fields, getters, and setters.

### Q2. What is the difference between an entity and a DTO?

Answer:
An entity maps to database state. A DTO is used for API input or output. Entities represent persistence; DTOs represent communication boundaries.

### Q3. Why do we use enums like `CaseStatus` and `CaseSeverity`?

Answer:
Enums make status and severity values explicit, type-safe, and easier to validate compared to free-form strings.

### Q4. Why do we use constructor injection?

Answer:
It makes dependencies explicit, easier to test, and avoids hidden mutable wiring.

### Q5. Why do we avoid putting all logic in controllers?

Answer:
Controllers should only handle HTTP concerns. Business rules belong in services so they stay reusable and testable.

## Spring Boot Basics

### Q6. What does `@SpringBootApplication` do?

Answer:
It marks the main app class, enables component scanning, and triggers Spring Boot auto-configuration.

### Q7. What does `@RestController` do?

Answer:
It marks a class as a REST controller so Spring maps HTTP requests to methods and serializes responses as JSON or plain response bodies.

### Q8. What does `@Service` mean?

Answer:
It marks a class as a service-layer bean where business logic usually lives.

### Q9. What does `@Scheduled` do in this project?

Answer:
It runs background jobs like SLA refresh or retry-style processing without requiring an external trigger.

### Q10. What does Spring Data JPA give us?

Answer:
It gives repository abstractions so we can interact with the database without writing boilerplate CRUD SQL for every entity.

## Project Basics

### Q11. What happens when a case is created?

Answer:
The controller receives the request, the service validates and builds the case, the case is saved, audit is written, SLA is initialized, and an outbox event is created.

### Q12. Why is `CaseService` important?

Answer:
It contains the core workflow rules of the incident system and protects the domain from invalid state changes.

### Q13. Why do we have audit logs?

Answer:
So important actions like create, update, reassignment, and status changes can be traced later.

### Q14. What is a major incident?

Answer:
A major incident is a high-impact incident requiring elevated operational handling, separate tracking, and stronger visibility.

### Q15. Why do we track assignee and assignment group separately?

Answer:
The assignment group shows team ownership, while assignee shows the individual currently working the incident.

## Testing Basics

### Q16. Why did we add service tests?

Answer:
Because the critical behavior of the system lives in services, especially workflow and SLA logic.

### Q17. What is a context-load test?

Answer:
It checks whether the Spring application starts and wires its beans successfully.

### Q18. What bug did testing reveal recently?

Answer:
Testing revealed that `RestClient.Builder` was not actually configured as a bean, which would have broken app startup in the current architecture.

## Easy Design Questions

### Q19. Why not store severity as a free-form string everywhere?

Answer:
Enums are safer, prevent invalid values, and make business logic clearer.

### Q20. Why separate write logic from reporting logic?

Answer:
Because reporting reads and transactional writes have different performance and consistency needs.

## Java And OOP Foundations

### Q21. What is encapsulation and where do we see it here?

Answer:
Encapsulation means keeping state and behavior organized behind clear class boundaries. In this project, controllers do not directly manipulate database logic; they call services. Entities hold persisted state, DTOs carry API data, and services enforce business rules.

### Q22. What is abstraction in this project?

Answer:
Abstraction means hiding lower-level details behind simpler interfaces. Repositories hide database access, services hide workflow details from controllers, and the outbox publisher hides Kafka publishing details from the incident write flow.

### Q23. What is the difference between interface and implementation?

Answer:
An interface defines what behavior is available, while an implementation defines how it works. Spring Data repositories are a good example: we define repository interfaces, and Spring generates runtime implementations.

### Q24. Why do we prefer small methods?

Answer:
Small methods are easier to test, read, and change. In this project, methods like SLA calculation, event payload building, and notification delivery decisions should ideally stay focused so bugs are easier to isolate.

### Q25. What is immutability and where would it help?

Answer:
Immutability means data cannot be changed after creation. It would help in event payloads because events should represent facts that happened. In future, records or builder-style immutable DTOs could make event contracts safer.

## Spring Boot Depth

### Q26. What happens when the Spring Boot app starts?

Answer:
Spring scans packages, creates beans like controllers/services/repositories, configures JPA, configures security, wires dependencies, starts scheduled jobs, and exposes REST endpoints.

### Q27. What is dependency injection?

Answer:
Dependency injection means Spring provides required objects to a class instead of the class creating them manually. For example, `CaseService` receives repositories and helper services through its constructor.

### Q28. Why is dependency injection useful for testing?

Answer:
It lets us replace real dependencies with mocks. For example, a service test can pass a mocked repository and verify business behavior without touching a real database.

### Q29. What is a bean?

Answer:
A bean is an object managed by Spring. Services, controllers, repositories, config classes, and custom beans like `RestClient.Builder` or `ObjectMapper` can all be Spring-managed beans.

### Q30. What is the difference between `@Component`, `@Service`, and `@Repository`?

Answer:
All register Spring beans. `@Service` communicates business-service intent, `@Repository` communicates persistence intent and can help exception translation, while `@Component` is the generic stereotype.

### Q31. Why do we use `@Transactional`?

Answer:
It groups database work into one transaction. If part of the operation fails, the transaction can roll back. This is important for workflows where incident state and related records must stay consistent.

### Q32. Why should transactions not include slow external calls?

Answer:
Keeping database transactions open while calling Kafka, email, or another service can increase lock time and failure risk. That is why we use the outbox pattern: database write first, external publish later.

## REST API Basics

### Q33. What is the role of a controller?

Answer:
A controller maps HTTP requests to Java methods, validates/receives input, calls the service layer, and returns responses. It should not become the main place for business rules.

### Q34. Why do we use request and response DTOs?

Answer:
DTOs protect the API contract from internal entity changes. They also prevent accidentally exposing fields like passwords or internal database details.

### Q35. What is the difference between `POST`, `PUT`, and `GET`?

Answer:
`POST` usually creates a new resource or action, `PUT` updates an existing resource/action state, and `GET` reads data without changing server state.

### Q36. What should happen when a requested case does not exist?

Answer:
The API should return a clear error, usually a 404-style response. Internally, the service should avoid null pointer failures and throw a meaningful exception.

## Database And JPA Basics

### Q37. What is an entity primary key?

Answer:
It uniquely identifies a database row. In this project, entities like `Case`, `User`, `Role`, and outbox events use ids to identify records.

### Q38. What is a relationship in JPA?

Answer:
A relationship maps how entities reference each other. For example, a case can reference an assignment group/team and an assignee/user.

### Q39. What is lazy loading and why should we be careful?

Answer:
Lazy loading means related data is fetched only when accessed. It can reduce unnecessary queries but can also cause unexpected database calls or errors if accessed outside a transaction.

### Q40. Why is broad `findAll()` risky at scale?

Answer:
It can load too many rows into memory and slow down the service. For production-scale reporting or SLA scans, pagination, filtering, indexing, and batching are safer.

## Beginner Scenario Questions

### Q41. Walk me through creating a case in simple terms.

Answer:
The client sends a request, the controller accepts it, the service creates the case with initial status and SLA, the repository saves it, and an event is stored in the outbox for Kafka publishing later.

### Q42. Why is an outbox event created instead of directly notifying other services?

Answer:
Because saving the incident and capturing the event together is safer. If Kafka is temporarily down, the event is still stored and can be retried later.

### Q43. What is a scheduler in this project?

Answer:
A scheduler is background code that runs periodically. It is used for things like checking SLA status, retrying notification delivery, and publishing pending outbox events.

### Q44. What is a projection?

Answer:
A projection is a read-optimized copy of data. Reporting, notification, and SLA services consume incident events and build their own views instead of directly reading the incident write tables.

### Q45. What should you say if you do not remember an exact class name in an interview?

Answer:
Explain the flow and responsibility clearly. For example: "The incident service layer owns the workflow, then an outbox publisher sends Kafka events, and the reporting service updates its projection." Clear architecture understanding matters more than memorizing every file name.

## DevOps Basics

### Q46. What is a database migration?

Answer:
A database migration is a versioned script that changes the database schema, such as creating a table or adding an index.

### Q47. What is Flyway?

Answer:
Flyway is a tool that runs database migrations in order and tracks which migrations have already been applied.

### Q48. What is Docker Compose?

Answer:
Docker Compose is a tool for running multiple containers together, such as the app, Kafka, and PostgreSQL.

### Q49. Why do apps use environment variables?

Answer:
They let the same code run in different environments with different configuration, such as database URL, password, or Kafka broker address.

### Q50. What does `ddl-auto: validate` mean?

Answer:
It tells Hibernate to check that the database schema matches the entity mappings, but not to change the schema automatically.

## Pattern Basics

### Q51. What is the Strategy pattern in simple terms?

Answer:
The Strategy pattern means having different interchangeable ways to do the same kind of work. In this project, each notification adapter is a delivery strategy for one channel.

### Q52. What is an adapter in simple terms?

Answer:
An adapter wraps channel-specific behavior behind a common interface. The notification service can call `deliver` without knowing whether the delivery is in-app, email, or webhook.

### Q53. Why is this easier to test?

Answer:
We can test the router and each adapter separately. We can also mock the router in notification workflow tests instead of invoking real external providers.
