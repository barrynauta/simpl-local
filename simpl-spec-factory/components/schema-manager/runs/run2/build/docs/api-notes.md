# API notes

The decided contract is `schema-manager-be/openapi/openapi.yaml`, served at `GET /v1/openapi.yaml`
without a token. It is the input contract limited to the decided scope (D2), with
`GET /schemas/{schemaName}` added (D16), 401 on every operation (D27), 409 on PATCH (D10), the iana
404 type on content reads (D47) and `next` nullable (D31). `tools/build_openapi.py` builds it.

## Operations

| Operation | Role | Notes |
|---|---|---|
| `GET /schemas` | viewer or admin | Filters `status`, `resourceType` (case-insensitive, unknown gives an empty page), `schemaType` (default RESOURCE). Ordered by name. `page`, `pageSize` default 1 and 20, `pageSize` capped at 100. A page beyond the last is 200 with no items. `next` is null on the last page. |
| `POST /schemas` | admin | Flat multipart: `schemaFile`, `name`, `title`, `description`, `resourceType` (RESOURCE), `schemaType`. 201 with `Location: {base}/schemas/{name}/1`. RESOURCE schemas become REVOKED when the resource type already has a PUBLISHED schema (D7). |
| `GET /schemas/{schemaName}` | viewer or admin | Turtle of the latest version, any status. `Location` and `Content-Location` point at the version. |
| `PATCH /schemas/{schemaName}` | admin | Body `{"status":"REVOKED"}` only. Other properties are ignored. Revoking a REVOKED schema is 409. |
| `GET /schemas/{schemaName}/versions` | viewer or admin | Versions ordered by version subject IRI. An empty page is 404. `resourceType` that does not match is 404. |
| `POST /schemas/{schemaName}/versions` | admin | Flat multipart: `schemaFile`, `changelog`, `schemaType`. The file must declare the stored resource type. Two concurrent new versions: one gets 409 "Schema with version 'n' already exists." |
| `GET /schemas/{schemaName}/{version}` | viewer or admin | Turtle of that version, any status. Any other version text is 404. |
| `POST /webhooks` | any authenticated user | `{targetUrl, events}`; id derived from the normalised URL and the event set. |
| `GET /webhooks` | admin | Top-level JSON array, as the contract shows. |
| `DELETE /webhooks/{webhookId}` | admin | 204, unknown id 404. |

## Order of checks (D55)

Token and role (401, 403), then Accept (406) and Content-Type (415), then required fields and
patterns (400), then the resource type rules (400), the file type (400), the name (409), the SEARCH
rule (409), then syntax, semantic and default property checks (400), then the atomic store.

## Problems

Every error is `application/problem+json` with `type`, `href`, `title`, `status`, `detail`,
`instance` (`urn:uuid:...`) and, for validation errors, `issues` (`code`, `description`, `location`).
Types: `urn:problem-type:simpl:` `badRequest`, `unauthorized`, `forbidden`, `notFound`,
`methodNotAllowed`, `notAcceptable`, `conflict`, `unsupportedMediaType`, `internalServerError`, and
`urn:problem-type:iana:notFound` for content reads. Validation details start with `Invalid file
extension.`, `Media type check error: `, `Syntax Error: `, `Semantic Validation Error: ` or
`Default Properties Error: `. A 500 never carries internal details.

## Other behaviour

- Undeclared methods answer 405 with an `Allow` header, also for TRACE and unknown methods.
- Requests the security firewall refuses (encoded slash, encoded semicolon, control characters) get 400.
- Every response carries `X-Correlation-ID`; a valid incoming one is kept.
- Webhook events are sent before the API answers; failures never change the answer (D24).
- Provider e-mails are sent after the answer, for RESOURCE schemas only (D25).
- Health: `GET /v1/actuator/health/liveness` and `/readiness` (readiness includes Fuseki), no token.
  Metrics: `GET /v1/actuator/prometheus`, admin only.
