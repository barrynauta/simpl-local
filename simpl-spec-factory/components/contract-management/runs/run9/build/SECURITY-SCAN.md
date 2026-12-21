# Security scan (Trivy, HIGH and CRITICAL)

Tool: `/opt/homebrew/bin/trivy` (database of 20 Dec 2026). Commands:

```
trivy fs --severity HIGH,CRITICAL work/
trivy image --severity HIGH,CRITICAL <every image of ./stack.sh images>
```

JSON reports: `security/trivy-*-before*.json` and `security/trivy-*-after*.json`; counts made with
`tools/trivy_count.py` (`security/summary-before.txt`, `security/summary-after.txt`). "Distinct" counts one
package, version and vulnerability once even when several files carry it.

## Counts

| Target | Before | After | What changed |
|---|---|---|---|
| `trivy fs work/` (Maven dependencies) | 22 (9 distinct) | 0 | jsoup 1.21.2 to 1.23.2; managed versions for guava 33.7.2-jre, bcprov-jdk18on 1.85, snappy-java 1.1.10.9, lz4-java 1.11.4 (`pom.xml`) |
| contract-manager image | 7 | 0 | runtime layer rebuilt without cache so that `apk upgrade` takes the fixed busybox, ssl_client, sqlite-libs |
| contract-ui image | 7 | 0 | same |
| stubs image | 9 | 0 | `apk upgrade`; pip and its vendored urllib3, msgpack, setuptools removed (the stubs use the standard library only) |
| postgres | 34 (postgres:16-alpine) | 0 (cm-factory-run4/postgres:16-local) | `infra/postgres`: `apk upgrade`, gosu (old Go runtime, 31 findings) replaced by Alpine su-exec, image flattened |
| kafka | 116 (apache/kafka:4.1.1) | 16 (cm-factory-run4/kafka:4.3.1-local) | `infra/kafka`: newest release 4.3.1 plus `apk upgrade` |
| keycloak | 105, 93 distinct (26.4) | 40, 33 distinct (26.7.2) | newer 26.x digest (the profile allows 26.2 or later) |
| minio (cgr.dev/chainguard/minio) | 0 | 0 | |
| **Total** | **300** | **56** | |

Our own code and images (dependencies, contract-manager, contract-ui, stubs) have no open HIGH or CRITICAL
finding. Secret scanning (part of `trivy fs`) found nothing.

## Findings left open, with the reason

All open findings are inside third-party products that the stack runs unchanged as test infrastructure. None
is in a library our services load. Common reasons:

* **R1, vendor distribution**: the vulnerable jar ships inside the product's own distribution. Replacing jars
  inside Kafka or Keycloak would make an untested product build; the fix belongs to the vendor's next release.
* **R2, newest available**: the image is already the newest digest of the allowed line on 20 Dec 2026
  (Kafka 4.3.1, Keycloak 26.7.2).
* **R3, exposure**: the test profile publishes every port on 127.0.0.1 only; Kafka and Keycloak hold test data only.
* **R4, no package manager**: the Keycloak image is UBI 9 micro without `microdnf`; OS packages cannot be
  upgraded without rebuilding the image on another base.

### Kafka (cm-factory-run4/kafka:4.3.1-local), 16 HIGH, reasons R1, R2, R3

| Package (in /opt/kafka/libs) | Version | Fixed in | Note |
|---|---|---|---|
| jackson-core, jackson-databind | 2.21.2 | 2.21.7 | 8 CVEs (CVE-2026-68494, -89407, -89425, -54512, -54513, -68497, -91776, -91777); the broker parses only its own config and admin JSON |
| snappy-java | 1.1.10.7 | 1.1.10.9 | CVE-2026-108106, CVE-2026-93451; only for snappy-compressed batches, our producer does not compress |
| lz4-java | 1.10.2 | 1.11.4 | CVE-2026-106451; only for lz4-compressed batches |
| jetty-security | 12.0.34 | 12.0.36 | CVE-2026-10050; Kafka Connect REST, not started in the stack |
| jline-builtins, jline-remote-telnet | 3.30.4 | 3.30.15 | 4 CVEs; interactive shell tools, not used by the broker |

### Keycloak 26.7.2, 40 findings (33 distinct, 4 CRITICAL), reasons R1 to R4

| Package | Version | Fixed in | Reason |
|---|---|---|---|
| ca-certificates (CRITICAL CVE-2026-114406) | 2025.2.80 el9 | 2026.2.92 el9_8 | R4, R3 |
| java-21-openjdk-headless (CRITICAL CVE-2026-114938 and 6 HIGH, 1 without fix) | 21.0.12 | 21.0.13 | R4, R3 |
| glibc, glibc-common, glibc-langpack-en, pcre2, pcre2-syntax, sqlite-libs (2 without fix) | el9 | el9_8 / el9_9 | R4, R3 |
| netty-handler (CRITICAL CVE-2026-75595) | 4.1.136 | 4.1.137 | R1, R2, R3 |
| freemarker (CRITICAL CVE-2026-84939) | 2.3.32 | 2.3.35 | R1, R2; login page templates, realm themes are not uploaded in the test stack |
| bcprov-jdk18on (CRITICAL CVE-2026-8763, HIGH CVE-2026-13506) | 1.84 | 1.85 | R1, R2 |
| jackson-core, jackson-databind (5 CVEs) | 2.21.5 | 2.21.7 | R1, R2 |
| guava | 33.5.0-jre | 33.7.2 | R1, R2 |
| mssql-jdbc CVE-2025-59250 | 13.2.1 | (13.2.1.jre11) | R1; driver not used (dev-file database) |

Production note: in a real deployment Keycloak and Kafka come from the shared Simpl-Open platform
(reuse catalogue `identity-provider`, `messaging`), patched by their owners; these test-stack images are not shipped.
