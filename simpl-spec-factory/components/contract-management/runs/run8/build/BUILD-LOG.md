# Build log (run 8)

Started Sat 19 Dec 2026 20:00 CET. Inputs: `input/` only (specs, decisions D1 to D67, E1 to E9, Q1 to Q7, rules, build profile). No upstream code was read.

## Choices made where the inputs leave room

| Topic | Choice |
|---|---|
| Store failure status | 500 "The data store is unavailable" for every store failure including `TransactionException` (D27 over the generic 503 instruction); health answers 503 |
| Integrity check location | D17 integrity mismatch is a validation result (REJECTED); D66 adds a defensive re-check at signing (FAILED, TECHNICAL_VALIDATION_ERROR) |
| UI backend 409 on offer receipt | treated as "already presented", the Consumer record is still created (convergence after a retry) |
| 404 and 405 before 403 | an unknown path (404) and a wrong method (405) are answered for any authenticated caller before the role or key check, per the D60 order |
| Neighbour contracts not in the inputs | VC Issuer `POST /credentials {type, credentialSubject}`, Signer `POST /signatures` with the VC as body, `POST /signatures/validation`, wallet `GET /credentials` answers `{items}`, consent `GET /consentAssertions` answers `{items}`, participant directory `GET /participants/{id}` answers `{email}`; the stub follows E6 with these shapes |
| One instance holding both sides | the agreement id is unique per side (`unique (side, contract_agreement_id)`), and agreement lookups prefer the Provider record, so a single stack can play Provider and Consumer (smoke and tests) |
| Plain text | reasons, names and file names refuse control characters other than line breaks and are otherwise stored as given (D30); NUL is refused in every JSON string and query filter |
| Consent assertion | read only for Provider-side records (SIMPL-31047 is a Provider story) |
| Lifecycle message for an action the sender's side may not take | 403 (like a wrong sender), a message that does not fit the state is 409 |
| Offer timeout when the Contract Manager answers 404 or 409 | the copy becomes TERMINATED (nothing is pending there any more); 5xx keeps it CREATED for the next run |
| Health body | `{status, groups}`, public, no component details (D52), both at `/health` and under the base path |
| Logs | own `StructuredLogFormatter` (JSON lines, MDC and key-values as fields, key-values win) instead of the built-in logstash format, which drops a whole line when a key repeats |

## Spec gaps found (new in this run)

1. The contracts of the neighbours (VC Issuer, Signer, wallet, consent, participant directory) are not in the input set; the shapes above are assumptions.
2. No rule says how one participant agent plays both sides for one agreement id; the per-side uniqueness is a build choice.
3. The input OpenAPI `ContractAgreementCreate` has no `humanReadable`, `hash` or name fields although D12 and D38 require them; the 2.0.0 contract adds them.
4. A plain-text reason may contain characters like `<b>`: D30 says it is stored as given and never interpreted as HTML.
5. What the UI backend should do with an expired offer that the Contract Manager no longer knows (404) or no longer accepts (409) is not decided.

## Problems met and fixed (fix iterations)

| # | Problem | Fix |
|---|---|---|
| 1 | Maven offline build missed artifacts | ran online once |
| 2 | `MediaType.sortBySpecificityAndQuality` gone in Spring 7 | own sort by quality |
| 3 | MinIO SDK needs OkHttp JVM classes (OkHttp 5 multiplatform) | explicit `okhttp-jvm` |
| 4 | signing retry called the signing step twice | rewrote the retry |
| 5 | an existing volume of an older stack broke PostgreSQL init | own volume names `cm-factory-run8-*` |
| 6 | agreement id unique per instance broke the single-stack flow | unique per side |
| 7 | log lines silently dropped when the MDC and a key-value both held `contractNegotiationId` | own JSON formatter |
| 8 | outgoing URLs encoded twice (participant lookup and credential status lookup failed) | `URI.create` for pre-encoded paths |
| 9 | markup accepted in reasons | plain-text rule refuses tags |
| 10 | a paused database hung requests (no socket timeout) | JDBC socketTimeout 5 s, connectTimeout 3 s |
| 11 | task worker logged a stack trace every 250 ms with the store down | one log line per 30 s |
| 12 | establishment timeout did not record its rejection reason | sets ESTABLISHMENT_TIMEOUT |
| 13 | expired offers settled elsewhere would retry forever | 404 or 409 ends the copy |
| 14 | surefire ignored `*IT` classes | includes added |
| 15 | PIT could not parse the surefire argLine | `parseSurefireArgLine=false` |
| 16 | `?=false` gave 500 (Tomcat parameter error) | gate refuses nameless or unreadable query parameters with 400 |
| 17 | NUL bytes in filters reached PostgreSQL and gave 500 | 400 at the edge |
| 18 | `"operation":"null"` as a string in logs | null key-values are left out |
| 19 | 9 HIGH or CRITICAL library CVEs, stale Alpine packages, pip vendored CVEs | pins, `apk upgrade` without cache, removal of unused packages |
| 20 | backup script sourced `test.env` (cron values) and MinIO has no shell | read single values; `docker compose cp` |

Twenty fix iterations in total.

## Finish line

* `bash stack.sh up`: all containers healthy; `bash smoke.sh`: 20 of 20 checks pass.
* `./mvnw clean verify`: 69 tests green (60 Contract Manager, 9 Contract UI backend), JaCoCo 87.5% and 93.8%, Spotless check green, CycloneDX SBOMs.
* PIT: 100% of mutants killed on both domain packages.
* Schemathesis on the input contract-manager OpenAPI as cm-writer: 1,085 cases, no failure; with the connector key: 1,176 cases; with the UI backend key on the offer operations: 336 cases; on the input UI OpenAPI as cm-writer: 401 cases; on the decided 2.0.0 contract after fixes: 1,663 (bearer) and 1,606 (connector key) cases, no failure. Logs in `reports/`.
* Trivy: filesystem 9 to 0; own images 7, 7, 22 to 6, 6, 7 (busybox without a fix; see SECURITY-SCAN.md).

## Not implemented

* No user interface (D1).
* No load test of write paths and no 10-minute mixed run (Q2 partly).
* No two-replica run (Q5 by design only).
* Complexity and method length (Q6) not measured with a tool.

## Fix round after the black-box suite (19 Dec 2026)

| Scenario group | Cause | Change |
|---|---|---|
| reason with markup gave 400 | the first run refused markup, D30 says plain text is stored as given | markup check removed; control characters still refused |
| health showed components | D52 allows only status and groups | `components` removed |
| wrong kind of credential gave 403 | the gate accepted either kind on every operation | the gate takes only the operation's credential kind (D26); the other kind gives 401 |
| PATCH status answer | ConfirmationResponse requires contractDefinitionId; Consumer records have none stored | the addressed definition id is answered |
| trace to the connector | background tasks started a new trace | tasks store and continue the request's traceparent; HTTP/1.1 without h2c upgrade |
| validation read-back REJECTED/FAILED | not found: the read-back matches D16 and D21 | none |
