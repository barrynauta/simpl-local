# API notes

The contract is the decided copy in `input/specs/api/decided/onboarding-be/` (D65): `onboarding-v1.yaml`
(served under `/v1`), `onboarding-tier1-v2.yaml` (under `/tier1/v2`) and `applicationinfo-v1.yaml`
(`/v1/info/version`). These notes cover behaviour the contract leaves open or that callers tend to ask about.

## Errors (D4)

Every error is `application/problem+json` with `type` = `urn:problem-type:simpl:onboarding:<name>`, `title`,
`status`, `detail` and `instance` (`urn:uuid:...`). Types: invalidInput, preconditionNotMet (400),
authenticationRequired (401), accessDenied, featureDisabled (403), resourceNotFound (404), methodNotAllowed
(405), notAcceptable (406), invalidState, duplicateResource, resourceInUse, limitReached,
authenticationMethodNotAllowed (409), payloadTooLarge (413), unsupportedMediaType (415), internalError (500),
dependencyUnavailable (503), dependencyTimeout (504).

## Order of checks (D5)

1. HTTP firewall, before anything else: a non-standard method such as `QUERY` on a known path answers 405
   with an `Allow` header; a URL it refuses answers 400 on a built operation and 404 otherwise.
2. Token missing or invalid: 401.
3. Unknown path: 404. Known path, method not in the contract: 405 with an `Allow` header (D62).
4. Role not allowed for the operation: 403.
5. Malformed query string: 400.
6. Body: size (413), media type (415), JSON shape and fields (400).
7. Resource lookup (404; for an APPLICANT also for requests of others, D6).
8. State (409 `Operation not permitted`), then business rules (409 or 400 with a fixed detail).

## Bodies (D31)

- Unknown properties answer 400. Server-owned properties (`id`, timestamps, `used`, labels inside references)
  are accepted and ignored.
- No coercion: `"5"` is not a number, `"true"` is not a boolean.
- Strings with a NUL character answer 400 (PostgreSQL cannot store them).
- Comments, instructions and rejection causes are plain text: control characters other than newline and tab
  answer 400 (D25).

## Paging (D16, D64)

`page` from 0, `size` 1 to 100 (default 10). `sort=field,ASC|DESC`, repeatable; unknown fields answer 400;
`id` is always added as a tie-breaker. A page past the end answers 200 with empty `content` and the real
totals, also for page numbers whose offset would overflow.

## Requests

- `POST /tier1/v2/onboardingRequests` takes `organization`, `contactEmail` and `participantType.value`.
  `applicant.username` and `password` are refused (D59). The applicant comes from the token.
- Organisation names are compared without case and surrounding spaces; a second request with the same
  name for the same applicant answers 409 `It is not possible to create multiple onboarding requests with the
  same organisation name` (D15). At most 10 requests per applicant (409 limitReached).
- `PATCH /v1/onboardingRequests/{id}` takes the expiration timeframe (NOTARY only, D12) and `credentialId`
  (after approval, base58btc of 48 bytes, D18).
- `PATCH .../documents` uploads `{id, filename, content}` with base64 content, at most 10 MiB decoded. For PDF,
  PNG and JPEG the first bytes must match the MIME type (D11). Unknown slot ids answer 400 (D54), after the
  request lookup.
- `POST .../documents/{documentId}/eidasAttributes` fetches the eIDAS document (204). Only an eIDAS login may do
  this (409 authenticationMethodNotAllowed otherwise). The GET answers the attributes with values.
- `POST .../approve` needs at least one identity attribute (400 preconditionNotMet). Codes unknown to the
  Security Attributes Provider answer 400.
- `POST .../evaluateFaultRules` answers 400 `Validation rule executions in FAULT status not found` when there is
  nothing to retry.

## Templates, rules, MIME types

- One template per participant type (409 on a second). A template used by a request cannot be deleted (409).
- `PUT .../validationRules` replaces the whole list (D52): rules left out are deleted, which is refused (409)
  for a rule that has run on a request. The rule type of an existing rule cannot change.
- Composite rules: 2 to 10 children, at most 3 levels deep, strategy ALL or AT_LEAST_ONE (D8).
- Content check URIs must be https and on the allow list `ONBOARDING_VALIDATION_ALLOWED_HOSTS` (D22).
- eIDAS rules and documents answer 403 featureDisabled `eIDAS Login feature disabled` when eIDAS is off.
- MIME type values are unique without case (409, D63). `PUT /v1/mimeTypes/{id}` needs the `id` in the body;
  `description` is required on create. A MIME type in use cannot be deleted (409 resourceInUse).

## Store down (D55)

When PostgreSQL cannot be reached every operation that needs it answers 503 `The data store is not available`
within about 2 seconds. Operations without the store (`/v1/participantTypes`, `/v1/onboardingStatus`) still
answer. Port 8399 runs such a backend after `stack.sh store-down-up`.
