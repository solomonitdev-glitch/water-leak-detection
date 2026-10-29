# Dependency verification ledger

Verification attempt: **2026-10-29 (Africa/Nairobi)**. Status: **BLOCKED** for every exact release pin. `git ls-remote origin HEAD` could not connect to the configured proxy on port 8080. No official release/support/artifact page was retrieved in this task; links below are verification destinations, not checked evidence. No version is approved from memory or the historical blueprint. Its Spring Boot 4.1.2 assertion is explicitly withdrawn by ADR 0001.

| Component | Required direction | Exact verified pin | Compatibility/support evidence still needed | Official source to check | Status |
|---|---|---|---|---|---|
| JDK | Java 17 | Not selected | Vendor patch, maintenance/support, checksum and OS distribution | https://adoptium.net/temurin/releases/ | BLOCKED |
| Spring Boot | Supported Java-17-compatible release | Not selected | Actual release, support window, Java and Maven requirements, published BOM | https://docs.spring.io/spring-boot/system-requirements.html and https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/ | BLOCKED |
| Maven / Wrapper | Pinned wrapper runtime/distribution | Not selected | Boot-compatible Maven, wrapper plugin/distribution pins and verified checksums | https://maven.apache.org/docs/history.html and https://maven.apache.org/wrapper/ | BLOCKED |
| MySQL server | 8.4 LTS family (planning constraint) | Not selected | Exact patch, OS availability and lifecycle | https://dev.mysql.com/doc/refman/8.4/en/which-version.html | BLOCKED |
| Connector/J | Boot-managed where compatible | Not selected | BOM exact version, Java 17 and MySQL 8.4 support | https://dev.mysql.com/doc/connector-j/en/connector-j-versions.html | BLOCKED |
| Flyway core + MySQL module | Boot-compatible managed set | Not selected | BOM versions, required MySQL module/driver, Java/MySQL support and licensing | https://documentation.red-gate.com/fd/supported-databases-and-versions-143754067.html and https://repo.maven.apache.org/maven2/org/flywaydb/ | BLOCKED |
| Spring Framework/Security/Data/WebSocket | Boot-managed coherent BOM | Not selected | Exact transitive pins, session/CSRF/STOMP integration for selected generation | https://docs.spring.io/spring-security/reference/servlet/integrations/websocket.html | BLOCKED |
| JUnit/Spring test | Boot-managed | Not selected | Exact BOM/test engine compatibility, MySQL integration prerequisites | https://docs.spring.io/spring-boot/reference/testing/ | BLOCKED |
| Chart.js | Local browser asset | Not selected | Available stable release, browser/module compatibility, license/hash | https://www.chartjs.org/docs/latest/ and https://registry.npmjs.org/chart.js | BLOCKED |
| STOMP browser client | Local browser asset | Not selected | Exact @stomp/stompjs release, native WebSocket and module distribution | https://stomp-js.github.io/ and https://registry.npmjs.org/@stomp%2fstompjs | BLOCKED |
| Python simulator | Python 3 standard library | Not selected | Supported tested minimum and exact tested runtime; no third-party dependency planned | https://docs.python.org/3/ | BLOCKED |

Current documentation tooling observations are not product pins: Python 3.12.14 was available during onboarding; task 000 can parse YAML and validate JSON Schema with preinstalled libraries. These do not establish Java, database or browser compatibility.

## Unblock and approval gate

Repair proxy connectivity; retrieve current official requirements, release metadata and support policy. Record dated source URLs, exact releases/BOM pins, resolved dependency tree and artifact/distribution checksum evidence. Confirm selected Boot remains supported and accepts Java 17; if not, record an ADR rather than quietly changing Java. Verify Flyway MySQL module and Connector/J with the chosen server and Java. Verify browser asset distributions, hashes/licenses and serve locally without runtime CDN. Do not install guessed releases or generate a build before this gate. Task 001 remains BLOCKED until the ledger is populated and documentation checks are acceptable.
