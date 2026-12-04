# Build log

All dates 2026-12-03. Work only in `work/`; inputs read from `input/`.

## Order of work

1. Read the decisions (D1 to D76, E1 to E7, Q1 to Q8), the decided OpenAPI copy, the stories and the build profile.
2. Backend skeleton: Spring Boot 4.2, Flyway schema, strict body reader, problem writer, route table.
3. Domain: state machine, evaluation, checks; then services, clients, jobs, eIDAS with DSS.
4. Stack: compose file with Keycloak realm, PostgreSQL, Mailpit, WireMock stubs (http and https), two backends, two UIs, store-down profile.
5. UI: Vue 3 pages per role, rule editor, runtime config, nginx image.
6. Tests: unit and integration with JaCoCo.
7. Schemathesis, Trivy, SBOM, backup and restore, browser check.
8. Documents.

## Fix iterations (about 24)

| # | Problem | Fix |
|---|---|---|
| 1 | WireMock image did not start on arm64 | Picked a multi-arch digest. |
| 2 | Management port answered 401 | Separate security chain for the management port. |
| 3 | Keycloak admin calls refused | `kc-admin-api` default scope and `view-realm` (DEVIATIONS.md B1). |
| 4 | Stale Keycloak admin token after restart | Token refresh on 401. |
| 5 | ShedLock beans missing | Added `shedlock-spring`. |
| 6 | `Body` not reachable from tests | Made public. |
| 7 | DSS could not load its policy | Added `dss-policy-jaxb`. |
| 8 | Maven offline build failed in Docker | Strict go-offline step. |
| 9 | UI type error on route redirects | Routes typed as `RouteRecordRaw[]`. |
| 10 | WireMock static `get` clashed in tests | Qualified as `WireMock.get`. |
| 11 | Testcontainers refused the pinned postgres image | `asCompatibleSubstituteFor("postgres")`. |
| 12 | Integration tests failed TLS to WireMock | Truststore given to surefire. |
| 13 | MIME tests and UI sent no description / no id | Tests and UI follow the contract. |
| 14 | Management port test got 401 | Free port computed once. |
| 15 | Store-down backend never healthy | Hibernate DDL validation off for that instance. |
| 16 | Schemathesis: `?=null` gave 500 | Parameter parsing errors answer 400. |
| 17 | Schemathesis: `QUERY` method gave 400 | 405 with Allow. |
| 18 | Schemathesis: firewall 400 on unbuilt routes | 404 there. |
| 19 | Schemathesis: control char in query gave 404 | 400 on built routes. |
| 20 | Schemathesis: page 214748365 gave 500 | Offset capped. |
| 21 | Schemathesis: NUL in a description gave 500 | 400. |
| 22 | Trivy: test private keys in the tree | Deleted after store creation. |
| 23 | Trivy: nginx, postgres, mailpit, wiremock findings | Upgrade layers (SECURITY-SCAN.md). |
| 24 | smoke.sh hit the D15 limit on reruns | smoke deletes its approved request. |

## Manual checks

- Mailpit received the Ready for Review and Approved mails during smoke.
- eIDAS flow: document fetched, signature verified, eIDAS rule evaluated.
- `stack.sh store-down-up`: port 8399 answers 503 `The data store is not available` in about 2 s.
- `/config.js` on 4633 (eIDAS on) and 4634 (eIDAS off) correct.
- Backup and restore: 5 requests back, document checksum equal.
- Browser (Playwright): landing per role and access denied pages as in TRACEABILITY.md (D27, D67).
