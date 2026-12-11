# Security scan

Tool: Trivy at /opt/homebrew/bin/trivy, severity HIGH and CRITICAL. Scan date: 7 December 2026. Raw JSON reports are in `security/`.

## Commands

```
trivy fs --severity HIGH,CRITICAL --skip-dirs ui/node_modules --skip-dirs backend/target .
trivy image --severity HIGH,CRITICAL <image>      # for every image in ./stack.sh images
```

## Counts before and after fixes

| Target | Before | After | Fix |
|---|---|---|---|
| `trivy fs` on work/ | 3 HIGH | 0 | lz4-java 1.11.2 to 1.11.4 and snappy-java 1.1.10.7 to 1.1.10.9 pinned in backend/pom.xml dependencyManagement (both come in through kafka-clients) |
| offb-factory-run5-backend (our service) | 12 HIGH | 0 | the same two pins, plus `apk upgrade` in the runtime stage (busybox, openssl) |
| offb-factory-run5-ui (our UI) | 1 CRITICAL, 70 HIGH | 0 | `apk upgrade` in the nginx-unprivileged runtime stage, then back to user 101 |
| offb-factory-run5-stubs (test stub) | 30 HIGH | 0 | `apt-get upgrade`, and removed `/usr/bin/pebble` (an unused Go binary in the WireMock base) |
| offb-factory-run5-agents-tls (test TLS front for agents) | 1 CRITICAL, 71 HIGH | 0 | own two-line Dockerfile on the pinned nginx image with `apk upgrade` |
| offb-factory-run5-certgen (one-shot) | not scanned separately | | python alpine plus openssl, runs once and exits, holds no service |
| apache/kafka:4.1.1 | 6 CRITICAL, 99 HIGH | open | see below |
| quay.io/keycloak/keycloak:26.5 | 9 CRITICAL, 78 HIGH | open | see below |
| postgres:16-alpine | 1 CRITICAL, 39 HIGH | open | see below |
| wiremock/wiremock:3.13.2 (agents) | 30 HIGH | open | see below |

## Reasons for the open findings

All open findings are in third-party images of the test stack. The build profile fixes these images and their versions, and they are pinned by digest. None of them is part of the delivered component (`offboarding-be` and its UI).

- **apache/kafka:4.1.1** (82 in Alpine packages, 23 in bundled jars): a test broker on the internal network, plaintext by the build profile. Rebuilding the vendor image would change the image the profile names. In production the platform's managed Kafka applies.
- **quay.io/keycloak/keycloak:26.5** (25 in UBI packages, 62 in bundled jars): a test identity provider started in dev mode. The UBI micro image has no package manager, so no in-place upgrade is possible. In production the programme's Keycloak applies.
- **postgres:16-alpine** (14 in Alpine packages, 26 in the bundled gosu Go binary): a test store on the internal network only, no host port. An `apk upgrade` layer would fix the Alpine part, but we keep the profile image unchanged so backup and restore commands in docs/operations.md match the stock image.
- **wiremock/wiremock:3.13.2** for the agents (8 Ubuntu, 22 in the pebble Go binary): a test double. The stubs image shows that the same fix works; the agents use the stock image so that E119 (recreate the agents container) runs on the image the profile names.

## Secrets and misconfiguration

`trivy fs` reports no secrets. The passwords in docker-compose.yml and the Keycloak realm files are test values for the local stack only. The service reads every credential from environment variables.
