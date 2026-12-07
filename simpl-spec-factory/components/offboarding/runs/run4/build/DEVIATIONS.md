# Deviations

## From the decisions

1. Participants network range: 198.18.4.0/24 instead of the default 198.18.0.0/24, because other stacks on this machine already use 198.18.0.0/24, 198.18.2.0/24 and 198.18.3.0/24. E118 allows another /24 in 198.18.0.0/15. Set with PARTICIPANTS_SUBNET.
2. TRACE: Tomcat answers 405 before the application, and its Allow header lists Tomcat's own methods, not the declared ones (D142 asks for the declared methods). Every other undeclared method gets 405 with the declared Allow.

## From rules.json (405 rules, 135 MUST or MUST NOT)

The MUST rules were reviewed by group. These are not met:

| Rule | Deviation and reason |
|---|---|
| API-65 to API-74 (CloudEvents on Kafka) | The notice is the plain EmailNotification of the decided AsyncAPI (E105, AD-13, D101) with headers eventId, correlationId and traceparent. The decision wins. The eventId is a random UUID (v4), not v7. |
| CODE-01, CODE-13 (Spotless, Palantir format) | No formatter plugin in the build; the code follows a consistent 4-space style by hand. |
| CODE-05 (Prettier for Vue) | Not configured in the UI build. |
| CODE-11 (depend on interfaces) | Collaborators are concrete Spring beans; tests use them directly or with Mockito. |
| CODE-39 (@throws in Javadoc) | Not on every public method; the exception strategy is central (ErrorHandling, ApiException). |
| OPS-06, OPS-33, OPS-35, OPS-37 (pipeline gates) | No CI pipeline in this local build; `mvn verify` runs the coverage gate and the static checks are run by hand (QUALITY.md). |
| OWT-A04, OWASP-03 (TLS in transit, encryption at rest) | The stack serves HTTP on the host ports (E106: TLS terminated outside the component) and the test PostgreSQL volume is not encrypted. Agent calls use mTLS. |
| BLG-int-conlang (Content-Language) | Answers carry no Content-Language header; the problem texts and the e-mail are English only. |
| NFR-06 (availability, RTO, RPO) | Not set by the specs; operations.md states the backup approach only. |
| REUSE-02 (catalogue libraries) | simpl-http-client and participant-common are not reachable from public repositories; see REUSE.md. |
| ARCH-07 (no single point of failure) | The stack runs one replica of each service. The design allows more (database locks, SKIP LOCKED), and backend-short shares the store to show it. |
