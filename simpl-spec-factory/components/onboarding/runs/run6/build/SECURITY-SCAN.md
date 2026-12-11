# Security scan

Tool: Trivy 0.76.2 (`/opt/homebrew/bin/trivy`), severity HIGH and CRITICAL, run on 10 December 2026.

- `trivy fs --severity HIGH,CRITICAL .` on work/ (default scanners: vulnerabilities and secrets).
- `trivy image --severity HIGH,CRITICAL <image>` on every image that `stack.sh images` lists.

Raw results: `reports/trivy/*-before.json` (first scan) and `*-after.json` (final scan). Images built here also have an image SBOM in `sbom/`.

## Summary

Before: 553 findings. After: 212 findings, all in images that this build does not own or may not change. The backend image, the UI image and the file system scan are clean.

| Target | Before (CRIT/HIGH) | After (CRIT/HIGH) | What was done, or why it stays |
|---|---|---|---|
| Tier 1 gateway 3.0.5 | 0/12 | 0/12 | Kept: the build profile forbids changing the gateway image. 12 OS packages have fixes upstream; the image owner must rebuild. |
| Keycloak 26.4.7 | 9/91 | 9/91 | Kept: the build profile pins Keycloak 26.4.7 (IAA slice). UBI micro image, no package manager. Keycloak 26.8.2 exists; moving to it is an owner decision. |
| PostgreSQL 16 alpine | 1/25 | 1/25 | Kept: all findings are in the Go standard library of a bundled helper binary; the digest is the newest postgres:16-alpine (built 8 Dec 2026). Fixed when upstream rebuilds. |
| Apprise API | 25/278 | 0/52 | Moved from 1.5.0 to 2.4.0 (newest digest) and apt upgrade in a derived image. 51 OS findings have no fixed package in Debian yet; 1 is setuptools 70.3.0 metadata with no importable module in the image. |
| WireMock 3.13.2 (stubs) | 0/34 | 0/22 | apt upgrade in a derived image fixed the 12 OS findings. The other 22 are golang.org/x/net and Go stdlib in the bundled pebble binary; 3.13.2 is the newest image. Test stub only. |
| Mailpit 1.34.1 | 0/7 | 0/0 | apk upgrade in a derived image: all fixed. |
| Backend (built here) | 0/0 | 0/0 | eclipse-temurin 21 jre alpine pinned by digest plus apk upgrade: clean. |
| UI (built here) | 1/70 | 0/0 | apk upgrade added to the runtime stage: 71 fixed. |
| trivy fs on work/ | 0/0 | 0/0 | Clean (vulnerabilities and secrets in the backend and UI dependencies and all files). |
| **Total** | **553** | **212** | |

## What was fixed

- UI image: `apk upgrade` in the runtime stage (1 CRITICAL, 70 HIGH).
- Apprise: newest digest of the image (Apprise 2.4.0), plus `apt-get upgrade` in `infra/apprise/Dockerfile` (303 down to 52). Apprise 2.x refuses chunked request bodies, so the backend's HTTP clients now buffer request bodies and send a Content-Length.
- Mailpit and WireMock: derived images in `infra/` with the OS packages upgraded. Each base is pinned by digest.
- Backend: was already clean (Temurin 21 JRE alpine with `apk upgrade`, current library versions).

## Findings left open, with the reason

- **Tier 1 gateway (12):** OS packages of a Simpl-Open image that the build profile says not to change. To report to the gateway owners.
- **Keycloak (100):** version fixed by the build profile (IAA slice, 26.4.7), and the image has no package manager. 99 have a fix in newer Keycloak releases (26.8.2 is available). Owner decision.
- **PostgreSQL (26):** Go standard library inside a helper binary of the official image. The newest digest is in use; fixed when the official image is rebuilt.
- **Apprise (52):** 51 Debian packages without a fixed version yet, and setuptools 70.3.0 package metadata with no importable module in the image (not loaded at run time).
- **WireMock (22):** golang.org/x/net and Go standard library in the bundled pebble binary. Test stub only, not deployed.

## Fuzzing (Schemathesis 4.35.3, through the gateway)

| Run | Cases | 5xx | Other failures |
|---|---|---|---|
| manager1 on /onboardingManagementApi/v1, checks not_a_server_error and unsupported_method | 2649 | 0 | 25: TRACE answers 400 at the gateway, not 405 |
| notary1 on /onboardingManagementApi/v1, check not_a_server_error | 5615 | 0 | 0 |
| applicant2 on /onboardingApplicantApi/v1, check not_a_server_error | 5618 | 0 | 0 |

