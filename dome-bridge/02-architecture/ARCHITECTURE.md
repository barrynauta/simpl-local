# DOME Marketplace Bridge: architecture (step 2)

Status: draft for approval. Approver: architect. Drafted from the step 1 draft against the Simpl-Open baseline in [STANDARDS.md](../STANDARDS.md): the technology stack of the integration domain, the API guidelines, and the SAIL engine rules. Rule ids are the numbered rules of factory step 11 for the Simpl-Open factory project (277 rules; A9). The engine families DDD, MACH, MSV, REUSE and NFR have no numbered rule in that set, so a decision that rests only on them says none. Open points are in [QUESTIONS.md](QUESTIONS.md).

Traces to: DOME-R01 to DOME-R27, BP-DOME.01 to BP-DOME.12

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
  subgraph GA[Governance Authority agent]
    GAUI
    T1
    QMA
    BR
    SM
    DB
    AIS
    CAT
  end
```

The Bridge sits inside the Governance Authority agent and is its only door to DOME (DOME-R22). It is the per-data-space realisation of the Simpl-Open Resource Discovery capability, not a component next to Simpl-Open: it carries the Simpl-Open name, follows the Simpl-Open stack and lives in the Simpl-Open repository under integration / resource-discovery (D131).

## 2. Components

| Component | New or existing | What it does in this process | Owner (role) | Requirements |
|---|---|---|---|---|
| DOME Marketplace Bridge | new | Keeps the discovery, onboarding and publication configuration; translates Simpl-Open searches into TMF620 queries and DOME offerings back; publishes, aligns and withdraws offerings; the only caller of DOME | SC3 DOME team | DOME-R01 to R03, R06, R09 to R24, R27 |
| Query Mapper Adapter (Catalogue Service) | existing, modified | Tells the client which search scopes exist; sends DOME-scoped searches to the Bridge; merges the DOME offerings with the data space results; DOME results skip the Policy Filter | catalogue team | DOME-R05 to R08, R10, R27 |
| Catalogue Client Application | existing, modified | Offers the DOME scope when available; shows DOME offerings with their origin | catalogue team | DOME-R05, R07, R27 |
| Schema Manager (Schema Management Service) | existing, modified | Holds the DOME search schema and the DOME publication schema as two new schema types | schema team | DOME-R04, R15 |
| Tier 1 Authorisation, Identity Provider (Keycloak of the GA) | existing, reused | Authenticates users and checks the Federation Manager role before a call reaches the Bridge | platform team | DOME-R23 |
| GA AI services | dependency (SC3 AI extension) | Ask for publication, alignment and withdrawal of AI services marked for publication | AI extension team | DOME-R18 to R20 |
| PostgreSQL of the GA agent | existing, reused | The Bridge's only store: configurations, onboarding state, offering records | platform team | DOME-R24 |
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
  Connected --> Connected: profile updated after DOME confirms (DOME-R16)
  Connected --> Connected: credentials replaced (DOME-R14)
  Connected --> Deactivated: deactivate, credentials removed (DOME-R14, DOME-R17, Q3)
  Approved --> Deactivated: deactivate (DOME-R17)
  Deactivated --> Requested: request again
```

State names are proposed (A3). Only Connected allows publication and a profile update. A request in Requested or Clarification requested can be withdrawn. The Bridge prepares the request and each correction; the Federation Manager sends them through the channel DOME gives (Q14, O4).

### 3.3 DOME offering of an AI service (BP-DOME.11, BP-DOME.12)

```mermaid
stateDiagram-v2
  [*] --> Publishing: publish request (DOME-R18)
  Publishing --> Published: DOME accepted
  Publishing --> Failed: DOME rejected, reason recorded, no retry; or technical retries spent (Q11)
  Published --> Aligning: change or new version (DOME-R19)
  Aligning --> Published: DOME accepted
  Aligning --> Failed: retries spent (Q11)
  Published --> Withdrawn: withdraw (DOME-R20)
  Failed --> Publishing: publish request again
  Failed --> Withdrawn: publication flag removed, no call to DOME (DOME-R18)
  Withdrawn --> Publishing: publish request again
```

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

