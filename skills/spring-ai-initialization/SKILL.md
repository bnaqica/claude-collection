---
name: spring-ai-initialization
description: Use when the user wants to create, bootstrap or scaffold a new Spring AI project or service, such as an AI assistant, chatbot, RAG or LLM service in Java, or a Spring Boot service that talks to OpenAI. It needs only a project name and a group such as com.bnaqica. The service gets OpenAI chat, a pgvector vector store, JDBC chat memory and the question-answer advisor, built on the spring-boot-initialization layout (Java 25, Spring Boot 4.1, Gradle, PostgreSQL, Flyway, Keycloak JWT, audit schema, Testcontainers, .claude rules). Also use it when the user asks which Spring AI version, starter or property fits a Spring Boot 4 service.
---

# Spring AI initialization

Creates a Spring AI service in two layers: the standard service from the `spring-boot-initialization` skill
(PostgreSQL), then Spring AI on top. All the base skill's rules still apply, including the package layout,
CRUD and action services, the audit schema, security and never committing. Read that skill's SKILL.md too.

## Inputs

You need only two things. Ask for whichever the request doesn't give, and never invent them:

- **Project name**, in kebab-case (`support-assistant`).
- **Group**, a package prefix (`com.bnaqica`). The base package is `<group>.<name without hyphens>`
  (`com.bnaqica.supportassistant`), and the PostgreSQL schema is the name in snake_case (`support_assistant`).

Everything else is fixed, so don't ask about it: OpenAI, PostgreSQL with pgvector, no Kafka and no integration
schema. The port is 8080, or the next free port if there are sibling services (`--port`).

## Creating the project

1. Run the script. It calls the base scaffold, then adds Spring AI. It stops if the directory already has a
   `build.gradle`, because it only creates new projects.

   ```bash
   python3 <this-skill>/scripts/scaffold_ai.py --dir <repo> --name support-assistant --group com.bnaqica
   ```

   On top of the base service this adds:

   | What | Where |
   |---|---|
   | Spring AI BOM `2.0.3`, OpenAI, pgvector, JDBC chat memory, vector-store advisor | `build.gradle` |
   | `spring.ai.*` settings, `hikari.schema`, dummy test API key | `application.yml`, test `application.yml` |
   | `vector` extension, `vector_store` (1536 dims, HNSW) and `spring_ai_chat_memory` tables | `db/migration/V2__create_ai_tables.sql` |
   | `pgvector/pgvector:pg18` image | `compose.yaml`, `TestcontainersConfiguration` |
   | `ChatClient` with memory and RAG advisors | `config/ChatClientConfig` |
   | `POST /chat` and `POST /documents` | `api`, `service`, `dto.request`, `dto.response` |
   | Persistence test (mocked embeddings), service and controller tests | `src/test/...` |
   | Spring AI 2 rules for future work | `.claude/rules/spring-ai.md` |

   It also patches `CLAUDE.md` and `README.md` with the stack and the `OPENAI_API_KEY` and `OPENAI_CHAT_MODEL` variables.

2. Fill in the `TODO` lines in `CLAUDE.md`, `README.md` and `docs/README.md`, and change the system prompt in
   `ChatClientConfig` to describe what this assistant is for.

3. Run `./gradlew build` with Docker running, and report the test counts. A new project has 10 tests, and none of
   them calls OpenAI.

4. Do the base skill's remaining steps: shared local infrastructure (the database there needs the `vector`
   extension, so use the `pgvector/pgvector` image), `openspec init --tools claude`, and `git add -A`, with nothing
   committed.

5. Tell the developer that `./gradlew bootRun` needs `OPENAI_API_KEY` exported. Also tell them that on a shared or
   managed PostgreSQL, a DBA may have to create the `vector` extension before the first migration.

## Spring AI versions

`assets/claude/rules/spring-ai.md` is the reference for Spring AI 2 in these services, and the scaffold copies it
into every project. Read it before writing Spring AI code. In short:

- Spring Boot 4.1 needs **Spring AI 2.0.x**, and Boot 4.2 needs 2.1.x. Spring AI 1.x (including the `spring-boot-ai`
  plugin's 1.1.7) only runs on Boot 3. Its patterns (ChatClient, `@Tool`, advisors, RAG) still apply, but its
  versions and some property names don't.
- `spring.ai.openai.chat.model`, not `spring.ai.openai.chat.options.model`, which was deprecated in 2.0.
- `QuestionAnswerAdvisor` is in `spring-ai-vector-store-advisor`.

When the base skill moves to a new Spring Boot minor version, update `SPRING_AI_VERSION` in
`scripts/scaffold_ai.py` to match. Check which Boot version a Spring AI release is built on in its
`spring-ai-autoconfigure-model-openai` POM on Maven Central.

## How it fits the base layout

- `vector_store` and `spring_ai_chat_memory` belong to Spring AI. Like the audit table, they have no CRUD controller.
- `/chat` and `/documents` are action APIs with a service interface and implementation, like any other.
- `ChatClient` is built once in `config`, and services inject it. Tool classes (`@Tool`) go in `service` or `processors`.
- Tests never call OpenAI. Mock `ChatClient` (deep stubs) or replace `EmbeddingModel` with `@MockitoBean`.

## Common mistakes

| Mistake | Result |
|---|---|
| Spring AI 1.x BOM on Boot 4 | Unsupported: 1.x is built on Spring Boot 3 |
| Letting Spring AI create its tables (`initialize-schema: true`) | Tables outside Flyway's control, possibly in `public` |
| Removing `hikari.schema` | Chat memory can't find its table, and the `vector` type doesn't resolve |
| Changing the embedding model without a migration | Dimension mismatch with `vector(1536)` |
| No `CONVERSATION_ID` advisor parameter | All users share one chat history |
| Plain `postgres:18` image | Flyway V2 fails: the `vector` extension isn't installed |
