# DOME Marketplace Bridge: architecture (step 2)

Status: approved 22 Dec 2026; validation/approvals.json holds the approved version. Approver: architect. Drafted from the step 1 draft against the Simpl-Open baseline in [STANDARDS.md](../STANDARDS.md): the technology stack of the integration domain, the API guidelines, and the SAIL engine rules. Rule ids are the numbered rules of factory step 11 for the Simpl-Open factory project (277 rules; A9). The engine families DDD, MACH, MSV, REUSE and NFR have no numbered rule in that set, so a decision that rests only on them says none. Open points are in [QUESTIONS.md](QUESTIONS.md).

Traces to: DOME-R01 to DOME-R27, BP-DOME.01 to BP-DOME.12

Data model: [CDM.md](CDM.md). Contracts: [openapi](openapi).

## 1. Context

```mermaid
flowchart LR
  FM[Federation Manager] --> GAUI[Governance Authority UI]
  C[Consumer] --> CCA[Catalogue Client Application]
  GAUI --> T1[Tier 1 Authorisation]
  CCA --> QMA[Query Mapper Adapter]
  T1 --> BR[DOME Marketplace Bridge]
  QMA -->|service account| BR
  QMA --> CAT[Data space catalogues]
  BR --> SM[Schema Manager]
  BR --> DB[(PostgreSQL of the GA agent)]
  AIS[GA AI services] --> BR
  BR -->|TMF620 v4| DOME[(DOME Product Catalogue)]
  BR --> SEC[(Secret store OpenBao)]
  subgraph GA[Governance Authority agent]
    GAUI
    T1
    QMA
    BR
    SM
    DB
    SEC
    AIS
    CAT
  end
```

The Bridge sits inside the Governance Authority agent and is its only door to DOME (DOME-R22). It is the per-data-space realisation of the Simpl-Open Resource Discovery capability, not a component next to Simpl-Open: it carries the Simpl-Open name, follows the Simpl-Open stack and lives in the Simpl-Open repository under integration / resource-discovery (D131).

## 2. Components

| Component | New or existing | What it does in this process | Owner (role) | Requirements |
|---|---|---|---|---|
| DOME Marketplace Bridge | new | Keeps the discovery, onboarding and publication configuration; translates Simpl-Open searches into TMF620 queries and DOME offerings back; publishes, aligns and withdraws offerings; the only caller of DOME | SC3 DOME team | DOME-R01 to R03, R06, R09 to R24, R27 |
| Query Mapper Adapter (Catalogue Service) | existing, modified | Reads from the Bridge whether DOME discovery is enabled and tells the client which search scopes exist; sends DOME-scoped searches to the Bridge; merges the DOME offerings with the data space results; DOME results skip the Policy Filter | catalogue team | DOME-R05 to R08, R10, R27 |
| Governance Authority UI | existing, modified | The screens of the Federation Manager for discovery and onboarding, built with participant-fe-components | GA UI team | DOME-R01, R02, R12 to R14, R16, R17 |
| Catalogue Client Application | existing, modified | Offers the DOME scope when available; shows DOME offerings with their origin | catalogue team | DOME-R05, R07, R27 |
| Schema Manager (Schema Management Service) | existing, modified | Holds the DOME search schema and the DOME publication schema as two new schema types | schema team | DOME-R04, R15 |
| Tier 1 Authorisation, Identity Provider (Keycloak of the GA) | existing, reused | Authenticates users and checks the Federation Manager role before a call reaches the Bridge | platform team | DOME-R23 |
| GA AI services | dependency (SC3 AI extension) | Ask for publication, alignment and withdrawal of AI services marked for publication | AI extension team | DOME-R18 to R20 |
| PostgreSQL of the GA agent | existing, reused | The Bridge's only store: configurations, onboarding state, offering records and their work items | platform team | DOME-R24 |
| OpenBao (secret store) | existing, reused | Holds the DOME credentials. The Federation Manager writes the secret; the Bridge reads it and deletes it on deactivation. If the Bridge may not delete it, the Federation Manager removes it by hand (BP-DOME.10) | platform team | DOME-R14, R24 |
| DOME Product Catalogue | external | TMF620 v4 product catalogue: search without credentials, offering writes with the data space credentials | DOME initiative | DOME-R03, R06, R14, R18 to R20 |

