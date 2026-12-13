# Security scan

Scanner: Trivy 0.76.2 (`/opt/homebrew/bin/trivy`), vulnerability scanner, severity HIGH and CRITICAL.
Final scan: 10 Dec 2026, on the stack as it runs now.

Commands:

```
trivy fs --scanners vuln --severity HIGH,CRITICAL --skip-dirs schema-manager-fe/node_modules --skip-dirs schema-manager-be/target .
trivy image --scanners vuln --severity HIGH,CRITICAL <image>      # for every line of: bash stack.sh images
```

Reports (JSON): `security-scan/before/` (first scan of the earlier attempt, before any fix) and
`security-scan/after/` (final scan). SBOMs (CycloneDX): `sbom/`.

## Counts

Unique findings (vulnerability id, package, target) per target.

| Target | Before HIGH | Before CRITICAL | After HIGH | After CRITICAL |
|---|---|---|---|---|
| `work/` file system (pom.xml, package-lock.json) | 17 | 10 | 0 | 2 |
| `sm-factory-run2/schema-manager-be:2.0.0` | 29 | 10 | 0 | 2 |
| `sm-factory-run2/schema-manager-fe:2.0.0` | 26 | 1 | 0 | 0 |
| `sm-factory-run2/fuseki:6.3.0` | 12 | 0 | 0 | 0 |
| `sm-factory-run2/stubs:1` | 22 | 0 | 0 | 0 |
| Mailpit (`axllent/mailpit:latest@sha256:1c0beb8d...`, now `sm-factory-run2/mailpit:1`) | 7 | 0 | 0 | 0 |
| Apprise (`caronc/apprise:latest@sha256:f45f635d...`, now `sm-factory-run2/apprise:1`) | 54 | 0 | 54 | 0 |
| `quay.io/keycloak/keycloak:26.8.2@sha256:b12c63c2...` | 5 | 0 | 2 | 0 |

## What was fixed

| Target | Fix |
|---|---|
| Backend libraries | Spring Boot 3.5.14 managed versions raised to the patched ones in `pom.xml`: Tomcat 10.1.63 (was 10.1.54), Jackson 2.21.9 (2.21.2), Micrometer 1.15.12 (1.15.11), Spring Framework 6.2.19 (6.2.18). The parent stays at 3.5.14, as the technology stack requires. |
| Backend, Fuseki, UI images | Current slim Alpine bases pinned by digest, plus `apk upgrade --no-cache` in the runtime stage (busybox, OpenSSL, sqlite, curl, expat, libxml2, libxslt, musl, zlib). |
| Stubs image | npm, npx, corepack and the bundled `tar` removed (the stubs need node only); OS packages upgraded. |
| Mailpit | Wrapped in `infra/mailpit/Dockerfile`: the pinned upstream image plus `apk upgrade` (OpenSSL 3.5.10, busybox r32). No newer upstream image existed (same digest on 10 Dec 2026). |
| Apprise | Wrapped in `infra/apprise/Dockerfile`: the pinned upstream image plus `apt-get upgrade` (glibc deb13u6) and setuptools 84.2.1. |
| Keycloak | No newer image: tag 26.8.2-4 has the same digest as 26.8.2. Three sqlite findings of the first scan are gone in the current Trivy database. |

## Findings still open, with the reason

