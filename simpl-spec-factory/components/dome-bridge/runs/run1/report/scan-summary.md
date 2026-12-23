# Scan summary (step 70, orchestrator)

Trivy, HIGH and CRITICAL only, 2026-12-22T23:04:08, independent of the build's own scan.

| Target | CRITICAL | HIGH |
|---|---|---|
| deps | 0 | 1 |
| dome-factory-run1-dome-bridge-1.0.0 | 0 | 0 |
| dome-factory-run1-openbao-2.7.4 | 0 | 1 |
| dome-factory-run1-postgres-16 | 0 | 0 |
| dome-factory-run1-stubs-1.0.0 | 0 | 1 |
| quay.io-keycloak-keycloak-26.8.4-1 | 0 | 7 |

Semgrep and gitleaks (report/security.md): Semgrep 241 (WARNING 241); secrets 4; Opengrep 0 (observed); 0 new since the start of the cycle

Sonar quality gate OK: 196 bugs, 5 vulnerabilities, 0 security hotspots, 9 code smells, 0.2 % duplicated lines (report/security/sonar/sonar.md)
