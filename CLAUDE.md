# CLAUDE.md — project standing instructions

Project: **Global Health Radar** — enterprise-grade microservices global disease tracker (Next.js + Spring Boot 4 / Java 25 + Supabase). Design: [`docs/specs/2026-06-03-global-health-radar-design.md`](docs/specs/2026-06-03-global-health-radar-design.md). Decisions: [`docs/adr/`](docs/adr/).

## Commit & authorship rules (HARD RULES — non-negotiable)

1. **Never add AI/co-author trailers to commit messages.** Do NOT append `Co-Authored-By: Claude ...`, `Generated with ...`, or any AI-attribution line. This repository is **single-owner (Jayanth-reflex)** and its history must read as such.
2. **Never add AI attribution to PR descriptions, issues, or release notes.** Same reason.
3. **Author identity** on every commit: `Jayanth-reflex <jayanthreddy268.jr@gmail.com>`. Do not change the author/committer.
4. **Commit messages:** conventional-commit style (`type: subject`), imperative mood, concise body explaining *why*. Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `build`, `ci`.

## Workflow rules

5. **Never commit secrets or build artifacts.** No `.env`, no `target/`, no `node_modules/`, no compiled classes/jars. (`.gitignore` enforces this — keep it current.)
6. **Branch off `main`** for changes; only commit/push when asked.
7. Keep the architecture aligned with the ADRs. If a change contradicts an ADR, write a new ADR superseding it rather than silently diverging.