## 3. State models

### 3.1 Discovery configuration (BP-DOME.01, BP-DOME.02)

```mermaid
stateDiagram-v2
  [*] --> Enabled: enable (DOME-R01, DOME-R04)
  Enabled --> Enabled: update with current version (DOME-R02)
  Enabled --> [*]: remove with current version (DOME-R02)
```

One active configuration per data space (Q9, AD-03). Every change raises the version by one.

### 3.2 Onboarding of the data space (BP-DOME.06 to BP-DOME.10)

```mermaid
stateDiagram-v2
  [*] --> Requested: request (DOME-R12)
  Requested --> Approved: DOME approves, recorded (DOME-R13)
  Requested --> Rejected: DOME rejects, recorded (DOME-R13)
  Requested --> ClarificationRequested: DOME asks for clarification, recorded (DOME-R13, Q13)
  Requested --> Withdrawn: Federation Manager withdraws the request (DOME-R12)
  ClarificationRequested --> Withdrawn: Federation Manager withdraws the request (DOME-R12)
  ClarificationRequested --> Approved: DOME approves, recorded (DOME-R13)
  ClarificationRequested --> Rejected: DOME rejects, recorded (DOME-R13)
  Rejected --> Requested: request again
  Withdrawn --> Requested: request again
  Approved --> Connected: publication connection configured (DOME-R14, DOME-R15)
  ClarificationRequested --> ClarificationRequested: DOME asks again, recorded (DOME-R13)
  Connected --> Connected: profile change confirmed by DOME, recorded (DOME-R16)
  Connected --> Connected: credentials replaced (DOME-R14)
  Connected --> Deactivating: deactivate (DOME-R17, Q3)
  Approved --> Deactivating: deactivate (DOME-R17)
  Deactivating --> Deactivated: every live offering withdrawn, credentials removed (DOME-R14)
  Deactivating --> Connected: a withdrawal failed, remaining offerings reported (DOME-R17)
  Deactivated --> Requested: request again
```

The state names are those of A3, confirmed by the step 2 approval (V31). Only Connected allows publication and a profile update; in Deactivating, publish and align are refused. A request in Requested or Clarification requested can be withdrawn. The Bridge prepares the request, each correction, the withdrawal and each profile change; the Federation Manager sends them through the channel DOME gives (Q14, O4). A profile change stays pending until the Federation Manager records that DOME confirmed or refused it. Outside Connected, recordProfileDecision answers 409 invalidState; a pending change stays pending and read only, and is removed when a new onboarding is requested (A19). The DOME environment is chosen with the request, stays with the onboarding and each offering record, and cannot change while Connected.

Deactivation that starts while an offering is Publishing, Aligning or Withdrawing waits until that work ends, then withdraws the offering if it is live (A14). While a profile change is pending, a second one is refused with 409 invalidState until the answer of DOME to the first is recorded (A15).

### 3.3 DOME offering of an AI service (BP-DOME.11, BP-DOME.12)

```mermaid
stateDiagram-v2
  [*] --> Publishing: publish request (DOME-R18)
  Publishing --> Published: DOME accepted
  Publishing --> Failed: DOME rejected, reason recorded, no retry; or technical retries spent (Q11)
  Published --> Aligning: change or new version (DOME-R19)
  Aligning --> Published: DOME accepted
  Aligning --> Failed: DOME rejected or retries spent (Q11)
  Published --> Withdrawing: withdraw (DOME-R20)
  Withdrawing --> Withdrawn: DOME offering retired, or DOME answers 404 to the retire (A20), or no domeOfferingId and none found by the lookup (DOME-R18)
  Withdrawing --> Failed: DOME rejected (not a 404 on the retire, A20) or retries spent, for the withdrawal or the lookup (Q11, A17)
  Failed --> Publishing: publish request again, same or new version (a live offering is patched)
  Failed --> Withdrawing: withdraw (without a domeOfferingId, a lookup runs first)
  Withdrawn --> Publishing: publish request again, same or new version (a new DOME offering)
```

