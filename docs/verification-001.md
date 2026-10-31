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
| Schema mismatch | PASS in [CI run 41022064103](https://github.com/solomonitdev-glitch/water-leak-detection/actions/runs/41022064103), commit `852a402`: missing mapped column prevents startup; restored column permits startup |
| Backup/restore, broader operations | NOT YET DONE |

Test guard accepts only `jdbc:mysql://127.0.0.1:<port>/water_leak_foundation_test`. Credentials are explicit `MYSQL_TEST_*` variables and override application environment values only inside the test context. Two application starts must retain exactly one successful migration and the metadata row. Health tests check no component details and denial of unrelated routes.

CI uses a fresh official `mysql:8.4.13` service, Temurin 17.0.21+9, Maven Wrapper and `-Pmysql-it verify`. A second step stops that service while the packaged application runs and requires readiness 503 with liveness 200. The second CI run succeeded: **2 integration tests, 0 failures, 0 errors, 0 skipped**, plus the database-outage shell check. This remains integration evidence, not vendor certification. Local link check: 23 Markdown files, 59 links, zero broken targets. No full-product or Windows acceptance is claimed.
