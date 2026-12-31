# Backend Architecture Rules

Follow these rules when creating, modifying, reviewing, or refactoring backend code.

## 1. Module Dependencies
- Enforce one-way dependencies: `features` → `infra` → `common`.
- `features` may directly use `common`, but `common` and `infra` must never depend on `features`.
- Features must not depend on each other's internal implementation.

## 2. Cross-Feature Communication
- Communicate between features through public services, never inject another feature's repository.
- If a feature needs data from another feature, call its service.
- Avoid circular dependencies. Use Spring Application Events when asynchronous or decoupled communication is appropriate.

## 3. Entity & DTO Boundaries
- Entities must remain private to their owning feature.
- Controllers and public service interfaces must use DTOs, never expose entities.
- Map between entities and DTOs at the feature boundary.

## 4. Separation of Responsibilities
- **Controller:** Handle HTTP requests, validation (`@Valid`), delegate to services, and return responses.
- **Service:** Own business logic and transaction boundaries (`@Transactional`).
- **Repository:** Handle data access only.
- **Infra:** Handle technical integrations, not business rules.
- Keep each class focused on a single responsibility.

## 5. Common & Infra
- `common` contains only genuinely shared, framework-independent utilities and components. Never put feature-specific business logic here.
- `infra` contains reusable technical implementations such as Security/JWT, Storage, AI/LLM clients, Cache, and database configuration.
- Business rules and permissions belong to their respective features, not `infra`.

## 6. Error Handling & API Responses
- Use centralized exception handling through `GlobalExceptionHandler`.
- Throw `AppException(ErrorCode.X)` for expected application errors.
- Do not manually construct error responses or catch exceptions in controllers.
- Use consistent response structures and shared response DTOs where appropriate.

## 7. Code Quality
- Follow existing project conventions before introducing new patterns or abstractions.
- Prefer simple, explicit solutions over unnecessary abstractions.
- Avoid duplicated logic, but do not generalize code prematurely.
- Never introduce circular dependencies, hidden coupling, or unrelated changes.
- Do not silently swallow exceptions or use `catch` merely to suppress errors.
- Name unit/integration test methods using `methodName_WhenCondition_ShouldExpectedBehavior`.

## 8. Change Discipline
- Keep changes within the responsibility of the target feature/module.
- When changing a public service contract, inspect and update all affected callers.
- Do not modify unrelated modules or introduce new dependencies without a clear reason.
- Ensure the project compiles and relevant tests pass after changes.