An undeclared method sent through the gateway (PUT, PATCH, DELETE where the contract has none) answers 405 from the backend. TRACE is the exception: the Spring Security firewall in the gateway refuses it with an empty 400 before routing. Sent directly to a backend, TRACE answers 405. The gateway image may not be changed (build profile), so this is listed in DEVIATIONS.md.

Fixed during fuzzing: a request with `Content-Type: multipart/form-data` and no boundary answered 500. It now answers a 400 problem. Fuzzing as manager1 also showed that the management actuator was reachable through the gateway. Actuator now listens on its own port.

Logs: `reports/schemathesis-*-final.log`, JUnit in `reports/schemathesis/`.

## Remaining findings in detail

### Tier 1 gateway 3.0.5

| Package | Installed | Fixed in | CVEs |
|---|---|---|---|
| busybox | 1.37.0-r31 | 1.37.0-r32 | CVE-2026-140044 |
| busybox-binsh | 1.37.0-r31 | 1.37.0-r32 | CVE-2026-140044 |
| libcrypto3 | 3.5.9-r1 | 3.5.10-r0 | CVE-2026-107494 |
| libcrypto3 | 3.5.9-r1 | 3.5.9-r2 | CVE-2026-124709 |
| libssl3 | 3.5.9-r1 | 3.5.10-r0 | CVE-2026-107494 |
| libssl3 | 3.5.9-r1 | 3.5.9-r2 | CVE-2026-124709 |
| openssl | 3.5.9-r1 | 3.5.10-r0 | CVE-2026-107494 |
| openssl | 3.5.9-r1 | 3.5.9-r2 | CVE-2026-124709 |
| sqlite-libs | 3.53.4-r0 | 3.54.1-r0 | CVE-2026-119373, CVE-2026-119374, CVE-2026-119379 |
| ssl_client | 1.37.0-r31 | 1.37.0-r32 | CVE-2026-140044 |

### Keycloak 26.4.7

