# API notes

The contract is the published OpenAPI in `input/specs/api/onboarding-be/` plus `specs/api/CORRECTIONS.md` (D65). Where they differ, the settled decisions win. The backend serves its copies at fixed paths:

- `/openapi/onboarding-v1.yaml` (applicant and management API, `/v1/...`)
- `/openapi/onboarding-tier1-v2.yaml` (`/tier1/v2/onboardingRequests`, `/tier1/v2/user`)
- `/openapi/applicationinfo-v1.yaml` (`/v1/info/version`)

Through the gateway the paths get the prefix `/onboardingApplicantApi` (realm onboarding) or `/onboardingManagementApi` (realm authority). `/v1/participantTypes` and `/v1/info/version` are public.

## Errors (D4)

```json
{"type":"urn:problem-type:simpl:conflict","title":"Conflict","status":409,
 "detail":"It is not possible to create multiple onboarding requests with the same organisation name",
 "instance":"urn:uuid:...","traceId":"..."}
```

| Status | `type` suffix | Typical cause |
|---|---|---|
| 400 | `badRequest` | Validation, unreadable JSON, unknown enum, illegal status move ("Operation not permitted"), missing mandatory documents, unknown upload slot (D54), content not matching the slot type |
| 401 | `unauthorized` | No or undecodable bearer token |
| 403 | `forbidden` | Delete without NOTARY or applicant role (D13); eIDAS disabled ("eIDAS Login feature disabled", D68) |
| 404 | `notFound` | Unknown id, or another applicant's request (no existence leak) |
| 405 | Spring default | Undeclared method (D62); body is problem+json |
| 406 | Spring default | `Accept` the API cannot produce |
| 409 | `conflict` | Duplicate organisation, duplicate MIME type, entity in use, wrong status for comment, upload, document delete or eIDAS fetch ("Operation not permitted"), second eIDAS slot, delete in a status the D13 rules refuse |
| 413 | `payloadTooLarge` | Body above `max-body-bytes`, or document above `max-document-bytes` |
| 415 | `unsupportedMediaType` | Body not JSON |
| 422 | `unprocessableEntity` | Unsupported MIME type value; removing a document template that a rule uses |
| 503 | `serviceUnavailable` | Store or dependency unreachable; a dependency's own HTTP error status is passed on (D17) |

The two SIMPL-20249 messages ("This operation is allowed only on a document of type eIDAS" and "Only users authenticated via eIDAS can upload this document") are also in `title`.

## Status codes worth knowing

- **Templates:** GET of an unknown template answers **204**; other template operations on an unknown id answer 404. PUT replaces the whole template. A document template's type cannot change.
- **Rules:** a bulk PUT replaces the template's rule list (D52). A COMPOSITE needs at least two children.
- **Lists:** paging is `page`, `size` (1 to 100, default 20) and `sort=field,dir`, with sort fields whitelisted. A page past the end answers 200 with an empty `content` (D64). Bad paging values fall back to the defaults instead of failing.
- **Search filters:** `email` matches exactly, case-insensitive. `organization` matches a case-insensitive substring (D34). `status` and the `From`/`To` ranges on `creationTimestamp`, `updateTimestamp` and `lastStatusUpdateTimestamp` also filter. A `filter.` or `filter[...]` prefix is accepted.
- **credentialId:** a base58btc string that decodes to 48 bytes. It may be set in any status (D18).
- **eIDAS:** POST `.../documents/{id}/eidasAttributes` fetches the attributes and answers 204. Before any fetch, GET answers 200 `[]` (D53).
- **Application instructions** are returned exactly as sent (D57).

## Uploads

Documents travel base64-encoded in JSON (`PATCH /v1/onboardingRequests/{id}/documents` with `{id, filename, content}`). The content is checked against the slot's MIME type for every type: exact signatures for PDF, PNG and JPEG, and Tika detection for the rest. Uploading clears the slot's previous rule executions.

## Fuzzing evidence

- **Schemathesis** (profile settings: `onboarding-v1.yaml`, manager1, seed 1, 30 examples) with `not_a_server_error` ran 5,826 cases and all passed (log in `security/schemathesis.log`). The first run found two 5xx causes, now fixed: a huge `page` overflowed the store offset, and a multipart Content-Type without a boundary. Regression tests are in `searchFiltersAndPaging`.
- **`scripts/fuzz.py`** sent 392 random requests (odd methods, ids, bodies and queries) through the gateway: no 5xx, and undeclared methods answer 405.
