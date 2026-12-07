# Security scan

Tool: Trivy at /opt/homebrew/bin/trivy. Severity filter: HIGH and CRITICAL.
Commands:

- `trivy fs --severity HIGH,CRITICAL --skip-dirs ui/node_modules --skip-dirs scan .` on work/.
- `trivy image --severity HIGH,CRITICAL <image>` on every image from `./stack.sh images` (script: `scan/scan-images.sh`).

Raw JSON results: `scan/before/` and `scan/after/`. Summary: `scan/after/summary.txt`.

## Counts (HIGH + CRITICAL)

| Target | Before | After | Owner |
|---|---|---|---|
| work/ (fs) | 3 | 0 | own |
| offb-factory-run3-backend | 12 | 0 | own |
| offb-factory-run3-ui | 27 | 0 | own |
| offb-factory-run3-stubs | 68 | 0 | own (test image) |
| offb-factory-run3-certgen | 3 | 0 | own (test image) |
| wiremock/wiremock:3.13.1 | 68 | not used | third party |
| apache/kafka | 105 (4.0.0) | 77 (4.0.2) | third party |
| quay.io/keycloak/keycloak:26.2 | 107 | 107 | third party |
| postgres:16-alpine | 40 | 40 | third party |
| nginx:1.28-alpine | 99 | 99 | third party |

## Fixes made

1. backend/pom.xml: dependencyManagement overrides lz4-java 1.11.2 to 1.11.4 and snappy-java 1.1.10.7 to 1.1.10.9. Both come in through kafka-clients. Tests still pass.
2. Backend, UI and certgen images: `apk upgrade --no-cache` in the final stage (busybox, openssl, libxml2, curl, musl, zlib, expat and others).
3. Stubs image: `apt-get upgrade`, and gosu removed. The WireMock entrypoint uses gosu only when the `uid` variable is set. This stack never sets it.
4. The agents service now runs on the patched stubs image with the plain WireMock entrypoint. The raw wiremock image is no longer used.
5. Kafka moved from 4.0.0 to 4.0.2 (same minor line, pinned by digest).

## Open findings and reasons

All open findings sit in third-party images, used as they are published. D128 allows findings in third-party test images when a reason is given.

- **Keycloak 26.2 (107).** Stand-in for the platform IdP. Findings are in keycloak-services, the JDK, jackson, bouncycastle and RHEL packages. Fixes need Keycloak 26.4 or later. The realm import and token exchange V2 setup were tested on 26.2 only. The test IdP is not shipped with the component.
- **Kafka 4.0.2 (77).** Stand-in for the platform broker. Findings are in Alpine OpenSSL and expat, jackson-databind and netty inside the broker. The newest digest of the tag still has them. The component only produces to it.
- **postgres:16-alpine (40).** Store for the local stack. The pinned digest is the newest for the tag. 26 findings are the Go stdlib in gosu, used only by the entrypoint. The rest are Alpine libxml2 and OpenSSL. Production runs on the platform-managed PostgreSQL.
- **nginx:1.28-alpine (99).** TLS front for the agent stub (agents-tls). Test infrastructure only. The pinned digest is the newest for the tag.

No secrets and no misconfigurations of HIGH or CRITICAL severity were reported for work/. The test keys and passwords in infra/ are local test values made at build time by certgen or listed in the realm import.
