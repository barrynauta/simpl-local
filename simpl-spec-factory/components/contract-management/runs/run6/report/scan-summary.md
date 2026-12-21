# Scan summary (step 70, orchestrator)

Trivy, HIGH and CRITICAL only, 2026-12-19T14:01:36, independent of the build's own scan.

| Target | CRITICAL | HIGH |
|---|---|---|
| cgr.dev-chainguard-minio-latest | 0 | 0 |
| cm-factory-run4-contract-manager-local | 0 | 6 |
| cm-factory-run4-contract-ui-local | 0 | 6 |
| cm-factory-run4-kafka-local | 0 | 26 |
| cm-factory-run4-postgres-local | 0 | 3 |
| cm-factory-run4-stubs-local | 0 | 7 |
| deps | 0 | 0 |
| quay.io-keycloak-keycloak-26.8.3 | 0 | 1 |

Semgrep and gitleaks (report/security.md): Semgrep 1 (ERROR 1); secrets 0; Opengrep 1 (observed); 0 new since the start of the cycle

Sonar quality gate OK: 1 bugs, 11 vulnerabilities, 0 security hotspots, 1 code smells, 0.7 % duplicated lines (report/security/sonar/sonar.md)
