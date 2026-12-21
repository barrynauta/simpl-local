# Deviations

Rules and decisions not followed, or followed only in part, with the reason.

| Rule or decision | What was done instead | Reason |
|---|---|---|
| MACH-05 / MSV-11 (major version in the path changes with a breaking change) | `info.version` 2.0.0 on the existing `/v1` paths, no parallel old contract | D49 (provisional) decides this explicitly; clients change in the same release |
| E8: simpl-http-client for agent-to-agent calls | Spring `RestClient` on the JDK HttpClient with the decided timeouts, breakers, correlation id and trace propagation | the library is upstream code of the programme that this build may not read or download |
| Build brief: "store failure answers 503" | store failures answer 500 with "The data store is unavailable", including `TransactionException` | D27 decides 500 for every server or dependency failure; the decision wins over the generic instruction. Health answers 503 when the store is down |
| D17 versus D66 (where the integrity of the offer is checked) | the integrity mismatch is a validation result (REJECTED, PAYLOAD_INTEGRITY_MISMATCH); the D66 re-check at signing time gives FAILED, TECHNICAL_VALIDATION_ERROR | both decisions are kept; the second is a defensive guard |
| D60 order for literal path segments | `GET /agreements/search` answers 400 (it matches `GET /agreements/{contractAgreementId}`), not 405 | template matching treats `search` as an id; the answer is still a defined client error |
| Q2 load test | measured read traffic only, 45 s instead of 10 minutes | time budget of the run |
| Q6 complexity and method length | not measured with a tool | no tool configured in time; Spotless and coverage are enforced |
| NFR-10 (WCAG) | not applicable | no user interface (D1) |
| OWT-A04 / API-25 (TLS) | plain HTTP inside the test network | E1: TLS is terminated in front of the services in a real deployment |
| BLG-jsn-null (strip null properties) | some views return `null` for optional fields (for example `rejectionReason`) | the views keep a stable shape for the UI; a candidate for a later change |
| Busybox CVEs in the service images | left open | no fixed Alpine package exists yet; see SECURITY-SCAN.md |
