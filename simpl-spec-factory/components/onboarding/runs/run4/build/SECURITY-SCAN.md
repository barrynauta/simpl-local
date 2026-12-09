# Security scan

Tool: Trivy 0.76.2 (`/opt/homebrew/bin/trivy`), 9 Dec 2026. Severity filter HIGH and CRITICAL.

Commands:

```
trivy fs --severity HIGH,CRITICAL work/                       # dependencies, secrets (default scanners)
trivy fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL work/   # also Dockerfiles and compose
trivy image --scanners vuln --severity HIGH,CRITICAL <image>  # every image of the stack (bash stack.sh images)
```

## Counts before and after

"Before" is the first scan of the finished stack. "After" is the scan of the stack as it runs now.

| Target | Before HIGH | Before CRITICAL | After HIGH | After CRITICAL | What changed |
|---|---|---|---|---|---|
| `trivy fs work/` (Maven, npm lock files, secrets, misconfig) | 0 | 0 | 0 | 0 | nothing needed |
| ob-factory-run4-backend (own) | 0 | 0 | 0 | 0 | already `apk upgrade` on the pinned JRE base |
| ob-factory-run4-ui (own) | 70 | 1 | 0 | 0 | `apk upgrade` and `apk del curl` in the runtime stage |
| postgres:16-alpine | 25 | 1 | 0 | 0 | derived image `images/postgres`: `apk upgrade`, `gosu` removed, runs as user postgres |
| wiremock/wiremock:3x (stubs) | 34 | 0 | 0 | 0 | derived image `images/stubs`: `apt-get upgrade`, unused `pebble` removed |
| axllent/mailpit:v1.34.1 | 7 | 0 | 0 | 0 | derived image `images/mailpit`: `apk upgrade` |
| caronc/apprise (latest, pinned digest) | 54 | 0 | 52 | 0 | derived image `images/apprise`: `apt-get upgrade`; the rest has no Debian fix |
| tier-1-gateway:3.0.5 (IAA slice) | 12 | 0 | 12 | 0 | not changed: the build profile forbids changing the gateway image |
| keycloak:26.4.7 (IAA slice) | 91 | 9 | 91 | 9 | not changed: version fixed by the IAA slice of the build profile |
| **Total** | **293** | **11** | **155** | **9** | |

The backend images on ports 8394 (eIDAS off) and 8399 (store down) use the same image as the backend.
The derived images keep the upstream base pinned by digest (`bash stack.sh images` lists them).

## SBOM

CycloneDX files in `sbom/`:

- `backend-maven.cdx.json`: Maven dependencies (cyclonedx-maven-plugin of the Spring Boot parent, written by every `mvn verify` to `backend/target/classes/META-INF/sbom/application.cdx.json` and packaged in the jar).
- `ui-npm.cdx.json`: npm dependencies from `ui/package-lock.json` (Trivy, CycloneDX format).
- `backend-image.cdx.json`, `ui-image.cdx.json`: the two own images, OS packages included (Trivy).

## Open findings and why

Reasons per image:

- **keycloak:26.4.7 (100 open, 9 CRITICAL).** Owner: IAA (identity provider). The build profile fixes Keycloak 26.4.7 with the upstream realms; the fixes are in later Keycloak releases (keycloak-services, jackson-databind, bouncycastle, netty, the UBI OpenJDK and sqlite packages). In the test stack every published port, Keycloak admin 8393 included, is bound to the loopback interface only. Action: IAA upgrades Keycloak; listed in DEVIATIONS.md.
- **tier-1-gateway:3.0.5 (12 open).** Owner: IAA (gateway). Alpine packages (openssl, sqlite, busybox) with fixes available. The build profile says "Do not change the gateway image", so no derived image. Action: the gateway image is rebuilt upstream.
- **apprise (52 open).** 51 Debian 13 packages (util-linux family, sqlite, curl, ncurses, systemd libs, acl, perl-base) that Debian marks "affected" or "fix_deferred": no fixed package exists yet, so `apt-get upgrade` cannot remove them. 1 Python finding (setuptools 70.3.0, fixed in 78.1.1): Trivy reads it from vendored package metadata; setuptools is not installed as a module in the image (`import setuptools` fails), so it cannot run. Apprise is the notification relay of the local stack (D20, E7); in a deployment the platform's notification service replaces it.

All open findings:

