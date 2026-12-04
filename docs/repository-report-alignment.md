# Repository and academic-report alignment

Reviewed against the runnable software branch before promoting it to `main`.

## Confirmed software baseline

The repository contains the Java/Spring Boot application, MySQL migrations, browser dashboard, simulator, Maven wrapper, tests, setup scripts and project documentation. The current device ingestion contract is an authenticated batch endpoint at `POST /api/v1/telemetry/batches`; it uses device identity, source type, boot ID, sequence numbers, interval boundaries and paired pulse counters. Calibration and monitoring are versioned by the backend.

## Boundaries that remain

- The repository does not currently contain `firmware/esp32/WaterLeakMonitor.ino`.
- The README and limitations document explicitly state that board-specific firmware, safe wiring, physical calibration and hydraulic bench trials remain unverified.
- Automated software checks and simulator output are not physical sensor accuracy evidence.
- Live Telegram delivery and the student's actual laptop installation require separate acceptance.

## Academic report

The Word report supplied separately is retained as a companion document, but it contains references to an absent firmware source file and an older simplified API/detection description. Its supervisor fields have been updated to Victor Rotich. The report should not be called code-matched/final until those sections, software version details, tests and actual physical results are reconciled with this repository revision. No physical measurements have been fabricated.

## Branch handling

The previous `main`, `work`, `docs/codex-build-pack` and `implementation/software-foundation` refs are retained as historical checkpoints. Only the default `main` pointer is promoted to the integrated software tree; no old branch or commit history is deleted.
