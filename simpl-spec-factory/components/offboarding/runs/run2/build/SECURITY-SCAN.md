# Security scan

Tool: Trivy at `/opt/homebrew/bin/trivy`, severities HIGH and CRITICAL. Raw output in `reports/trivy/`
(`fs-before.txt`, `fs-after.txt`, `image-before-*.json`, `image-after-*.json`).

## trivy fs on work/ (dependencies, secrets, misconfiguration)

| Finding | Before | Fix | After |
|---|---|---|---|
| CVE-2026-106451 lz4-java 1.11.2 (via kafka-clients) | HIGH | forced 1.11.4 in `backend/pom.xml` | gone |
| CVE-2026-108106, CVE-2026-93451 snappy-java 1.1.10.7 (via kafka-clients) | HIGH | forced 1.1.10.9 | gone |
| DS-0002 no USER in `ui/Dockerfile` | HIGH | `USER 101` | gone |
| DS-0002 no USER in `stack/postgres/Dockerfile` (new derived image) | HIGH | `USER postgres`, gosu removed | gone |
| Secrets | none | | none |

Rescan result: 0 HIGH, 0 CRITICAL.

## trivy image on every image of the stack

| Image | Before (H/C) | Fix | After (H/C) |
|---|---|---|---|
| backend (eclipse-temurin 21 JRE alpine) | 12 / 0 | `apk upgrade`, lz4 and snappy overrides | 0 / 0 |
| ui (nginx-unprivileged 1.29 alpine) | 70 / 1 | `apk upgrade`, curl removed | 0 / 0 |
| certgen (python 3.13 alpine) | 8 / 0 | `apk upgrade`, pip and setuptools removed | 0 / 0 |
| stubs, agents (WireMock 3.13.2, Ubuntu) | 30 / 0 each | `apt-get upgrade`, unused `/usr/bin/pebble` (Go) removed | 0 / 0 each |
| agents-tls (nginx-unprivileged 1.29 alpine, was used directly) | 70 / 1 | derived image with `apk upgrade`, curl removed | 0 / 0 |
| postgres 16 alpine (was used directly) | 39 / 1 | derived image with `apk upgrade`; runs as postgres; gosu (Go stdlib findings) removed | 0 / 0 |
| kafka 4.1.1 (was used directly) | 99 / 6 | moved to 4.2.0 plus derived image with `apk upgrade` | 19 / 0 |
| keycloak 26.4 | 92 / 9 | moved to 26.7 | 17 / 2 |

## Remaining, with reasons

- kafka 4.2.0, 19 HIGH: Java libraries shipped inside the Apache Kafka distribution (jackson-core, jackson-databind,
  jline, plexus-utils, and the broker's own lz4 and snappy copies). They are part of the upstream broker; replacing
  jars inside a third-party broker image is not a safe fix. The broker is a test dependency, reachable only on the
  stack network and on localhost 8485. To fix when Apache publishes a Kafka image with updated libraries.
- keycloak 26.7, 17 HIGH and 2 CRITICAL: packages of the upstream Red Hat UBI base and of the Keycloak
  distribution (`reports/trivy/image-after-quay.io_keycloak_keycloak_26.7.json`). The image has no package manager,
  so the build cannot patch it; it is the newest Keycloak release line available. Used as the test identity
  provider on localhost only.
- The Maven builder and Node builder stages are not shipped and were not scanned as images.

## Other measures

All own images run as non-root users, with `no-new-privileges`; backend, ui, agents-tls and certgen run with a
read-only root file system. Secrets: `stack.sh up` writes random values to `.env` (git-ignored); the compose file has
local test defaults only so that the bare compose command starts. Management endpoints are on a port of their own.