### code.europa.eu:4567/simpl/simpl-open/security/access-control-and-trust/supporting-security-services/gateway/tier-1-gateway:3.0.5 (12 open)

| Severity | Id | Package | Installed | Fixed in | Trivy status |
|---|---|---|---|---|---|
| HIGH | CVE-2026-140044 | busybox | 1.37.0-r31 | 1.37.0-r32 | fixed |
| HIGH | CVE-2026-140044 | busybox-binsh | 1.37.0-r31 | 1.37.0-r32 | fixed |
| HIGH | CVE-2026-107494 | libcrypto3 | 3.5.9-r1 | 3.5.10-r0 | fixed |
| HIGH | CVE-2026-124709 | libcrypto3 | 3.5.9-r1 | 3.5.9-r2 | fixed |
| HIGH | CVE-2026-107494 | libssl3 | 3.5.9-r1 | 3.5.10-r0 | fixed |
| HIGH | CVE-2026-124709 | libssl3 | 3.5.9-r1 | 3.5.9-r2 | fixed |
| HIGH | CVE-2026-107494 | openssl | 3.5.9-r1 | 3.5.10-r0 | fixed |
| HIGH | CVE-2026-124709 | openssl | 3.5.9-r1 | 3.5.9-r2 | fixed |
| HIGH | CVE-2026-119373 | sqlite-libs | 3.53.4-r0 | 3.54.1-r0 | fixed |
| HIGH | CVE-2026-119374 | sqlite-libs | 3.53.4-r0 | 3.54.1-r0 | fixed |
| HIGH | CVE-2026-119379 | sqlite-libs | 3.53.4-r0 | 3.54.1-r0 | fixed |
| HIGH | CVE-2026-140044 | ssl_client | 1.37.0-r31 | 1.37.0-r32 | fixed |

### ob-factory-run4-apprise:local (52 open)

| Severity | Id | Package | Installed | Fixed in | Trivy status |
|---|---|---|---|---|---|
| HIGH | CVE-2026-76642 | bsdutils | 1:2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | bsdutils | 1:2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | bsdutils | 1:2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | bsdutils | 1:2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-12064 | curl | 8.14.1-2+deb13u7 | none | affected |
| HIGH | CVE-2026-8458 | curl | 8.14.1-2+deb13u7 | none | affected |
| HIGH | CVE-2026-54369 | libacl1 | 2.3.2-2+b1 | none | affected |
| HIGH | CVE-2026-76642 | libblkid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | libblkid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | libblkid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | libblkid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-12064 | libcurl4t64 | 8.14.1-2+deb13u7 | none | affected |
| HIGH | CVE-2026-8458 | libcurl4t64 | 8.14.1-2+deb13u7 | none | affected |
| HIGH | CVE-2026-76642 | liblastlog2-2 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | liblastlog2-2 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | liblastlog2-2 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | liblastlog2-2 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-76642 | libmount1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | libmount1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | libmount1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | libmount1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2025-69720 | libncursesw6 | 6.5+20250216-2 | none | affected |
| HIGH | CVE-2026-76642 | libsmartcols1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | libsmartcols1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | libsmartcols1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | libsmartcols1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-119373 | libsqlite3-0 | 3.46.1-7+deb13u2 | none | affected |
| HIGH | CVE-2026-119374 | libsqlite3-0 | 3.46.1-7+deb13u2 | none | affected |
| HIGH | CVE-2026-119379 | libsqlite3-0 | 3.46.1-7+deb13u2 | none | affected |
| HIGH | CVE-2026-16742 | libsystemd0 | 257.13-1~deb13u1 | none | affected |
| HIGH | CVE-2025-69720 | libtinfo6 | 6.5+20250216-2 | none | affected |
| HIGH | CVE-2026-16742 | libudev1 | 257.13-1~deb13u1 | none | affected |
| HIGH | CVE-2026-76642 | libuuid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | libuuid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | libuuid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | libuuid1 | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-76642 | login | 1:4.16.0-2+really2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | login | 1:4.16.0-2+really2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | login | 1:4.16.0-2+really2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | login | 1:4.16.0-2+really2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-76642 | mount | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | mount | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | mount | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | mount | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2025-69720 | ncurses-base | 6.5+20250216-2 | none | affected |
| HIGH | CVE-2025-69720 | ncurses-bin | 6.5+20250216-2 | none | affected |
| HIGH | CVE-2026-9538 | perl-base | 5.40.1-6+deb13u1 | none | fix_deferred |
| HIGH | CVE-2025-47273 | setuptools | 70.3.0 | 78.1.1 | fixed |
| HIGH | CVE-2026-76642 | util-linux | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78408 | util-linux | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78409 | util-linux | 2.41.5-0+deb13u1 | none | affected |
| HIGH | CVE-2026-78410 | util-linux | 2.41.5-0+deb13u1 | none | affected |

