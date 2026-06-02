# Phase 1 — Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Stand up the monorepo skeleton — a building, testing, CI-verified Maven multi-module backend with a shared `common` library and one booting service, plus the base Supabase schema migration.

**Architecture:** Maven multi-module reactor under `backend/` with a `ghr-parent` POM (Spring Boot 4 parent + Spring Cloud BOM, Java 25). A `ghr-common` library holds cross-cutting web concerns (correlation-id filter, RFC 9457 error handler). `ghr-tracker` is the first bootable service, proving the wiring with an Actuator health check. A Supabase platform migration creates the four service schemas and required extensions.

**Tech Stack:** Java 25 · Spring Boot 4.0.0 · Spring Cloud 2025.1.0 · Maven · JUnit 5 / AssertJ / Spring MockMvc · Supabase CLI · GitHub Actions.

**Prerequisites (one-time, verify before Task 1):**
- JDK 25 installed and selected (`java -version` → 25). If only 21/24 present, install Temurin/Homebrew JDK 25 and point `JAVA_HOME` at it.
- Maven 3.9+ (`mvn -v`).
- Supabase CLI (`supabase --version`); Docker running.
- Working dir is the repo root: `global-health-radar/`.

> **Version note:** Spring Boot `4.0.0` and Spring Cloud `2025.1.0` are pinned. If a newer 4.0.x patch / 2025.1.x exists, bump the `<version>`/`<spring-cloud.version>` — do not drop below these.

---

### Task 1: Maven parent POM + module skeleton

**Files:**
- Create: `backend/pom.xml`
- Create: `backend/common/pom.xml`
- Create: `backend/tracker-service/pom.xml`

- [ ] **Step 1: Create the parent POM**

Create `backend/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.0.0</version>
        <relativePath/>
    </parent>

    <groupId>com.ghr</groupId>
    <artifactId>ghr-parent</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>
    <name>global-health-radar-backend</name>

    <modules>
        <module>common</module>
        <module>tracker-service</module>
        <!-- api-gateway, ingestion-service, watchlist-service added in later phases -->
    </modules>

    <properties>
        <java.version>25</java.version>
        <spring-cloud.version>2025.1.0</spring-cloud.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
</project>
```

- [ ] **Step 2: Create the `common` module POM**

Create `backend/common/pom.xml`. Note `spring-boot-maven-plugin` is skipped — `common` is a library, not an executable app:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.ghr</groupId>
        <artifactId>ghr-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>

    <artifactId>ghr-common</artifactId>
    <name>ghr-common</name>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <skip>true</skip>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 3: Create the `tracker-service` module POM**

