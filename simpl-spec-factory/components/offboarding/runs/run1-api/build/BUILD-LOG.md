# Build log (run 1, 5 Dec 2026)

## What was done
- Read decisions, glossary, the Offboarding OpenAPI, the four changes files (compact), ARCHITECTURE.md sections 3 to 8 and the criteria of OFFB-1 to 12, 25 and 26. rules.json (405 rules) was not read rule by rule.
- Built offboarding-be (Spring Boot 4.1.3, Java 21), the compose stack, the test CA, the Keycloak realm, default stub mappings, stack.sh, smoke.sh, own tests.
- Fix iterations: 3 on the stack (management port behind security gave 401 on health; then green), 2 on the tests (method name clash, relay initial delay), 1 on the scan (lz4, snappy, pip in the certs image).

## Gaps and choices (new findings)
1. Smoke and load default mappings need an agent, but D108 says an agent host without an answer set returns 404. A default answer on agent-a would break that. I put the default contract answer on **agent-r.example** only, at low priority (10), and the default participant lists agent-r. Tests that rely on agent-r answering 404 by default would see 0/0 instead.
2. "Passing the operator's user id for the record" (I13) names no header. I send `X-Simpl-Operator-Id`.
3. How the Identity Provider reports "already revoked" (OFFB-9/AC6) is not specified. On a failed PATCH REVOKED I read the credential back; REVOKED or EXPIRED counts neither as revoked nor failed.
4. If the read back after a failed OFFBOARDING mark also fails, the state is unknown: I answer 503 and leave the start entry open, so the recovery job closes it from the status read later (never "nothing changed" when unknown).
5. If the end entry cannot be written after changes (store lost mid-attempt), the answer is still 201 with the result; the recovery job writes the record later as recovered.
6. If two attempts both reach COMPLETED (one outlived its lock), the unique index refuses the second end entry; that attempt is recorded INTERRUPTED with status OFFBOARDED and no e-mail.
7. listForcedOffboardingRequests reads only the store and does not call the Identity Provider, so it never answers 404 for an unknown participant (empty list instead).
8. For confirm, sameOperator is checked before the request state (the sequence of section 4.9 lists it first).
9. A forced request whose expiry has passed but the job has not run yet is set to EXPIRED on read, list, cancel and confirm.
10. A participant with more than 20 VALID agents: the first 20 are asked and the contract check is NOT_POSSIBLE (Q103 caps the parallel calls; the spec does not say what happens above 20).
11. The participant's credentials in any status are read only when it has no agent (to tell NOT_APPLICABLE from NOT_POSSIBLE, A18); this read uses the exchanged operator token.
12. 405 has no problem type in the contract; I use `methodNotAllowed`.
13. Keycloak issuer: KC_HOSTNAME=http://localhost:8483 so tokens fetched by tests and the token exchange done inside the stack share one issuer.

## What does not work or is missing at the end
- UI (OFFB-18, 19, 20, 27; E109) not built. Port 4733 serves nothing.
- No load test, no mutation test, no restore drill; coverage 75.6 percent (target 80).
- No own concurrency test for the lock across two instances, no own test of the recovery job or the circuit breaker against real TLS.
- Third-party images keep HIGH and CRITICAL findings (SECURITY-SCAN.md).
- The cyclonedx Maven plugin did not write a file; `sbom.cdx.json` is produced by Trivy from the Maven project instead.