| Id | Package | Target | Reason it stays |
|---|---|---|---|
| CVE-2026-47884 (CRITICAL) | org.springframework:spring-webmvc 6.2.19 | backend image, `pom.xml` | Fixed only in Spring Framework 7.0.9 (Spring Boot 4). No public 6.2.x release after 6.2.19 exists on Maven Central (checked 10 Dec 2026). The technology stack fixes Spring Boot 3.5.14, and changing it needs a decision. Not reachable: the flaw needs `XsltView` with a `/**` mapping that renders views; the backend has no view rendering at all (REST controllers only, no XsltView in the code or on the classpath use). |
| CVE-2026-47890 (CRITICAL) | org.springframework:spring-webmvc 6.2.19 | backend image, `pom.xml` | Same fix situation as above. Not reachable: the flaw needs Server-Sent Events with view fragments; the backend uses no SSE and no view fragments. |
| CVE-2026-102554 (HIGH) | com.google.guava:guava 33.6.0-jre | Keycloak image | Inside the Keycloak distribution; no Keycloak image with a newer Guava exists yet. Keycloak is the identity provider of the test stack (D39), not part of the component. |
| CVE-2026-91403 (HIGH) | java-21-openjdk-headless | Keycloak image | Red Hat status `will_not_fix` (CA distrust list change); no fixed package. Test infrastructure. |
| CVE-2025-69720 (HIGH) | ncurses (4 packages) | Apprise image | Debian 13 has no fixed version (status `affected`). Apprise is the notification relay of the test stack (D41); it is not exposed on a host port. |
| CVE-2026-119373, CVE-2026-119374, CVE-2026-119379 (HIGH) | libsqlite3-0 | Apprise image | No fixed Debian version. Apprise runs in stateless mode and does not use sqlite. |
| CVE-2026-12064, CVE-2026-8458 (HIGH) | curl, libcurl4t64 | Apprise image | No fixed Debian version. curl is only used by the health check against 127.0.0.1. |
| CVE-2026-16742 (HIGH) | libsystemd0, libudev1 | Apprise image | No fixed Debian version; systemd does not run in the container. |
| CVE-2026-54369 (HIGH) | libacl1 | Apprise image | No fixed Debian version. |
| CVE-2026-76642, CVE-2026-78408, CVE-2026-78409, CVE-2026-78410 (HIGH) | util-linux family (9 packages each: bsdutils, libblkid1, liblastlog2-2, libmount1, libsmartcols1, libuuid1, login, mount, util-linux) | Apprise image | No fixed Debian version. No login or mount is used in the container. |
| CVE-2026-9538 (HIGH) | perl-base | Apprise image | Debian status `fix_deferred`. |
| CVE-2025-47273 (HIGH) | setuptools 70.3.0 | Apprise image | A record in a lower layer of the upstream image without a file path. The active setuptools is 84.2.1 (`python3 -c "import setuptools; print(setuptools.__version__)"` in the image). Removing the record means rebuilding Apprise from source, out of proportion for a test relay. |

The 54 Apprise HIGH count is per package; it is 15 distinct vulnerability ids, none with a fixed
Debian package except the two already applied.

## API fuzzing (Schemathesis 4.35.3)

Run on 10 Dec 2026 against the running stack with the step 70 settings (input contract
`specs/api/schema_openapi.yaml`, user ga-admin, 30 examples, seed 1). Output:
`security-scan/schemathesis-run-final.txt`. 1118 generated cases, **no 5xx**. The 8 findings left are
decided behaviour, not defects:

| Check | Operation | Why it is right |
|---|---|---|
| ST108 `next` is null | GET /schemas | D31: `next` is null on the last page. |
| ST202 400 for SEARCH with resourceType | GET /schemas | D48. |
| ST202 400 for a PNG as schema file | POST /schemas, POST versions | D22: a file that is not Turtle is a validation error. |
| ST202 415 without a body | POST /schemas, POST versions | D55 step 2: request media type first. |
| ST103 404 | GET and POST /vocabularies | D2: the Vocabulary Manager operations are out of scope and not built. |
| ST205 Allow `GET, PATCH` on OPTIONS | /schemas/{schemaName} | OPTIONS now gets 405 (fixed in this session). `GET` is declared by D16, which adds the latest-content read missing from the input contract. |

`security-scan/schemathesis-earlier-attempt.txt` is the run of the interrupted attempt (one more
finding, a URL with an encoded semicolon, which no longer appears with seed 1).
