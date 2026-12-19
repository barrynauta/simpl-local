# Scan summary (step 70, orchestrator)

Trivy, HIGH and CRITICAL only, 2026-12-19T22:52:47, independent of the build's own scan.

| Target | CRITICAL | HIGH |
|---|---|---|
| apache-kafka-4.2.0 | 6 | 83 |
| cgr.dev-chainguard-minio-latest | 0 | 0 |
| cm-factory-run4-contract-manager-local | 0 | 6 |
| cm-factory-run4-contract-ui-local | 0 | 6 |
| cm-factory-run4-stubs-local | 0 | 7 |
| deps | 0 | 0 |
| postgres-16-alpine | 1 | 33 |
| quay.io-keycloak-keycloak-26.8.2 | 0 | 7 |

Semgrep and gitleaks (report/security.md): Semgrep 0; secrets 0; Opengrep 1 (observed); 0 new since the start of the cycle

Sonar quality gate OK: 2 bugs, 3 vulnerabilities, 0 security hotspots, 2 code smells, 3.4 % duplicated lines (report/security/sonar/sonar.md)