An offering with a domeOfferingId that is not Withdrawn is live in DOME. Withdrawal and deactivation retire every live offering. A create whose answer timed out may still have reached DOME. So when the last create attempt times out, the Bridge looks the offering up by the external reference (A16) before it records Failed, and keeps the id when it is found. A delete or a deactivation of a Failed record without a domeOfferingId looks it up before it records Withdrawn; a found offering is retired (V22). Both lookups are part of the work item and follow the technical error rules of V21. When a lookup still fails, the record stays Failed with the reason and nothing is recorded as Withdrawn. A delete answers 202 with state Withdrawing while its lookup runs (A17). A deactivation then fails and names that offering among the remaining ones (A17, DOME-R17). A publish request on a Withdrawn record creates a new DOME offering; the retired one stays retired, and the record holds the id of the new one only (A13).

| State of the record | POST, same version | POST, other version | PUT | DELETE | GET |
|---|---|---|---|---|---|
| No record | 202 Publishing (409 notOnboarded unless Connected) | not applicable | 404 | 404 | 404 |
| Publishing | 200, the record | 409 invalidState | 409 invalidState | 409 invalidState | 200 |
| Published | 200, the record | 409 invalidState | 202 Aligning | 202 Withdrawing | 200 |
| Aligning | 200, the record | 409 invalidState | 409 invalidState | 409 invalidState | 200 |
| Withdrawing | 200, the record | 409 invalidState | 409 invalidState | 409 invalidState | 200 |
| Failed | 202 Publishing (409 notOnboarded unless Connected) | 202 Publishing, the new version (A12; 409 notOnboarded unless Connected) | 409 invalidState | 202 Withdrawing; without a domeOfferingId a lookup runs first (V22, A17) | 200 |
| Withdrawn | 202 Publishing, a new DOME offering (A13; 409 notOnboarded unless Connected) | 202 Publishing, the new version, a new DOME offering (A12, A13; 409 notOnboarded unless Connected) | 409 invalidState | 409 invalidState | 200 |

When DOME answers 404 to a retire, it no longer knows the offering: the record becomes Withdrawn, also in a deactivation, with no retry. A 404 on a patch is a rejection: the record becomes Failed (A20).

## 4. Sequences

### 4.1 Consumer search with the DOME scope (BP-DOME.03 to BP-DOME.05)

```mermaid
sequenceDiagram
  participant C as Consumer
  participant CCA as Catalogue Client
  participant QMA as Query Mapper Adapter
  participant CAT as Data space catalogues
  participant BR as DOME Bridge
  participant D as DOME
  QMA->>BR: GET /domeBridge/v1/searchScope (service account, kept at most 60 seconds)
  BR-->>QMA: discoveryEnabled
  C->>CCA: search, scopes = data space + DOME
  CCA->>QMA: search(scope list)
  par data space
    QMA->>CAT: search
    CAT-->>QMA: resource descriptions (policy filtered)
  and DOME
    QMA->>BR: POST /domeBridge/v1/searches (service account)
    BR->>D: GET productOffering?filters (TMF620)
    D-->>BR: offerings
    BR-->>QMA: offerings mapped with the DOME search schema, origin DOME
  end
  QMA-->>CCA: data space results + DOME offerings
  CCA-->>C: one result view, DOME origin shown
```

