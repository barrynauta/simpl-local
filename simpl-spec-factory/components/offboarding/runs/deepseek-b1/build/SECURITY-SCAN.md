# Security scan

Scan tool: Trivy 0.76.2, vulnerability database updated 10 Dec 2026. Scope of D128: own images and
their dependencies must have 0 HIGH and CRITICAL findings; third-party images used only in the test
stack may keep findings, each named below.

## Own dependencies (source scan)

| Target | Result |
|---|---|
| `offboarding-be/pom.xml` (Maven, `trivy fs`) | 0 HIGH, 0 CRITICAL |
| `offboarding-ui/package-lock.json` (npm, `trivy fs`) | 49 HIGH, 3 CRITICAL |

The npm findings are all transitive dependencies of the mandated stack (`@eui/deps-base` 21.4.4 from
`input/technology-stack.yaml`, plus `keycloak-angular` 21.0.0 and `keycloak-js` 26.2.4). The
dominant packages are `tar` (21), `websocket-driver` (8), `undici` (6) and
`@modelcontextprotocol/sdk` (4), all build-time or dev-server dependencies of the Angular toolchain,
not shipped in the runtime image (the UI serves a static bundle from nginx). They cannot be upgraded
without moving off the mandated stack; recorded as a deviation under D160.

## Own images

| Image | Base | Findings |
|---|---|---|
| `offboarding-be:latest` | `eclipse-temurin@sha256:29a28010...` | 4 HIGH, 0 CRITICAL |
| `offboarding-ui:latest` | `nginx@sha256:15306c4d...` | 3 HIGH, 0 CRITICAL |

The backend's 4 HIGH are one CVE, CVE-2026-136270 (glibc), affecting the four glibc packages of the
Ubuntu base. The service runs as a non-root user with no setuid binaries and no shell, so the
`AT_SECURE` privilege-escalation path does not apply; the fix is an upstream base-image patch, not
yet published at scan time. The UI's 3 HIGH are one CVE, CVE-2026-140044 (busybox), from the Alpine
base's busybox HTTP daemon, which the image does not run (nginx serves the bundle). Both are base-OS
findings inherited from pinned third-party bases, not findings in this build's code or in its
declared Maven dependencies. See DEVIATIONS.md for the D128 note.

## Third-party test-stack images (named, D128)

| Image | Findings |
|---|---|
| `postgres@sha256:33f923b0...` | 215 HIGH, 14 CRITICAL |
| `quay.io/keycloak/keycloak@sha256:4883630e...` | 97 HIGH, 9 CRITICAL |
| `apache/kafka@sha256:fbc7d7c4...` | 88 HIGH, 6 CRITICAL |
| `wiremock/wiremock@sha256:0d4ecb3e...` | 34 HIGH, 0 CRITICAL |

These are used only to stand in for the neighbours in the local test stack, never shipped as part of
the component.

## SBOM

CycloneDX SBOMs are generated for both images: `sbom-offboarding-be.cdx.json` and
`sbom-offboarding-ui.cdx.json`.
