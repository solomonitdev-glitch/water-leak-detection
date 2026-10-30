# Hardware integration boundary

Only one physical flow sensor is available. Two appropriate sensors and a controlled rig are prerequisites for physical inlet/outlet comparison. No firmware is generated in task 000 and no hardware is claimed calibrated or connected.

External Python simulator comes first, using standard-library HTTP with the same [telemetry API](05-api.yaml) as a later ESP32. It must authenticate as a registered SIMULATOR, label all outputs, preserve seed/scenario/config versions, carry fractional expected pulses between intervals, and support the scenarios in [test plan](08-test-plan.md). It may not insert database records or bypass calculations.

Future ESP32 adapter registers as PHYSICAL and owns paired cumulative counters on a monotonic boot clock. Snapshot both channels consistently at interval boundaries. New boot UUID on restart/reset/wrap; retry buffers preserve original identity, interval counters, clock evidence and BACKLOG mode. No counter/time rewrite on resend. Observe numeric/body/batch bounds from [architecture](03-architecture.md); no ambiguous first-interval baseline. If wall clock is untrusted, retain data as uncertain rather than invent acquisition time; validate clock synchronisation and quantified uncertainty before live detection.

Physical experiment plan: identify sensor model/range and wiring/electrical compatibility; measure each channel's pulses against independently collected known volume over repeated flow levels; record raw pulses, reference instrument/uncertainty, timing, temperature/rig conditions, K per sensor, valid range and repeatability. Characterise zero/low-flow, stopped counter ambiguity and paired timing. Establish thresholds only from evidence, version changes and keep simulation separate. Compare physical paired series only after both sensors and timing are validated. No pressure, exact leak-location inference or automatic actuator control is added.

Hardware acceptance remains PENDING: safe rig/wiring review, second sensor, reference volume experiments, measured accuracy and controlled loss/recovery/offline runs. Simulator success proves software behaviour only.

