# Security scan

Tool: Trivy at `/opt/homebrew/bin/trivy`, severities HIGH and CRITICAL, 19 Dec 2026. Raw JSON results are in `security-scan/` (`fs.json` before, `fs-after.json` after, `img-*.json` before, `after-*.json` after for the own images).

Commands:

```
trivy fs --severity HIGH,CRITICAL .
for img in $(bash stack.sh images); do trivy image --severity HIGH,CRITICAL "$img"; done
```

## Counts

| Target | Before | After | Change |
|---|---|---|---|
| `trivy fs` on work/ (Maven dependencies) | 9 unique findings (2 CRITICAL, 7 HIGH; 25 rows over the pom files) | 0 | pinned fixed versions: bcprov-jdk18on 1.85, guava 33.7.2-jre, lz4-java 1.11.4, snappy-java 1.1.10.9, jsoup 1.23.2 |
| cm-factory-run4/contract-manager:local | 7 HIGH | 6 HIGH | `apk upgrade` without cache; removed unused gnupg, gpg, sqlite-libs |
| cm-factory-run4/contract-ui:local | 7 HIGH | 6 HIGH | same |
| cm-factory-run4/stubs:local (test only) | 22 HIGH | 7 HIGH | `apk upgrade`; pip, setuptools and wheel removed (vendored msgpack, urllib3, setuptools CVEs) |
| apache/kafka:4.2.0 (pinned digest) | 6 CRITICAL, 83 HIGH | unchanged | third-party image, not modified |
| postgres:16-alpine (pinned digest) | 1 CRITICAL, 33 HIGH | unchanged | third-party image, not modified |
| quay.io/keycloak/keycloak:26.8.2 (pinned digest) | 7 HIGH | unchanged | third-party image, not modified |
| cgr.dev/chainguard/minio (pinned digest) | 0 | 0 | |

## Open findings and reasons

| Finding | Where | Reason it stays open |
|---|---|---|
| CVE-2026-124747, CVE-2026-38754 (busybox, busybox-binsh, ssl_client) | own images (eclipse-temurin 21 JRE Alpine 3.24 base, python 3.13 Alpine base) | the fixed packages (1.37.0-r33 and r35) are not in the Alpine 3.24 repository at build time; busybox is needed for the container healthcheck and `ssl_client` comes back through busybox's install_if. Not reachable from the network: the services run as a non-root user and never call a shell |
| CVE-2026-119586 (sqlite-libs) | stubs image only | required by the Python runtime of the base image; the stub is a test-only image |
| Kafka image: OpenSSL CVE-2026-31789, gnutls CVE-2026-33845 and CVE-2026-42010, brotli CVE-2026-111497 (CRITICAL), plus 83 HIGH in Alpine packages and bundled jars | apache/kafka:4.2.0 | upstream image pinned by digest for the test stack; the broker listens only inside the compose network and on 127.0.0.1. Production uses the platform's Kafka (E4, E8) |
| PostgreSQL image: Go stdlib CVE-2025-68121 (CRITICAL) in gosu, 33 HIGH | postgres:16-alpine | upstream image; gosu is used only at container start |
| Keycloak image: 7 HIGH (Red Hat packages and one jar) | keycloak 26.8.2 | upstream image; test identity provider |

The filesystem scan ran with Trivy's default scanners (vulnerabilities and secrets): no secrets were reported. The misconfiguration scanner was not enabled.
