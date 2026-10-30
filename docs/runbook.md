# Run, demonstrate and maintain Waterline

For first setup in Windows VS Code, start with the [step-by-step localhost guide](vscode-localhost.md). The guide includes private-prompt launchers and database setup.

Use the current implementation branch until its review is merged. [System guide](system-guide.md) explains the modules; [verification](verification-software.md) states what actually passed.

## 1. Prepare the machine and database

Use Java 17 JDK, MySQL Community 8.4.13 and Python 3.10+ for the simulator. The application needs no Python packages or frontend build. Linux acceptance uses Temurin 17.0.21+9; Windows wrapper/unit checks use the separately recorded Java-17 patch. Install a supported current Java-17 security patch for your platform and rerun checks after changing the verified baseline.

In your local MySQL administrator client, create `water_leak_dev` with UTF-8 and a dedicated account restricted to that database. Give it schema DDL rights for Flyway and normal DML rights; do not run the app as root. Choose the account password privately. `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` are process variables; the application does not load `.env` automatically. `.env.example` lists names only.

Unix shell:

```sh
export DB_URL='jdbc:mysql://127.0.0.1:3306/water_leak_dev?connectionTimeZone=UTC'
export DB_USERNAME='YOUR_DEDICATED_USER'
read -rs DB_PASSWORD; export DB_PASSWORD; echo
export BOOTSTRAP_ADMIN_USERNAME='solo'
read -rs BOOTSTRAP_ADMIN_PASSWORD; export BOOTSTRAP_ADMIN_PASSWORD; echo
sh mvnw -B -ntp package
java -jar target/water-leak-detection-0.1.0-SNAPSHOT.jar
```

PowerShell:

```powershell
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/water_leak_dev?connectionTimeZone=UTC'
$env:DB_USERNAME = 'YOUR_DEDICATED_USER'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Database password' -AsSecureString)).Password
$env:BOOTSTRAP_ADMIN_USERNAME = 'solo'
$env:BOOTSTRAP_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'First administrator password' -AsSecureString)).Password
.\mvnw.cmd -B -ntp package
java -jar target/water-leak-detection-0.1.0-SNAPSHOT.jar
```

The bootstrap is used only if the users table is empty. Passwords require at least 12 characters and at most 72 UTF-8 bytes because BCrypt does not safely accept arbitrary longer inputs. No default password exists. Remove the bootstrap variables after the first successful account creation; do not put passwords in command arguments or commit them.

Open `http://127.0.0.1:8080/` and sign in. Default binding is loopback. Health: `/actuator/health/liveness` and `/actuator/health/readiness`; other Actuator endpoints are denied. First startup runs Flyway then Hibernate validation. A missing database/schema dependency prevents startup rather than creating an in-memory substitute.

## 2. Configure the software-only rig

1. Administration → Devices: register `lab-simulator`, source SIMULATOR, both models labelled synthetic. Validate the host UTC clock before selecting validated time source.
2. Copy the one-time key privately. Set `DEVICE_SECRET` in the simulator's process; never use the browser session as a device credential.
3. Calibration: append inlet and outlet factors of **450 pulses/litre**, basis synthetic. These are demonstration values, not sensor calibration measurements.
4. Detection: append the displayed synthetic defaults (5 s window, 10 s stabilisation/trigger/recovery/stale, 0.5 L/min absolute, 0.1 relative, 0.7 clearing, 1 L/min minimum).
5. Activate the source. Wait at least six seconds after the final version submission so an acquisition cannot straddle its effective boundary.
6. Run `python simulator/simulator.py --device-id lab-simulator --scenario recovery --duration 65 --seed 7` from the root. Other scenarios and expected outcomes are in [simulator instructions](../simulator/README.md).
7. Review Overview and Live readings, then the loss/recovery alert, acknowledgement and SIMULATED notification jobs. Filter History & reports to that device/source/range. Coverage explains gaps; a partial period has no whole-period total.
8. Create a test run before a scenario and finish it afterwards. Record the seed and notes. Only PHYSICAL runs may record an actually collected physical volume.

