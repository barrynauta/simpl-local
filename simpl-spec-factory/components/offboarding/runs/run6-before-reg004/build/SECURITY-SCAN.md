# Security scan

Tool: Trivy at `/opt/homebrew/bin/trivy`, run on 9 December 2026.
Rerun with `./security-scan.sh` from `work/`. It writes JSON reports to `/tmp/offb6-trivy/after/` and prints the table below.

Scans:
- `trivy fs --scanners vuln,secret,misconfig` on `work/`, skipping `node_modules` and `target`.
- `trivy image --scanners vuln` on every image that `stack.sh images` lists.

Counts are per severity. The number in brackets is how many of those findings have a fixed version.

## Before

| target | critical | high | medium | low | unknown |
|---|---|---|---|---|---|
| fs work/ (vulnerabilities) | 3 (3) | 49 (49) | 31 (31) | 7 (7) | 0 |
| fs work/ (misconfigurations) | 0 | 3 | 0 | 3 | 0 |
| offb-factory-run6-backend:local | 0 | 3 (3) | 7 (7) | 1 (1) | 0 |
| offb-factory-run6-certs:local | 0 | 3 (3) | 1 (1) | 0 | 0 |
| offb-factory-run6-stubs:local | 0 | 34 (34) | 514 (449) | 124 (112) | 9 (9) |
| offb-factory-run6-ui:local | 1 | 26 | 20 | 57 | 0 |

The UI image "before" count was taken by the UI worker before its rebuild.

## After

| target | critical | high | medium | low | unknown |
|---|---|---|---|---|---|
| fs work/ (vulnerabilities, all in yarn.lock) | 0 | 0 | 9 (9, all need a new major) | 2 (1) | 0 |
| fs work/ (misconfigurations) | 0 | 2 | 0 | 2 | 0 |
| offb-factory-run6-backend:local | 0 | 0 | 0 | 0 | 0 |
| offb-factory-run6-certs:local | 0 | 0 | 0 | 0 | 0 |
| offb-factory-run6-stubs:local | 0 | 0 | 65 (0) | 12 (0) | 0 |
| offb-factory-run6-ui:local | 0 | 0 | 0 | 0 | 0 |
| postgres:16-alpine | 1 (1) | 25 (25) | 31 (31) | 3 (3) | 6 (6) |
| apache/kafka:4.0.0 | 8 (8) | 97 (95) | 137 (133) | 59 (58) | 0 |
| quay.io/keycloak/keycloak:26.4 | 9 (9) | 91 (90) | 235 (201) | 72 (37) | 0 |
| alpine:3.22 (base of certs) | 0 | 7 (7) | 11 (11) | 10 (10) | 0 |
| maven:3.9-eclipse-temurin-21 (build stage of stubs) | 0 | 9 (9) | 432 (295) | 60 (45) | 0 |
| nginx:1.31-alpine (base of ui) | 0 | 13 (13) | 11 (11) | 9 (9) | 0 |
| wiremock/wiremock:3.13.2 (base of stubs) | 0 | 34 (34) | 514 (449) | 124 (112) | 9 (9) |

## What was fixed

- **Backend jar.**
  - `simpl-api-iaa` pulls `openapi-generator` and `simpl-maven-plugin` in at compile scope. Both are excluded; the jar went from 315 to 240 libraries, which also removed the extra SLF4J providers.
  - `opentelemetry.version` is set to 1.67.0, which fixes CVE-2026-118259.
- **Backend image.** `apk upgrade`, and `sqlite-libs` is removed (the JRE does not use it). Result: 0 findings.
- **Certs image.** `apk upgrade` (busybox 1.37.0-r21). Result: 0 findings.
- **Stubs image.** `apt-get upgrade`, and the unused `pebble` Go binary is removed. Result: 0 HIGH or CRITICAL.
- **UI.**
  - All `@angular/*` packages moved to 21.2.27.
  - Yarn resolutions for tar, undici, websocket-driver, cross-spawn, `@modelcontextprotocol/sdk`, vite, vitest and others.
  - The runtime image now runs `apk upgrade`, runs as uid 101 and has a HEALTHCHECK.

## Open findings and reasons

1. **DS-0002 (HIGH) and DS-0026 (LOW) on `stack/certs/Dockerfile` and `stack/stubs/Dockerfile`.** Both are test-stack images, never shipped.
   - certs is a one-shot job that writes keys into a shared volume and exits.
   - stubs is WireMock, whose base image runs as root.
   - Accepted for the test stack.
2. **yarn.lock: 9 MEDIUM, 2 LOW.**
   - glob, minimatch, i18next, katex and uuid 8 only have fixes in a new major, which the eUI and Angular tool chain does not accept.
   - quill 2.0.3 has no fix.
   - All of these are build-time or eUI dependencies. The UI image has 0 findings.
3. **stubs image: 65 MEDIUM, 12 LOW.** These are Ubuntu packages with no fixed version yet (gnutls, gcc runtime, openssl). Test stack only.
4. **postgres, kafka, keycloak images.** These are third-party images that the test stack runs unchanged.
   - The pinned postgres:16-alpine digest is already the newest for that tag.
   - The criticals are in the images' own OS packages, a Go stdlib and bundled jars (jersey-client in Kafka; netty, bouncycastle and freemarker in Keycloak).
   - Moving to newer Kafka or Keycloak lines needs a stack retest. That was left as follow-up, because these images are not part of the delivered component.
5. **alpine, maven, nginx and wiremock base images.** Their counts are listed for completeness. Our derived images (certs, stubs, ui) apply the OS fixes, and the maven image is only a build stage.

## SBOM

- `sbom/offboarding-be.cdx.json`: CycloneDX 1.6 from the Maven build (254 components). It is also embedded in the jar under `META-INF/sbom/`.
- `sbom/offboarding-be-image.cdx.json` and `sbom/offboarding-fe-image.cdx.json`: CycloneDX from Trivy for the two delivered images.
