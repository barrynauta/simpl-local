# Security scan

Tool: Trivy (`/opt/homebrew/bin/trivy`), severities HIGH and CRITICAL, database of 18 Dec 2026.
Commands: `trivy fs --severity HIGH,CRITICAL --scanners vuln,secret,misconfig .` on `work/`, and `trivy image --severity HIGH,CRITICAL <image>` on every image of `bash stack.sh images`. JSON reports of the final scan are in `security/`.

## Counts

| Target | Before (C/H) | After (C/H) | What was done |
|---|---|---|---|
| File system `work/` (dependencies, Dockerfiles, secrets) | 0 / 2 | 0 / 0 | lz4-java pinned to 1.11.4 (CVE-2026-106451, through kafka-clients). The 2 findings were one CVE seen in two pom files. |
| contract-manager image | 0 / 7 | 0 / 6 | `apk upgrade`; `gnupg` removed, which also removes sqlite-libs. |
| contract-ui image | 0 / 7 | 0 / 6 | Same as above. |
| stubs image (test only) | 0 / 12 | 0 / 7 | `pip` removed (vendored msgpack, setuptools). |
| Kafka | 1 / 57 | 0 / 26 | Thin image `images/kafka` on the pinned digest with `apk upgrade`. |
| PostgreSQL | 1 / 33 | 0 / 3 | Thin image `images/postgres`: `apk upgrade`, runs as user `postgres`, `gosu` removed (31 Go standard library findings). |
| MinIO | 0 / 2 | 0 / 0 | Newer pinned digest. |
| Keycloak | 0 / 5 | 0 / 1 | 26.8.2 to 26.8.3, pinned digest. |
| **Total** | **2 / 125** | **0 / 49** | |

No secrets and no Dockerfile misconfigurations were found.

## Open findings and reasons

| Image | Package | Findings | Reason it stays |
|---|---|---|---|
| contract-manager, contract-ui, stubs, PostgreSQL, Kafka | busybox, busybox-binsh, ssl_client (CVE-2026-124747, CVE-2026-38754) | 6 per service image, 3 in PostgreSQL, 6 in Kafka | Trivy names fixed releases (1.37.0-r33, r35) that the Alpine 3.24 repository does not ship yet; `apk upgrade` finds nothing newer. Busybox is the shell of the image. Rebuilding picks the fix up when Alpine publishes it. |
| stubs | sqlite-libs (CVE-2026-119586) | 1 | The Python runtime depends on it. Test-only image, not deployed. |
| Kafka | jackson-databind, jackson-core, jetty-security, jline, snappy-java, lz4-java, sqlite-libs | 20 | Java libraries shipped inside the Kafka distribution and Alpine packages it depends on. Replacing them means rebuilding Kafka; the broker is reused (E4, E8) and is internal to the stack. Take the next Kafka release that carries the fixes. |
| Keycloak | java-21-openjdk-headless (CVE-2026-91403) | 1 | No fixed version published yet. |

The services' own code and own dependencies have no open HIGH or CRITICAL finding.