| Package | Installed | Fixed in | CVEs |
|---|---|---|---|
| ca-certificates | 2025.2.80_v9.0.305-91.el9 | 2026.2.92_v9.0.319-90.3.el9_8 | CVE-2026-114406 |
| com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.18.11, 2.21.7, 2.22.3 | CVE-2026-89407 |
| com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.18.8, 2.21.4 | CVE-2026-68494 |
| com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.21.7, 2.22.3, 2.18.11 | CVE-2026-89425 |
| com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.10, 2.21.6, 2.22.2 | CVE-2026-68497 |
| com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.11, 2.21.7, 2.22.3 | CVE-2026-91776 |
| com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.8, 2.21.4, 3.1.4 | CVE-2026-54513 |
| com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.8, 3.1.4, 2.21.4 | CVE-2026-54512 |
| com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.21.7, 2.18.11, 2.22.3 | CVE-2026-91777 |
| com.google.guava:guava | 33.4.8-jre | 33.7.2-android | CVE-2026-102554 |
| com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer | 20240325.1 | 20260101.1 | CVE-2025-66021 |
| com.microsoft.sqlserver:mssql-jdbc | 13.2.1 | 10.2.4.jre11, 11.2.4.jre11, 12.2.1.jre11, 12.6.5.jre11, 12.8.2.jre11, 12.10.2.jre11, 13.2.1.jre11 | CVE-2025-59250 |
| io.micrometer:micrometer-core | 1.14.7 | 1.16.6, 1.15.12 | CVE-2026-40984 |
| io.netty:netty-codec | 4.1.128.Final | 4.1.133.Final | CVE-2026-42583 |
| io.netty:netty-codec | 4.1.128.Final | 4.1.136.Final | CVE-2026-59901 |
| io.netty:netty-codec-dns | 4.1.128.Final | 4.2.13.Final, 4.1.133.Final | CVE-2026-42579 |
| io.netty:netty-codec-haproxy | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | CVE-2026-44893, CVE-2026-48059 |
| io.netty:netty-codec-haproxy | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | CVE-2026-55851 |
| io.netty:netty-codec-http | 4.1.128.Final | 4.1.132.Final, 4.2.10.Final | CVE-2026-33870 |
| io.netty:netty-codec-http | 4.1.128.Final | 4.2.13.Final, 4.1.133.Final | CVE-2026-42584, CVE-2026-42587 |
| io.netty:netty-codec-http | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | CVE-2026-55831, CVE-2026-55833, CVE-2026-56745 |
| io.netty:netty-codec-http2 | 4.1.128.Final | 4.1.132.Final, 4.2.11.Final | CVE-2026-33871 |
| io.netty:netty-codec-http2 | 4.1.128.Final | 4.2.13.Final, 4.1.133.Final | CVE-2026-42587 |
| io.netty:netty-codec-http2 | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | CVE-2026-56819 |
| io.netty:netty-handler | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | CVE-2026-44249, CVE-2026-45416, CVE-2026-50010 |
| io.netty:netty-handler | 4.1.128.Final | 4.2.17.Final, 4.1.137.Final | CVE-2026-75595 |
| io.netty:netty-resolver-dns | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | CVE-2026-45674, CVE-2026-47691 |
| io.quarkus:quarkus-vertx-http | 3.27.1 | 3.20.6.1, 3.27.3.1, 3.33.1.1, 3.35.1.1 | CVE-2026-39852 |
| io.quarkus:quarkus-vertx-http | 3.27.1 | 3.20.6.2, 3.27.4.1, 3.33.2.1, 3.36.3, 3.37.0 | CVE-2026-50559 |
| java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.10.0.7-1.el9 | CVE-2025-64720, CVE-2025-65018 |
| java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.11.0.10-2.el9 | CVE-2026-22016, CVE-2026-26740, CVE-2026-34282 |
| java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.12.0.8-1.2.el9 | CVE-2026-47063 |
| java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.0.9-1.2.el9 | CVE-2026-91415 |
| java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.1.2-1.2.el9 | CVE-2026-114938, CVE-2026-114939, CVE-2026-114940, CVE-2026-114941 and 1 more |
| java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | none | CVE-2026-91403 |
| libacl | 2.3.1-4.el9 | 2.4.0-1.el9_8 | CVE-2026-54369 |
| libcap | 2.48-10.el9 | 2.48-10.el9_8.1 | CVE-2026-4878 |
| org.bouncycastle:bcprov-jdk18on | 1.82 | 1.80.2, 1.81.1, 1.84 | CVE-2025-14813 |
| org.bouncycastle:bcprov-jdk18on | 1.82 | 1.84, 1.80.2 | CVE-2026-5598 |
| org.bouncycastle:bcprov-jdk18on | 1.82 | 1.85 | CVE-2026-13506, CVE-2026-8763 |
| org.freemarker:freemarker | 2.3.32 | 2.3.35 | CVE-2026-84939 |
| org.keycloak:keycloak-saml-core | 26.4.7 | 26.6.2 | CVE-2026-7307 |
| org.keycloak:keycloak-server-spi-private | 26.4.7 | 26.5.5 | CVE-2026-2603 |
| org.keycloak:keycloak-services | 26.4.7 | 26.4.15, 26.6.6, 26.7.2 | CVE-2026-18963 |
| org.keycloak:keycloak-services | 26.4.7 | 26.5.3, 26.2.13, 26.4.9 | CVE-2026-1529 |
| org.keycloak:keycloak-services | 26.4.7 | 26.5.3, 26.4.9 | CVE-2026-1486 |
| org.keycloak:keycloak-services | 26.4.7 | 26.5.5 | CVE-2026-2092, CVE-2026-2603, CVE-2026-3009 |
| org.keycloak:keycloak-services | 26.4.7 | 26.5.7 | CVE-2026-3872, CVE-2026-4282, CVE-2026-4634, CVE-2026-4636 |
| org.keycloak:keycloak-services | 26.4.7 | 26.6.2 | CVE-2026-7504, CVE-2026-7507, CVE-2026-7571 |
| org.keycloak:keycloak-services | 26.4.7 | 26.6.4 | CVE-2026-11800, CVE-2026-9086, CVE-2026-9795, CVE-2026-9800 |
| org.postgresql:postgresql | 42.7.7 | 42.7.11 | CVE-2026-42198 |
| org.postgresql:postgresql | 42.7.7 | 42.7.12 | CVE-2026-54291 |
| pcre2 | 10.40-6.el9 | 10.40-7.el9_8 | CVE-2026-103111, CVE-2026-86145, CVE-2026-89161 |
| pcre2-syntax | 10.40-6.el9 | 10.40-7.el9_8 | CVE-2026-103111, CVE-2026-86145, CVE-2026-89161 |
| sqlite-libs | 3.34.1-9.el9_7 | 3.34.1-11.el9_8 | CVE-2026-11822, CVE-2026-11824 |
| sqlite-libs | 3.34.1-9.el9_7 | 3.34.1-12.el9_9 | CVE-2026-119373, CVE-2026-119379, CVE-2026-119586 |

### PostgreSQL 16 alpine

