#!/usr/bin/env python3
"""Scaffold a Spring AI service: the standard Spring Boot service from spring-boot-initialization
(PostgreSQL, audit, security, .claude rules), plus Spring AI 2 with OpenAI, pgvector and JDBC chat memory.

Only creates new projects. It stops if the directory already has a build.gradle, because the Spring AI
changes are edits to the generated files and can't be applied safely to a project that has moved on.
"""
import argparse
import re
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ASSETS = HERE.parent / "assets"
BASE_SCAFFOLD = HERE.parent.parent / "spring-boot-initialization" / "scripts" / "scaffold.py"

# Spring AI 2.0.x is built on Spring Boot 4.1, which the base skill uses. Spring AI 2.1.x needs Boot 4.2.
SPRING_AI_VERSION = "2.0.3"
DEFAULT_GROUP = "com.bnaqica"

AI_DEPENDENCIES = """\
    // Spring AI: OpenAI models, pgvector store, JDBC chat memory and the question-answer (RAG) advisor
    implementation 'org.springframework.ai:spring-ai-starter-model-openai'
    implementation 'org.springframework.ai:spring-ai-starter-vector-store-pgvector'
    implementation 'org.springframework.ai:spring-ai-starter-model-chat-memory-repository-jdbc'
    implementation 'org.springframework.ai:spring-ai-vector-store-advisor'

"""
AI_BOM = f"""\
// Spring AI isn't in Spring Boot's BOM. 2.0.x is the line built on Spring Boot 4.1; move to 2.1.x with Boot 4.2.
dependencyManagement {{
    imports {{
        mavenBom 'org.springframework.ai:spring-ai-bom:{SPRING_AI_VERSION}'
    }}
}}

"""

# Java sources: asset path under assets/java -> package folder they go to
MAIN_CLASSES = [
    "config/ChatClientConfig.java",
    "api/ChatController.java",
    "api/DocumentController.java",
    "service/ChatService.java",
    "service/ChatServiceImpl.java",
    "service/DocumentService.java",
    "service/DocumentServiceImpl.java",
    "dto/request/ChatRequest.java",
    "dto/request/DocumentRequest.java",
    "dto/response/ChatReply.java",
    "dto/response/DocumentReply.java",
]
TEST_CLASSES = {
    "AiPersistenceTests.java": "AiPersistenceTests.java",
    "ChatServiceImplTests.java": "service/ChatServiceImplTests.java",
    "ChatControllerTests.java": "api/ChatControllerTests.java",
}