Advanced search criteria are mapped with the DOME search schema: a criterion that is a field of that schema goes to DOME as a TMF620 filter. Only an equality criterion becomes a filter: the Query Mapper Adapter drops a criterion with another operator and names it in unsupportedCriteria (V26). The Bridge drops any other criterion it cannot take, searches with the rest and names it in unsupportedCriteria; the Query Mapper Adapter passes that on to the client (DOME-R27). A 400 is for malformed requests only. When the DOME search schema is not in memory and the Schema Manager cannot provide it, the Bridge answers 502 `schemaNotLoaded` and no call reaches DOME (A22).

The Query Mapper Adapter offers the DOME scope only when the Bridge says discovery is enabled. When the Bridge is down the scope is not offered. The adapter passes domePage and domeSize of the client to searchDome as page and size, and returns them in the DOME block (V24).

### 4.2 Failure exit: DOME slow or down (BP-DOME.04, DOME-R10)

The Bridge call to DOME times out or the circuit is open. The Bridge answers 503 with the problem type `domeUnavailable`; the whole search answers within 12 seconds (5 seconds per call, 1 retry, Q6 and DOME-R25), and the Bridge itself answers within 10.5 seconds (step 3, V8). The Query Mapper Adapter returns the data space results with `dome.status = DEGRADED` and an empty DOME list. The Consumer sees the data space results and a notice that DOME results are not available.

The Query Mapper Adapter waits at most 11 seconds for the Bridge. On a timeout or a fault of the Bridge itself it returns the data space results with `dome.status = ERROR` and an empty DOME list, and the Consumer sees a generic DOME error notice.

### 4.3 Failure exit: DOME returns an error (BP-DOME.04, DOME-R11)

The Bridge logs the DOME status and body in the technical log with a correlation id, and answers 502 with the problem type `domeError` and no DOME detail. The Query Mapper Adapter treats it as degraded, as in 4.2: the Consumer sees the DOME part as degraded. Only a fault of the Bridge itself (a 500, no answer within 11 seconds) gives the DOME part in error with a generic notice (DOME-R11); the search as a whole does not fail.

When discovery was removed and the adapter still offers the DOME scope from the status it keeps, the Bridge answers 409 discoveryNotEnabled. The adapter then returns the data space results with `dome.status = DEGRADED` and an empty DOME list, and drops the status it keeps (V25).

### 4.4 Federation Manager removes the discovery configuration with a stale version (BP-DOME.02)

```mermaid
sequenceDiagram
  participant FM as Federation Manager
  participant T1 as Tier 1 Authorisation
  participant BR as DOME Bridge
  FM->>T1: DELETE /domeBridge/v1/discoveryConfiguration, If-Match "4"
  T1->>BR: forwarded (role checked)
  BR->>BR: role checked again; stored version is 5
  BR-->>FM: 412 Precondition Failed, problem type versionMismatch
  FM->>BR: GET /domeBridge/v1/discoveryConfiguration
  BR-->>FM: 200, ETag "5"
  FM->>BR: DELETE, If-Match "5"
  BR-->>FM: 204 No Content
```

### 4.5 Publication of an AI service (BP-DOME.11)

```mermaid
sequenceDiagram
  participant AIS as GA AI services
  participant BR as DOME Bridge
  participant SM as Schema Manager
  participant D as DOME
  AIS->>BR: POST /domeBridge/v1/offerings (aiServiceId, version, description)
  BR->>BR: onboarding is Connected? else 409
  opt schema not in memory
    BR->>SM: get DOME publication schema (502 schemaNotLoaded if it cannot be read)
  end
  BR->>BR: map description to TMF620 productOffering
  BR->>BR: store record and work item (lease, next attempt time)
  BR-->>AIS: 202 Accepted, state Publishing
  BR->>D: POST productOffering (data space credentials)
  D-->>BR: 201, offering id
  BR->>BR: state Published, DOME id stored
  AIS->>BR: GET /domeBridge/v1/offerings/{aiServiceId}
  BR-->>AIS: 200, state Published, DOME link
```

