# Run Waterline in VS Code on Windows

This is the first-install path for the implemented software. You do not need the ESP32 or sensors to run the dashboard and simulator. The app runs on your computer; GitHub stores its code. VS Code is the editor, Java runs the server, MySQL stores the records, and Python sends simulated device measurements.

## 1. Install the prerequisites once

| Tool | What to install / why |
| --- | --- |
| [VS Code](https://code.visualstudio.com/download) | Editor and integrated terminal |
| [Git for Windows](https://git-scm.com/downloads/win) | Download and update the private repository |
| [Eclipse Temurin JDK](https://adoptium.net/temurin/releases/?version=17) | Choose JDK **17**, Windows, your CPU architecture; enable JAVA_HOME and PATH options |
| [MySQL Community Server](https://dev.mysql.com/downloads/mysql/) | Choose **8.4 LTS**; tested patch is 8.4.13. Install the Windows server/configurator, start its local service, keep TCP port 3306, and choose your own administrator password |
| [Python](https://www.python.org/downloads/windows/) | Python 3.10+ for the simulator; enable the launcher/PATH option |

No separately installed Maven, Node.js, npm or frontend server is needed. The committed Maven Wrapper downloads its verified Maven distribution and dependencies on first build, so internet access is needed then. The browser's chart/STOMP libraries are served locally by the app.

Close and reopen VS Code after installing tools so its terminal receives the new PATH. Install Microsoft's **Extension Pack for Java** in VS Code's Extensions panel (`Ctrl+Shift+X`); the repository also recommends it. The extension's language-server runtime may differ from the project's Java 17 runtime; do not change the application's Java version to resolve an editor setting.

Check in **Terminal → New Terminal**, selecting PowerShell:

```powershell
git --version
java --version
javac --version
py -3 --version
```

`java` and `javac` must report 17. Python must report 3.10 or later. If Java differs, set JAVA_HOME to your actual JDK 17 installation in Windows Environment Variables, update PATH, and reopen VS Code. Never copy another computer's JDK path blindly.

## 2. Get the implemented branch

In a terminal opened in a parent directory such as Documents:

```powershell
git clone --branch implementation/software-foundation --single-branch https://github.com/solomonitdev-glitch/water-leak-detection.git
cd water-leak-detection
code .
```

Sign in through Git's normal GitHub authentication flow if requested. This repository is private. Do not paste a token or password into chat. Use **File → Open Folder** if `code` is not on PATH.

Open the folder containing `pom.xml`, `mvnw.cmd`, `src`, `scripts` and `docs`. Do not open only `src` or the parent Documents folder. Trust the folder only after confirming it is your repository. If you already cloned the project, preserve your edits; use `git status` before switching branches or pulling. Do not delete your existing folder to follow this guide.

Alternative without Git: on GitHub select `implementation/software-foundation` in the branch selector, then **Code → Download ZIP**. Extract it and open the extracted folder containing `pom.xml`. A ZIP has no Git history/update workflow. Do not download `main` by mistake: the implementation PR is still unmerged.

## 3. Create your local database once

Start MySQL's Windows service. Open the **MySQL Command Line Client**, or run this in PowerShell if `mysql` is on PATH:

```powershell
mysql --host=127.0.0.1 --port=3306 --user=root --password
```

Type your MySQL administrator password at its hidden prompt. If `mysql` is not recognised, use the installed Command Line Client or the executable in your actual MySQL installation's `bin` folder. Installing an editor extension alone does not install/start MySQL Server.

At the `mysql>` prompt, run these SQL statements on your new local installation:

```sql
CREATE DATABASE water_leak_dev CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'waterline'@'127.0.0.1' IDENTIFIED BY RANDOM PASSWORD;
GRANT ALL PRIVILEGES ON water_leak_dev.* TO 'waterline'@'127.0.0.1';
```

MySQL displays a generated password for `waterline`. Save it privately in your password manager; you will enter it at application startup. The app account receives rights only to this database, without global privileges or GRANT OPTION. The app does not use root. Do not commit the generated password, screenshot it for support, or put it in SQL/source files. `FLUSH PRIVILEGES` is not needed after CREATE USER/GRANT.

If the database/user already exists, stop and inspect it rather than dropping it. The launcher expects this exact database, username and loopback host. For a different existing setup, use the [manual runbook](runbook.md) and its process variables. Flyway creates application tables automatically at startup; do not create them manually or import the disposable CI fixtures.

## 4. First application start

In VS Code, **Terminal → New Terminal** at the project root:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-local.ps1 -FirstRun
```

The RemoteSigned policy is scoped to this child PowerShell process; it does not change your machine/user policy. If an organisation enforces a stricter policy, use the manual [PowerShell runbook commands](runbook.md) rather than changing organisation policy. For a downloaded ZIP marked as internet content, inspect the two launcher files and use Windows file Properties → Unblock on those files if appropriate.

The launcher checks the Java 17 compiler, asks for the local `waterline` database password, and asks you to create the first dashboard password for username **solo**. Use at least 12 characters and at most 72 UTF-8 bytes. The database password and dashboard password are separate. There is no default dashboard password.

It builds/tests the JAR and starts the server bound to `127.0.0.1:8080`. It writes no password file and restores its inherited process variables on exit. Telegram is disabled by this local launcher. First build may take several minutes while downloads complete. A build error stops startup; it does not silently launch an older JAR.

Wait for Spring's `Started WaterLeakApplication` log, then open:

**http://127.0.0.1:8080/**

Sign in with **solo** and the dashboard password you just chose. Keep the terminal open. Use **Ctrl+C** to stop the app. Do not use VS Code Live Server or open `index.html` directly: the Java server supplies the API, sessions and WebSocket alongside the page.

Optional check from a second terminal:

```powershell
Invoke-RestMethod http://127.0.0.1:8080/actuator/health/readiness
```

Expect `status: UP`. The browser address is also localhost, but use the same `127.0.0.1` address consistently for the dashboard and simulator so sessions/origins remain consistent.

## 5. Show simulated water readings

The dashboard initially has no measurements. That is expected: it does not invent readings.

1. In **Administration → Devices**, register device ID `lab-simulator`, source **SIMULATOR**, with both sensor models identified as synthetic. Confirm your Windows date/time is correct and synchronised before declaring its time source validated.
2. Copy the one-time device key privately. It is shown once; rotate the key if lost. It is not your dashboard password.
3. Open **Administration → Calibration** and append a separate calibration for the inlet and outlet sensor: **450 pulses/litre**, basis **Synthetic demonstration**, with notes identifying the software fixture. These are not YF-S201 calibration evidence.
4. Open **Administration → Detection** and use the displayed synthetic defaults: `windowMs=5000`; `stabilisationMs=10000`, `triggerMs=10000`, `recoveryMs=10000`, `staleMs=10000`; 0.5 L/min absolute tolerance; 0.1 relative tolerance; 0.7 clearing ratio; 1 L/min minimum flow. The fields labelled ms take milliseconds, not seconds.
5. Activate this source. Wait at least six seconds after submitting the last calibration/configuration so a sample does not straddle its effective-time boundary.
6. Keep the Java terminal running. Open a **second** VS Code terminal and run:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-simulator.ps1 -DeviceId lab-simulator
```

Paste the device key at its hidden prompt. The recovery scenario runs for 65 seconds: normal flow, a sustained simulated imbalance, then normal flow. The backend applies its window/stabilisation/persistence rules; alerts are not instantaneous. Inspect Overview, Live readings, Alerts, History & reports and simulated notification jobs. Acknowledge an alert separately from recovery. The SIMULATOR label must remain visible.

To run another scenario, for example normal flow:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-simulator.ps1 -DeviceId lab-simulator -Scenario normal -Duration 65
```

Other scenarios: `loss`, `transient`, `offline`, `gap`, `retry`, `reboot`, `backlog`. Their intent is explained in the [simulator guide](../simulator/README.md). Each process creates a new boot and requires fresh stabilisation. Historical/uncertain/invalid-range samples are diagnostics, not validated live zero readings.

## 6. Start again later and edit the project

Start MySQL first, then:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\start-local.ps1
```

Use your existing dashboard login. Do not use `-FirstRun` as a password reset: bootstrap only creates an account when the users table is empty. Never delete a database to recover a password.

The launcher rebuilds by default, so edits are compiled. Use `-NoBuild` only when deliberately running an already built JAR. If 8080 is occupied, stop your earlier app or use `-Port 8081` on **both** launchers and open `http://127.0.0.1:8081/`. Use `-DatabasePort` only if you intentionally configured MySQL on another port.

**Terminal → Run Task** offers the same Windows preflight, first-start, normal-start and simulator commands. `-CheckOnly` checks Java/project setup without requesting credentials; it does not certify database connectivity. F5/Java Run is optional and needs the private process environment described in the manual runbook; the supplied terminal path is the first-run route.

| Folder/file | Responsibility |
| --- | --- |
| `src/main/java/ke/solomon/waterleak` | Authentication, device APIs, ingestion, calculations, detection, reports and worker |
| `src/main/resources/static` | Dashboard HTML/CSS/JavaScript and local chart/STOMP assets |
| `src/main/resources/db/migration` | Append-only database migrations; do not edit an already applied migration |
| `src/test`, `tests` | Java and system/browser checks |
| `simulator` | External device generator using the same authenticated API |
| `scripts/start-local.ps1`, `start-simulator.ps1` | Local launch/configuration prompts; no database creation or stored secrets |
| `.vscode` | Shared task shortcuts and extension recommendation; no personal settings or passwords |
| `docs` | Specifications, evidence, progress, decisions and operating instructions |

Pure checks you can run without changing your development database:

```powershell
.\mvnw.cmd -B -ntp test
py -3 -m unittest discover -s simulator
```

The `mysql-it` profile is for a separate guarded fixture database only. Do not point it at `water_leak_dev`. See [verification](verification-software.md) for independent CI evidence and [system guide](system-guide.md) for how an interval becomes a chart/report/alert.

## 7. Troubleshooting

| Symptom | What to check |
| --- | --- |
| `git`, `java`, `javac` or Python not recognised | Install/PATH and reopen VS Code; JAVA_HOME must be a complete JDK 17 |
| Wrapper download fails | Internet/proxy trust and actual download error; keep TLS verification enabled |
| MySQL connection refused | MySQL Server service running, correct 3306 port and loopback address |
| MySQL access denied | Dedicated `waterline` account, matching `127.0.0.1` host/grant and its generated password |
| Unknown database | Create `water_leak_dev` once as in step 3 |
| Flyway validation fails | Preserve the database and migration history; investigate the error, do not drop/reset/disable validation |
| Address already in use | Stop previous app or choose the same alternate app port for both launchers |
| Login fails on existing DB | First-run password is ignored when accounts already exist; use the existing enabled account |
| Simulator 401/403 | Correct registered device key and enabled source; rotate lost key; key is separate from session |
| Simulator 409/validation error | Activation, matching source, versions and intervals; wait past effective boundary; inspect safe server diagnostics |
| No live chart / UNCERTAIN | Correct clock, validated time source, both calibrations, selected source and supported range; inspect quality rather than inventing flow |

## 8. What is still external to software completion

Local installation is accepted only after **you** observe startup/login/simulator/history on your machine. CI cannot install on your laptop. The app is not publicly hosted by these steps.

Real Telegram delivery needs your private bot token/chat ID and a deliberate controlled test using the [manual runbook](runbook.md); these launchers intentionally keep it off. Never send those secrets to chat.

The intended physical configuration is ESP32 plus two YF-S201 half-inch flow sensors. Firmware, exact safe wiring, rig dimensions, per-sensor calibration and controlled physical trials remain separate physical acceptance work. No tested board-specific firmware or measured physical accuracy is claimed. Simulated K=450 and successful software checks must not be reported as hardware calibration.

## Official setup references

- [VS Code Java tutorial](https://code.visualstudio.com/docs/java/java-tutorial)
- [MySQL 8.4 Windows installation](https://dev.mysql.com/doc/refman/8.4/en/windows-installation.html)
- [MySQL CREATE USER / generated passwords](https://dev.mysql.com/doc/refman/8.4/en/create-user.html)

Reviewed on 2026-10-30. Project dependency/evidence records govern the tested baseline; download pages may offer newer versions.
