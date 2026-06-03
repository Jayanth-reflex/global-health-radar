# Phase 2 — Data Model & Ingestion Implementation Plan

> **For agentic workers:** Execute task-by-task with TDD (failing test → minimal code → green → commit). Builds on the Phase 1 skeleton (`ghr-parent`, `ghr-common`, JDK 25 / Spring Boot 4.0 / Spring Cloud 2025.1). Steps use `- [ ]` checkboxes.

**Goal:** Add the `ingestion-service`, the `epi`/`outbreaks`/`ingestion` data model (Flyway-managed), and the three source connectors (OWID, WHO DON, WHO FluNet) that populate the database on a schedule, with a transactional outbox.

**Architecture:** `ingestion-service` is a Spring Boot app with Spring Data JPA + Flyway. Flyway owns the table DDL (schema-qualified, self-contained so it also runs on a bare PostGIS Testcontainer). Connectors are `@HttpExchange` clients tested against WireMock fixtures; integration tests use Testcontainers PostGIS. Idempotent upserts keyed on natural keys. New outbreaks write an outbox row in the same transaction.

**Tech additions:** Spring Data JPA · Flyway (`flyway-core` + `flyway-database-postgresql`) · PostgreSQL driver · Testcontainers (`spring-boot-testcontainers`, `postgresql`, `junit-jupiter`) · WireMock · Resilience4j.

**Prereqs:** Docker running (Testcontainers + local Supabase). JDK 25 via `JAVA_HOME="$(ls -d ~/jdks/jdk-25*/Contents/Home|head -1)"`.

---

### Task 2.1 — `ingestion-service` module + Flyway data model

**Files:**
- Modify: `backend/pom.xml` (add `<module>ingestion-service</module>`)
- Create: `backend/ingestion-service/pom.xml`
- Create: `backend/ingestion-service/src/main/java/com/ghr/ingestion/IngestionApplication.java`
- Create: `backend/ingestion-service/src/main/resources/application.yml`
- Create: `backend/ingestion-service/src/main/resources/db/migration/V1__core_schema.sql`
- Test: `backend/ingestion-service/src/test/java/com/ghr/ingestion/MigrationIT.java`

**V1 DDL** (self-contained; idempotent on Supabase where schemas/extensions already exist):

```sql
create schema if not exists extensions;
create extension if not exists postgis with schema extensions;
create schema if not exists epi;
create schema if not exists outbreaks;
create schema if not exists ingestion;

create table if not exists epi.country (
    id         bigint generated always as identity primary key,
    iso3       char(3) not null unique,
    iso2       char(2),
    name       text   not null,
    region     text,
    who_region text,
    population bigint,
    geom       extensions.geometry(MultiPolygon, 4326),
    centroid   extensions.geometry(Point, 4326)
);

create table if not exists epi.disease (
    id          bigint generated always as identity primary key,
    slug        text not null unique,
    name        text not null,
    category    text,
    description text
);

create table if not exists epi.metric (
    id          bigint generated always as identity primary key,
    disease_id  bigint not null references epi.disease(id),
    country_id  bigint references epi.country(id),
    metric_date date   not null,
    metric_type text   not null,
    value       double precision,
    per_capita  double precision,
    source      text   not null,
    ingested_at timestamptz not null default now(),
    constraint uq_metric unique nulls not distinct
        (disease_id, country_id, metric_date, metric_type, source)
);

create or replace view epi.metric_latest as
select distinct on (disease_id, country_id, metric_type)
       disease_id, country_id, metric_type, metric_date, value, per_capita, source
from epi.metric
order by disease_id, country_id, metric_type, metric_date desc;

create table if not exists outbreaks.outbreak_alert (
    id            bigint generated always as identity primary key,
    don_id        text not null unique,
    title         text not null,
    summary       text,
    disease_slug  text,
    country_codes text[],
    who_region    text,
    url           text,
    published_at  timestamptz,
    ingested_at   timestamptz not null default now()
);

create table if not exists ingestion.source (
    id            bigint generated always as identity primary key,
    name          text not null unique,
    enabled       boolean not null default true,
    schedule_cron text,
    last_run_at   timestamptz,
    last_status   text,
    cursor        jsonb
);

create table if not exists ingestion.job_run (
    id            bigint generated always as identity primary key,
    source_name   text not null,
    started_at    timestamptz not null default now(),
    finished_at   timestamptz,
    status        text not null,
    rows_upserted integer,
    error         text
);

create table if not exists ingestion.outbox (
    id             bigint generated always as identity primary key,
    aggregate_type text not null,
    aggregate_id   text not null,
    event_type     text not null,
    payload        jsonb not null,
    created_at     timestamptz not null default now(),
    processed_at   timestamptz
);
```

