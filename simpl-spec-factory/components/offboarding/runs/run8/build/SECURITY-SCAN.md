# SECURITY-SCAN

Trivy 0.x at /opt/homebrew/bin/trivy, severity HIGH and CRITICAL, run on 12 Dec 2026. `trivy fs` needs
`--offline-scan` here (Maven Central rate-limits the Java index lookups of template pom files).

## Counts

| Target | Before | After | Note |
|---|---|---|---|
| trivy fs work/ | 5 | 5 | all in offboarding-fe/node_modules/@eui/cli skeleton pom.xml templates (see below) |
| offboarding-be:run8 | 0 | 0 | eclipse-temurin 21 JRE alpine, `apk upgrade` at build |
| offboarding-fe:run8 | 0 | 0 | UI agent fixed 52 yarn.lock findings with resolutions (UI-NOTES.md) |
| offboarding-stubs:run8 (stubs and agents) | 34 | 0 | `apt-get upgrade`, unused /usr/bin/pebble removed |
| offboarding-certs:run8 | 5 | 0 | pip and setuptools removed from the one-shot image |
| offboarding-agents-tls:run8 (nginx 1.29 alpine) | 71 | 0 | `apk upgrade` |
| postgres:16-alpine (pinned) | 26 | 26 | 25 HIGH, 1 CRITICAL, all in the Go stdlib of gosu and Alpine packages of the upstream image |
| quay.io/keycloak/keycloak:26.4 (pinned) | 103 | 103 | 94 HIGH, 9 CRITICAL, UBI 9 packages and the bundled JDK of the upstream image |
| apache/kafka (pinned) | 105 (4.1.1) | 77 (4.1.2) | moved to the newest patch tag 4.1.2; the rest are Alpine packages and libraries of the upstream image |

## Open findings and reasons

- 5 in offboarding-fe/node_modules/@eui/cli/lib/skeletons/*/pom.xml (spring-webmvc 6.0.10, spring-security-web
  6.4.4): project templates inside the eUI CLI package. They are never built, run or shipped; only an eUI CLI
  release can change them.
- postgres, keycloak, kafka: third-party images of the test stack, pinned by digest as the build profile asks
  (D128). They are not part of the delivered component and run only on the developer host, bound to 127.0.0.1.
  The newest patch tag was tried for each (D128): postgres:16-alpine and keycloak:26.4 already point at the newest
  digest; kafka moved from 4.1.1 to 4.1.2. The rest needs new upstream images.

No secret and no misconfiguration finding in the scan of work/.
