# API notes

The contract is `input/specs/api/offboarding-be/offboarding-v1.yaml`, served unchanged at `/v1/openapi.yaml`.

- Problem answers are `application/problem+json` with exactly type, title, status, detail and instance. The type is
  `urn:problem-type:simpl:offboarding:<type>`; clients read it by splitting on `:` (the UI does this in
  `ui/src/lib/problems.ts`). instance is `urn:uuid:<id>`.
- Every undeclared method on a declared path answers 405 methodNotAllowed with an `Allow` header, before the token
  check. Unknown paths answer 404.
- Body: `{"reason": "..."}` only; 20 to 2000 characters counted as code points, not only white space; any other member
  is 400. Bodies above 16 KiB are 413. Content-Type must be application/json for the two body operations (415).
  Accept must allow application/json or application/problem+json (406).
- `POST /participants/{id}/offboardings` answers 201 with the attempt and a Location header for every result
  (COMPLETED, STOPPED, INTERRUPTED, FORCED); 503 dependencyUnavailable before any change or in the two A38 cases.
- Forced requests: create 201 (PENDING with expiresAt), list (expiring first, then newest), confirm 201 (an attempt),
  cancel 200. A confirmation of a request that is not PENDING is 409 invalidState before 409 sameOperator (A30).
- Header `X-Simpl-Operator-Id` carries the operator id to Users and Roles (A27); the operator token is never
  forwarded: the credential calls use an exchanged token (RFC 8693, audience identity-provider).
- Kafka: topic `notifications`, `EmailNotification` {channel, to, subject, message}, keyed by participant id.
- Metrics on the management port: Spring and JVM metrics plus `offboarding.refused.requests` (tags operation,
  status) and job counters.