**`application.yml`** (datasource + Flyway; JPA validates, Flyway owns DDL):

```yaml
spring:
  application:
    name: ingestion-service
  threads:
    virtual:
      enabled: true
  datasource:
    url: ${GHR_DB_URL:jdbc:postgresql://127.0.0.1:54322/postgres}
    username: ${GHR_DB_USER:postgres}
    password: ${GHR_DB_PASSWORD:postgres}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true
    locations: classpath:db/migration
    schemas: ingestion
    default-schema: ingestion
server:
  port: 8082
management:
  endpoints:
    web:
      exposure:
        include: health,info
```

**Test** — `MigrationIT` boots the context against a PostGIS Testcontainer (Flyway runs) and asserts the core tables exist:

```java
@SpringBootTest
@Testcontainers
class MigrationIT {

    @Container
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"));

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", db::getJdbcUrl);
        r.add("spring.datasource.username", db::getUsername);
        r.add("spring.datasource.password", db::getPassword);
    }

    @Autowired
    DataSource dataSource;

    @Test
    void migrationsCreateCoreTables() throws Exception {
        try (var c = dataSource.getConnection();
             var rs = c.createStatement().executeQuery(
                 "select count(*) from information_schema.tables " +
                 "where table_schema in ('epi','outbreaks','ingestion')")) {
            rs.next();
            assertThat(rs.getInt(1)).isGreaterThanOrEqualTo(6);
        }
    }
}
```

**Steps:** write the failing `MigrationIT` → run (fails: no module/app) → add module to parent, write pom + `IngestionApplication` (`@SpringBootApplication(scanBasePackages="com.ghr")`) + `application.yml` + `V1__core_schema.sql` → run `mvn -pl ingestion-service verify` (Testcontainers spins PostGIS, Flyway applies, green) → commit `feat(ingestion): module + core schema migration`.

---

### Task 2.2 — JPA entities + repositories

**Files:** `com.ghr.ingestion.domain.{Country,Disease,Metric,OutbreakAlert,JobRun,OutboxEvent}` + `com.ghr.ingestion.repo.*Repository`.

- Entities `@Entity @Table(schema="epi"/"outbreaks"/"ingestion", name=...)`; `Metric` maps the natural-key columns; `geom`/`centroid` omitted from JPA for now (handled by native queries in tracker) or mapped as read-only `@Column(insertable=false,updatable=false)`.
- Repositories extend `JpaRepository`. Add `MetricRepository.upsert(...)` via `@Modifying @Query(nativeQuery=true)` `insert ... on conflict on constraint uq_metric do update set value=excluded.value, per_capita=excluded.per_capita, ingested_at=now()`.
- **TDD/IT (Testcontainers):** insert a metric twice with the same natural key → assert exactly one row, value updated (idempotent upsert). Insert a global metric (country_id null) twice → one row (verifies `nulls not distinct`).
- Commit `feat(ingestion): entities + idempotent metric upsert`.

---

### Task 2.3 — Country + disease seed

**Files:** `db/migration/V2__seed_disease_catalog.sql` (canonical diseases: mpox, cholera, measles, polio, influenza, covid — slug, name, category) + a `CountrySeeder` (`ApplicationRunner`) that loads ISO-3166 countries from a bundled `countries.json` resource (iso3, iso2, name, region) — geometry deferred to a later task / loaded from a Natural Earth GeoJSON in `resources`.
- **Test:** after seed, `disease` has ≥6 rows; `country` has ~200 rows (count assertion).
- Commit `feat(ingestion): seed disease catalog and countries`.

---

### Task 2.4 — OWID connector (first source)

**Files:** `com.ghr.ingestion.source.owid.{OwidClient,OwidCsvParser,OwidIngestionJob}` + WireMock test + fixture `src/test/resources/fixtures/owid-monkeypox.csv`.

- `OwidClient` = `@HttpExchange` interface over `RestClient` fetching `https://ourworldindata.org/grapher/{slug}.csv`.
- `OwidCsvParser` parses the OWID grapher CSV (`Entity,Code,Day,<value cols>`) → `MetricRow(diseaseSlug,iso3,date,type,value)`. **TDD:** parse the fixture → assert N rows, correct mapping.
- `OwidIngestionJob.run(disease)` → fetch + parse + resolve country by iso3 + upsert metrics + write `job_run`. **IT (WireMock + Testcontainers):** stub the CSV endpoint, run job, assert metrics rows present and a `job_run` row with status `SUCCESS`.
- Commit `feat(ingestion): OWID connector + ingestion job`.

