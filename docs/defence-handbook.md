# Final-year project defence handbook

**Student / project owner: Solomon Wahinya**

Use the [installation guide](vscode-localhost.md) and [SDLC report](student-sdlc-report.md). Practise on your laptop and record what you personally verify.

## Five-minute presentation structure

**Opening:** “My project monitors suspected water loss in a laboratory section using inlet and outlet measurements. A sustained unexplained difference is an alert condition, but calibration error, transients or unmeasured consumption can also produce it.”

**Objectives/scope:** Explain authenticated ingestion, calibrated calculations, persistent detection, live monitoring and evaluation. State ESP32/two-YF-S201 as the intended hardware and SIMULATOR as the current software demonstration source.

**Architecture:** Source → authenticated paired API → MySQL transaction/calculations/detection → committed alert/job → live dashboard and separate notification worker. Explain why the backend owns calculations.

**Method:** Explain iterative/incremental SDLC and show the requirements/design/test links. Work through 45/36 pulses at K=450 over one second: 6/4.8 Lpm, 0.02 L difference. Explain threshold, persistence and clearing hysteresis.

**Demonstration:** Show startup/readiness, labelled source, live measurements, sustained imbalance, alert/acknowledgement, recovery and history. A 65-second scenario and cold build take extra time; either start them before speaking and say so, or allocate additional demonstration time.

**Conclusion:** Describe software evidence and the remaining laptop/hardware/notification evaluation. Explain your actual contributions and documented assistance accurately.

## Live demonstration from VS Code

Complete the installation guide first. Build once with internet beforehand; start MySQL, verify private credentials and run the whole scenario before presentation.

1. File → Open Folder → select the root containing pom.xml, mvnw.cmd, src and scripts.
2. Terminal → New Terminal → PowerShell. Run java --version, javac --version and py -3 --version. Explain Java runs the backend, Python sends simulated measurements and VS Code edits code.
3. Start the existing installation:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-local.ps1
```

Use -FirstRun only for the initial empty-account setup in the manual. Enter the database password privately, wait for Started WaterLeakApplication and keep this terminal open.

4. Open http://127.0.0.1:8080/ and sign in. In a second terminal:

```powershell
Invoke-RestMethod http://127.0.0.1:8080/actuator/health/readiness
```

UP demonstrates the running backend; opening an HTML file alone does not.

5. Confirm lab-simulator is registered/active, both synthetic calibration factors and detection configuration are present, and effective-time boundaries have passed. For a fresh installation follow the exact Administration steps in the setup guide.
6. Run in a second terminal:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-simulator.ps1 -DeviceId lab-simulator
```

Enter its private device key. Explain that it differs from the dashboard password.

7. Watch the 65-second recovery scenario: normal → pending → suspected loss → recovery pending → normal as evidence develops. Detection deliberately takes longer than chart updates.
8. Open Alerts; acknowledge an event and explain this does not establish recovery. SIMULATED delivery is not actual Telegram/SMS delivery.
9. Open History & reports, select the same source/device and a period containing the run. Explain signed totals, coverage, gaps and CSV.
10. Stop the simulator. After the stale interval explain offline/unknown quality, which does not establish recovered water flow.
11. Stop the backend with Ctrl+C, restart and show retained history. Never delete the database or manufacture alert recovery to demonstrate success.

## Trace one reading through code

Use Ctrl+P for files and Ctrl+Shift+F for state/endpoint names.

| File under src/main/java/ke/solomon/waterleak unless stated | Explain |
| --- | --- |
| simulator/simulator.py at project root | Counts, boot ID, sequence, interval and submission |
| telemetry/Telemetry.java | Authentication, atomicity, retries, neighbour checks and timing |
| telemetry/PulseMath.java | Pulses → litres → Lpm; derive the 60000 unit conversion |
| monitoring/Monitor.java | Complete valid windows, persistence, hysteresis and durable alerts |
| reports/ReportWindow.java | Whole-interval boundaries and incomplete coverage |
| live/LiveEvents.java | After-commit publication; socket failure does not undo storage |
| notifications/Outbox.java | Leases and bounded retries outside ingestion |
| src/main/resources/static/assets/app.js at project root | Displays backend values and role-aware screens |
| src/main/resources/db/migration at project root | Tables, keys and append-only schema evolution |

