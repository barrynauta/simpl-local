# Security scan (Trivy, HIGH and CRITICAL)

Tool: /opt/homebrew/bin/trivy, `trivy fs` on work/ (ui/node_modules skipped, package-lock.json scanned) and `trivy image` on every image of `bash stack.sh images`. Raw results: `reports/trivy-*.json`.

## First scan and fixes

| Target | First scan | Fix | Now |
|---|---|---|---|
| fs (backend pom, ui lock file) | 3 HIGH (lz4-java, snappy-java) | versions raised in dependencyManagement (1.11.4, 1.1.10.9) | 0 |
| backend image | 12 HIGH | same pins, `apk upgrade` in the runtime stage | 0 |
| ui image | 13 HIGH | `apk upgrade` | 0 |
| certgen image | 0 | `apk upgrade` | 0 |
| stubs and agents image (WireMock) | 30 HIGH | `apt-get upgrade`, unused /usr/bin/pebble removed; agents now use this image | 0 |
| nginx (agents-tls, agent-untrusted) | 13 HIGH | rebuilt with `apk upgrade` | 0 |
| postgres | 39 HIGH, 1 CRITICAL | rebuilt with `apk upgrade` | 25 HIGH, 1 CRITICAL |
| kafka | 47 HIGH, 1 CRITICAL | rebuilt with `apk upgrade` | 16 HIGH |
| keycloak | 5 HIGH | none possible | 5 HIGH |

## Open findings, with the reason

| Image | Findings | Reason not fixed |
|---|---|---|
| postgres (16-alpine) | 25 HIGH, 1 CRITICAL in Go stdlib 1.24.6 of /usr/local/bin/gosu | gosu is a static binary of the upstream image, only used at container start to drop root. Replacing it means rebuilding the official image. Not reachable from the network. Fixed by a newer upstream image digest. |
| kafka (apache/kafka) | 16 HIGH in jars of the Kafka distribution (jackson-core and databind 2.21.2, lz4-java 1.10.2, snappy-java 1.1.10.7, jetty-security 12.0.34, jline 3.30.4) | The jars are part of the vendor distribution; swapping them inside the image is unsupported. Test stack only; the broker is not exposed except the test listener. Fixed by a newer Kafka release. |
| keycloak 26.8.2 | 5 HIGH: guava 33.6.0 (fix only as an android build), sqlite-libs (RHEL fix), java-21-openjdk-headless (no fix) | Vendor image built on UBI micro without a package manager; fix comes with the next Keycloak release. Test identity provider only. |

Totals now: 46 HIGH and 1 CRITICAL, all in third-party images used unchanged in content; 0 in the component's own code, dependencies and images.

Static analysis: SpotBugs 4.9.3.0 at threshold High on the backend: 0 findings.