### 4.2 Failure exit: DOME slow or down (BP-DOME.04, DOME-R10)

The Bridge call to DOME times out or the circuit is open. The Bridge answers 503 with the problem type `domeUnavailable`; the whole search answers within 12 seconds (5 seconds per call, 1 retry, Q6 and DOME-R25). The Query Mapper Adapter returns the data space results with `dome.status = DEGRADED` and an empty DOME list. The Consumer sees the data space results and a notice that DOME results are not available.

### 4.3 Failure exit: DOME returns an error (BP-DOME.04, DOME-R11)

The Bridge logs the DOME status and body in the technical log with a correlation id, and answers 502 with the problem type `domeError` and no DOME detail. The Query Mapper Adapter treats it as degraded, as in 4.2: the Consumer sees the DOME part as degraded, and a generic error only for a fault of the Bridge itself (DOME-R11).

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
  BR->>SM: get DOME publication schema (current version)
  BR->>BR: map description to TMF620 productOffering
  BR-->>AIS: 202 Accepted, state Publishing
  BR->>D: POST productOffering (data space credentials)
  D-->>BR: 201, offering id
  BR->>BR: state Published, DOME id stored
  AIS->>BR: GET /domeBridge/v1/offerings/{aiServiceId}
  BR-->>AIS: 200, state Published, DOME link