Alignment (PUT) and withdrawal (DELETE) follow the same shape. A withdrawal sets the DOME offering lifecycle status to retired (TMF620) rather than deleting it (A6). A work item whose lease expired, for example after a restart, is picked up again by any replica. Before a create is retried, the Bridge looks the offering up in DOME by a stable external reference: the data space and aiServiceId, in the TMF620 attribute the DOME initiative names (A16; the attribute name is open, O6). A retired offering does not count as found (A13). The same lookup runs when the last create attempt times out, before Failed is recorded (V22). It is part of the work item and follows the technical error rules of V21; when it still fails, the record is Failed with the reason (A17).

### 4.6 Deactivation of the onboarding (BP-DOME.10)

```mermaid
sequenceDiagram
  participant FM as Federation Manager
  participant BR as DOME Bridge
  participant D as DOME
  participant SEC as OpenBao
  FM->>BR: POST /domeBridge/v1/onboarding/deactivation, If-Match
  BR-->>FM: 202 Accepted, state Deactivating
  BR->>BR: wait until offerings that are Publishing, Aligning or Withdrawing end that work
  loop every Failed offering without a domeOfferingId
    BR->>D: look the offering up (A16, V22; retried as V21, A17)
  end
  loop every live offering
    BR->>D: retire the offering (TMF620)
  end
  alt every lookup and withdrawal succeeded
    BR->>SEC: delete the DOME credential secret (if refused, secretRemovalRequired = true)
    BR->>BR: state Deactivated, secret reference removed
  else a lookup or a withdrawal failed
    BR->>BR: state Connected, remaining offerings recorded
  end
  FM->>BR: GET /domeBridge/v1/onboarding
  BR-->>FM: 200, Deactivated, or Connected with deactivationFailure
```

## 5. Interfaces

| Id | From | To | Operation | Contract | Owner (role) | New or existing |
|---|---|---|---|---|---|---|
| I1 | GA UI (Federation Manager) | Bridge | listDomeEnvironments | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I2 | GA UI | Bridge | getDiscoveryConfiguration, putDiscoveryConfiguration, deleteDiscoveryConfiguration | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I3 | Query Mapper Adapter | Bridge | searchDome, getSearchScopeStatus | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I4 | Catalogue Client Application | Query Mapper Adapter | getSearchScopes; quickSearch and advancedSearch with the scope parameter; DOME block with status, origin, unsupportedCriteria, page and size; domePage and domeSize parameters | openapi/query-mapper-adapter-delta-v1.yaml (compatible additions) | catalogue team | existing, modified |
| I5 | GA UI | Bridge | getOnboarding, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I6 | GA AI services | Bridge | publishOffering, alignOffering, withdrawOffering, getOffering | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I7 | Bridge | Schema Manager | getSchemaByType (DOME_SEARCH, DOME_PUBLICATION), loadSchema. The Bridge reads on start, when a schema is not in memory, and checks the version every 5 minutes | openapi/schema-manager-delta-v1.yaml (compatible addition, S2) | schema team | existing, modified |
| I8 | Bridge | DOME | TMF620 v4 productOffering list, create, patch | TM Forum TMF620 v4 | DOME initiative | external |
| I9 | Bridge | platform | health (liveness, readiness), metrics | Spring Boot Actuator | SC3 DOME team | new |
| I10 | Bridge | DOME | token request with the machine credential | DOME token interface, not yet published to this project (O5) | DOME initiative | external |

## 6. Mechanisms

