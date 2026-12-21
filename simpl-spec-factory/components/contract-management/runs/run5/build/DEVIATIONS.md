# Deviations

Each item says what the build does differently from the decisions or the brief, why, and what it costs.

## From the decisions

1. **Participant ids may contain a dot.** D11 and D12 give `^[A-Za-z0-9:-]{1,128}$` for every id. `did:web` participant ids (E9: `did:web:participant.self.test`, D44 counter-party id) need a dot, so the decided pattern refuses every real participant. `providerId`, `consumerId` and `senderId` use `^[A-Za-z0-9:.-]{1,128}$` (`TextRules.PARTICIPANT_ID`). All other ids keep the decided pattern. The OpenAPI states this.
2. **simpl-http-client is not used (E8).** The library is a programme artefact that this build may not read or download (no upstream sources). Outgoing calls use Spring `RestClient` on the JDK `HttpClient`, with the D32 values: connect 2 s, read 5 s, a Resilience4j circuit breaker per neighbour (10 calls, 50%, open 30 s), no retry inside a request. Trace context and the correlation id are added by interceptors.
3. **Notification retries after a commit are kept in memory (D32, D33).** The three retries (1 s, 2 s, 4 s) run on a bounded executor after the transaction commits. A crash during the retries loses that notification. An outbox table would close this; it was not built. The establishment timeout (D41) ends a negotiation that stalls because of it. Metric `contract_connector_notifications{outcome="failed"}` counts the losses that are seen.
4. **Q2 measured for 2 minutes, not 10.** The 20 requests per second run lasted 120 s (QUALITY.md). A stress run at 15 times the design rate was added.
5. **Prometheus metrics need no credentials.** `/actuator/prometheus` is open like `/health` (D52) so the test environment can scrape it. In deployment the Tier 1 gateway must keep it internal. It holds counters only, no business data.

## From the brief or the environment

6. **No TLS and no gateway in the test environment.** E8 places Spring Cloud Gateway and OpenBao in deployment only. Secrets are test values in `.env`.
7. **Busybox findings remain in the service images.** Alpine 3.24 does not yet ship the fixed busybox packages that Trivy names (SECURITY-SCAN.md).
8. **`documentReference` of an uploaded Contract Clause document points to a path without a GET operation.** No decision defines a download. The value is an identifier in path form.
