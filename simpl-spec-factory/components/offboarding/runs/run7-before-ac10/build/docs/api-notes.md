# API notes

The contract is `offboarding-be/openapi/offboarding-v1.yaml` (served at `GET /v1/openapi.yaml`, no token needed). Notes on behaviour the contract leaves open:

- Request checks run in the order of D153: 401 (token), 403 (role), 404 (unknown path), 405 with `Allow` (also TRACE and unknown methods), 415, 413 (over 16 KiB), 406, then 400 for path ids, query (D143: unknown parameters are ignored; `states` must repeat, comma lists are invalid) and body.
- Problem bodies have exactly `type`, `title`, `status`, `detail`, `instance`; `type` is `urn:problem-type:simpl:offboarding:<code>`; `instance` is `urn:uuid:<random>`.
- A request whose parameters cannot be read because of its Content-Type gives 400 invalidInput, never 500 (REG-004); multipart parsing is off.
- Timestamps are ISO 8601 UTC with microsecond precision (REG-001).
- `X-Correlation-Id` is taken from the request when it is a safe token of at most 64 characters, otherwise a new UUID; it is returned, logged and sent to every neighbour and agent with `traceparent`.
- 503 dependencyUnavailable when the store, the Identity Provider read or the token endpoint fails; the lock is released so the call can be repeated.
- 409 codes: `invalidState` (OFFBOARDED or authority participant, or a forced request not allowed), `resourceInUse` (lock held or pending forced request), `sameOperator` (confirmer is the requester).
- The management port (8081) answers only `/health/liveness`, `/health/readiness`, `/metrics` and, when `OFFBOARDING_TEST_CLOCK=true`, `PUT` and `DELETE /test/clock`.
