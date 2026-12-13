# Interfaces the backend calls, and their stubs

No public specification of these interfaces was given for this build. The shapes below are the
ones this build uses; the stubs in `infra/stubs/stubs.mjs` implement them. They run on the compose
network only (no host port in the build profile).

## Vocabulary Manager (D42), stub port 8086, `VOCABULARY_MANAGER_BASE_URL`

Called by `simpl-semantic-validation-sdk` (read from the SDK classes of the version used,
`VocabularyManagerSemanticReferenceResolver`).

| Call | Body | Stub answer |
|---|---|---|
| `POST /vocabularies/searches` | local namespace or alias lookup | empty collection |
| `POST /external-vocabulary/searches` | `{"namespaceUri": "..."}` or `{"aliasUri": "..."}` (no trailing `#` or `/`) | registered matches, else empty collection |
| `GET /vocabularies/{name}`, `/vocabularies/{name}/versions/{n}`, `/content/...` | | 404 (no local vocabulary is known) |
| `GET /external-vocabularies/{name}/content` | | Turtle of a registered vocabulary |

Collection shape: `{"items": [...], "page", "total", "pageSize", "totalPages", "self", "first", "prev", "next", "last"}`.
External item: `{"href", "name", "namespaceUri", "aliasUris": []}`.

Test hook of the stub: `POST /__stub/external-vocabularies` with `{"name", "namespaceUri", "aliasUris", "content"}`
registers an external vocabulary (D42 "a test can register a term").

With the default answers the SDK gives a warning `externalReferenceSkipped` for every external
namespace, which the API returns in `validationWarnings` (D23). Namespaces under
`INTERNAL_VOCABULARY_BASE` + `/content` are local and must resolve.

## Identity Provider (D25, D41), stub port 8081, `IDENTITY_PROVIDER_BASE_URL`

`GET /participants?page={0..}&size={n}` gives `{"content": [{"id", "contactEmail"}], "totalPages"}`.
The backend reads at most 100 pages of 100.

## Authentication Provider (D25, D41), stub port 8082, `AUTHENTICATION_PROVIDER_BASE_URL`

`GET /participants/{id}/identity-attributes` gives `[{"code", "enabled"}]`. A participant is a
Provider when `DATA_PROVIDER`, `APP_PROVIDER` or `INFRA_PROVIDER` is enabled. A failing call skips
that participant.

Stub participants: three enabled Providers with an e-mail, one with the attribute disabled, one
Consumer, one Provider without an e-mail. E-mails go to the first three only.

## Apprise, `APPRISE_BASE_URL`, `APPRISE_TARGET`

`POST /notify/` with `{"urls": APPRISE_TARGET with {email} filled in, "title", "body", "type": "info", "format": "text"}`.
The stack runs the real `caronc/apprise` image (pinned by digest, OS fixes applied in `infra/apprise/Dockerfile`) in stateless mode, sending by SMTP to Mailpit
(`mailto://mailpit:1025?from=schema-manager@simpl.local&to={email}`).

## Webhook receivers (D24)

`POST {targetUrl}` with `Content-Type: application/json`, `X-Correlation-ID`, body
`{"eventId", "eventType", "timestamp", "data": {"schema": {"name", "uri", "title", "description", "resourceType", "schemaType", "status"}, "version": {"uri", "version", "changelog", "created"}}}`.
Up to 3 attempts, backoff 1 s then 1.5 s, connect timeout 2 s, read timeout 30 s. Any non-2xx or
transport error is a failure; the subscription is deleted after 10 failed deliveries in a row.