| Package | Installed | Fixed in | CVEs |
|---|---|---|---|
| stdlib | v1.24.6 | 1.24.11, 1.25.5 | CVE-2025-61729 |
| stdlib | v1.24.6 | 1.24.12, 1.25.6 | CVE-2025-61726 |
| stdlib | v1.24.6 | 1.24.13, 1.25.7, 1.26.0-rc.3 | CVE-2025-68121 |
| stdlib | v1.24.6 | 1.25.10, 1.26.3 | CVE-2026-33811, CVE-2026-33814, CVE-2026-39820, CVE-2026-39836 and 1 more |
| stdlib | v1.24.6 | 1.25.11, 1.26.4 | CVE-2026-27145, CVE-2026-42504 |
| stdlib | v1.24.6 | 1.25.12, 1.26.5, 1.27.0-rc.2 | CVE-2026-39822 |
| stdlib | v1.24.6 | 1.25.13, 1.26.6, 1.27.0-rc.3 | CVE-2026-33818, CVE-2026-39821, CVE-2026-56853, CVE-2026-56858 and 3 more |
| stdlib | v1.24.6 | 1.25.8, 1.26.1 | CVE-2026-25679 |
| stdlib | v1.24.6 | 1.25.9, 1.26.2 | CVE-2026-32280, CVE-2026-32281, CVE-2026-32283 |
| stdlib | v1.24.6 | 1.26.10, 1.27.3 | CVE-2026-111943 |
| stdlib | v1.24.6 | 1.26.9, 1.27.2 | CVE-2026-78667, CVE-2026-78669, CVE-2026-97031 |

### Apprise API

| Package | Installed | Fixed in | CVEs |
|---|---|---|---|
| bsdutils | 1:2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| curl | 8.14.1-2+deb13u7 | none | CVE-2026-12064, CVE-2026-8458 |
| libacl1 | 2.3.2-2+b1 | none | CVE-2026-54369 |
| libblkid1 | 2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| libcurl4t64 | 8.14.1-2+deb13u7 | none | CVE-2026-12064, CVE-2026-8458 |
| liblastlog2-2 | 2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| libmount1 | 2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| libncursesw6 | 6.5+20250216-2 | none | CVE-2025-69720 |
| libsmartcols1 | 2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| libsqlite3-0 | 3.46.1-7+deb13u2 | none | CVE-2026-119373, CVE-2026-119374, CVE-2026-119379 |
| libsystemd0 | 257.13-1~deb13u1 | none | CVE-2026-16742 |
| libtinfo6 | 6.5+20250216-2 | none | CVE-2025-69720 |
| libudev1 | 257.13-1~deb13u1 | none | CVE-2026-16742 |
| libuuid1 | 2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| login | 1:4.16.0-2+really2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| mount | 2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |
| ncurses-base | 6.5+20250216-2 | none | CVE-2025-69720 |
| ncurses-bin | 6.5+20250216-2 | none | CVE-2025-69720 |
| perl-base | 5.40.1-6+deb13u1 | none | CVE-2026-9538 |
| setuptools | 70.3.0 | 78.1.1 | CVE-2025-47273 |
| util-linux | 2.41.5-0+deb13u1 | none | CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 |

### WireMock 3.13.2 (stubs)

| Package | Installed | Fixed in | CVEs |
|---|---|---|---|
| golang.org/x/net | v0.40.0 | 0.53.0 | CVE-2026-33814 |
| golang.org/x/net | v0.40.0 | 0.55.0 | CVE-2026-25681, CVE-2026-27136 |
| golang.org/x/net | v0.40.0 | 0.56.0 | CVE-2026-46600 |
| golang.org/x/net | v0.40.0 | 0.57.0 | CVE-2026-39821 |
| golang.org/x/net | v0.40.0 | 0.60.0 | CVE-2026-78669 |
| golang.org/x/net | v0.40.0 | 0.62.0 | CVE-2026-78661 |
| stdlib | v1.26.3 | 1.25.11, 1.26.4 | CVE-2026-27145, CVE-2026-42504 |
| stdlib | v1.26.3 | 1.25.12, 1.26.5, 1.27.0-rc.2 | CVE-2026-39822 |
| stdlib | v1.26.3 | 1.25.13, 1.26.6, 1.27.0-rc.3 | CVE-2026-33818, CVE-2026-39821, CVE-2026-56853, CVE-2026-56858 and 3 more |
| stdlib | v1.26.3 | 1.26.10, 1.27.3 | CVE-2026-111943 |
| stdlib | v1.26.3 | 1.26.6, 1.27.0-rc.3 | CVE-2026-46600 |
| stdlib | v1.26.3 | 1.26.9, 1.27.2 | CVE-2026-78667, CVE-2026-78669, CVE-2026-97031 |
