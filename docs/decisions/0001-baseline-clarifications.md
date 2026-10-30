# ADR 0001: Baseline clarifications

Status: accepted planning clarification.

## Source and precedence

The source is the Notion software blueprint:
https://app.notion.com/p/407726cb07b78185bbe7e19bd105fc97

This ADR overrides the copied blueprint only in the areas below. Keep one authoritative statement for each requirement when splitting the blueprint into topic documents.

## Dependency versions

The earlier Spring Boot 4.1.2 proposal is NOT a verified release/support decision. Do not copy it into a generated build merely because it appears in the planning narrative or example master prompt.

Task 000 must verify an actually available, appropriately supported Java-17-compatible Spring Boot release and compatible Maven, Flyway/MySQL and browser dependencies against official documentation/artifact sources. Record a dated dependency matrix and exact pins. Do not infer current release availability from an AI response. If verification is unavailable, mark the row blocked; defer build generation.

The intended Java/MySQL/UI architecture remains unchanged unless a justified ADR records a necessary correction.

## Hardware availability and claims

One physical flow sensor currently available; two measurement points still required for the intended physical inlet/outlet comparison. Software uses two simulated channels now. No claim of physically measured loss or purchased complete hardware.

Telegram replaces required SMS; Gmail excluded. Physical thresholds/calibration await experiments. Synthetic defaults are demonstration inputs.

## Interface refinements to resolve in task 000

- Self-contained paired interval counters are the intended telemetry contract, not ambiguous cumulative totals without an interval baseline.
- Define partial-window reporting boundaries, gaps, historical/replayed sample classification and clock uncertainty explicitly.
- Define one atomic batch/idempotency policy: conflicting duplicates or invalid new samples reject the batch without partial business effects.
- Prefer durable database job naming consistently: notification_jobs (outbox pattern).
- No numeric performance or hardware accuracy claim is a measured result until evidence exists.

