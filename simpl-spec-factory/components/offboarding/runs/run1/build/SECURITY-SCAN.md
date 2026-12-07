# Security scan

Tool: Trivy 0.76.2 (/opt/homebrew/bin/trivy), `--severity HIGH,CRITICAL`. Raw JSON in `reports/trivy-*.json` (first pass).

| Target | Before (HIGH / CRITICAL) | After (HIGH / CRITICAL) | Fix |
|---|---|---|---|
| `trivy fs backend` (Maven dependencies) | 3 / 0 | 0 / 0 | lz4-java 1.11.4 and snappy-java 1.1.10.9 pinned in dependencyManagement |
| offb-factory-run1/offboarding-be:1.0.0 | 3 / 0 | 0 / 0 | same; temurin 21 JRE alpine base with `apk upgrade` |
| offb-factory-run1/certs:1.0.0 | 5 / 0 | 0 / 0 | pip, setuptools (and pip's vendored msgpack, urllib3) removed from the image |
| offb-factory-run1-ui:1.0.0 (nginx-unprivileged 1.31 alpine 3.24) | 25 / 2 | 0 / 0 | `apk upgrade` in the image, curl and libcurl removed (report reports/trivy-ui-image.json) |
| `trivy fs ui` (npm lockfiles of the UI and its browser check, plus secrets) | 0 / 0 | 0 / 0 | none needed; `npm audit` also 0 (reports/trivy-ui-fs.json) |
| postgres:16-alpine@sha256:f2f9... | 39 / 1 | 39 / 1 | open, see below |
| apache/kafka:4.1.1@sha256:0bc1... | 99 / 6 | 99 / 6 | open, see below |
| wiremock/wiremock:3.13.2@sha256:0d4e... | 30 / 0 | 30 / 0 | open, see below |
| quay.io/keycloak/keycloak:26.8.2@sha256:7e66... | 5 / 0 | 5 / 0 | open, see below |

Open findings (all in third-party images I run unchanged; full id lists per package in reports/trivy-image-*.json):

- postgres:16-alpine: busybox, busybox-binsh, ssl_client CVE-2026-140044; libcrypto3, libssl3 CVE-2026-107494, CVE-2026-124709; libxml2 CVE-2026-11979, CVE-2026-86138 to 86144; gosu Go stdlib CVE-2025-68121 (CRITICAL) and 25 HIGH stdlib CVEs. Reason: the pinned digest is the newest of postgres:16-alpine on 5 Dec 2026 (a fresh pull gave the same digest); fixed packages exist in Alpine but patching the vendor image is out of scope; gosu only drops privileges at start, its network code is not reachable.
- apache/kafka:4.1.1: Alpine OS packages (busybox, gnupg, gnutls CRITICAL CVE-2026-33845 and 42010, openssl CRITICAL CVE-2026-31789, libexpat, libpng, musl, p11-kit, zlib) and Java (kafka-clients CRITICAL CVE-2026-33557 and HIGH CVE-2026-35554, fixed in 4.1.2; jackson 2.19.0; jetty 12.0.22; jline; lz4 1.8.0 CVE-2025-66566 and CVE-2026-106451 without fixed version; snappy; plexus-utils). Reason: test broker only, not part of the component; moving to a newer Kafka image was not done in this run (budget); the backend's own kafka-clients comes from Spring Boot and is clean.
- wiremock/wiremock:3.13.2: Ubuntu packages (apt, curl, libbrotli1, openssl CVE-2026-84782) and the bundled pebble binary (golang.org/x/net, Go stdlib). Reason: test stub only; 3.13.2 is the version the build profile names (WireMock 3); pebble is never started.
- keycloak 26.8.2: java-21-openjdk-headless CVE-2026-91403 (no fixed version), sqlite-libs CVE-2026-119373, 119379, 119586, guava CVE-2026-102554. Reason: vendor image of the identity provider; newer 26.x digest not evaluated in this run.