Create `backend/tracker-service/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.ghr</groupId>
        <artifactId>ghr-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>

    <artifactId>ghr-tracker</artifactId>
    <name>ghr-tracker</name>

    <dependencies>
        <dependency>
            <groupId>com.ghr</groupId>
            <artifactId>ghr-common</artifactId>
            <version>0.1.0-SNAPSHOT</version>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 4: Verify the reactor resolves and compiles**

Run: `mvn -f backend/pom.xml -q -DskipTests compile`
Expected: BUILD SUCCESS — the reactor resolves both modules (`ghr-common`, `ghr-tracker`) in dependency order. (Use `compile`, not `package`: `tracker-service` has no main class until Task 4, and Spring Boot's repackage goal at the `package` phase would fail without one.)

- [ ] **Step 5: Commit**

```bash
git add backend/pom.xml backend/common/pom.xml backend/tracker-service/pom.xml
git commit -m "build: scaffold Maven multi-module backend (parent + common + tracker)"
```

---

### Task 2: Correlation-id filter (`common`)

**Files:**
- Create: `backend/common/src/main/java/com/ghr/common/web/CorrelationIdFilter.java`
- Test: `backend/common/src/test/java/com/ghr/common/web/CorrelationIdFilterTest.java`

- [ ] **Step 1: Write the failing test**

Create `backend/common/src/test/java/com/ghr/common/web/CorrelationIdFilterTest.java`:

```java
package com.ghr.common.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void generatesCorrelationIdWhenAbsent() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> { };

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader(CorrelationIdFilter.HEADER)).isNotBlank();
    }

    @Test
    void preservesIncomingCorrelationId() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER, "abc-123");
        var response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> { };

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader(CorrelationIdFilter.HEADER)).isEqualTo("abc-123");
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -f backend/pom.xml -pl common test -Dtest=CorrelationIdFilterTest`
Expected: COMPILE FAILURE — `CorrelationIdFilter` does not exist.

- [ ] **Step 3: Write the minimal implementation**

Create `backend/common/src/main/java/com/ghr/common/web/CorrelationIdFilter.java`:

```java
package com.ghr.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/** Ensures every request carries a correlation id, echoed in the response and bound to the logging MDC. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String correlationId = request.getHeader(HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        MDC.put(MDC_KEY, correlationId);
        response.setHeader(HEADER, correlationId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -f backend/pom.xml -pl common test -Dtest=CorrelationIdFilterTest`
Expected: PASS (2 tests).

- [ ] **Step 5: Commit**

```bash
git add backend/common/src/main/java/com/ghr/common/web/CorrelationIdFilter.java backend/common/src/test/java/com/ghr/common/web/CorrelationIdFilterTest.java
git commit -m "feat(common): add correlation-id servlet filter"
```

---

### Task 3: RFC 9457 error model (`common`)

**Files:**
- Create: `backend/common/src/main/java/com/ghr/common/error/ResourceNotFoundException.java`
- Create: `backend/common/src/main/java/com/ghr/common/error/GlobalExceptionHandler.java`
- Test: `backend/common/src/test/java/com/ghr/common/error/GlobalExceptionHandlerTest.java`

- [ ] **Step 1: Write the failing test**

Create `backend/common/src/test/java/com/ghr/common/error/GlobalExceptionHandlerTest.java`:

```java
package com.ghr.common.error;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFoundMapsToProblemDetail404() {
        ProblemDetail pd = handler.handleNotFound(new ResourceNotFoundException("disease 'xyz' not found"));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(pd.getDetail()).isEqualTo("disease 'xyz' not found");
        assertThat(pd.getTitle()).isEqualTo("Resource not found");
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -f backend/pom.xml -pl common test -Dtest=GlobalExceptionHandlerTest`
Expected: COMPILE FAILURE — `ResourceNotFoundException` / `GlobalExceptionHandler` do not exist.

- [ ] **Step 3: Write the minimal implementation**

Create `backend/common/src/main/java/com/ghr/common/error/ResourceNotFoundException.java`:

```java
package com.ghr.common.error;

/** Thrown when a requested domain resource does not exist; mapped to HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

Create `backend/common/src/main/java/com/ghr/common/error/GlobalExceptionHandler.java`:

```java
package com.ghr.common.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Translates application exceptions into RFC 9457 Problem Details. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setTitle("Resource not found");
        return pd;
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -f backend/pom.xml -pl common test -Dtest=GlobalExceptionHandlerTest`
Expected: PASS (1 test).

- [ ] **Step 5: Commit**

```bash
git add backend/common/src/main/java/com/ghr/common/error/ backend/common/src/test/java/com/ghr/common/error/
git commit -m "feat(common): add RFC 9457 error model and not-found handler"
```

---

### Task 4: `tracker-service` boots with a health check

**Files:**
- Create: `backend/tracker-service/src/main/java/com/ghr/tracker/TrackerApplication.java`
- Create: `backend/tracker-service/src/main/resources/application.yml`
- Test: `backend/tracker-service/src/test/java/com/ghr/tracker/HealthCheckTest.java`

- [ ] **Step 1: Write the failing test**

Create `backend/tracker-service/src/test/java/com/ghr/tracker/HealthCheckTest.java`:

```java
package com.ghr.tracker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

// NOTE: Spring Boot 4.0 removed TestRestTemplate; use the stable RestClient + @LocalServerPort
// (org.springframework.boot.test.web.server.LocalServerPort).
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthCheckTest {

    @LocalServerPort
    int port;

    private final RestClient rest = RestClient.create();

    @Test
    void healthEndpointReportsUp() {
        ResponseEntity<String> resp = rest.get()
                .uri("http://localhost:" + port + "/actuator/health")
                .retrieve()
                .toEntity(String.class);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(resp.getBody()).contains("UP");
    }

    @Test
    void responseCarriesCorrelationId() {
        ResponseEntity<String> resp = rest.get()
                .uri("http://localhost:" + port + "/actuator/health")
                .retrieve()
                .toEntity(String.class);
        assertThat(resp.getHeaders().getFirst("X-Correlation-Id")).isNotBlank();
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -f backend/pom.xml -pl tracker-service test -Dtest=HealthCheckTest`
Expected: FAIL — no `@SpringBootApplication` (no main class / context fails to start).

- [ ] **Step 3: Write the application class**

Create `backend/tracker-service/src/main/java/com/ghr/tracker/TrackerApplication.java`. `scanBasePackages = "com.ghr"` makes the service pick up `common`'s `@Component` filter and `@RestControllerAdvice`:

```java
package com.ghr.tracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.ghr")
public class TrackerApplication {
    public static void main(String[] args) {
        SpringApplication.run(TrackerApplication.class, args);
    }
}
```

- [ ] **Step 4: Write the service config**

Create `backend/tracker-service/src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: tracker-service
  threads:
    virtual:
      enabled: true
server:
  port: 8081
management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      probes:
        enabled: true
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -f backend/pom.xml -pl tracker-service test -Dtest=HealthCheckTest`
Expected: PASS (2 tests) — context starts, `/actuator/health` returns `{"status":"UP"}`, correlation-id header present (proves `common` is wired in).

- [ ] **Step 6: Full reactor verify**

Run: `mvn -f backend/pom.xml verify`
Expected: BUILD SUCCESS, all tests pass across both modules.

- [ ] **Step 7: Commit**

```bash
git add backend/tracker-service/src/
git commit -m "feat(tracker): bootable service with actuator health and common wiring"
```

---

### Task 5: Supabase base migration (extensions + schemas)

**Files:**
- Create: `supabase/config.toml`
- Create: `supabase/migrations/0001_init_platform.sql`

- [ ] **Step 1: Initialize the Supabase local project (if not already)**

Run: `supabase init`
Expected: creates `supabase/config.toml` (and `supabase/` scaffolding). If it already exists, skip. (Keep the generated `config.toml`; commit it.)

- [ ] **Step 2: Write the platform migration**

Create `supabase/migrations/0001_init_platform.sql`:

```sql
-- Global Health Radar — platform migration 0001
-- Extensions and per-service schemas. Tables/roles/RLS are added by later,
-- service-owned migrations (see design spec §7).

-- Extensions (installed into the dedicated "extensions" schema)
create extension if not exists postgis with schema extensions;   -- geospatial map queries
create extension if not exists pgmq;                              -- outbox -> queue (Phase 2/5)

-- Service schemas (one per service; database-per-service, logical)
create schema if not exists epi;          -- disease metrics + geography (ingestion writes, tracker reads)
create schema if not exists outbreaks;    -- WHO Disease Outbreak News alerts
create schema if not exists app;          -- user watchlist / prefs / notifications
create schema if not exists ingestion;    -- job state + outbox

comment on schema epi is 'Normalized disease metrics and country geography';
comment on schema outbreaks is 'WHO Disease Outbreak News alerts';
comment on schema app is 'User watchlist, alert preferences, notifications';
comment on schema ingestion is 'Ingestion job state, source cursors, transactional outbox';
```

- [ ] **Step 3: Apply and verify the migration locally**

Run: `supabase start` (first run pulls Docker images), then `supabase db reset`
Expected: migration `0001_init_platform` applies with no error.

- [ ] **Step 4: Verify schemas + extensions exist**

Run: `supabase db reset` then connect and inspect — e.g.:
`psql "postgresql://postgres:postgres@127.0.0.1:54322/postgres" -c "\dn"`
Expected output includes the schemas `epi`, `outbreaks`, `app`, `ingestion`.
Run: `psql "postgresql://postgres:postgres@127.0.0.1:54322/postgres" -c "select extname from pg_extension where extname in ('postgis','pgmq');"`
Expected: both `postgis` and `pgmq` listed.

- [ ] **Step 5: Commit**

```bash
git add supabase/config.toml supabase/migrations/0001_init_platform.sql
git commit -m "feat(db): platform migration — extensions and service schemas"
```

---

### Task 6: GitHub Actions CI

**Files:**
- Create: `.github/workflows/ci.yml`

- [ ] **Step 1: Write the CI workflow**

Create `.github/workflows/ci.yml`:

```yaml
name: CI

on:
  push:
    branches: [ main ]
  pull_request:

jobs:
  backend:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: backend
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 25
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '25'
          cache: maven
      - name: Build and test
        run: mvn -B verify
```

- [ ] **Step 2: Verify it parses locally (optional but recommended)**

Run: `mvn -f backend/pom.xml -B verify`
Expected: BUILD SUCCESS — this mirrors exactly what CI runs.

- [ ] **Step 3: Commit and push**

```bash
git add .github/workflows/ci.yml
git commit -m "ci: build and test backend on push and PR"
git push origin main
```

- [ ] **Step 4: Confirm CI is green**

Run: `gh run watch` (or check the Actions tab).
Expected: the `backend` job completes successfully.

---

### Task 7: Developer onboarding (`.env.example` + README dev section)

**Files:**
- Create: `.env.example`
- Modify: `README.md` (replace the "Getting started" section)

- [ ] **Step 1: Create `.env.example`**

Create `.env.example` (local values match Supabase CLI defaults; **never** create a real `.env` in git):

```bash
# ── Supabase (local dev = Supabase CLI stack defaults) ──
# DB via the local stack (port 54322). In prod, use the Supavisor session pooler (port 5432).
GHR_DB_URL=jdbc:postgresql://127.0.0.1:54322/postgres
GHR_DB_USER=postgres
GHR_DB_PASSWORD=postgres

# Supabase Auth JWKS (local stack API on 54321). In prod: https://<ref>.supabase.co/auth/v1/.well-known/jwks.json
GHR_JWKS_URI=http://127.0.0.1:54321/auth/v1/.well-known/jwks.json

# ── Redis (L2 cache) — local container in dev, Upstash in prod ──
GHR_REDIS_URL=redis://127.0.0.1:6379

# ── Frontend origin allowed by the gateway CORS policy ──
GHR_CORS_ALLOWED_ORIGIN=http://localhost:3000
```

- [ ] **Step 2: Replace the README "Getting started" section**

In `README.md`, replace the existing `## Getting started` section (the placeholder note) with:

```markdown
## Getting started (local dev)

**Prerequisites:** JDK 25, Maven 3.9+, Docker, Supabase CLI, Node 20.9+ (frontend, later phases).

```bash
# 1. Start the Supabase local stack (Postgres + Auth + Realtime) and apply migrations
supabase start
supabase db reset

# 2. Build and test the backend
mvn -f backend/pom.xml verify

# 3. Run a service (tracker)
cp .env.example .env   # then export, or use your IDE's env support
mvn -f backend/pom.xml -pl tracker-service spring-boot:run
# health: http://localhost:8081/actuator/health
```

See [`docs/plans/`](docs/plans/) for the phased build and [`docs/specs/`](docs/specs/) for the design.
```

- [ ] **Step 3: Final verify**

Run: `mvn -f backend/pom.xml verify`
Expected: BUILD SUCCESS.

- [ ] **Step 4: Commit and push**

```bash
git add .env.example README.md
git commit -m "docs: developer onboarding (.env.example + README dev guide)"
git push origin main
```

---

## Phase 1 exit criteria (verify all)

- [ ] `mvn -f backend/pom.xml verify` → BUILD SUCCESS, all tests pass.
- [ ] `tracker-service` starts and `GET /actuator/health` returns `UP` with an `X-Correlation-Id` response header.
- [ ] `supabase db reset` applies `0001_init_platform`; `\dn` shows `epi`, `outbreaks`, `app`, `ingestion`; `postgis` + `pgmq` extensions present.
- [ ] CI (`.github/workflows/ci.yml`) is green on `main`.
- [ ] No secrets or build artifacts tracked (`git status` clean of `target/`, `.env`); commits carry **no AI/co-author trailer**.

## Notes for the implementer
- **Package base is `com.ghr`** everywhere; the tracker app scans `com.ghr` so `common` beans load. Keep this convention for all services.
- **`common` is a library** (repackage skipped). Services are executable apps (repackage on).
- **TDD discipline:** never write implementation before its failing test in Tasks 2–4. Tasks 1, 5, 6, 7 are scaffolding/DDL/CI and use the build/CLI as their verification instead of unit tests.
- When Phase 1 exits green, request the **Phase 2** detailed plan — it will be written against this real skeleton.