## Likely examiner questions

| Question | Answer to explain in your words |
| --- | --- |
| What did you contribute? | Actual problem/scope/hardware decisions and personally completed work; use the contribution record and acknowledge assistance accurately. |
| Why two sensors? | One flow measurement cannot independently establish inlet/outlet balance. |
| Does imbalance prove a leak? | No; bias, air, transients or unmeasured consumption can also cause it. |
| Can it locate the leak? | It identifies suspected loss within a section, not an exact point. |
| Why flow-only? | Bounded objective and cost; pressure-based diagnosis is excluded. |
| What makes it IoT? | The design connects a measurement device through a network API to monitoring. Simulator evidence alone is not completed physical integration. |
| Flow versus volume? | L/min versus litres over a defined interval. |
| Why preserve negative differences? | Discarding them biases accumulated loss upwards. |
| Why persistence/hysteresis? | Reject brief excursions and reduce repeated switching near a threshold. |
| What prevents duplicates? | Device + boot + sequence identity; equal retries add nothing, conflicts reject. |
| What if Wi-Fi fails? | Mark offline and reset continuity; physical firmware buffering needs its own implementation/evidence. |
| Why backend calculations? | Consistent authoritative results across detector, UI and reports. |
| Why MySQL? | Durable relational history, constraints and atomic writes; actual capacity depends on storage and retention. |
| Data at 1 Hz? | 86,400 intervals/day/device; measure bytes including indexes/results. |
| Why JDBC with JPA dependencies? | Domain services use explicit SQL/locks; foundation metadata mapping validates its schema. |
| Is acknowledgement resolution? | No; acknowledgement records awareness, recovery needs valid clearing evidence. |
| What after restart? | Committed MySQL records persist; pending evidence resets and active events require fresh evidence. |
| Can notifications fail? | Yes; jobs retain outcomes/retries, provider acceptance does not prove a user read it. |
| Which tests prove physical accuracy? | None of the simulator tests. Known-volume and controlled physical trials are needed. |
| Why iterative SDLC? | Verified increments address risks and hardware uncertainty while retaining traceability. |
| What is localhost? | Laptop loopback; Java serves port 8080, MySQL normally uses separate port 3306. |
| Can ESP32 use localhost? | Its localhost means itself; later LAN use needs laptop LAN address, binding and firewall configuration. The local launcher binds loopback. |
| Can you modify something? | Make a real understood change, rebuild, show it and explain the scope. |
| Is everything complete? | Distinguish software checks, laptop installation, live notifications and physical evaluation. |

## Practical understanding exercise

In a practice branch or copied working folder, locate the existing title in src/main/resources/static/index.html and change it to your laboratory name. Rebuild through the launcher, reload and show the tab title. Explain why presentation changes but detection does not. Undo or commit deliberately. This exercise is not claimed already completed.

Calculate the 45/36-pulse example by hand, read CalculationTest.java and PulseMath.java, then run:

```powershell
.\mvnw.cmd -B -ntp test
py -3 -m unittest discover -s simulator
```

Explain expected units before running tests. Do not alter thresholds merely to force evaluation success.

## Rehearsal checklist

- [ ] Start MySQL/Java from a fresh terminal without help.
- [ ] Identify correct branch/root and each runtime.
- [ ] Register/configure a simulator and obtain readings.
- [ ] Explain loss, acknowledgement, recovery, offline and history.
- [ ] Trace an interval and calculate units by hand.
- [ ] Explain a failed check without inventing success.
- [ ] Record actual personal contributions and remaining work.
- [ ] Match report claims to saved evidence and source labels.
