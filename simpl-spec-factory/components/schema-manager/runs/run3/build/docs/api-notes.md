# API notes

## The decided contract

`backend/openapi/schema_openapi.yaml`, served at `GET http://localhost:8296/v1/openapi.yaml` (no token needed),
is built by `tools/make_openapi.py` from the frozen `input/specs/api/schema_openapi.yaml` and its
`common/common-components.yaml`:

- only the in-scope operations of D2 (schemas, versions, webhooks); the vocabulary and metadata quality
  profile operations are left out and answer 404 (405 for undeclared methods on their paths);
- `GET /schemas/{schemaName}` added (D16);
- 401 on every operation (D26), 409 on PATCH (D10), 503 for an unavailable store;
- `next` of the schema list marked nullable, as its description and D31 say;
- the common components bundled, so the file stands alone; server `http://localhost:8296/v1`.

## Behaviour that a client may not expect from the frozen OpenAPI alone

| Case | Answer | Decision |
|---|---|---|
| SEARCH with resourceType on GET /schemas, POST /schemas, POST versions | 400 | D4 |
| SEARCH with resourceType on GET versions | 404 | D4 |
| Upload not named `.ttl`, or not a text type | 400 'Invalid file extension.' / 'Media type check error: ...' | D22 |
| POST without multipart body | 415 | D15 |
| Second schema of a published resource type | 201, stored REVOKED | D7 |
| PATCH on a REVOKED schema | 409 'Schema is already in status REVOKED' | D10 |
| Unknown event type on POST /webhooks | 406 | D29 |
| Version path that does not exist, any text | 404 `urn:problem-type:iana:notFound` | D47, D48 |
| pageSize above 1000 | served as 1000 | own choice (OpenAPI has no maximum) |
| page beyond the last on GET /schemas / GET versions | 200 empty / 404 | D31 |
| Path with an encoded semicolon or other firewall-rejected form | 400 | own choice (security) |

## Problem types

`urn:problem-type:simpl:` badRequest, unauthorized, forbidden, notFound, methodNotAllowed, notAcceptable,
conflict, payloadTooLarge, unsupportedMediaType, internalServerError, serviceUnavailable; and
`urn:problem-type:iana:notFound` (title 'Not Found') for the content reads (D47). Bodies are
`application/problem+json` with type, href, title, status, detail, instance (urn:uuid) and, for validation,
issues (code, description, location).

## Calls to other services

| Service | Call | Used for |
|---|---|---|
| Vocabulary Manager (stub) | POST /v1/vocabularies/searches, POST /v1/external-vocabulary/searches | semantic validation; these are the requests the simpl-semantic-validation-sdk 1.0.2-SNAPSHOT.61 makes (D42). The SDK can also call GET /v1/content/{name}, /v1/content/{name}/versions/{v} and /v1/external-vocabularies/{name}/content when a search finds a vocabulary; the stub knows none, so they are not called. |
| Identity Provider (stub) | GET /tier1/v2/participants?page&pageSize | Provider e-mail addresses (D25) |
| Authentication Provider (stub) | GET /tier1/v2/participants/{id}/identityAttributes | DATA_PROVIDER, APP_PROVIDER, INFRA_PROVIDER (D25) |
| Apprise | POST /notify/ {urls, title, body, format} | e-mails to Mailpit (D25, D41) |
| Webhook receivers | POST {targetUrl} with the event JSON | D24 |

The stub answers that no vocabulary or namespace is known. With it, prefixes outside the SDK's standard set
(for example sh, dcterms, schema, simpl) give the warning `externalReferenceSkipped`, and a namespace under
`INTERNAL_VOCABULARY_BASE/content/` gives the error `localReferenceUnavailable`.

## Events (D24)

```
{"eventId": "...", "eventType": "SchemaPublished|SchemaRevoked", "timestamp": "...",
 "data": {"schema": {"name", "uri", "title", "description", "resourceType", "schemaType", "status"},
          "version": {"uri", "version", "changelog", "created"}}}
```

Sent before the API answers, to all matching subscriptions in parallel, 3 attempts with backoff 1s then 1.5s,
connect timeout 2s, read timeout 30s, no redirects. A subscription is deleted after 10 failed deliveries in a
row; a success resets the count.
