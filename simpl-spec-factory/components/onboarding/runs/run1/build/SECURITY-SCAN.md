# Security scan

Scanner: Trivy 0.76.2 (`trivy fs` and `trivy image`, vulnerability scanner, severities HIGH and CRITICAL). Raw JSON:
`scan/` (before fixes) and `scan/after/` (after fixes, final state). Final scans were run after the last code change,
on the images the stack runs now.

## Counts (HIGH / CRITICAL)

| Target | Before | After |
|---|---|---|
| Filesystem (`work/`, Maven and npm lock data) | 0 / 0 | 0 / 0 |
| `ob-factory-run1/onboarding-be:1.7.2` (backend) | 0 / 0 | 0 / 0 |
| `ob-factory-run1/onboarding-ui:1.7.2` (nginx-unprivileged alpine-slim) | 10 / 0 | 0 / 0 |
| PostgreSQL (`postgres:16-alpine` by digest, then `ob-factory-run1/postgres:16-patched`) | 39 / 1 | 0 / 0 |
| WireMock (`wiremock/wiremock:3.13.2` by digest, then `ob-factory-run1/wiremock:3.13.2-patched`) | 30 / 0 | 0 / 0 |
| Mailpit (`axllent/mailpit:v1.29` by digest, then `ob-factory-run1/mailpit:1.34.1-patched`) | 60 / 0 | 0 / 0 |
| Keycloak (`quay.io/keycloak/keycloak:26.8.2` by digest) | 5 / 0 | 5 / 0 |
| **Total** | **144 / 1** | **5 / 0** |

`npm audit` on the UI: 0 vulnerabilities.

## Fixes

- UI: `apk upgrade` in the runtime stage, image rebuilt without cache.
- PostgreSQL: thin image `images/postgres` on the pinned digest, `apk upgrade`, `gosu` removed (Go CVEs; the image runs as `postgres` directly).
- WireMock: thin image `images/wiremock`, `apt-get upgrade`, unused `pebble` binary removed.
- Mailpit: moved to v1.34.1 (pinned by digest) with `apk upgrade`.
- Backend: Spring Boot 4.1.3 line, current dependencies; no findings.

## Open findings

All in the Keycloak image. Keycloak is reused as is (E1); its image is ubi9-micro without a package manager, so OS
packages cannot be upgraded in a derived image, and 26.8.2 is the pinned version of the build profile.

| Id | Package | Installed | Fixed in | Reason left open |
|---|---|---|---|---|
| CVE-2026-91403 | java-21-openjdk-headless | 21.0.13.1.2-1.2.el9 | none | No fixed version published. Concerns distrust of a CA; Keycloak here talks only to PostgreSQL and the browser. |
| CVE-2026-119373 | sqlite-libs | 3.34.1-11.el9_8 | 3.34.1-12.el9_9 | ubi-micro has no package manager; needs a new Keycloak image. Keycloak does not use SQLite (store is PostgreSQL); the library is there for rpm. |
| CVE-2026-119379 | sqlite-libs | 3.34.1-11.el9_8 | 3.34.1-12.el9_9 | Same as above. |
| CVE-2026-119586 | sqlite-libs | 3.34.1-11.el9_8 | 3.34.1-12.el9_9 | Same as above (the `.recover` command is in the sqlite shell, not shipped). |
| CVE-2026-102554 | com.google.guava:guava | 33.6.0-jre | 33.7.2 | Inside the Keycloak distribution; replacing a jar in a vendor distribution is not supported. Fix comes with a Keycloak release. |

Build-stage images (Maven and Node builders) are not run in the stack and were not scanned as targets; their output
(jar and static files) is covered by the backend and UI image scans.

## SBOM

- `sbom/onboarding-be.cdx.json`: CycloneDX 1.6 (CycloneDX Maven plugin 2.9.1), runtime dependencies of the backend.
- `sbom/onboarding-ui.cdx.json`: CycloneDX 1.5 (`npm sbom`), UI dependencies.
