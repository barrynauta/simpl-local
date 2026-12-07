# API notes

The contract is `input/specs/api/decided/` (D65): `onboarding-v1.yaml` under `/v1`, `applicationinfo-v1.yaml`
(`/v1/info/version`) and `onboarding-tier1-v2.yaml` under `/tier1/v2`. These notes record how the build reads the
places where the contract leaves a choice.

## Common behaviour

- Every operation needs a bearer token (D26), including reference lists and `/v1/info/version`.
- Order of checks (D5): 404 unknown path, 405 undeclared method (with `Allow`), 401, 403, 413, 415, 406, then body
  validation (400), existence (404), state (409).
- Errors are `application/problem+json` with `type` `urn:problem-type:simpl:onboarding:<name>`, `title`, `status`,
  `detail` and `instance` (`urn:uuid:...`). No stack traces or SQL text leave the service.
- Bodies are strict: an unknown property, a wrong type or a value outside the length and format limits of D16
  answers 400 `invalidInput` with the property path in `detail`.
- Paging: `page` from 0 (any size; a page past the end answers 200 with an empty `content` and the real totals,
  D64), `size` 1 to 100, `sort` as `property,ASC|DESC`, repeatable. Blank `sort` values are ignored; an unknown
  property or direction answers 400. `id ASC` is always added last so pages are stable.
- Query strings are parsed leniently: a parameter without a name is ignored. A Content-Type sent on an operation
  without a body is ignored.
- A body `id` that differs from the path id (for example `PUT /v1/mimeTypes/{id}`) answers 400. The contract does not
  say; refusing avoids silent surprises.
- `PATCH /v1/onboardingStatus/{id}` (setLabel) and `GET /v1/user/onboardingData` are declared but not built by
  decision (D26, D28): they answer 404 `resourceNotFound`.

## Onboarding requests

- Create: `POST /tier1/v2/onboardingRequests` with `organization`, `contactEmail`, `participantType.value`. The
  template is looked up by participant type (D14). A user with a pending role request at Users and Roles gets 403.
  After the insert the user is put in the Keycloak group `applicants` (role APPLICANT); if that fails the request is
  removed again and the answer is 503. The applicant needs a new token to use APPLICANT operations.
- Limits (Q3): 10 open requests per applicant and 20 submits per request answer 409. A second request with the same
  organisation for the same user answers 409.
- Upload: `PATCH .../documents` with `id` (slot), `filename`, `content` (base64). 1 byte to 10 MiB decoded (413
  above). PDF, PNG and JPEG content must start with the type's signature (400 otherwise). eIDAS slots cannot be
  uploaded; they are fetched with `POST .../documents/{documentId}/eidasAttributes` (204), which reads the document
  from the Tier 1 provider and verifies it.
- Documents carry an extra read-only boolean `signatureVerified` for eIDAS documents, so the notary sees the result of
  the D69 check. It is additive to the contract.
- `PUT .../identityAttributes` answers 204. Unknown codes (not in the Security Attributes Provider catalogue) answer
  400.
- Approve without identity attributes answers 400 `preconditionNotMet` (D17).
- `applicationInstructions` on a request is read live from its template, so a later edit of the template shows up.

## Templates and rules

- One template per participant type (409 on a second). At most one document template of type EIDAS per template
  (409). EIDAS document templates and eIDAS rules need the eIDAS switch on (403 `featureDisabled` otherwise).
- Validation rules: composite rules nest up to depth 3 with 2 to 10 children; content check URIs must be https on a
  host of `ONBOARDING_VALIDATION_ALLOWED_HOSTS` (OWA-API7). `PUT .../validationRules` replaces the whole set (D52); a
  rule that was already used by a request can still be deleted (SIMPL-24263); executions keep their snapshot.
- A document template that a rule refers to cannot be deleted (SIMPL-24176), 409.

## Reference data

`GET /v1/mimeTypes/supported?search=` lists media types from the Apache Tika registry (at most 500). MIME type values
are unique ignoring case (D63). `GET /v1/eidasAttributes` lists the 26 eIDAS attributes with stable ids (403 when the
eIDAS switch is off).
