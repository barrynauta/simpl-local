# Scan summary (step 70, orchestrator)

Trivy, HIGH and CRITICAL only, 2026-12-20T19:00:26, independent of the build's own scan.

| Target | CRITICAL | HIGH |
|---|---|---|
| cgr.dev-chainguard-minio-latest | 0 | 0 |
| cm-factory-run4-contract-manager-local | 0 | 0 |
| cm-factory-run4-contract-ui-local | 0 | 0 |
| cm-factory-run4-kafka-4.3.1-local | 0 | 16 |
| cm-factory-run4-postgres-16-local | 0 | 0 |
| cm-factory-run4-stubs-local | 0 | 0 |
| deps | 0 | 0 |
| quay.io-keycloak-keycloak-26.7.2 | 6 | 34 |

Semgrep and gitleaks (report/security.md): Semgrep 2 (ERROR 2); secrets 0; Opengrep 0 (observed); 0 new since the start of the cycle

Sonar quality gate OK: 0 bugs, 6 vulnerabilities, 0 security hotspots, 1 code smells, 0.0 % duplicated lines (report/security/sonar/sonar.md)