> Capture the fixture from the real endpoint once: `curl -s "https://ourworldindata.org/grapher/monkeypox-confirmed-cases.csv" > .../owid-monkeypox.csv` (record, then commit the fixture for offline tests).

---

### Task 2.5 — WHO Disease Outbreak News connector + outbox

**Files:** `com.ghr.ingestion.source.whodon.{WhoDonClient,WhoDonMapper,WhoDonIngestionJob}` + fixture `who-don.json`.

- `WhoDonClient` fetches `https://www.who.int/api/news/diseaseoutbreaknews` (OData JSON).
- `WhoDonMapper` → `OutbreakAlert` (don_id, title, summary, disease_slug best-effort, country_codes, published_at, url).
- `WhoDonIngestionJob` upserts by `don_id`; **on a new alert, writes an `ingestion.outbox` row (event_type `outbreak.created`) in the same `@Transactional` method** (transactional outbox).
- **IT:** stub endpoint, run twice → second run inserts no duplicates; exactly one outbox row per new alert.
- Commit `feat(ingestion): WHO DON connector + transactional outbox`.

---

### Task 2.6 — WHO FluNet connector

**Files:** `com.ghr.ingestion.source.flunet.{FluNetClient,FluNetCsvParser,FluNetIngestionJob}` + fixture `flunet.csv`.
- Parse weekly flu/RSV/COVID counts → `epi.metric` (per-country, weekly date). TDD parser + IT job. Commit `feat(ingestion): WHO FluNet connector`.

---

### Task 2.7 — Scheduling + resilience

**Files:** `com.ghr.ingestion.schedule.IngestionScheduler` (`@Scheduled` per source: OWID daily, WHO DON hourly, FluNet weekly) + Resilience4j config.
- Add `spring.main.keep-alive=true` (virtual-thread daemon caveat). Wrap each external call with Resilience4j circuit breaker + retry + timeout (`@CircuitBreaker`, `@Retry`). Make schedules cron-configurable via properties; disable in tests (`ghr.ingestion.scheduling.enabled=false`).
- **Test:** scheduler bean wiring; a Resilience4j retry test (client throws then succeeds → retried).
- Commit `feat(ingestion): scheduling + Resilience4j on external calls`.

---

### Task 2.8 — Outbox relay → pgmq

**Files:** `com.ghr.ingestion.outbox.{OutboxRelay,...}`.
- A scheduled relay reads unprocessed `ingestion.outbox` rows, sends each to a **pgmq** queue (`select pgmq.send('outbreak_events', payload)`), marks `processed_at`. (pgmq is created by the platform/Flyway migration; for the relay IT use the local Supabase stack or a Testcontainer with pgmq installed.)
- **IT:** insert outbox row → run relay → assert message enqueued (`pgmq.read`) and row marked processed.
- Commit `feat(ingestion): outbox relay to pgmq queue`.

> Note: stock `postgis/postgis` lacks pgmq. For this task's IT, either (a) run against the local Supabase DB, or (b) build a small Testcontainer image with pgmq. Decide at execution; document the choice.

---

### Task 2.9 — Manual trigger endpoint + actuator

**Files:** `com.ghr.ingestion.web.IngestionController` — `POST /internal/ingest/{source}` (admin/internal only; not exposed via gateway) to trigger a source on demand; returns the `job_run` summary. `@WebMvcTest` slice test.
- Commit `feat(ingestion): manual ingest trigger endpoint`.

---

### Task 2.10 — Phase 2 wrap

- Full `mvn -f backend verify` green (all modules, all ITs).
- Run the OWID + WHO DON jobs against the **local Supabase** once; confirm `epi.metric` + `outbreaks.outbreak_alert` populated.
- Update README (ingestion run notes). Commit `docs: phase 2 ingestion notes`.

## Phase 2 exit criteria
- [ ] `ingestion-service` boots; Flyway applies `epi`/`outbreaks`/`ingestion` tables (Testcontainers IT green).
- [ ] Idempotent `metric` upsert proven (incl. global `nulls not distinct`).
- [ ] OWID + WHO DON + FluNet connectors parse fixtures and populate the DB (WireMock + Testcontainers ITs green).
- [ ] New WHO outbreak writes a transactional outbox row; relay enqueues to pgmq.
- [ ] Scheduling + Resilience4j wired; full reactor `verify` green; no secrets/artifacts committed.
