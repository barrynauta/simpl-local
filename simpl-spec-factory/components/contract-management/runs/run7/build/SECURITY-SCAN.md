# Security scan (Trivy)

Tool: Trivy at `/opt/homebrew/bin/trivy`, severity HIGH and CRITICAL only. Raw results: `reports/trivy/` (`fs-before.json`, `fs-after.json`, `img-before-*.json`, `img-after-*.json`). Scanned on 19 Dec 2026.

## Counts

| Target | Before | After | Change |
|---|---|---|---|
| `trivy fs` on `work/` | 18 (2 pom.xml files x 9 library findings; 2 CRITICAL) | **0** | dependency overrides |
| image `cm-factory-run4/contract-manager:run7` | 16 (2 CRITICAL, 14 HIGH) | **6 HIGH** | dependency overrides, gpg and sqlite removed |
| image `cm-factory-run4/contract-ui:run7` | 7 HIGH | **6 HIGH** | sqlite removed |
| image `cm-factory-run4/stubs:run7` (test only) | 9 HIGH | **4 HIGH** | pip, setuptools and their vendored packages removed |
| `apache/kafka` | 87 (6 CRITICAL, 81 HIGH) on 4.1.2 | **58** (1 CRITICAL, 57 HIGH) on 4.3.1 | newer pinned digest |
| `quay.io/keycloak/keycloak` | 4 HIGH on 26.8.2 | **3 HIGH** on 26.8.3 | newer pinned digest |
| `postgres:16-alpine` | 34 (1 CRITICAL, 33 HIGH) | 34 | already the newest 16-alpine digest |
| `cgr.dev/chainguard/minio` | 0 | 0 | |

## Fixes made

* `pom.xml`: MinIO client 8.5.17 to 8.6.0 (CVE-2025-59952); overrides guava 33.8.0-jre, bcprov-jdk18on 1.87 (CVE-2025-14813, CVE-2026-8763 CRITICAL; CVE-2026-13506, CVE-2026-5598), lz4-java 1.11.4, snappy-java 1.1.10.12. MinIO 8.6 needs `okhttp-jvm` declared for Maven.
* Runtime image: `apk upgrade`, then gpg and its dependencies removed (takes sqlite-libs with it, CVE-2026-119586). Non-root user.
* Stub image: `pip`, `setuptools`, `wheel` uninstalled (msgpack, urllib3, setuptools findings); the stub uses the Python standard library only.
* Kafka and Keycloak moved to newer pinned digests.

## Open findings and reasons

| Image | Package | CVE | Reason it stays open |
|---|---|---|---|
| contract-manager, contract-ui | busybox, busybox-binsh, ssl_client 1.37.0-r32 | CVE-2026-124747, CVE-2026-38754 | Fixed versions (r33, r35) are not yet in the Alpine 3.24 repository (`apk policy busybox` shows r32 as newest). busybox is the base shell of the image. Rebuild picks up the fix as soon as Alpine publishes it. |
| stubs (test only) | busybox, busybox-binsh, ssl_client 1.38.0-r9 | CVE-2026-124747 | Same: fix not yet in Alpine 3.25. |
| stubs (test only) | sqlite-libs 3.54.1-r0 | CVE-2026-119586 | Required by the Python runtime of the base image; fix not yet published. The stub never uses sqlite. Not shipped. |
| apache/kafka 4.3.1 | libexpat, sqlite-libs, openssl, busybox, jackson-databind 2.x and others (58) | various | Third-party broker image, newest available digest; not our code. The broker is internal to the stack. To be tracked by the platform's Kafka chart owner. |
| postgres:16-alpine | Go `stdlib` in `gosu` (31), busybox | various | Newest digest of the official image; the Go findings are in the entrypoint helper `gosu`, not in PostgreSQL. |
| keycloak 26.8.3 | sqlite-libs, java-21-openjdk-headless | CVE-2026-154739, CVE-2026-154740, CVE-2026-91403 | No fixed version published for the UBI 9 packages. |

No secrets and no misconfigurations were reported by the filesystem scan.