Repeated scenario processes create new boot IDs. New boots require fresh stabilisation; old-boot replay cannot reactivate them. Key rotation immediately revokes the old ingestion credential. Account disablement revokes HTTP access and existing live sockets.

## 3. Test independently

- `sh mvnw test` or `.\mvnw.cmd test`: pure Java calculation/coverage/provider-policy checks.
- `python -m unittest discover -s simulator`: deterministic generator checks.
- Create a dedicated database named exactly `water_leak_foundation_test` on `127.0.0.1` with an explicit port and an isolated user. Export `MYSQL_TEST_URL`, `MYSQL_TEST_USERNAME`, `MYSQL_TEST_PASSWORD`; then run `sh mvnw -Pmysql-it verify` (or the Windows wrapper). The test profile fails without those variables and refuses ordinary development database names. It changes only the isolated fixture schema.
- CI adds real MySQL migrations/restarts/schema rejection, session/role/ingestion/alert/report flows, browser screenshots and live connectivity, a guarded restore, outage probes and Windows compilation. Its database credentials are disposable fixtures, never deployment defaults.
- Optional developer check: with PyYAML 6.0.3 installed in an isolated tool environment, run `python scripts/check_contract.py`. Regenerate `contracts.json` from `docs/05-api.yaml` when editing request schemas; do not hand-edit the generated copy.

## 4. Optional real Telegram

Keep fake mode for normal development. For a deliberate delivery test, privately configure `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID` and `NOTIFICATIONS_ENABLED=true` on the server. Use Administration → Notifications to select TELEGRAM. Tokens never reach browser DTOs/audit. Trigger one controlled new alert and verify the destination; provider acceptance is not a read receipt.

Missing configuration blocks live selection. Failed jobs remain visible; retry is an attributed administrator action. Telegram uses internet connectivity; there is no Gmail or paid-SMS requirement. A crash after provider acceptance can duplicate a message, identified by its stable alert reference. Restore fake mode afterwards if this was only a test.

## 5. Backup, restore and troubleshooting

The CI restore script is intentionally restricted to the disposable service and `water_leak_restore_test`. It must not be repurposed as a production restore command.

For your deployment, stop operator writes or use `mysqldump --single-transaction --routines --triggers --no-tablespaces` with a private MySQL client option file or interactive authentication. Store encrypted backups outside Git. Restore first into a new isolated schema with a separate restore account. Compare counts, foreign keys, configuration references, sample arithmetic and representative history before accepting recovery. Never restore over the active development schema as a first test.

Troubleshooting order: actual process/readiness → DB URL/user/grants and migration history → session/CSRF → enabled device/key/source → calibration/config effective boundary → acquisition clock/quality → outbox. Do not disable Flyway, TLS, CSRF or validation to make a failing test appear green. If no values appear, diagnostics may show UNCERTAIN, uncalibrated, below-range or boundary-excluded samples; those are not measured zero flow.

For remote hosting, supply HTTPS, Secure cookies (`SESSION_COOKIE_SECURE=true`), a deliberately configured server bind address, private database networking and reviewed same-origin proxy handling. Public deployment, real secrets, user-machine installation and physical wiring require their own acceptance; no deployment is claimed by a Git commit or CI result.

## Download the tested package

The [accepted build run](https://github.com/solomonitdev-glitch/water-leak-detection/actions/runs/41033256057) retains `waterline-software-and-verification`: runnable JAR under `target/`, operating/system guides, XML test evidence, screenshots and a restore checksum. GitHub sign-in with repository access is required. The artifact expires seven days after its run; the source and workflow can reproduce it. You still need Java 17, a local MySQL database and private process configuration before `java -jar` can start the application. Downloading an artifact is not installation or deployment.
