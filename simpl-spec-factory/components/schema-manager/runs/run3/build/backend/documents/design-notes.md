# Design notes of the Schema Manager backend

## Named patterns (REUSE-06)

| Pattern | Where |
|---|---|
| Layered architecture (controller, application service, domain, repository) | packages `api`, `application`, `domain`, `store` |
| Repository | `store.SchemaRepository`, `store.WebhookRepository` with Fuseki implementations |
| Aggregate root (DDD) | `domain.Schema`; versions change only through the schema (`SchemaService`, D54) |
| State machine / table-driven lifecycle | `domain.SchemaLifecycle` (D7 to D13) |
| Optimistic concurrency with conditional writes (compare and set) | `FusekiSchemaRepository.create`, `addVersion`, `revoke`: one SPARQL update with `FILTER NOT EXISTS` or an expected `latestVersion`, then a token read-back |
| Chain of responsibility (validation pipeline) | `validation.SchemaValidator`: syntax, semantic, default property or SHACL check, first failure stops (D22) |
| Publish/subscribe with webhooks | `events.WebhookEventDispatcher` |
| Retry with exponential backoff | spring-retry `RetryTemplate` in the dispatcher (3 attempts, 1s times 1.5) |
| Bulkhead / bounded executor | `AppConfig.notificationExecutor` (2 threads, queue 500) for e-mails; virtual threads per event for webhooks |
| Graceful degradation | store down: 503 problem and readiness DOWN; e-mail and webhook failures never change the API answer |
| Problem details (RFC 9457) | `api.ProblemWriter`, `api.ApiExceptionHandler` |
| Correlation identifier | `config.CorrelationId` (X-Correlation-ID, MDC, forwarded on outgoing calls) |
| Anti-corruption layer | `notification.ProviderDirectory` maps Identity and Authentication Provider models to e-mail addresses |
| Health check endpoint | actuator liveness and readiness with the store indicator |

## Store model

One named graph per schema version holds the Turtle content (`urn:simpl:schema-manager:schema:{TYPE}:{name}/version/{n}`).
The catalogue graph `urn:simpl:schema-manager:catalog` holds schema, version and webhook metadata with the
vocabulary `https://w3id.org/simpl/schema-manager#`. Prefixes of the uploaded file are stored as literals so
that the content is returned with its prefixes (D21).

Logical model of the catalogue graph (DATA-02, DATA-03). All literals are plain strings unless marked.

```mermaid
classDiagram
  class Schema {
    sm:name
    sm:schemaType (RESOURCE, APPLICATION, INFRASTRUCTURE)
    sm:resourceType (RESOURCE only)
    sm:scope (unique key of the published schema, or SEARCH)
    sm:title
    sm:description
    sm:status (PUBLISHED, REVOKED)
    sm:latestVersion (xsd:integer)
    sm:created, sm:modified (xsd:dateTime)
    sm:createToken, sm:revokeToken (write tokens, D54)
  }
  class SchemaVersion {
    sm:version (as given, D48)
    sm:versionNumber (xsd:integer)
    sm:changelog
    sm:prefix (prefix and namespace, repeated)
    sm:created (xsd:dateTime)
    sm:createToken
  }
  class Webhook {
    sm:webhookId
    sm:targetUrl
    sm:eventList, sm:event (repeated)
    sm:failureCount (xsd:integer, deleted at 10, D24)
    sm:created (xsd:dateTime)
    sm:createToken
  }
  class ContentGraph {
    Turtle triples of one version
  }
  SchemaVersion --> Schema : sm:ofSchema
  SchemaVersion ..> ContentGraph : graph name schema IRI /version/n
```

Retention: schemas and versions are never deleted; revocation only changes the status (D9, D10). Webhooks are
deleted by an administrator or after 10 failed deliveries. No personal data is stored: e-mail addresses are read
from the Identity and Authentication Providers at send time and not kept.

## Concurrency (D54)

Each write is one SPARQL update whose WHERE clause holds the precondition (name free, no published SEARCH
schema, expected latest version, status PUBLISHED). A random token is written with the change and read back;
when it is absent, the precondition failed and the service answers 409. Fuseki runs updates one at a time, so
20 parallel creates of one resource type give one PUBLISHED and 19 REVOKED schemas
(`ConcurrencyIntegrationTest`).
