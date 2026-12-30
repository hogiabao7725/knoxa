# AGENTS.md — Knoxa

Knoxa is a personal and community knowledge management app built with a Core-first, AI-pluggable architecture. Core features must remain fully functional without AI services.

## Project-specific instructions

Before starting a task, list `.agents/` (if it exists) and read the files relevant to the task, judging by filename or `.agents/README.md`.
If they conflict with this file, follow this file and point out the conflict.

## 1. Workflow

For non-trivial tasks, follow this workflow:

1. **Plan first.** Do not write code yet. Provide:
   - Files to create or modify.
   - Proposed implementation and data flow.
   - Database or schema changes, if any.
   - Relevant edge cases and potential risks.

2. **Wait for approval** before starting implementation.

3. **Implement in small, focused changes.** Keep each change scoped to a clear task and easy to review.

For minor changes, use reasonable judgment and avoid unnecessary planning overhead.

## 2. Architecture & Stack

### Repository structure

- `backend/` — Java 21, Spring Boot 4.2, Gradle Kotlin DSL. Modular monolith organized by feature.
- `frontend/` — React 19, TypeScript 6, Vite 8, Tailwind CSS v4, shadcn/ui, pnpm.
- `ai-service/` — Python service for async ingestion, embeddings, and AI processing (implemented in a later phase).
- `datasets/` — Evaluation and project datasets.

### Backend & infrastructure

- PostgreSQL 18 with `pgvector` and `tsvector`.
- Flyway for database migrations.
- Caffeine for in-memory caching.
- Spring Security with OAuth2 Resource Server (NimbusJwt).
- Refresh tokens stored in PostgreSQL.

### Technology decisions

Prefer the existing stack and architecture. Avoid adding dependencies or infrastructure without a clear technical reason.

Current technology choices:

- No Redis; use Caffeine for in-memory caching.
- No MapStruct; use Java records and static `from(...)` methods.
- No Kafka, Elasticsearch, Neo4j, or Keycloak in the current architecture.
- Defer custom ML model training until core web features and core AI features (search, Q&A, knowledge map) are complete.

These are current architectural decisions, not permanent restrictions. New technologies may be considered when they provide a meaningful advantage for specific requirements, especially complex business logic, performance, scalability, or maintainability.

When the existing approach becomes insufficient:

1. Identify the problem and explain why the current solution is inadequate.
2. Evaluate suitable alternatives, including their trade-offs.
3. Consider implementation complexity, operational overhead, and long-term maintenance.
4. Prefer the simplest solution that meets the requirements without compromising correctness or maintainability.

Propose significant technology or architecture changes during the planning phase. Get approval before implementation.

## 3. Development Guidelines

### Database

- Flyway migrations under `backend/src/main/resources/db/migration/` are the only way to modify the database schema.
- Never use Hibernate `ddl-auto: update` or `create`.
- Keep migrations explicit and versioned.

### Module boundaries

- Keep controllers thin. Business logic belongs in services.
- Access other modules through their public service APIs.
- Never access repositories belonging to another module directly.
- Avoid unnecessary coupling between modules.

### Security & validation

- Enforce resource ownership in database queries (`owner_id == currentUser`) to prevent IDOR.
- Validate incoming data using `@Valid` on the backend and Zod on the frontend.
- Never expose stack traces, credentials, or sensitive information in API responses or logs.
- Follow the principle of least privilege when handling authentication and authorization.

### Error handling & performance

- Do not silently swallow exceptions.
- Handle errors explicitly and return appropriate responses.
- Watch for N+1 queries and unnecessary database access.
- Add indexes for frequently queried columns, especially `owner_id`, `collection_id`, and `item_id`.
- Avoid premature optimization, but consider performance when designing data access and business logic.

### Code quality

- Keep code readable, cohesive, and easy to maintain.
- Follow existing project conventions before introducing new patterns.
- Avoid unnecessary abstractions, duplicated logic, and over-engineering.
- Prefer clear and explicit implementations over clever but difficult-to-maintain code.

## 4. Git & Verification

### Branches & commits

- Create branches from `main`.
- Use branch prefixes: `feat/`, `fix/`, `refactor/`, `chore/`, `docs/`.
- Follow Conventional Commits.

Examples:

```text
feat(auth): add refresh token rotation
fix(user): prevent duplicate email registration
refactor(collection): simplify access validation
docs(api): update authentication guide
```

- Never push directly to `main`.
- Keep commits and PRs focused on their intended changes.

### Before finishing a change

Run the relevant checks:

**Frontend**

```bash
cd frontend
pnpm lint
pnpm build
```

**Backend**

```bash
cd backend
./gradlew compileJava compileTestJava --no-daemon
```

Run relevant tests when available:

```bash
cd backend
./gradlew test --no-daemon
```

Also verify that:

- No `.env` files or secrets are staged.
- No `references/` files are staged.
- No unrelated changes are included in the final diff.
- The implementation matches the approved plan.

Report which checks passed, failed, or could not be run. Do not claim a check passed unless it was actually executed.
