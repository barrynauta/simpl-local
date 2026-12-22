# Security scan

Trivy 0.76.2, vulnerability database of 21 December 2026, scanned on 22 December 2026. Severities HIGH and CRITICAL; vulnerabilities, secrets and wrong settings.

```bash
trivy fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL work/
trivy image --severity HIGH,CRITICAL <each image of: bash stack.sh images>
```

| Target | HIGH before | CRITICAL before | HIGH after | CRITICAL after |
|---|---|---|---|---|
| `work/` (files) | 1 | 0 | 1 | 0 |
| Bridge image | 0 | 0 | 0 | 0 |
| Stubs image | 1 | 0 | 1 | 0 |
| PostgreSQL 16 | 32 | 1 | 0 | 0 |
| Keycloak 26.8.4-1 | 3 | 0 | 3 | 0 |
| OpenBao 2.7.4 | 4 | 0 | 1 | 0 |
| **Total** | **41** | **1** | **6** | **0** |

Repaired: the PostgreSQL and OpenBao images are built on the official ones with the security updates of Alpine. The PostgreSQL image also lost `gosu`, which had most of the findings; the server now starts as the user `postgres`.

Repaired later the same day: CVE-2026-118028 (CRITICAL, Tomcat 11.0.27) was new in the vulnerability database of 22 December 2026. The Bridge does not use the faulty `RewriteValve`. Tomcat is now 11.0.29.

## Open findings

| Id | Package | Where | Why it stays |
|---|---|---|---|
| CVE-2026-55760 | `com.github.jknack:handlebars` 4.3.1, fixed in 4.5.2 | `work/` and the stubs image, the same finding twice | WireMock 3.13.3, its latest stable version, does not start with 4.5.2 (tried: `NoClassDefFoundError`). The fault is reading template files by a name a user chooses. The stubs use no templates, are for tests only, and listen on this machine only. |
| CVE-2026-116587 | `github.com/go-jose/go-jose/v3` 3.0.5, no fix | OpenBao, inside its program | Needs a new release of OpenBao. The stack uses tokens, no JOSE login. |
| CVE-2026-91403 | `java-21-openjdk-headless`, no fix | Keycloak | Needs an update of Red Hat. Only for tests, on this machine only. |
| CVE-2026-154739 | `sqlite-libs` 3.34.1, no fix | Keycloak | As above. Keycloak does not use SQLite here. |
| CVE-2026-154740 | `sqlite-libs` 3.34.1, no fix | Keycloak | As above. |

The Bridge itself, its libraries and its image have no HIGH or CRITICAL finding. The software bill of materials is `sbom/dome-bridge.cdx.json` (CycloneDX 1.6). No secret was found; `stack/.env` holds the made-up secrets of this stack and is kept out of version control.
