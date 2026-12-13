# Security scan

Trivy 0.76.2 (`/opt/homebrew/bin/trivy`), 13 December 2026, severities HIGH and CRITICAL.

Commands:

```
trivy fs --severity HIGH,CRITICAL --skip-dirs frontend/node_modules work/      # dependencies, config, secrets
trivy fs --severity HIGH,CRITICAL work/frontend                                 # npm dependencies (lock file)
for i in $(bash stack.sh images); do trivy image --severity HIGH,CRITICAL "$i"; done
```

## Counts

| Target | Before (HIGH / CRITICAL) | After (HIGH / CRITICAL) |
|---|---|---|
| work/ dependencies (backend/pom.xml) | 17 / 10 | 0 / 2 |
| work/frontend (package-lock.json) | 0 / 0 | 0 / 0 |
| sm-factory-run2/schema-manager-be:1.0.0 | not scanned before the fix; same jars as the pom line above | 0 / 2 |
| sm-factory-run2/schema-manager-fe:1.0.0 | 0 / 0 | 0 / 0 |
| sm-factory-run2/fuseki:6.3.0 | 0 / 0 | 0 / 0 |
| sm-factory-run2/stubs:1.0.0 | 0 / 0 | 0 / 0 |
| Apprise (caronc/apprise@sha256:f45f635d..., then sm-factory-run2/apprise:1.0.0) | 54 / 0 | 52 / 0 |
| quay.io/keycloak/keycloak:26.8.2@sha256:b12c63c2... | 5 / 0 | 5 / 0 |
| axllent/mailpit:v1.35.1@sha256:1f1a1099... | 0 / 0 | 0 / 0 |
| Total | 76 / 10 (plus the backend image) | 57 / 4 |

No misconfiguration or secret findings at HIGH or CRITICAL.

## Fixes

- Backend: versions over the Spring Boot 3.5.14 parent in `backend/pom.xml`: Tomcat 10.1.63 (12 findings),
  Jackson 2.21.10 (8), Micrometer 1.15.12 (2), Spring Framework 6.2.19 (3 of 5).
- Apprise: own image `infra/apprise/Dockerfile` on the pinned base, upgrading libc6 and libc-bin (2 findings).
- Own images start from pinned digests and run `apk upgrade` at build time.

## Open findings, with reasons

| Finding | Where | Reason it stays |
|---|---|---|
| CVE-2026-47884 CRITICAL spring-webmvc 6.2.19 (XsltView RCE) | backend jar and image | Fixed only in Spring Framework 7.0.9, which needs Spring Boot 4; the technology stack fixes Boot 3.5.14. Not reachable: the backend uses no XsltView and no view rendering at all (REST controllers with `@ResponseBody` only, no `/**` view mapping). |
| CVE-2026-47890 CRITICAL spring-webmvc 6.2.19 (SSE with view fragments) | backend jar and image | Same fix line (7.0.9). Not reachable: no Server-Sent Events and no view fragments. |
| 51 HIGH Debian packages without a fixed version (util-linux family, curl, libcurl, sqlite, ncurses, systemd libs, perl-base, libacl) | Apprise image | No fixed Debian 13 package is published yet. Apprise is internal only (no published port), receives requests from the backend only, and does not run curl or sqlite on input. |
| 1 HIGH setuptools 70.3.0 (CVE-2025-47273) | Apprise image | Reported from Python metadata of the base image; no setuptools package is installed to upgrade, and the path-traversal needs a package build with an attacker-chosen URL, which the Apprise API never does. |
| CVE-2026-136270 HIGH glibc (3 packages) | Keycloak 26.8.2 | The newest Keycloak 26.8.2 rebuild (26.8.2-4) is the same digest; the UBI micro base has no package manager to patch it. Exploit needs a set-uid program with a hostile environment; Keycloak runs as a non-root user without such programs in the stack. |
| CVE-2026-91403 HIGH OpenJDK (eMudhra intermediate CAs not distrusted) | Keycloak 26.8.2 | No fixed package in the image. Keycloak makes no outgoing TLS calls in this stack. |
| CVE-2026-102554 HIGH Guava 33.6.0 | Keycloak 26.8.2 | Inside the Keycloak distribution; to be fixed by a Keycloak release. Local test identity provider only. |