```

Alignment (PUT) and withdrawal (DELETE) follow the same shape. A withdrawal sets the DOME offering lifecycle status to retired (TMF620) rather than deleting it (A6).

## 5. Interfaces

| Id | From | To | Operation | Contract | Owner (role) | New or existing |
|---|---|---|---|---|---|---|
| I1 | GA UI (Federation Manager) | Bridge | listDomeEnvironments | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I2 | GA UI | Bridge | getDiscoveryConfiguration, putDiscoveryConfiguration, deleteDiscoveryConfiguration | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I3 | Query Mapper Adapter | Bridge | searchDome | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I4 | Catalogue Client Application | Query Mapper Adapter | getSearchScopes; search with scope parameter; results with origin attribute | Query Mapper Adapter contract (catalogue team) | catalogue team | existing, modified |
| I5 | GA UI | Bridge | getOnboarding, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, deactivateOnboarding | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I6 | GA AI services | Bridge | publishOffering, alignOffering, withdrawOffering, getOffering | openapi/dome-bridge-v1.yaml | SC3 DOME team | new |
| I7 | Bridge | Schema Manager | get schema by type (DOME_SEARCH, DOME_PUBLICATION); load schema | Schema Manager contract (schema team) | schema team | existing, modified |
| I8 | Bridge | DOME | TMF620 v4 productOffering list, create, patch | TM Forum TMF620 v4 | DOME initiative | external |
| I9 | Bridge | platform | health (liveness, readiness), metrics | Spring Boot Actuator | SC3 DOME team | new |

## 6. Mechanisms

- **Security.** Bearer tokens from the Identity Provider of the Governance Authority. Configuration operations (I1, I2, I5) need the Federation Manager role, checked by Tier 1 Authorisation and again in the Bridge (DOME-R23). I3 needs the Query Mapper Adapter service account (ADR-02 of RI-DOME-01). I6 needs the AI services client role (A4): only the GA AI services account orders publish, align or withdraw. The Federation Manager role views the configuration and the onboarding status (DOME-R23). 401 without a valid token, 403 without the role. The Bridge has no ingress outside the agent (DOME-R22). DOME credentials sit in the secret store (Q4); never logged, never returned. Rules: OWASP-02, OWASP-03, OWASP-08, OWASP-10, ARCH-30, ARCH-32, SEC-05, SEC-07, CODE-31.
- **Errors.** One problem format, RFC 9457, `application/problem+json`, problem types `urn:problem-type:simpl:domeBridge:<name>`. DOME errors never pass through (DOME-R11). Rules: API-44, API-45, API-46.
- **Concurrency.** Optimistic: every configuration carries a version, returned as ETag; update and delete need If-Match; a mismatch is 412 `versionMismatch`; a missing If-Match is 428 (A2).
- **Resilience.** Camel Resilience4j circuit breaker and timeout on every DOME call (Q6 numbers); retries with increasing delay for publication only, for technical errors only, never after a DOME rejection (Q11). Search is never retried more than once (DOME-R25). Rules: ARCH-33, ARCH-34, CODE-46.
- **Audit record.** Every configuration change and every publication action writes one entry to the structured log with the user or service account, the time, the action and the result (DOME-R23).
- **Idempotency.** Publication is keyed by AI service id and version: a repeated POST for the same pair returns the existing record. Rules: none.
- **Configuration over customisation.** DOME environments and quick-search attributes come from Helm values of the sub-chart (DOME-R09, AD-09). Rules: CODE-49, OPS-29.
- **Logging and metrics.** Structured logs with a correlation id taken from the incoming request; metrics for DOME latency, errors and circuit state. Rules: CODE-20, CODE-26, CODE-30, CODE-52.

## 7. Architecture decisions

| Id | Decision | Alternatives considered | Level | Rules | Requirements |
|---|---|---|---|---|---|
| AD-01 | The Bridge is a Spring Boot 4 service on Java 25 using Apache Camel 4 as integration framework, built as ports and adapters: a domain core, inbound REST adapters, outbound adapters for DOME (Camel routes), the Schema Manager and PostgreSQL (JDBC, Liquibase migrations). | Plain Spring WebClient without Camel; integration logic inside the Query Mapper Adapter | design | CODE-11, CODE-12, CODE-47, CODE-48; ADR-01 of RI-DOME-01 (Camel) | DOME-R22, R24 |
| AD-02 | TMF620 is translated only in the Bridge's DOME adapter (anti-corruption layer). No TMF620 type crosses the Bridge's northbound API. | Expose TMF620 to the Query Mapper Adapter | design | ARCH-05 | DOME-R06, R07, R22 |
| AD-03 | One discovery configuration per data space, a singleton resource `/domeBridge/v1/discoveryConfiguration` | A collection of configurations per environment | contract | API-28 | DOME-R01, R02, Q9 |
| AD-04 | Search results come back in two lists, data space results and DOME offerings, each with its own total and paging; the DOME block carries a status OK or DEGRADED. | Interleaved, re-ranked list | contract | ARCH-35 | DOME-R07, R10, Q7 |
| AD-05 | DOME search calls: timeout 5 seconds, one retry, circuit open for 30 seconds after 5 failures in a row (Q6, provisional), so the search answers within 12 seconds (DOME-R25); on failure the Bridge answers 503 quickly and the Query Mapper Adapter degrades. | Fail the whole search; cache DOME results | nfr | ARCH-06, ARCH-33, ARCH-34, ARCH-35, CODE-46 | DOME-R10, R25 |
| AD-06 | The Bridge maps AI service metadata to a TMF620 productOffering with the DOME publication schema read from the Schema Manager. | Providers describe AI services in the DOME format at the source (RI2 reply) | bp-detailed | none | DOME-R15, R18, Q1 |
| AD-07 | Publication, alignment and withdrawal are asynchronous: 202 with a state record in PostgreSQL, worked by a Camel route with retries for technical errors only; a DOME rejection is recorded with its reason and not retried; a new version is aligned in place; the requester reads the state. | Synchronous call to DOME inside the request | design | ARCH-28, ARCH-33 | DOME-R18 to R20, Q11 |
| AD-08 | DOME credentials are referenced, not stored: the Bridge holds a secret name; the secret lives in the agent's secret store. The reference is removed on deactivation and can be replaced. | Encrypted column in PostgreSQL | nfr | OPS-11, OWASP-03, CODE-31 | DOME-R14, Q4 |
| AD-09 | Declared DOME environments (name, base URL) and quick-search attributes are deployment values of the Bridge sub-chart; the API lists environments but cannot add them. | Environments created through the API | l1 | CODE-49, OPS-28, OPS-29 | DOME-R01, R09 |
| AD-10 | Errors use RFC 9457 problem details with problem types `urn:problem-type:simpl:domeBridge:*`. | Per-endpoint error bodies | contract | API-44, API-45, API-46 | all |
| AD-11 | The API is versioned in the path, `/domeBridge/v1` (apiName, then major version), with lowerCamelCase path segments, and is specified in OpenAPI 3 before it is built. | Header versioning | contract | API-03, API-06, API-24, API-26, API-27, API-32 | DOME-R24 |
| AD-12 | Schema migrations of the Bridge tables use the tool fixed in RI-DOME-01 (A8), with the Bridge's own schema in the GA PostgreSQL. | Shared tables with other components | design | ARCH-26 | DOME-R24 |

## 8. Known limits

- The Bridge does not filter DOME offerings by Simpl-Open policies (DOME-R08, accepted in step 1).
- The version header of I2 is If-Match with an ETag (A2, accepted). The check against the existing sprint 6 contract is still to do; if it differs, the difference is a finding for step 21 of the factory (A1), not a silent change.
- The API follows the Belgif REST guide (rules API-06, API-24, API-46), which is authoritative (A10). Where SC-3's sprint 6 API contract, the reference of A1, departs from these rules, the departure is recorded as a bug (a finding for step 21 of the factory); it is not copied.
- No caching of DOME search results: every DOME-scoped search goes to DOME (DOME-R08).
- The onboarding decision cannot be read from DOME by API in this draft; the Federation Manager records it (A5). The Bridge only prepares the onboarding request and each correction; the Federation Manager sends them through the channel DOME gives until DOME names an interface (Q14, O4).

## 9. Coverage

| Id | Covered by |
|---|---|
| DOME-R01 | AD-03, AD-09, I1, I2, 3.1 |
| DOME-R02 | I2, 3.1, 4.4, 6 (concurrency) |
| DOME-R03 | I8, 4.1 |
| DOME-R04 | I7, 3.1 |
| DOME-R05 | I4 |
| DOME-R06 | AD-02, I3, I8, 4.1 |
| DOME-R07 | AD-04, I3, I4, 4.1 |
| DOME-R08 | 4.1, 8 |
| DOME-R09 | AD-09 |
| DOME-R10 | AD-04, AD-05, 4.2 |
| DOME-R11 | 4.3, AD-10 |
| DOME-R12 | I5, 3.2, 8 |
| DOME-R13 | I5, 3.2, 8 |
| DOME-R14 | I5, AD-08 |
| DOME-R15 | I7, AD-06 |
| DOME-R16 | I5, 3.2 |
| DOME-R17 | I5, 3.2 |
| DOME-R18 | I6, AD-06, AD-07, 3.3, 4.5 |
| DOME-R19 | I6, AD-07, 3.3 |
| DOME-R20 | I6, AD-07, 3.3 |
| DOME-R21 | scope boundary; DOME-15 |
| DOME-R22 | AD-01, AD-02, 1, 6 (security) |
| DOME-R23 | 6 (security), 4.4 |
| DOME-R24 | AD-01, AD-11, AD-12, I9 |
| DOME-R25 | AD-05, 4.2 |
| DOME-R26 | I9; coverage exception for stories (lifecycle.yaml) |
| DOME-R27 | AD-02, AD-04, I3, I4, 4.1 |
| BP-DOME.01 to .02 | 3.1, 4.4 |
| BP-DOME.03 to .05 | 4.1, 4.2, 4.3 |
| BP-DOME.06 to .10 | 3.2 |
| BP-DOME.11 to .12 | 3.3, 4.5 |
