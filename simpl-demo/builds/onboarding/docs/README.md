# Simpl-Open Onboarding (spec factory run 3)

The Onboarding component of BP03A: applicants request to join a data space, notaries review and decide, the
governance authority manages templates, MIME types and validation rules. Built from the 132 stories, the decided
OpenAPI files and the decisions in `input/decisions/`.

## Start and stop

```
bash stack.sh up               # build and start, waits until every health check is green
bash smoke.sh                  # end-to-end smoke test, exit code 0 means pass
bash stack.sh down             # stop and remove containers and the database volume
bash stack.sh images           # list the images (for scans)
bash stack.sh store-down-up    # second backend on 8399 whose store is unreachable (D55)
bash stack.sh store-down-down  # stop it again
```

## Host ports (build profile)

| Port | What |
|---|---|
| 8396 | API: `/v1` and `/tier1/v2` |
| 8397 | Management: `/health/liveness`, `/health/readiness`, `/metrics` |
| 8394 | Backend with `ONBOARDING_EIDAS_ENABLED=false` (D68) |
| 8399 | Backend with an unreachable store (only after `store-down-up`) |
| 4633, 4634 | UI, and the UI with the eIDAS switch off |
| 8393 | Keycloak, realm `simpl` |
| 8395 | Mailpit read API |
| 8390 | WireMock admin and stubs |

Test users (decision E1): applicant1, applicant2, newuser1, newuser2, notary1, manager1, both1, other1, eidas1. The
password is the user name plus `-pw`. Tokens for tests: client `onboarding-tests`, password grant.

## Layout of work/

| Path | What |
|---|---|
| `backend/` | Spring Boot 4.1 service, Java 21, Maven. `mvn verify` runs unit and integration tests, JaCoCo and Spotless |
| `ui/` | Vue 3 + Vite + TypeScript UI served by nginx, see `docs/ui.md` |
| `compose.yaml` | the stack; `stack/` holds the realm, stub mappings, test PKI and the derived infrastructure images |
| `tools/` | generators for the test PKI (`make-test-pki.sh`), the realm (`make-realm.py`) and the signed eIDAS test documents (`eidas-signer/`) |
| `scripts/backup-restore.sh` | backup, restore and the restore test of Q4 |
| `sbom/` | CycloneDX SBOMs (Maven dependencies, npm lock file, backend and UI images) |
| `reports/` | Trivy JSON reports and the Schemathesis JUnit report |

## Regenerating test assets

The test assets are committed under `stack/` so the stack starts from a clean state without them being rebuilt. To
make new ones: `bash tools/make-test-pki.sh` (test CA, localhost certificate, eIDAS trust list and signer),
`python3 tools/make-realm.py` (realm JSON), then compile and run `tools/eidas-signer/SignEidas.java` with the
backend classpath (`mvn -f backend dependency:build-classpath -Dmdep.outputFile=/tmp/cp.txt`) to sign
`stack/wiremock/__files/eidas-valid.json` and `eidas-tampered.json`.

## Tests

- `cd backend && mvn verify`: 47 tests (unit tests of the domain rules, JSON parsing, web helpers and the eIDAS
  verifier; integration tests against PostgreSQL in Testcontainers and an in-process WireMock). JaCoCo report in
  `backend/target/site/jacoco/`.
- `cd backend && mvn org.pitest:pitest-maven:mutationCoverage`: mutation test of the domain package.
- `bash smoke.sh`: the finish-line smoke test against the running stack.
- `bash scripts/backup-restore.sh test`: dump, drop, restore, compare.

More: `docs/architecture.md`, `docs/api-notes.md`, `docs/ui.md`, and the reports at the top of `work/`.