- **Security.** Bearer tokens from the Identity Provider of the Governance Authority. Configuration operations (I1, I2, I5) need the Federation Manager role, checked by Tier 1 Authorisation and again in the Bridge (DOME-R23). I3 (search and search scope status) needs the Query Mapper Adapter service account (ADR-02 of RI-DOME-01); the discovery configuration itself stays with the Federation Manager. I6 needs the AI services client role (A4): only the GA AI services account orders publish, align or withdraw. The Federation Manager role views the configuration and the onboarding status (DOME-R23). 401 without a valid token, 403 without the role. The Bridge has no ingress outside the agent (DOME-R22). DOME credentials sit in OpenBao (Q4); never logged, never returned. Clients reach the Bridge over HTTPS only (A11, API-25). Rules: OWASP-02, OWASP-03, OWASP-08, OWASP-10, ARCH-30, ARCH-32, SEC-05, SEC-07, CODE-31.
- **Errors.** One problem format, RFC 9457, `application/problem+json`, problem types `urn:problem-type:simpl:domeBridge:<name>`, also for badRequest, unauthorized, forbidden and notFound, and for offeringsStillPublished (in deactivationFailure of the onboarding, V28); every operation can answer 500 internalError. DOME errors never pass through (DOME-R11). Rules: API-44, API-45, API-46.
- **Concurrency.** Optimistic: every configuration carries a version, returned as ETag; update and delete need If-Match; a mismatch is 412 `versionMismatch`; a missing If-Match is 428 (A2). Offerings are exempt ([ADR 0001](../adr/0001-offering-concurrency.md)): a change during Publishing or Aligning answers 409 and the AI services retry.
- **Resilience.** Camel Resilience4j circuit breaker and timeout on every DOME call (Q6 numbers); retries with increasing delay for publication only, for technical errors only, never after a DOME rejection (Q11, 3 retries). A technical error is: no answer within 5 seconds, a connection error, 408, 429 or 5xx. Every other 4xx, 401 and 403 included, is a rejection, except a 404 on a retire, which records Withdrawn (A20). The retry delays are 10, 30 and 90 seconds and the lease of a work item is 2 minutes; both are deployment values, so tests can shorten them (V21). The DOME lookup of a work item follows the same rules (A17). Search is never retried more than once (DOME-R25). For the circuit breaker, one failure is one DOME call attempt that times out, cannot connect or gets a 5xx; a 4xx is not a failure (V23). Rules: ARCH-33, ARCH-34, CODE-46.
- **Audit record.** Every configuration change and every publication action writes one entry to the structured log with the user or service account, the time, the action and the result (DOME-R23). An asynchronous action writes an entry with the result accepted at the request and a second entry with the final result when the work ends (step 3, V3).
- **Idempotency.** One offering record per AI service. A repeated POST for the same AI service id and version returns the record only while it is Publishing, Published, Aligning or Withdrawing; in Failed or Withdrawn it starts a new attempt and answers 202, for the same or a new version. While the record is Publishing, Published, Aligning or Withdrawing, a POST with another version answers 409 invalidState (use PUT when Published). Rules: none.
- **Work items.** Publication, alignment, withdrawal and deactivation are persisted work items in PostgreSQL with a lease (2 minutes, deployment value) and a next attempt time; expired leases are picked up again. Rules: ARCH-33.
- **Schemas.** The Bridge loads a schema into the Schema Manager (loadSchema) when discovery is enabled and when the publication connection is configured. It reads it (getSchemaByType) on start and when it is not in memory, so every replica has it, and checks the version every 5 minutes (V30). A schema lists its fields with name and type; the DOME fields come from the DOME search schema shipped with each Bridge release (Q10, O2; V20). Rules: none.
- **Configuration over customisation.** DOME environments and quick-search attributes come from Helm values of the sub-chart (DOME-R09, AD-09). Rules: CODE-49, OPS-29.
- **Logging and metrics.** Structured logs with a correlation id taken from the incoming request; metrics for DOME latency, errors and circuit state. Rules: CODE-20, CODE-26, CODE-30, CODE-52.

## 7. Architecture decisions

