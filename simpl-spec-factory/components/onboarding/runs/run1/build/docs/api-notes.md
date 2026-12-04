# API notes

The published OpenAPI files in `input/specs/api/onboarding-be/` define the wire format. The build serves:

- onboarding v1 (1.7.2) under `/v1`, applicationinfo `GET /v1/info/version`
- tier1 v2 (2.2.2) under `/tier1/v2`

Decision D36 lists every place where the decided behaviour differs from the published contract. The main ones:

- Every error is `application/problem+json` with `type`, `title`, `status`, `detail`, `instance`; type is
  `urn:problem-type:simpl:onboarding:<type>`. 405 uses the type `methodNotAllowed`, which is not in the D4 list.
- Order of checks (D5): 401, 403, 413, 415, 406, 400, 404, 409, 400 preconditionNotMet, 5xx.
- Every operation needs a token, also `GET /participantTypes` and `GET /info/version`.
- An APPLICANT sees only its own requests; someone else's request answers 404, like an unknown id.
- `GET /onboardingProcedureTemplates/{id}` answers 404 for an unknown id (not 204).
- Unknown body properties answer 400; server-owned properties are ignored.
- `POST .../submit` answers 200 with the request.
- Not built (404): `PATCH /onboardingStatus/{id}` (setLabel) and `GET /user/onboardingData`.
- Create request reads `organization`, `contactEmail` and `participantType.value` only; the applicant comes from the
  token; the template is the one template of the participant type.
- `expirationTimeframe` is a count of HOUR, DAY or YEAR, 1 to 1000.
- Page size 1 to 100 (default 10).
- Bulk `PUT .../validationRules` updates rules with an id and creates rules without one; stored rules that are not in
  the list stay (the published description names no deletion).
- Deleting a validation rule that a request snapshotted answers 409 resourceInUse (the rule's `used` flag is true).

Headers on every response: `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`, `Content-Language: en`,
`Vary: Accept`. The W3C `traceparent` header is read, created when absent and passed on, never echoed.

Health and metrics are on the management port 8081 (host 8397), outside the contract: `/health/liveness`,
`/health/readiness` (fails when the database is unreachable) and `/metrics` (Prometheus format).
