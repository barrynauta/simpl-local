# Scan summary (step 70, orchestrator)

Trivy, HIGH and CRITICAL only, 2026-12-19T18:44:41, independent of the build's own scan.

| Target | CRITICAL | HIGH |
|---|---|---|
| apache-kafka-4.3.1 | 1 | 57 |
| cgr.dev-chainguard-minio-latest | 0 | 0 |
| cm-factory-run4-contract-manager-run7 | 0 | 6 |
| cm-factory-run4-contract-ui-run7 | 0 | 6 |
| cm-factory-run4-stubs-run7 | 0 | 4 |
| deps | 0 | 0 |
| postgres-16-alpine | 1 | 33 |
| quay.io-keycloak-keycloak-26.8.3 | 0 | 3 |

Semgrep and gitleaks (report/security.md): Semgrep 0; secrets 0; Opengrep 1 (observed); 0 new since the start of the cycle

Sonar quality gate OK: 2 bugs, 3 vulnerabilities, 0 security hotspots, 6 code smells, 0.0 % duplicated lines (report/security/sonar/sonar.md)
