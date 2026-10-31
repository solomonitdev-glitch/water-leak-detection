# Foundation quickstart

This is the backend foundation only. The dashboard, accounts, simulator, ingestion and alerts are not implemented yet.

Install JDK 17 (verified patch 17.0.21+9) and MySQL Community Server 8.4.13. Maven Wrapper downloads Maven 3.9.16. Retain the platform's TLS trust and proxy policy; Maven may require proxy configuration in your private user settings. Never commit that settings file or credentials.

Create a dedicated local development database and database user with privileges only on that schema. Flyway needs schema-level DDL privileges; a lower-privilege migration/runtime split belongs to deployment hardening. Do not use a production schema or the root account.

The application reads process environment variables; `.env` is documentation, not automatically loaded. Replace placeholders privately.

## Unix shell

```sh
export DB_URL='jdbc:mysql://127.0.0.1:3306/water_leak_dev'
export DB_USERNAME='YOUR_DEDICATED_USER'
read -rs DB_PASSWORD; export DB_PASSWORD; echo
sh mvnw -B -ntp package
java -jar target/water-leak-detection-0.1.0-SNAPSHOT.jar
```

## Windows PowerShell — commands not yet executed on Windows

```powershell
$env:DB_URL = 'jdbc:mysql://127.0.0.1:3306/water_leak_dev'
$env:DB_USERNAME = 'YOUR_DEDICATED_USER'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Database password' -AsSecureString)).Password
.\mvnw.cmd -B -ntp package
java -jar target/water-leak-detection-0.1.0-SNAPSHOT.jar
```

Default binding is loopback port 8080. Health URLs: `http://127.0.0.1:8080/actuator/health/liveness` and `http://127.0.0.1:8080/actuator/health/readiness`. Responses omit dependency details. Other endpoints are denied. A database outage after successful startup should return readiness 503 while liveness remains 200; initial DB failure prevents startup. Do not expose this foundation publicly.

## Integration verification

Create a separate empty database named exactly `water_leak_foundation_test` and a dedicated user restricted to it. Export `MYSQL_TEST_URL`, `MYSQL_TEST_USERNAME`, `MYSQL_TEST_PASSWORD`. URL must use `127.0.0.1` and an explicit port. Run `sh mvnw -B -ntp -Pmysql-it verify` or `.\mvnw.cmd -B -ntp -Pmysql-it verify`. Missing variables fail the opted-in test rather than silently skipping it. Never point these tests at development or production data.

The CI workflow provisions its own disposable MySQL service. See [verification evidence](verification-001.md), [dependency evidence](dependencies.md) and [takeover decision](decisions/0002-software-takeover.md).
