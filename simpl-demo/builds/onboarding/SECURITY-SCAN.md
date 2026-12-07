# Security scan

Tool: Trivy at `/opt/homebrew/bin/trivy`, severity HIGH and CRITICAL, run on 4 Dec 2026. JSON reports are in
`reports/trivy/` (`*-before.json` first scan, `*-after.json` after the fixes).

## Dependencies (`trivy fs --severity HIGH,CRITICAL work/`)

| Target | Before | After |
|---|---|---|
| `backend/pom.xml` (Maven) | 0 | 0 |
| `ui/package-lock.json` (npm) | 0 | 0 |
| Secrets in files | 0 | 0 |

The library versions are pinned (Spring Boot 4.1.3 parent, Tika 4.2.0, DSS 6.5.1, resilience4j 2.4.0, ShedLock
7.12.0; exact npm versions with a lock file).

## Images of the running stack (`trivy image`)

| Image | Before (HIGH / CRITICAL) | Fix | After |
|---|---|---|---|
| `ob-factory-run3-backend:local` (eclipse-temurin 21 JRE alpine, pinned) | 0 / 0 | `apk upgrade` in the image already | 0 / 0 |
| `ob-factory-run3-ui:local` (nginx alpine-slim, pinned) | 0 / 0 (first scan after build) | `apk upgrade` in the image | 0 / 0 |
| `postgres:16-alpine` (pinned) | 39 / 1 | local image: `apk upgrade`, `gosu` removed, runs as postgres | 0 / 0 |
| `axllent/mailpit:v1.34.1` (pinned) | 7 / 0 | local image: `apk upgrade` | 0 / 0 |
| `alpine/socat` (pinned, D60 sidecar) | 7 / 0 | local image: `apk upgrade`, runs as nobody | 0 / 0 |
| `wiremock/wiremock:3.13.2-1` (pinned) | 64 / 4 | local image: `apt-get upgrade`, `gosu` removed (unused) | 0 / 0 |
| `quay.io/keycloak/keycloak:26.8.2` (pinned) | 5 / 0 | none possible, see below | 5 / 0 |
| **Total** | **122 / 5** | | **5 / 0** |

## Left open

| Finding | Package | Fixed in | Why it stays |
|---|---|---|---|
| CVE-2026-91403 (HIGH) | java-21-openjdk-headless in Keycloak | no fix published | No fixed version exists yet. |
| CVE-2026-119373, CVE-2026-119379, CVE-2026-119586 (HIGH) | sqlite-libs in Keycloak | 3.34.1-12.el9_9 | The Keycloak image is UBI micro without a package manager, so the package cannot be upgraded in a derived image without rebuilding Keycloak's base. The fix arrives with the next Keycloak image. Keycloak is the test identity provider of the stack, not part of the delivered component. |
| CVE-2026-102554 (HIGH) | guava 33.6.0-jre inside Keycloak | 33.7.2 | A library of Keycloak itself; replacing it in the server would be an untested Keycloak build. Same reason as above. |

## Build-stage images (not shipped)

These images only compile the code; nothing from them runs in the stack except the built artefacts.

| Image | HIGH / CRITICAL | Note |
|---|---|---|
| `maven:3.9-eclipse-temurin-21-alpine` (pinned) | 21 / 4 | Build tools only; the runtime image is scanned clean. |
| `node:24-alpine` (pinned) | 26 / 0 | Build tools only; the runtime image is scanned clean. |

## Other security measures in the build

- Token validation on every call: signature (JWKS), issuer, audience, expiry, end-user tokens only (OWT-A07).
- Role check per operation from the route table; ownership checks answer 404 for other users' requests.
- Strict input validation with limits (D16, D31, Q3), parameterised SQL only, problem details without internals.
- Outgoing URLs from rules: https only, host allow list, no redirects, timeouts (OWA-API7).
- eIDAS documents verified with EU DSS against a trust list before use (OWT-A08).
- Containers run as non-root users (backend 10001, UI 101, postgres, socat nobody); resource limits 1 CPU and 1 GiB.
- SBOMs (CycloneDX) in `sbom/`: Maven dependencies, npm lock file, backend and UI images.
