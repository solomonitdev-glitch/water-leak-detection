# Measurement, reporting and detection rules

[Architecture](03-architecture.md) owns ingestion/time classification; [API](05-api.yaml) owns scalar wire bounds. All arithmetic is backend-authoritative. Core calculation, state-transition, coverage and durability checks now pass; see [implementation evidence](verification-software.md).

## Arithmetic and quality

For each channel: deltaN=endCount-startCount; V=deltaN/K litres; Q=60000*V/(endMs-startMs) L/min; signed difference=inletV-outletV. K must be positive finite and individually versioned. Use finite doubles internally with error tolerances in tests; round only for display (3 decimal litres, 2 decimal L/min); exports retain sufficient precision and raw/config references. Overflow/nonfinite calculations invalidate the result rather than returning NaN/Infinity.

K=450 and 45 pulses over 1000 ms gives 0.1 L and 6 L/min; 30 outlet pulses gives 0.066666… L and 4 L/min, signed difference 0.033333… L. Sixty such paired intervals give 6 L inlet, 4 L outlet and +2 L difference. Negative differences remain negative. Unequal durations: 0.1 L in 1 s plus 0.6 L in 3 s gives 0.7 L/4 s =10.5 L/min, not arithmetic mean of 6 and 12.

Quality is a set: VALID only when no excluding flags; UNCALIBRATED, BELOW_VALIDATED_RANGE, TIMING_UNCERTAIN, COUNTER_INCONSISTENT, GAP, SENSOR_SUSPECT, CONFIG_BOUNDARY as applicable. Invalid numeric/counter payloads are rejected; retained time/flow/config deficiencies are visible. Zero pulses cannot distinguish zero flow from sensor failure. Below-range intervals may be retained diagnostically but are excluded from authoritative paired coverage and detection. A sequence gap marks continuity unknown without invalidating an otherwise measurable standalone interval for reporting. Report validity and detection continuity are separate.

## Reporting periods and boundaries

All queries require from<to, UTC, half-open [from,to), deviceId and sourceType matching registry. Maximum range 31 days; bucket width 1–86400 s; maximum 2000 buckets, page size 1–200. Reject excess instead of silently truncating. Both calibrated channels must be valid over identical trusted acquisition intervals. Sum signed volumes using only complete intervals wholly contained in the query and bucket. Do not prorate a boundary-crossing sample: pulses have no subinterval timestamps. Return boundaryExcludedMs (union of excluded interval intersections), validCoverageMs (union of included valid paired intervals), gap ranges for the complement, and coverageFraction=validCoverageMs/(to-from). Gaps include partial boundaries/quality/missing intervals, with reasons. Buckets use the same full-interval rule; sum of bucket totals can differ from direct whole-range total if samples straddle bucket boundaries; expose excluded durations. Never sum overlapping sources or duplicate intervals.

Observed volumes and duration-weighted mean flow use included valid time only: mean=60000*sum(V)/validCoverageMs. WholePeriodVolume is null unless coverageFraction=1; validCoverageMs=0 gives observed volumes/means null, not fabricated zero. True measured zero is allowed only with valid calibration/range evidence. Time-uncertain records are searchable by receipt in diagnostics but do not acquire report timestamps. Historical trusted samples can contribute history/report volumes; they cannot alter past live alerts. Return provenance/version IDs or a paginated drill-down reference, min/max/mean for chart flow, and source labels. Export same semantics, units and exclusion metadata; escape CSV cells starting =,+,-,@ to prevent spreadsheet execution (numeric typed columns remain typed numbers).

## Synthetic defaults and evidence timing

Demonstration only: sample 1000 ms, window 5000 ms, stabilisation 10000 ms, trigger 10000 ms, recovery 10000 ms, stale 10000 ms, absolute 0.5 L/min, relative 0.1, clearing ratio 0.7, min_valid_lpm=1.0 for synthetic scenarios. Physical defaults are unvalidated and must not be used as calibration evidence.

Only continuous LIVE, trusted, valid same-source/boot/config intervals advance evidence. Window must be complete and contain whole intervals summing exactly windowMs; if a sample would require splitting at the boundary, wait until an exact whole-interval window exists (no interpolation). Restrict simulator's normal cadence to 1 s; arbitrary-duration data remains measurable but may have no eligible detection window. Duration-weighted flow=sum(V)*60000/windowMs. Rebuild window after every invalid interval, gap, source/config/boot change or restart.

At the end of 10 s valid stabilisation, enter NORMAL; stabilisation also fills the window but contributes no trigger evidence. For each subsequent interval with a complete valid trailing window, D=window inlet Q-window outlet Q and T=max(absolute,relative*inlet Q). If D>T, add only the NEW interval duration to pending evidence; otherwise reset it. At >=10 s pending evidence open exactly one loss episode. Equality to T does not trigger. During active loss, only D<clearing_ratio*T adds recovery evidence; equality breaks recovery. At >=10 s recovery, mark recovered; acknowledgement never changes condition. Threshold comparisons use unrounded values. Backlog/duplicates/uncertain timestamps contribute no evidence. A no-data timer sets offline once server-now-last eligible acquisition upper bound >=staleMs; receipt of backlog cannot restore fresh status.

| Current condition | Input | Result |
|---|---|---|
| STABILISING | 10 s fresh valid evidence | NORMAL; trigger timer remains zero |
| NORMAL/PENDING | D>T after stabilisation | PENDING, then SUSPECTED_LOSS at trigger duration |
| PENDING | D<=T | NORMAL; reset trigger |
| SUSPECTED_LOSS | D<0.7*T | RECOVERY_PENDING |
| RECOVERY_PENDING | D>=0.7*T | SUSPECTED_LOSS; reset recovery |
| RECOVERY_PENDING | complete recovery evidence | NORMAL; close condition, retain alert |
| Any | gap/invalid/offline/restart | QUALITY_UNKNOWN overlay; reset timers/window |
| QUALITY_UNKNOWN, active event | fresh stabilisation complete | Resume active loss; fresh recovery required |
| QUALITY_UNKNOWN, no active event | fresh stabilisation complete | NORMAL; fresh trigger required |

Connectivity, quality, acknowledgement and condition are separate fields. During unknown quality an active alert stays unresolved. On explicit source activation, detach the prior-source unresolved episode as specified in architecture; new-source recovery cannot close it. Same-source boot/restart retains the current episode and requires fresh recovery evidence. Persist alert and outbox with state, and require fresh stabilisation on restart; elapsed wall time alone never counts. Configuration change does not create a new duplicate loss episode or resolve an active one. Notifications are only for new committed live lifecycle transitions; no historical floods.