| Id | Decision | Alternatives considered | Level | Rules | Requirements |
|---|---|---|---|---|---|
| AD-01 | The Bridge is a Spring Boot 4 service on Java 25 using Apache Camel 4 as integration framework, built as ports and adapters: a domain core, inbound REST adapters, outbound adapters for DOME (Camel routes, with simpl-http-client for the outgoing calls underneath them), the Schema Manager and PostgreSQL (JDBC, Liquibase migrations). | Plain Spring WebClient without Camel; integration logic inside the Query Mapper Adapter | design | CODE-11, CODE-12, CODE-47, CODE-48; ADR-01 of RI-DOME-01 (Camel) | DOME-R22, R24 |
| AD-02 | TMF620 is translated only in the Bridge's DOME adapter (anti-corruption layer). No TMF620 type crosses the Bridge's northbound API. | Expose TMF620 to the Query Mapper Adapter | design | ARCH-05 | DOME-R06, R07, R22 |
| AD-03 | One discovery configuration per data space, a singleton resource `/domeBridge/v1/discoveryConfiguration` | A collection of configurations per environment | contract | API-28 | DOME-R01, R02, Q9 |
| AD-04 | Search results come back in two lists, data space results and DOME offerings, each with its own total and paging; the DOME block carries a status OK, DEGRADED (DOME failed, or discovery is not enabled any more) or ERROR (the Bridge failed or took more than 11 seconds). | Interleaved, re-ranked list | contract | ARCH-35 | DOME-R07, R10, Q7 |
| AD-05 | DOME search calls: timeout 5 seconds, one retry, circuit open for 30 seconds after 5 failures in a row (Q6, confirmed with step 2, V31; a failure is one call attempt that times out, cannot connect or gets a 5xx, V23), so the Bridge answers within 10.5 seconds and the search within 12 seconds (DOME-R25); on failure the Bridge answers 503 quickly and the Query Mapper Adapter degrades. The adapter waits at most 11 seconds for the Bridge. | Fail the whole search; cache DOME results | nfr | ARCH-06, ARCH-33, ARCH-34, ARCH-35, CODE-46 | DOME-R10, R25 |
| AD-06 | The Bridge maps AI service metadata to a TMF620 productOffering with the DOME publication schema read from the Schema Manager. | Providers describe AI services in the DOME format at the source (RI2 reply) | bp-detailed | none | DOME-R15, R18, Q1 |
| AD-07 | Publication, alignment and withdrawal are asynchronous: 202 with a state record in PostgreSQL, worked by a Camel route with retries for technical errors only (delays 10, 30 and 90 seconds, lease 2 minutes, deployment values); a DOME rejection is recorded with its reason and not retried; a new version is aligned in place; the requester reads the state. Work is a persisted item with a lease and next attempt time, expired leases are picked up again, and DOME is looked up by a stable external reference (the data space and aiServiceId, in the TMF620 attribute the DOME initiative names) before a create is retried, and before Failed or Withdrawn is recorded for a create whose answer timed out (V22). That lookup is part of the work item and follows the technical error rules; when it still fails, the record stays Failed with the reason and nothing is recorded as Withdrawn (A17). Deactivation works the same way, and waits for offerings still in work before it withdraws them. | Synchronous call to DOME inside the request | design | ARCH-28, ARCH-33 | DOME-R18 to R20, Q11 |
| AD-08 | DOME credentials are referenced, not stored: the Bridge holds a secret name; the secret lives in OpenBao, written by the Federation Manager. On deactivation the Bridge deletes the secret and removes the reference; if it may not delete, the onboarding holds secretRemovalRequired true and the Federation Manager removes the secret by hand (BP-DOME.10). The reference can be replaced. | Encrypted column in PostgreSQL | nfr | OPS-11, OWASP-03, CODE-31 | DOME-R14, Q4 |
| AD-09 | Declared DOME environments (name, base URL, token endpoint when DOME has published one) and quick-search attributes are deployment values of the Bridge sub-chart; the API lists environments but cannot add them. The onboarding keeps the environment chosen at request, and each offering record keeps it too. | Environments created through the API | l1 | CODE-49, OPS-28, OPS-29 | DOME-R01, R09 |
| AD-10 | Errors use RFC 9457 problem details with problem types `urn:problem-type:simpl:domeBridge:*`. | Per-endpoint error bodies | contract | API-44, API-45, API-46 | all |
| AD-11 | The API is versioned in the path, `/domeBridge/v1` (apiName, then major version), with lowerCamelCase path segments, and is specified in OpenAPI 3 before it is built. | Header versioning | contract | API-03, API-06, API-24, API-26, API-27, API-32 | none (STD-04 and the rules) |
| AD-12 | Schema migrations of the Bridge tables use the tool fixed in RI-DOME-01 (A8), with the Bridge's own schema in the GA PostgreSQL. | Shared tables with other components | design | ARCH-26 | DOME-R24 |

