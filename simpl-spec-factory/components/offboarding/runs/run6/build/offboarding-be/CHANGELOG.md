# Changelog

## 1.0.0

- Off-boarding of a participant (offboardParticipant, getOffboarding) with the contract and resource description checks run in parallel.
- Forced off-boarding with four eyes: create, list, confirm and cancel a request; expiry after working days.
- Attempt record in PostgreSQL (insert-only for the application role), attempt log line, retention through purge_attempts.
- E-mail notice through a transactional outbox relayed to the Kafka topic notifications.
- mTLS contract checks on participant agents with host, address and certificate binding checks and a circuit breaker per agent.
- Token validation (issuer, audience, expiry, role IATTR_M), service tokens and token exchange for calls to the Identity Provider.
- Health on /health/liveness and /health/readiness and Prometheus metrics on /metrics, all on port 8081.