def application_ai_yml(schema):
    return f"""  ai:
    openai:
      api-key: ${{OPENAI_API_KEY}}
      chat:
        model: ${{OPENAI_CHAT_MODEL:gpt-4o-mini}}
      embedding:
        model: text-embedding-3-small   # 1536 dimensions, the size of the vector_store.embedding column
    vectorstore:
      pgvector:
        initialize-schema: false   # Flyway owns the table
        schema-validation: true    # fail at startup if the table doesn't match
        schema-name: {schema}
        table-name: vector_store
        dimensions: 1536
        index-type: hnsw
        distance-type: cosine-distance
    chat:
      memory:
        repository:
          jdbc:
            initialize-schema: never   # Flyway owns the table
"""


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--dir", required=True, type=Path, help="new project directory (created if missing)")
    ap.add_argument("--name", required=True, help="project name, kebab-case, e.g. support-assistant")
    ap.add_argument("--group", default=DEFAULT_GROUP, help=f"group / package prefix (default: {DEFAULT_GROUP})")
    ap.add_argument("--port", type=int, default=8080, help="server port (default: 8080)")
    a = ap.parse_args()

    if not re.fullmatch(r"[a-z][a-z0-9-]*", a.name):
        sys.exit("--name must be kebab-case")
    if not re.fullmatch(r"[a-z_][a-z0-9_]*(\.[a-z_][a-z0-9_]*)*", a.group):
        sys.exit("--group must be a lowercase Java package such as com.bnaqica")
    if (a.dir / "build.gradle").exists():
        sys.exit(f"{a.dir / 'build.gradle'} already exists: this script only creates new projects")

    package = f"{a.group}.{a.name.replace('-', '')}"
    schema = a.name.replace("-", "_")
    package_path = package.replace(".", "/")

    # 1. The standard service. It validates the package (reserved words and so on) itself.
    base = subprocess.run(
        [sys.executable, str(BASE_SCAFFOLD), "--dir", str(a.dir), "--name", a.name, "--db", "postgres",
         "--package", package, "--port", str(a.port)],
        check=False,
    )
    if base.returncode != 0:
        sys.exit(base.returncode)

    tokens = {"PACKAGE": package, "NAME": a.name, "SCHEMA": schema, "SPRING_AI_VERSION": SPRING_AI_VERSION}
    created = []

    def fill(text):
        return re.sub(r"\{\{(\w+)\}\}", lambda m: tokens[m.group(1)], text)

    def write(rel, src):
        dest = a.dir / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(fill((ASSETS / src).read_text()))
        created.append(rel)

    def patch(rel, old, new):
        """Replace text that must occur exactly once, so a change in the base skill fails loudly here."""
        path = a.dir / rel
        text = path.read_text()
        if text.count(old) != 1:
            sys.exit(f"cannot patch {rel}: expected exactly one {old.strip()!r}; has the base skill changed?")
        path.write_text(text.replace(old, new))

    # 2. Build: Spring AI BOM and starters
    patch("build.gradle", "    testImplementation 'org.springframework.boot:spring-boot-starter-test'\n",
          AI_DEPENDENCIES + "    testImplementation 'org.springframework.boot:spring-boot-starter-test'\n")
    patch("build.gradle", "tasks.named('test') {", AI_BOM + "tasks.named('test') {")

    # 3. Configuration
    app = "src/main/resources/application.yml"
    patch(app, "    password: ${DB_PASSWORD}\n",
          "    password: ${DB_PASSWORD}\n"
          "    hikari:\n"
          f"      schema: {schema}   # search path for Spring AI's JDBC queries and the vector type\n")
    patch(app, "  security:\n", application_ai_yml(schema) + "  security:\n")
    patch("src/test/resources/config/application.yml", "spring:\n",
          "spring:\n  ai:\n    openai:\n      api-key: test-key-never-sent   # needed to start; tests mock every model call\n")

    # 4. PostgreSQL with the pgvector extension, locally and in tests
    patch("compose.yaml", "    image: postgres:18\n",
          "    image: pgvector/pgvector:pg18   # PostgreSQL 18 with the pgvector extension\n"
          "    labels:\n"
          "      # Spring Boot recognizes the image name postgres, not pgvector\n"
          "      org.springframework.boot.service-connection: postgres\n")
    patch(f"src/test/java/{package_path}/TestcontainersConfiguration.java",
          'return new PostgreSQLContainer(DockerImageName.parse("postgres:18"));',
          "// PostgreSQL 18 with the pgvector extension\n"
          "        return new PostgreSQLContainer(\n"
          '                DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));')

    # 5. Docs
    stack_old = "PostgreSQL, Flyway, "
    stack_new = f"PostgreSQL with pgvector, Spring AI {SPRING_AI_VERSION} (OpenAI, RAG, chat memory), Flyway, "
    patch("README.md", stack_old, stack_new)
    patch("CLAUDE.md", stack_old, stack_new)
    patch("README.md", "| `JWT_ISSUER_URI`",
          "| `OPENAI_API_KEY` | OpenAI API key (also needed locally) |\n"
          "| `OPENAI_CHAT_MODEL` | Optional: OpenAI chat model, default `gpt-4o-mini` |\n"
          "| `JWT_ISSUER_URI`")
    patch("README.md", "This uses the `local` profile",
          "Export `OPENAI_API_KEY` first; the `local` profile doesn't set it. `POST /documents` adds text the\n"
          "assistant can answer from, and `POST /chat` asks a question.\n\nThis uses the `local` profile")
    patch("CLAUDE.md", "## More rules",
          "## Spring AI\n\n"
          f"Spring AI {SPRING_AI_VERSION} with OpenAI. `ChatClient` is built once in `config/ChatClientConfig` with chat memory\n"
          "and retrieval from pgvector. Read `.claude/rules/spring-ai.md` before changing anything AI-related: Spring AI 1.x\n"
          "examples don't apply to this Spring Boot 4 service.\n\n"
          "## More rules")

    # 6. New files
    java = f"src/main/java/{package_path}"
    test_java = f"src/test/java/{package_path}"
    for rel in MAIN_CLASSES:
        write(f"{java}/{rel}", f"java/{rel}")
        # The package now has a real class, so its placeholder goes
        (a.dir / java / rel).parent.joinpath("package-info.java").unlink(missing_ok=True)
    for src, rel in TEST_CLASSES.items():
        write(f"{test_java}/{rel}", f"test/{src}")
    write("src/main/resources/db/migration/V2__create_ai_tables.sql", "V2__create_ai_tables.sql")
    write(".claude/rules/spring-ai.md", "claude/rules/spring-ai.md")

    print(f"added Spring AI {SPRING_AI_VERSION}: {len(created)} files, and patched the build, configuration and docs")


if __name__ == "__main__":
    main()
