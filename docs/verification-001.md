# Foundation verification

Date: 2026-10-30. Implementation checkpoint, not a product-completion claim.

## Delivered

Minimal Java 17 Spring Boot application; Maven Wrapper; external MySQL credentials; Flyway V1 minimal metadata schema; Hibernate validation; restricted health exposure; a guarded real-MySQL integration test and CI database-outage check.

Only liveness and readiness are publicly permitted. All other routes are denied; no default account is generated. Session authentication and API contract implementation are future slices.

## Evidence so far

| Check | Result |
| --- | --- |
| Temurin 17.0.21+9 download | SHA256 matches official release checksum |
| Maven 3.9.16 download | SHA512 matches Maven Central |
| Wrapper 3.3.4 generation | PASS; only-script distribution, Maven ZIP checksum verified and SHA256 pinned |
| Java source and integration-test compilation | PASS |
| Executable JAR packaging and resolved dependency tree | PASS |
| Locally executed application tests | None locally; real tests execute independently in GitHub Actions |
| MySQL 8.4.13 binary | Version command PASS; isolated data-directory initialization PASS |
| MySQL local server startup | BLOCKED: Unix socket creation denied by runtime, including `/tmp` |
| Migration, restart, health access, outage | PASS in [CI run 41021679380](https://github.com/solomonitdev-glitch/water-leak-detection/actions/runs/41021679380), commit `2c1dba0`: 1 integration test, 0 failures/errors/skips; outage step passed |
| Windows execution | NOT YET DONE; PowerShell instructions are supplied but untested |
| Schema mismatch | Additional guarded missing-column test added after first green run; subsequent CI result pending |
| Backup/restore, broader operations | NOT YET DONE |

Test guard accepts only `jdbc:mysql://127.0.0.1:<port>/water_leak_foundation_test`. Credentials are explicit `MYSQL_TEST_*` variables and override application environment values only inside the test context. Two application starts must retain exactly one successful migration and the metadata row. Health tests check no component details and denial of unrelated routes.

CI uses a fresh official `mysql:8.4.13` service, Temurin 17.0.21+9, Maven Wrapper and `-Pmysql-it verify`. A second step stops that service while the packaged application runs and requires readiness 503 with liveness 200. The first CI result was observed successful. The additional missing-column/schema-restoration test requires a subsequent successful run. This remains integration evidence, not vendor certification.
