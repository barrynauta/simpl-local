# Architecture of the DOME Marketplace Bridge

The Bridge is one Spring Boot service, built as ports and adapters (AD-01).

```mermaid
flowchart LR
  FM[Federation Manager] --> REST
  QMA[Query Mapper Adapter] --> REST
  AI[GA AI services] --> REST
  subgraph Bridge
    REST[adapter.in.rest] --> APP[application]
    WORK[adapter.in.work] --> APP
    APP --> DOMAIN[domain]
    APP --> PORTS[application.port]
    OUT[adapter.out] -. implements .-> PORTS
  end
  OUT --> DOME[DOME, TMF620]
  OUT --> SM[Schema Manager]
  OUT --> BAO[OpenBao]
  OUT --> PG[(PostgreSQL)]
```

| Package | Holds |
|---|---|
| `domain` | the onboarding, the offering record and the discovery configuration, with their states and rules; plain Java |
| `application` | the use cases, the work of the background workers, and the ports they need |
| `adapter.in.rest` | tokens and roles, the checks before an operation, the controllers, the problems |
| `adapter.in.work` | the Camel timers that start work and check schema versions |
| `adapter.out.dome` | the only place that knows TMF620: Camel routes, circuit breakers, translation |
| `adapter.out.schema`, `.openbao`, `.persistence`, `.audit` | the other ports |

`ArchitectureTest` guards these borders.

## A request

1. `TraceAndAuditFilter` takes the trace id, and writes the audit entry and the metrics when the answer is known.
2. Spring Security checks the token and the role.
3. `RequestCheckFilter` checks path, method, size, media type and `Accept`.
4. The controller reads and validates the body.
5. The service loads the record, checks the version and the state, and calls other systems.

## Orders for offerings

`OfferingService` stores the record and its work item in one transaction and answers 202. `WorkRunner` takes a work item with a lease (`FOR UPDATE SKIP LOCKED`), so replicas share the work. `PublicationWork` does one try. A technical error sets the time of the next try. When a replica stops, its lease ends and another replica goes on.

```mermaid
sequenceDiagram
  participant AI as GA AI services
  participant B as Bridge
  participant PG as PostgreSQL
  participant D as DOME
  AI->>B: POST /offerings
  B->>PG: record PUBLISHING and work item
  B-->>AI: 202
  B->>PG: lease the work item
  B->>D: token, create
  alt no answer
    B->>PG: next try later
    B->>D: look up by external reference, before a new create
  end
  B->>PG: PUBLISHED or FAILED, work item removed
```

Before a create, the Bridge writes down that it is about to send it. If the answer gets lost, it looks the offering up by its external reference (`<data space>/<aiServiceId>`) and does not create a second one.

## A deactivation

`DeactivationWork` waits until no publication or alignment is running, orders the withdrawal of each live offering, and waits again. When all are withdrawn it deletes the secret and ends the onboarding. If the secret cannot be deleted, `secretRemovalRequired` tells the Federation Manager to do it. When an offering cannot be withdrawn, the onboarding goes back to `CONNECTED` and names what remains.

## States

The transitions are in the domain classes `Onboarding` and `Offering`, once. Section 3 of the architecture document of the Bridge draws them.

## When another system is down

| System | Time limit | Repeated | Circuit breaker | The caller sees |
|---|---|---|---|---|
| DOME, search | 5 s | once, for no answer | yes | 503; 502 for an error of DOME |
| DOME, publication | 5 s | after 10, 30 and 90 s | yes | `FAILED` with the reason |
| DOME, token | 5 s | as part of the try | yes | 503 when connecting |
| Schema Manager | 5 s | no | no | 502 when no schema is in memory |
| OpenBao | 5 s | no | no | 500 when connecting; `FAILED` in a work item |
| PostgreSQL | 5 s | no | no | 500; not ready |
| Keycloak keys | library default | no | no | 401 |

Each kind of call to DOME has its own circuit, so that failing publications do not stop a search.

## Several replicas

Everything that must last is in PostgreSQL. A replica keeps only the two schemas and its circuits in memory. It checks the schema versions every 5 minutes.

## Data

`src/main/resources/db/changelog` has the tables, managed by Liquibase.

```mermaid
classDiagram
  class discovery_configuration {
    id smallint PK
    environment text
    version integer
    search_schema_version text
    updated_at timestamptz
    updated_by text
  }
  class onboarding {
    id smallint PK
    state text
    version integer
    environment text
    display_name text
    description text
    contact_email text
    website text
    dome_reference text
    decision_note text
    credential_secret_name text
    publication_schema_version text
    profile_change_state text
    profile_change_patch text
    profile_change_note text
    remaining_offerings text
    secret_removal_required boolean
    updated_at timestamptz
  }
  class offering {
    ai_service_id text PK
    ai_service_version text
    state text
    environment text
    dome_offering_id text
    create_uncertain boolean
    failure_reason text
    attempts integer
    updated_at timestamptz
  }
  class work_item {
    id bigint PK
    kind text
    ai_service_id text FK
    payload text
    attempts integer
    lookup_attempts integer
    create_sent boolean
    last_error text
    sweep_started boolean
    audited boolean
    requested_by text
    correlation_id text
    next_attempt_at timestamptz
    lease_owner text
    lease_until timestamptz
    created_at timestamptz
  }
  offering "1" <-- "0..1" work_item : is worked by
```

Indexes: `offering_state_idx`, `work_item_next_attempt_idx`, and `work_item_one_deactivation_idx`, which allows one deactivation at a time. The first two tables hold at most one row.
