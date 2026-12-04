# Security scan

Tool: Trivy, severity HIGH and CRITICAL, vulnerabilities and secrets. Reports in `reports/trivy/`
(`before/` and `fs-before.json` for the first scan, the other files for the last).

## Counts

| Target | Before | After | What changed |
|---|---|---|---|
| Filesystem (`work/`) | 2 | 0 | Two test private keys in `stubs/certs` removed; `gen-certs.sh` now deletes keys after making the stores. |
| onboarding-be | 0 | 0 | |
| onboarding-ui | 6 | 0 | nginx raised to 1.30.8, unused nginx modules removed, `apk upgrade`. |
| postgres | 40 | 0 | Thin layer `images/postgres`: `apk upgrade`, `gosu` removed (not needed when started as `postgres`). |
| mailpit | 7 | 0 | Thin layer `images/mailpit`: `apk upgrade`. |
| wiremock | 30 | 0 | Thin layer `images/wiremock`: `apt-get upgrade`, unused `pebble` binary removed, runs as uid 10002. |
| keycloak | 5 | 5 | Not fixed, see below. |
| **Total** | **90** | **5** | |

## Remaining findings (Keycloak 26.8.2, pinned by digest)

| Finding | Package | Why it stays |
|---|---|---|
| CVE-2026-91403 | JDK in the image | No fixed version published. |
| CVE-2026-119373, CVE-2026-119379, CVE-2026-119586 | sqlite (Java library) | Bundled in the Keycloak distribution; the image is ubi-micro with no package manager, so no layer upgrade is possible. Onboarding does not use sqlite paths. |
| CVE-2026-102554 | guava | Bundled in the Keycloak distribution. |

The way out is a newer Keycloak image once one is published with these fixes. Keycloak runs only inside the
stack network and is a test identity provider here.

## Notes

- Build stages (Maven, node) are not runtime images and are not scanned as such.
- Other residual risk: the Keycloak service account has wider rights than D72 asks (DEVIATIONS.md B1).
- The management port (health, metrics) has no token check and must not be exposed outside the stack.
