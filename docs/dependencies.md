# Dependency verification ledger

Checked **2026-10-29 (Africa/Nairobi)** against the official sources below. **Partial verification; foundation approval remains BLOCKED.** Approved network execution through the inherited proxy works for GitHub Git/release pages, Maven Central, npm and PyPI. Several official support/compatibility documentation hosts return proxy CONNECT **403 Forbidden**; these are destination-policy denials, not the earlier command-sandbox `EPERM` failure. No denied approval or policy was bypassed; TLS and CA trust remained enabled.

Release existence, BOM coherence, lifecycle support, compatibility and runtime tests are separate claims. An observed exact backend candidate is **not an approved implementation pin** until its remaining evidence is retrieved. The historical Spring Boot 4.1.2 proposal was not evidence; its artifact existence has now been independently verified, but its current support/Java compatibility is still unapproved. No product build or dependency declarations were generated.

## Exact observations and decisions

| Component | Exact observed version | Retrieved evidence / Java compatibility | Decision |
|---|---|---|---|
| Temurin JDK | **17.0.21+9** | Official Java-17 release, published 2026-10-22; release JSON and published Linux x64 SHA256 agree | Release VERIFIED; vendor support lifecycle BLOCKED; not installed |
| Spring Boot | **4.1.2** | Stable release present in official metadata; BOM POM checksum matched; do not select metadata's 4.2.0-RC1 prerelease | Artifact/BOM VERIFIED; Java-17/Maven system requirements and current support BLOCKED; candidate only |
| Maven | **3.9.16** candidate | Official distribution metadata/POM exists; parent javaVersion=8, not proof of full Boot compatibility | Availability VERIFIED; official support/system requirements and distribution checksum verification outstanding; candidate only |
| Maven Wrapper/plugin | **3.3.4** | Both artifacts published; plugin POM requires Maven>=3.6.3, parent javaVersion=8 | Availability/prerequisite VERIFIED; wrapper documentation/distribution integrity approval outstanding; candidate only |
| MySQL server | **8.4 LTS** required family; **no patch selected** | Official release notes/lifecycle pages denied | Exact patch, support and platform compatibility **BLOCKED**; no invented pin |
| Connector/J | **9.7.0**, Boot BOM managed | Module POM checksum matched | Availability/coherent BOM VERIFIED; Java-17/MySQL-8.4 compatibility **BLOCKED** |
| Flyway core + MySQL module | **12.4.0**, both Boot BOM managed | Parent compiler release=17; MySQL module and parent POM checksums matched | Artifact/Java compilation target VERIFIED; MySQL-8.4 support/module licensing and runtime compatibility **BLOCKED** |
| Spring Framework / Security / Data BOM | **7.0.10 / 7.1.2 / 2026.0.2** | Exact Boot 4.1.2 BOM properties | BOM coherence VERIFIED; Java/system support and actual session/CSRF/STOMP integration remain unverified |
| JUnit Jupiter | **6.0.3**, Boot BOM managed | Exact junit-jupiter.version in retrieved BOM | BOM pin VERIFIED; Java requirements/engine execution not tested; inherits foundation gate |
| Chart.js | **4.6.1** | npm latest published 2026-10-22; MIT; official versioned browser integration docs; downloaded tarball integrity/signatures verified | **VERIFIED documentation pin**; local UMD distribution, runtime UI tests remain future work |
| @stomp/stompjs | **7.5.0** | npm latest published 2026-10-15; Apache-2.0; package browser/native WebSocket/relative ESM evidence; downloaded tarball integrity/signatures verified | **VERIFIED documentation pin**; complete local esm6 tree, authenticated endpoint tests remain future work |
| Python simulator | Local documentation runtime **3.12.14**; no supported simulator minimum approved | `python3 --version` observed; official lifecycle/library docs denied | Runtime observation only; simulator support/minimum **BLOCKED**; no simulator code exists |

No browser-library LTS or future support promise is inferred from a latest release. Browser/Java/MySQL compatibility tests require later implementation; they were not run as documentation work.

## Official sources actually retrieved

