# Task 000 — Review and structure the documentation baseline

## Outcome

A consistent repository-local specification that lets later coding tasks operate without access to chat or Notion. Documentation only.

## Read first

README.md, AGENTS.md, docs/decisions/0001-baseline-clarifications.md and docs/software-blueprint.md.

## Work

1. Inventory the repository. Preserve existing user work.
2. Review the full blueprint, extracting requirements and unresolved contradictions.
3. Create docs/01-project-definition.md through docs/10-hardware-integration.md as planned in blueprint section 8. Use valid OpenAPI YAML for docs/05-api.yaml rather than a prose-only API placeholder.
4. Keep the large blueprint as historical planning source; point readers to the new authoritative topic documents. Avoid conflicting duplicated requirements.
5. Create docs/dependencies.md with exact verified versions, Java compatibility, official evidence links, verification date and unresolved items. Do not trust the earlier proposed Spring Boot version.
6. Add a requirement-to-acceptance/test-plan mapping. No tests are implemented yet.
7. Fully specify telemetry DTO, integer units/ranges, clock trust, counter continuity, idempotency, atomic rejection and response/error examples.
8. Define source isolation, duration-weighted aggregation, report boundary handling/coverage, detection timing, invalid intervals, restart treatment and durable state.
9. Translate UI outlook into screen-level states and interactions.
10. Prepare docs/tasks/001-application-foundation.md with bounded outcome, prerequisites, files, acceptance and verification. Do not implement it.
11. Update docs/file-map.md and docs/progress.md; flag unavailable dependency verification truthfully.

## Acceptance

- Scope consistently omits pressure, Gmail, ML and mandatory paid SMS.
- Two simulated channels do not imply two physical sensors are owned.
- Roles and security rules agree across UI/API.
- OpenAPI defines concrete schemas, auth, success and errors, with reusable components.
- Valid example interval K=450 and 45 pulses in 1 s produces 0.1 L and 6 L/min.
- Exact retry does not double count; changed same-ID payload is a conflict.
- Missing/uncertain data cannot silently become zero or normal.
- Historical/replayed data cannot become freshly acquired live data or trigger notification floods.
- Dependency status is evidenced or explicitly blocked.
- Markdown links resolve locally; topic docs match file map.
- No executable product code, migrations or generated build added.

## Verification and report

Run available documentation/link/YAML checks; if no parser exists report manual checks and their limits. Do not claim OpenAPI validation without running a suitable validator. Report corrections, changed files, actual checks and unresolved blockers.

## Codex instruction

Implement this task only on a working branch and present changes for review. Do not merge or start task 001 automatically.

