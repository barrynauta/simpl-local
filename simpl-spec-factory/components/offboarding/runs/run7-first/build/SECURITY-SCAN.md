# Security scan

Trivy 0.76.2 (`/opt/homebrew/bin/trivy`), vulnerability scanner, severities HIGH and CRITICAL, run on 10 Dec 2026. Raw results: `scan/*-before.json` and `scan/*-after.json`. Commands:

```
trivy fs --scanners vuln --severity HIGH,CRITICAL --skip-dirs offboarding-fe/node_modules --skip-dirs offboarding-be/target .
trivy image --scanners vuln --severity HIGH,CRITICAL <image>      # for every image of ./stack.sh images
```

## Counts

| Target | Before H / C | After H / C |
|---|---|---|
| fs (repository) | 49 / 3 | 49 / 3 |
| image apache_kafka @bff074a5d0051dbc0bbbcd25b045bb1fe84833ec | 100 / 6 | 100 / 6 |
| image nginx @15306c4d74667b1bc983f3683fd35331b2eceb1325c860d | 3 / 0 | 3 / 0 |
| image offb-factory-run7-backend | 3 / 0 | 0 / 0 |
| image offb-factory-run7-certs | 3 / 0 | 0 / 0 |
| image offb-factory-run7-stubs | 34 / 0 | 4 / 0 |
| image offb-factory-run7-ui | 10 / 0 | 0 / 0 |
| image postgres @a0aa83bb6b608d6d3471e79745b6be0fd25f09d1ae6a | 25 / 1 | 25 / 1 |
| image quay.io_keycloak_keycloak @b12c63c23040beff917078db3d3 | 2 / 0 | 2 / 0 |
| image wiremock_wiremock @0d4ecb3e4dc8213fd7a4d37d6a78f6e6b55 | 34 / 0 | 34 / 0 |
| **Total** | 273 | 227 |

The backend's Java dependencies (scanned inside the backend image, and `offboarding-be/pom.xml` in the fs scan) have no HIGH or CRITICAL finding.

## Fixed
- Backend image: `apk upgrade`, and the unused `gnupg`, `gpg`, `gnupg-keyboxd` and `sqlite-libs` packages of the JRE base removed (sqlite CVE-2026-119373, -119374, -119379 had no fixed package in the Alpine repository yet).
- UI image (nginx-unprivileged): `apk upgrade` (busybox, openssl, musl, zlib).
- certs init image: `apk upgrade` (busybox).
- stubs image: `apt-get upgrade` and the unused `/usr/bin/pebble` binary of the WireMock base removed (22 Go stdlib and x/net findings).

## Open, with reasons
| Target | Findings | Reason |
|---|---|---|
| fs: `offboarding-fe/yarn.lock` | 49 HIGH, 3 CRITICAL | `@angular/router` 21.2.22 (3 HIGH) is pinned by `@eui/deps-base` 21.4.4, which the technology stack mandates (D160); the fixed 21.2.25 needs a newer eUI release. All other findings (`@modelcontextprotocol/sdk`, `cross-spawn`, `vite`, `undici`, `tar`, `piscina`, `picomatch`, `webpack-dev-middleware`, `http-proxy-middleware`, `websocket-driver`, `figlet`, `deepmerge-ts`) are build and dev-server tools of the Angular CLI; they run only in the build stage and are not in the runtime image (the UI image scan is clean). |
| stubs image | 4 HIGH | glibc CVE-2026-136270, fixed in 2.43-2ubuntu2.8, not yet in the Ubuntu 26.04 mirror the build used (2.7 installed). Test-only container. |
| apache/kafka 4.1.0 | 100 HIGH, 6 CRITICAL | Pinned third-party image of the build profile (Alpine packages and bundled Java libraries). Test-only; a production deployment uses the shared Simpl Kafka chart. Patching would mean rebuilding the vendor image. |
| postgres 16-alpine | 25 HIGH, 1 CRITICAL | Go stdlib in the bundled `gosu` binary; the latest `16-alpine` digest is the one pinned. Test-only; production uses the shared Simpl PostgreSQL chart. |
| wiremock 3.13.2 (agents admin) | 34 HIGH | Ubuntu packages and `pebble` in the vendor image; test-only. The stubs image built on it is patched (above). |
| nginx 1.31-alpine (agents TLS) | 3 HIGH | busybox CVE-2026-140044 in the vendor image; test-only, no shell use. The latest `1.31-alpine` digest is the one pinned. |
| keycloak 26.8.2 | 2 HIGH | OpenJDK headless (no fixed version yet) and guava in the vendor image; test-only. |