- Temurin [release 17.0.21+9](https://github.com/adoptium/temurin17-binaries/releases/tag/jdk-17.0.21%2B9), plus [release JSON](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21%2B9/OpenJDK17U-jdk_x64_linux_hotspot_17.0.21_9.tar.gz.json) and [published SHA256](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21%2B9/OpenJDK17U-jdk_x64_linux_hotspot_17.0.21_9.tar.gz.sha256.txt). The JDK archive was not downloaded or executed; its checksum was not recomputed.
- Spring Boot [official metadata](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/maven-metadata.xml), updated `20261022123817`, and [4.1.2 BOM](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.1.2/spring-boot-dependencies-4.1.2.pom). Managed properties: spring-framework.version=7.0.10, spring-security.version=7.1.2, spring-data-bom.version=2026.0.2, flyway.version=12.4.0, mysql.version=9.7.0, junit-jupiter.version=6.0.3.
- Maven [distribution metadata](https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/maven-metadata.xml) and [3.9.16 parent POM](https://repo.maven.apache.org/maven2/org/apache/maven/maven/3.9.16/maven-3.9.16.pom); [wrapper plugin POM](https://repo.maven.apache.org/maven2/org/apache/maven/plugins/maven-wrapper-plugin/3.3.4/maven-wrapper-plugin-3.3.4.pom) and [wrapper parent POM](https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper-parent/3.3.4/maven-wrapper-parent-3.3.4.pom). Executable distributions were not installed or verified; no successful Maven dependency-tree resolution is claimed.
- Flyway [12.4.0 parent](https://repo.maven.apache.org/maven2/org/flywaydb/flyway-parent/12.4.0/flyway-parent-12.4.0.pom), [MySQL module](https://repo.maven.apache.org/maven2/org/flywaydb/flyway-mysql/12.4.0/flyway-mysql-12.4.0.pom), and [Connector/J 9.7.0](https://repo.maven.apache.org/maven2/com/mysql/mysql-connector-j/9.7.0/mysql-connector-j-9.7.0.pom).
- Chart.js [registry metadata](https://registry.npmjs.org/chart.js), [4.6.1 tarball](https://registry.npmjs.org/chart.js/-/chart.js-4.6.1.tgz), and [official versioned browser integration documentation](https://raw.githubusercontent.com/chartjs/Chart.js/v4.6.1/docs/getting-started/integration.md).
- STOMP [registry metadata](https://registry.npmjs.org/@stomp%2fstompjs) and [7.5.0 tarball](https://registry.npmjs.org/@stomp/stompjs/-/stompjs-7.5.0.tgz); included README/package metadata confirms browser native WebSocket and ESM entry.
- [npm public signing keys](https://registry.npmjs.org/-/npm/v1/keys). Both registry signatures on each package verified using ECDSA/SHA-256 over `package@version:dist.integrity` with fetched non-expired key `SHA256:DhQ8wR5APBvFHLF/+Tc+AYvPOdTpcIDqOhxsBHRwC7U`. This is registry-signature verification, not a separate SLSA provenance audit.

These are evidence sources, not copies accessed through an alternative route to a denied host. Support documentation listed below was not retrieved.

## Integrity evidence

Downloaded POM bytes matched the corresponding official `.sha256` files:

| Artifact | SHA256 |
|---|---|
| Boot 4.1.2 BOM POM | `3ebfa36de39b9231236456542b09daa0d071b6f4780209323dbe6795a4522124` |
| Boot 4.1.2 core POM | `ca4d30c42c8d93577d5ea497823459616b451fb70450ec8bc81a6090390493b7` |
| Flyway 12.4.0 parent POM | `70767d82783ee14e0ac0b7be78a68ebd92308c9bebe5c3f8925d24db4ac54088` |
| Flyway 12.4.0 MySQL module POM | `5945e0069a6f0ec1d54a00842177e073b4ebc5fd977ac68a99fce8326f271765` |
| Connector/J 9.7.0 POM | `aa6a26e1327f24a4d012a02e7849bf1832fb8bbd041bd0b8031156fd328fe4fe` |

Temurin's **published** Linux x64 HotSpot JDK archive SHA256 (not recomputed): `8b9b611d917e3dfd8419d3566b5949226f69b052fed7e109c1368add1dfe8711`.

Downloaded browser tarballs matched registry SHA-512 SRI and SHA1; SHA256 values below were also computed:

| Artifact | SHA-512 SRI / SHA256 |
|---|---|
| Chart.js 4.6.1 tarball SRI | `sha512-hJyniucsFmq//EvXYvJ6c6mahPoI3kaxdjVH8awTaJ/fDNWeSqqqArixMJWkWNN6fcYvPU3HneSANFNYtRi61g==` |
| Chart.js tarball SHA256 | `9345dacdf4bb4c5d40321f4b9aafab6fe676d37a534fc0bc2d17c4c4e29c4f00` |
| Chart.js dist/chart.umd.min.js SHA256 | `87364cc2b2a76a6684929e7d6b80b18a897794db38400caff1fcf1791c6925d2` |
| STOMP 7.5.0 tarball SRI | `sha512-xh3sdzEYH8M+krQGBOgj+U0BLBHd7ccTj8YM3mVxaULMTW/wx2QBWf448pilRiWZKjglhDmNILxM3W+j/Ch9uw==` |
| STOMP tarball SHA256 | `a2798b41109c9f42135498fabaa594ae4ca5cbc8f91e2b03571bf2c71e1d32c2` |
| STOMP esm6/index.js SHA256 | `df65f23937cd1f5c75187e9353a0b5b3fae3001a9a9e01cfcf90968d515c7b8b` |

## Local asset integration decision

Use Chart.js **local `dist/chart.umd.min.js`** as a script before app-owned ES modules; that distribution bundles its dependencies. Raw `dist/chart.js` also imports chunks and bare `@kurkle/color`, which a browser cannot resolve without explicit mapping/vendoring. Do not introduce Node build tooling or runtime CDN access to conceal this requirement. STOMP uses the **complete local `esm6/` tree**, not only index.js, with native browser WebSocket. Preserve included licenses. These are reviewed integration instructions; no UI or endpoint was run.

## Remaining official documentation blockers

Approved network execution returned CONNECT 403 for the following required pages/hosts:

- `adoptium.net`: vendor support lifecycle, e.g. https://adoptium.net/support/.
- `docs.spring.io`: Boot Java/Maven requirements, e.g. https://docs.spring.io/spring-boot/4.1/system-requirements.html.
- `spring.io`: current support policy, https://spring.io/support-policy and https://spring.io/projects/spring-boot#support.
- `maven.apache.org`: https://maven.apache.org/docs/history.html and https://maven.apache.org/wrapper/.
- `documentation.red-gate.com`: Flyway MySQL 8.4 support/licensing, https://documentation.red-gate.com/fd/mysql-277579322.html.
- `dev.mysql.com`: MySQL 8.4 patch/LTS and Connector/J compatibility, https://dev.mysql.com/doc/refman/8.4/en/which-version.html and https://dev.mysql.com/doc/connector-j/en/connector-j-versions.html.
- `devguide.python.org` / `docs.python.org`: official Python lifecycle/library support evidence.

Narrow domain additions for these eight hosts, plus `api.github.com` for PR creation, were saved in the current environment configuration draft. Saving a draft does not apply or publish policy. Review/save and publish the changes in environment settings to activate them; the assistant has not published anything. Retest only after a meaningful policy change. Once permitted, finish exact MySQL patch and lifecycle/compatibility checks, approve or replace backend candidates with evidence, and validate distribution checksums before use. Do not generate a build or start Task 001 until its explicit request and remaining gates.


## Takeover review — 2026-10-30

This section updates the historical blocked rows above; it does not certify unrun integrations.

| Component | Fixed baseline and evidence | Status |
| --- | --- | --- |
| Java | Temurin 17.0.21+9, official release archive SHA256 matched; [Adoptium support](https://adoptium.net/support) | Verified installed toolchain |
| Spring Boot | 4.1.2; official [requirements](https://docs.spring.io/spring-boot/4.1/system-requirements.html): Java 17+, Maven 3.6.3+; [support policy](https://github.com/spring-projects/spring-boot/wiki/Supported-Versions) lists 4.1 active | Verified; source compiles |
| Maven / Wrapper | 3.9.16 / 3.3.4 only-script; official [Maven download](https://maven.apache.org/download.cgi), [wrapper](https://maven.apache.org/tools/wrapper/); Central ZIP SHA512 matched and SHA256 frozen in wrapper properties | Verified generated and packaged |
| MySQL | 8.4.13 LTS, official [release notes](https://dev.mysql.com/doc/relnotes/mysql/8.4/en/news-8-4-13.html) and [official image](https://hub.docker.com/_/mysql); binary version and initialization succeeded | Runtime checks passed in CI run 41022064103 |
| Connector/J | 9.7.0 from Boot BOM; [Oracle compatibility](https://docs.oracle.com/cd/E17952_01/connector-j-en/connector-j-versions.html) supports MySQL 8.0+ and JRE 8+ | Official compatibility verified; runtime checks passed in CI |
| Flyway | 12.4.0 core/mysql from Boot BOM; [Redgate MySQL](https://documentation.red-gate.com/flyway/reference/database-driver-reference/mysql) verifies 5.7, 8.0, 9.4, not explicitly 8.4 | Actual 8.4.13 migration/validation/restart tests passed in CI; no vendor-certification claim |
| CI | Official [checkout](https://github.com/actions/checkout) v6 and [setup-java](https://github.com/actions/setup-java) v5 on Ubuntu 24.04, official mysql:8.4.13 service | PASS: CI run 41022064103 |

Boot BOM resolved Framework 7.0.10, Flyway 12.4.0 and Connector/J 9.7.0 in this build. No transitive overrides added. Browser assets are not introduced by foundation. The inherited proxy and TLS trust were retained; private proxy settings and downloaded runtime tools remain outside Git.

### Additional verification tools and platform evidence

Playwright Python 1.64.1 (official PyPI release and Microsoft documentation, checked 2026-10-30; Python >=3.10) is isolated CI tooling, not an application dependency. PyYAML 6.0.3 checks contract metadata and documentation links. Google Java Format 1.24.0 ran under Java 17 after its Maven Central artifact checksum matched; it reformats source only and is not required at runtime. Official actions/upload-artifact v7 retains CI evidence for seven days.

Windows setup-java did not list Temurin 17.0.21+9 for that platform. Its observed available list includes **17.0.20+8**, so Windows wrapper/unit verification uses that exact Java-17 toolchain; Linux/MySQL acceptance retains 17.0.21+9. This records platform-specific test evidence, not a recommendation to freeze security patches indefinitely. Windows MySQL runtime acceptance remains separate.