## 8. Known limits

- The Bridge does not filter DOME offerings by Simpl-Open policies (DOME-R08, accepted in step 1).
- The version header of I2 is If-Match with an ETag (A2, accepted). The check against the existing sprint 6 contract is still to do; if it differs, the difference is a finding for step 21 of the factory (A1), not a silent change.
- The API follows the Belgif REST guide (rules API-06, API-24, API-46), which is authoritative (A10). Where SC-3's sprint 6 API contract, the reference of A1, departs from these rules, the departure is recorded as a bug (a finding for step 21 of the factory); it is not copied.
- `aiServiceId` stays the path key of an offering, although rule API-52 asks for `id` or `code`: the offering has no identity apart from its AI service.
- While DOME has published no token interface, the publication connection is made without a check of the credentials (O5); a refusal shows at the first publication.
- No caching of DOME search results: every DOME-scoped search goes to DOME (DOME-R08).
- The onboarding decision cannot be read from DOME by API in this draft; the Federation Manager records it (A5). DOME's answer to a profile change is recorded by the Federation Manager too. The Bridge only prepares the onboarding request, each correction, the withdrawal and each profile change; the Federation Manager sends them through the channel DOME gives until DOME names an interface (Q14, O4).

## 9. Coverage

| Id | Covered by |
|---|---|
| DOME-R01 | AD-03, AD-09, I1, I2, 3.1 |
| DOME-R02 | I2, 3.1, 4.4, 6 (concurrency) |
| DOME-R03 | I8, 4.1 |
| DOME-R04 | I7, 3.1 |
| DOME-R05 | I3, I4 |
| DOME-R06 | AD-02, I3, I8, 4.1 |
| DOME-R07 | AD-04, I3, I4, 4.1 |
| DOME-R08 | 4.1, 8 |
| DOME-R09 | AD-09 |
| DOME-R10 | AD-04, AD-05, 4.2 |
| DOME-R11 | 4.3, AD-10 |
| DOME-R12 | I5, 3.2, 8 |
| DOME-R13 | I5, 3.2, 8 |
| DOME-R14 | I5, I10, AD-08, 4.6 |
| DOME-R15 | I7, AD-06 |
| DOME-R16 | I5, 3.2 |
| DOME-R17 | I5, 3.2, 4.6 |
| DOME-R18 | I6, AD-06, AD-07, 3.3, 4.5 |
| DOME-R19 | I6, AD-07, 3.3 |
| DOME-R20 | I6, AD-07, 3.3 |
| DOME-R21 | scope boundary; DOME-15 |
| DOME-R22 | AD-01, AD-02, 1, 6 (security) |
| DOME-R23 | 6 (security), 4.4 |
| DOME-R24 | AD-01, AD-12, I9 |
| DOME-R25 | AD-05, 4.2 |
| DOME-R26 | I9; coverage exception for stories (lifecycle.yaml) |
| DOME-R27 | AD-02, AD-04, I3, I4, 4.1 (unsupportedCriteria) |
| BP-DOME.01 to .02 | 3.1, 4.4 |
| BP-DOME.03 to .05 | 4.1, 4.2, 4.3 |
| BP-DOME.06 to .10 | 3.2 |
| BP-DOME.11 to .12 | 3.3, 4.5 |
