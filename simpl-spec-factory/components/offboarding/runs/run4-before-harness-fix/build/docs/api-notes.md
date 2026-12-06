# API notes

- Contract: `docs/openapi.yaml` (the decided offboarding-v1.yaml, D101), served by the running service at `GET /v1/openapi.yaml` (no token needed). Events: `docs/asyncapi.yaml`.
- Base: `http://localhost:8486/v1`. Second backend with PT20S expiry: `http://localhost:8484/v1`. Store-down backend: `http://localhost:8489/v1` (`bash stack.sh store-down-up`).
- Errors are RFC 9457 problem details, media type application/problem+json, type `urn:problem-type:simpl:offboarding:<code>`. The UI parses the same types (one UI test per type).
- Order of request checks (D5, D120): route 404, method 405 with Allow (D142), token 401, role 403, Content-Type 415, size 413, Accept 406, query 400 (D143), path ids 400, body 400. No body or a JSON null body gives 400.
- Location headers are paths, not absolute URLs (D137).
- Every answer carries X-Correlation-Id; an incoming X-Correlation-Id and traceparent are kept (D127, D139).
- A store error during a call answers 503 dependencyUnavailable (OFFB-11/AC18).
- Kafka: topic notifications, key participant id, headers eventId, correlationId, traceparent, offboardingId; value the EmailNotification (channel, to, subject, message). One notice per attempt (D140).
- Known limit: TRACE is answered 405 by Tomcat itself, and its Allow header lists Tomcat's methods, not the declared ones.