### quay.io/keycloak/keycloak:26.4.7 (100 open)

| Severity | Id | Package | Installed | Fixed in | Trivy status |
|---|---|---|---|---|---|
| CRITICAL | CVE-2026-114406 | ca-certificates | 2025.2.80_v9.0.305-91.el9 | 2026.2.92_v9.0.319-90.3.el9_8 | fixed |
| CRITICAL | CVE-2026-75595 | io.netty:netty-handler | 4.1.128.Final | 4.2.17.Final, 4.1.137.Final | fixed |
| CRITICAL | CVE-2026-114938 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.1.2-1.2.el9 | fixed |
| CRITICAL | CVE-2025-14813 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.80.2, 1.81.1, 1.84 | fixed |
| CRITICAL | CVE-2025-14813 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.80.2, 1.81.1, 1.84 | fixed |
| CRITICAL | CVE-2026-8763 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.85 | fixed |
| CRITICAL | CVE-2026-8763 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.85 | fixed |
| CRITICAL | CVE-2026-84939 | org.freemarker:freemarker | 2.3.32 | 2.3.35 | fixed |
| CRITICAL | CVE-2026-18963 | org.keycloak:keycloak-services | 26.4.7 | 26.4.15, 26.6.6, 26.7.2 | fixed |
| HIGH | CVE-2026-68494 | com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.18.8, 2.21.4 | fixed |
| HIGH | CVE-2026-68494 | com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.18.8, 2.21.4 | fixed |
| HIGH | CVE-2026-89407 | com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.18.11, 2.21.7, 2.22.3 | fixed |
| HIGH | CVE-2026-89407 | com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.18.11, 2.21.7, 2.22.3 | fixed |
| HIGH | CVE-2026-89425 | com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.21.7, 2.22.3, 2.18.11 | fixed |
| HIGH | CVE-2026-89425 | com.fasterxml.jackson.core:jackson-core | 2.19.2 | 2.21.7, 2.22.3, 2.18.11 | fixed |
| HIGH | CVE-2026-54512 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.8, 3.1.4, 2.21.4 | fixed |
| HIGH | CVE-2026-54512 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.8, 3.1.4, 2.21.4 | fixed |
| HIGH | CVE-2026-54513 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.8, 2.21.4, 3.1.4 | fixed |
| HIGH | CVE-2026-54513 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.8, 2.21.4, 3.1.4 | fixed |
| HIGH | CVE-2026-68497 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.10, 2.21.6, 2.22.2 | fixed |
| HIGH | CVE-2026-68497 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.10, 2.21.6, 2.22.2 | fixed |
| HIGH | CVE-2026-91776 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.11, 2.21.7, 2.22.3 | fixed |
| HIGH | CVE-2026-91776 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.18.11, 2.21.7, 2.22.3 | fixed |
| HIGH | CVE-2026-91777 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.21.7, 2.18.11, 2.22.3 | fixed |
| HIGH | CVE-2026-91777 | com.fasterxml.jackson.core:jackson-databind | 2.19.2 | 2.21.7, 2.18.11, 2.22.3 | fixed |
| HIGH | CVE-2026-102554 | com.google.guava:guava | 33.4.8-jre | 33.7.2-android | fixed |
| HIGH | CVE-2025-66021 | com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer | 20240325.1 | 20260101.1 | fixed |
| HIGH | CVE-2025-59250 | com.microsoft.sqlserver:mssql-jdbc | 13.2.1 | 10.2.4.jre11, 11.2.4.jre11, 12.2.1.jre11, 12.6.5.jre11, 12.8.2.jre11, 12.10.2.jre11, 13.2.1.jre11 | fixed |
| HIGH | CVE-2026-40984 | io.micrometer:micrometer-core | 1.14.7 | 1.16.6, 1.15.12 | fixed |
| HIGH | CVE-2026-42583 | io.netty:netty-codec | 4.1.128.Final | 4.1.133.Final | fixed |
| HIGH | CVE-2026-59901 | io.netty:netty-codec | 4.1.128.Final | 4.1.136.Final | fixed |
| HIGH | CVE-2026-42579 | io.netty:netty-codec-dns | 4.1.128.Final | 4.2.13.Final, 4.1.133.Final | fixed |
| HIGH | CVE-2026-44893 | io.netty:netty-codec-haproxy | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | fixed |
| HIGH | CVE-2026-48059 | io.netty:netty-codec-haproxy | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | fixed |
| HIGH | CVE-2026-55851 | io.netty:netty-codec-haproxy | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | fixed |
| HIGH | CVE-2026-33870 | io.netty:netty-codec-http | 4.1.128.Final | 4.1.132.Final, 4.2.10.Final | fixed |
| HIGH | CVE-2026-42584 | io.netty:netty-codec-http | 4.1.128.Final | 4.2.13.Final, 4.1.133.Final | fixed |
| HIGH | CVE-2026-42587 | io.netty:netty-codec-http | 4.1.128.Final | 4.2.13.Final, 4.1.133.Final | fixed |
| HIGH | CVE-2026-55831 | io.netty:netty-codec-http | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | fixed |
| HIGH | CVE-2026-55833 | io.netty:netty-codec-http | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | fixed |
| HIGH | CVE-2026-56745 | io.netty:netty-codec-http | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | fixed |
| HIGH | CVE-2026-33871 | io.netty:netty-codec-http2 | 4.1.128.Final | 4.1.132.Final, 4.2.11.Final | fixed |
| HIGH | CVE-2026-42587 | io.netty:netty-codec-http2 | 4.1.128.Final | 4.2.13.Final, 4.1.133.Final | fixed |
| HIGH | CVE-2026-56819 | io.netty:netty-codec-http2 | 4.1.128.Final | 4.2.16.Final, 4.1.136.Final | fixed |
| HIGH | CVE-2026-44249 | io.netty:netty-handler | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | fixed |
| HIGH | CVE-2026-45416 | io.netty:netty-handler | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | fixed |
| HIGH | CVE-2026-50010 | io.netty:netty-handler | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | fixed |
| HIGH | CVE-2026-45674 | io.netty:netty-resolver-dns | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | fixed |
| HIGH | CVE-2026-47691 | io.netty:netty-resolver-dns | 4.1.128.Final | 4.2.15.Final, 4.1.135.Final | fixed |
| HIGH | CVE-2026-39852 | io.quarkus:quarkus-vertx-http | 3.27.1 | 3.20.6.1, 3.27.3.1, 3.33.1.1, 3.35.1.1 | fixed |
| HIGH | CVE-2026-50559 | io.quarkus:quarkus-vertx-http | 3.27.1 | 3.20.6.2, 3.27.4.1, 3.33.2.1, 3.36.3, 3.37.0 | fixed |
| HIGH | CVE-2025-64720 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.10.0.7-1.el9 | fixed |
| HIGH | CVE-2025-65018 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.10.0.7-1.el9 | fixed |
| HIGH | CVE-2026-114939 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.1.2-1.2.el9 | fixed |
| HIGH | CVE-2026-114940 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.1.2-1.2.el9 | fixed |
| HIGH | CVE-2026-114941 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.1.2-1.2.el9 | fixed |
| HIGH | CVE-2026-114942 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.1.2-1.2.el9 | fixed |
| HIGH | CVE-2026-22016 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.11.0.10-2.el9 | fixed |
| HIGH | CVE-2026-26740 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.11.0.10-2.el9 | fixed |
| HIGH | CVE-2026-34282 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.11.0.10-2.el9 | fixed |
| HIGH | CVE-2026-47063 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.12.0.8-1.2.el9 | fixed |
| HIGH | CVE-2026-91403 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | none | will_not_fix |
| HIGH | CVE-2026-91415 | java-21-openjdk-headless | 1:21.0.9.0.10-1.el9 | 1:21.0.13.0.9-1.2.el9 | fixed |
| HIGH | CVE-2026-54369 | libacl | 2.3.1-4.el9 | 2.4.0-1.el9_8 | fixed |
| HIGH | CVE-2026-4878 | libcap | 2.48-10.el9 | 2.48-10.el9_8.1 | fixed |
| HIGH | CVE-2026-13506 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.85 | fixed |
| HIGH | CVE-2026-13506 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.85 | fixed |
| HIGH | CVE-2026-5598 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.84, 1.80.2 | fixed |
| HIGH | CVE-2026-5598 | org.bouncycastle:bcprov-jdk18on | 1.82 | 1.84, 1.80.2 | fixed |
| HIGH | CVE-2026-7307 | org.keycloak:keycloak-saml-core | 26.4.7 | 26.6.2 | fixed |
| HIGH | CVE-2026-2603 | org.keycloak:keycloak-server-spi-private | 26.4.7 | 26.5.5 | fixed |
| HIGH | CVE-2026-11800 | org.keycloak:keycloak-services | 26.4.7 | 26.6.4 | fixed |
| HIGH | CVE-2026-1486 | org.keycloak:keycloak-services | 26.4.7 | 26.5.3, 26.4.9 | fixed |
| HIGH | CVE-2026-1529 | org.keycloak:keycloak-services | 26.4.7 | 26.5.3, 26.2.13, 26.4.9 | fixed |
| HIGH | CVE-2026-2092 | org.keycloak:keycloak-services | 26.4.7 | 26.5.5 | fixed |
| HIGH | CVE-2026-2603 | org.keycloak:keycloak-services | 26.4.7 | 26.5.5 | fixed |
| HIGH | CVE-2026-3009 | org.keycloak:keycloak-services | 26.4.7 | 26.5.5 | fixed |
| HIGH | CVE-2026-3872 | org.keycloak:keycloak-services | 26.4.7 | 26.5.7 | fixed |
| HIGH | CVE-2026-4282 | org.keycloak:keycloak-services | 26.4.7 | 26.5.7 | fixed |
| HIGH | CVE-2026-4634 | org.keycloak:keycloak-services | 26.4.7 | 26.5.7 | fixed |
| HIGH | CVE-2026-4636 | org.keycloak:keycloak-services | 26.4.7 | 26.5.7 | fixed |
| HIGH | CVE-2026-7504 | org.keycloak:keycloak-services | 26.4.7 | 26.6.2 | fixed |
| HIGH | CVE-2026-7507 | org.keycloak:keycloak-services | 26.4.7 | 26.6.2 | fixed |
| HIGH | CVE-2026-7571 | org.keycloak:keycloak-services | 26.4.7 | 26.6.2 | fixed |
| HIGH | CVE-2026-9086 | org.keycloak:keycloak-services | 26.4.7 | 26.6.4 | fixed |
| HIGH | CVE-2026-9795 | org.keycloak:keycloak-services | 26.4.7 | 26.6.4 | fixed |
| HIGH | CVE-2026-9800 | org.keycloak:keycloak-services | 26.4.7 | 26.6.4 | fixed |
| HIGH | CVE-2026-42198 | org.postgresql:postgresql | 42.7.7 | 42.7.11 | fixed |
| HIGH | CVE-2026-54291 | org.postgresql:postgresql | 42.7.7 | 42.7.12 | fixed |
| HIGH | CVE-2026-103111 | pcre2 | 10.40-6.el9 | 10.40-7.el9_8 | fixed |
| HIGH | CVE-2026-86145 | pcre2 | 10.40-6.el9 | 10.40-7.el9_8 | fixed |
| HIGH | CVE-2026-89161 | pcre2 | 10.40-6.el9 | 10.40-7.el9_8 | fixed |
| HIGH | CVE-2026-103111 | pcre2-syntax | 10.40-6.el9 | 10.40-7.el9_8 | fixed |
| HIGH | CVE-2026-86145 | pcre2-syntax | 10.40-6.el9 | 10.40-7.el9_8 | fixed |
| HIGH | CVE-2026-89161 | pcre2-syntax | 10.40-6.el9 | 10.40-7.el9_8 | fixed |
| HIGH | CVE-2026-11822 | sqlite-libs | 3.34.1-9.el9_7 | 3.34.1-11.el9_8 | fixed |
| HIGH | CVE-2026-11824 | sqlite-libs | 3.34.1-9.el9_7 | 3.34.1-11.el9_8 | fixed |
| HIGH | CVE-2026-119373 | sqlite-libs | 3.34.1-9.el9_7 | 3.34.1-12.el9_9 | fixed |
| HIGH | CVE-2026-119379 | sqlite-libs | 3.34.1-9.el9_7 | 3.34.1-12.el9_9 | fixed |
| HIGH | CVE-2026-119586 | sqlite-libs | 3.34.1-9.el9_7 | 3.34.1-12.el9_9 | fixed |
