# Security scan

Tool: Trivy 0.76.2 (`/opt/homebrew/bin/trivy`, vulnerability DB downloaded at scan time on 9 December 2026), severities HIGH and CRITICAL. Raw results are in `security/` (JSON). SBOMs (CycloneDX) are in `sbom/`:

- `sbom-backend-maven.cdx.json`: 136 components, from the Maven build.
- `onboarding-be-1.7.2.cdx.json`: 205 components, from the backend image.
- `sbom-ui-npm.cdx.json`: 32 components, from the npm lock file.
- `onboarding-fe-1.7.2.cdx.json`: 71 components, from the UI image.

## Built by this run

| Target | Scanners | Before (H / C) | After (H / C) | What changed |
|---|---|---|---|---|
| Dependencies and config (`trivy fs`: `backend/pom.xml`, `ui/package-lock.json`, both Dockerfiles, compose) | vuln, secret, misconfig | 0 / 0 | 0 / 0 | None needed |
| `ob-factory-run5/onboarding-be:1.7.2` (Temurin 21 JRE, Alpine 3.24.4) | vuln, secret | 0 / 0 | 0 / 0 | None needed |
| `ob-factory-run5/onboarding-fe:1.7.2` (nginx-unprivileged) | vuln, secret | 96 / 9 | 2 / 4 | Base moved from `1.28-alpine` (Alpine 3.23.3, nginx 1.28.2, a stale tag) to `1.30-alpine` (Alpine 3.24.2), pinned by digest `sha256:f5116ed4...`, plus `apk upgrade` at build time |

### Open findings in the UI image, with reasons

All six are in the nginx.org build of nginx 1.30.6-r1. The fix is 1.30.7, which has no nginx-unprivileged image yet. `apk upgrade` does not replace the nginx.org package. Alpine's own nginx 1.30.8 has different compiled paths and a different user model, so swapping it in would break the unprivileged layout. The UI's nginx serves static files only: plain HTTP/1.1 on 8080, with no TLS, no HTTP/2 or HTTP/3, no mail module use, no `proxy_pass`, no resolver, and no SSI or mirror (`ui/docker/nginx.conf`).

| CVE | Severity | Affected feature | Why not reachable here |
|---|---|---|---|
| CVE-2026-113425 | CRITICAL | Mail proxy use-after-free | No `mail` block |
| CVE-2026-121810 | CRITICAL | HTTP/3 use-after-free | No `quic`/`http3` listener |
| CVE-2026-123007 | CRITICAL | HTTP/2 flow control overflow | No `http2` |
| CVE-2026-123633 | CRITICAL | HTTP/2 with proxying, use-after-free | No `http2`, no proxying |
| CVE-2026-118899 | HIGH | TLS 1.3 listener infinite loop | No `ssl` listener |
| CVE-2026-123634 | HIGH | Resolver with variable proxy names and SSI/mirror | No resolver, proxy, SSI or mirror |

**Action:** move to the first nginx-unprivileged 1.30.7+ digest when it is published. Rebuild with `bash stack.sh up` and rescan.

## Third-party images of the stack (fixed by the build profile or test-only)

| Image (pinned digest) | H / C | Role | Reason it stays |
|---|---|---|---|
| `quay.io/keycloak/keycloak:26.4.7` | 91 / 9 | Identity (IAA slice) | Version fixed by the profile ("Keycloak 26.4.7"). Findings sit in Keycloak's own jars and the bundled JDK; a newer Keycloak is the fix (owner: IAA) |
| `tier-1-gateway:3.0.5` | 12 / 0 | Gateway (IAA slice) | The profile forbids changing the gateway image. Findings are Alpine OS packages (sqlite, openssl, busybox) |
| `postgres:16-alpine` (`sha256:a0aa83bb...`, the newest 16-alpine digest, PostgreSQL 16.16, Alpine 3.25.0) | 25 / 1 | Store | All 26 are Go standard-library findings in `gosu`, which only drops privileges in the entrypoint and handles no input. The PostgreSQL server itself has none |
| `caronc/apprise:1.2` | 328 / 32 | Mail relay, test stack only | Upstream image on Debian with an old OS layer; only reachable inside the compose network |
| `axllent/mailpit:v1.28` | 76 / 3 | Test mail sink, test stack only | Go stdlib and x/crypto in the binary, Alpine libs; test-only |
| `wiremock/wiremock:3.13.2` | 34 / 0 | Stubs, test stack only | Go stdlib in the entrypoint helper, Debian packages; test-only |

None of the test-only images would be part of a deployment of Onboarding. They are listed because the profile asks for every image of the stack.

## Commands

```
trivy fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL --skip-dirs ui/node_modules --skip-dirs backend/target .
trivy image --scanners vuln,secret --severity HIGH,CRITICAL ob-factory-run5/onboarding-be:1.7.2
trivy image --scanners vuln,secret --severity HIGH,CRITICAL ob-factory-run5/onboarding-fe:1.7.2
trivy image --scanners vuln --severity HIGH,CRITICAL <each third-party image of `docker compose config --images`>
trivy image --format cyclonedx -o sbom/<image>.cdx.json <image>
```
