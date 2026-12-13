# Architecture overview

## Containers

```
 browser ──► schema-manager-fe (nginx, :4533) ──/v1──► schema-manager-be (Spring Boot, :8296)
                    │                                     │   │   │   │
                    └── OIDC (PKCE) ──► keycloak (:8293)◄──┘   │   │   └──► webhook receivers (HTTP POST, D24)
                                                  JWKS         │   └──► stubs :8086 Vocabulary Manager (SDK calls)
                                        fuseki (TDB2, dataset 'schemas')   │
                                                                   ├──► stubs :8081 Identity Provider (participants)
                                                                   ├──► stubs :8082 Authentication Provider (attributes)
                                                                   └──► apprise ──SMTP──► mailpit (:8295)
```

Only the API, UI, Keycloak and Mailpit ports are published. Fuseki, Apprise and the stubs are on the
compose network only. Every container has a memory and CPU limit (QUALITY.md).

## Backend layers

| Package | Role |
|---|---|
| `api` | Controllers, request rules (patterns, enums, D55 order), payload records, problem responses (RFC 9457), Accept check, 405/404 handling, the served OpenAPI. |
| `config` | Settings from the environment, security (token validation and role table), bean wiring, correlation id filter. |
| `service` | Use cases: `SchemaService` (create, new version, revoke, list, versions, content) and `WebhookService`. Holds the write lock. |
| `domain` | Schema aggregate, lifecycle table (D13), webhook rules (D29), exceptions with their problem meaning. No framework code. |
| `validation` | The four stages of D22: upload check (Tika), Turtle syntax (Jena RIOT), semantic validation (Simpl SDK), default properties (RESOURCE, D19) or SHACL shapes (SEARCH, D20). |
| `store` | Fuseki repositories over SPARQL 1.1 Query and Update (Jena RDFConnection HTTP). |
| `events` | Schema events to webhook subscribers, synchronous, with retry (Spring Retry). |
| `notification` | Provider e-mails: participants from the Identity Provider, attributes from the Authentication Provider, sending through Apprise, asynchronous. |

Dependencies point inwards: `api` uses `service`, `service` uses `domain`, `validation`, `store`,
`events` and `notification` through interfaces (`SchemaRepository`, `WebhookRepository`,
`SemanticValidator`, `WebhookSender`, `ParticipantDirectory`, `NotificationChannel`).

## A schema write

1. Spring Security validates the token (signature by JWKS, issuer, audience, expiry) and the role (D26, D27).
2. `AcceptCheck` refuses an Accept header the operation cannot serve (406). Spring refuses a wrong Content-Type (415).
3. The controller checks the fields and patterns in the D55 order (400).
4. `SchemaService` checks the file type, the name (409) and the SEARCH rule (409), then runs the
   validation stages (400 with issues).
5. Under the write lock it checks the rules again, decides the status (D7, D8, D12), takes the next
   version number from `simpl-schema-versioning` and stores everything in one SPARQL update request.
6. It delivers the event to the webhook subscribers (D24) before answering, then hands the e-mails
   to the notification executor (D25), and answers 201.

A store failure anywhere answers 500 and leaves no partial change, because each write is one SPARQL
update request (D37).

## Store layout (Fuseki, dataset `schemas`)

| Graph | Content |
|---|---|
| `urn:simpl:sm:graph:metadata` | One subject per schema (`urn:simpl:sm:schema:{TYPE}:{name}`) and per version (`...:version:{n}`): name, type, resource type, title, description, status, latest version, times, changelog, graph name, prefixes. |
| `urn:simpl:sm:content:{TYPE}:{name}:{n}` | The triples of version n as uploaded (D21). |
| `urn:simpl:sm:graph:webhooks` | Webhook subscriptions with their failure count. |

The version list is ordered by the text of the version subject IRI, so version 10 comes before 2 (D31).
The content is returned as Turtle with the uploaded prefixes, isomorphic to the upload (D21).

## Patterns (REUSE-06)

| Pattern | Where |
|---|---|
| Layered architecture, ports and adapters | `api`, `service`, `domain`, `store` with repository interfaces. |
| Repository | `SchemaRepository`, `WebhookRepository`. |
| Aggregate root | `Schema` with its versions; versions change only through the schema (DDD-11). |
| State machine (transition table) | `SchemaLifecycle` (D13). |
| Pipes and filters | Validation stages in `SchemaDefinitionValidator`. |
| Publish-subscribe with retry and dead subscription removal | `SchemaEventPublisher` (D24). |
| Bulkhead | Bounded `notificationExecutor` for e-mails, separate from request threads. |
| Problem details | `ProblemWriter`, `ApiExceptionHandler`, `ProblemErrorController`. |
| Correlation identifier | `CorrelationId` filter, MDC, forwarded on webhook calls. |
| Backend for frontend, reverse proxy | nginx in the UI image proxies `/v1` to the backend (same public API, MACH-04). |
