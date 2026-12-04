# Off-boarding a participant: architecture (step 2)

Status: **approved** by the architect, 4 Dec 2026 (all questions answered in QUESTIONS.md); corrected after the step 3 review (S1 to S12, see the journal) and after the step 4 review (C3 to C26 of `04-acceptance-criteria/QUESTIONS.md`, accepted 4 Dec 2026; C1 and C2 stay open) and after the step 5 review (U2 to U17 of `05-ux-ui/QUESTIONS.md`, accepted 4 Dec 2026; U1 stays open). Written from the approved requirements OB-R01 to OB-R15 (`01-requirements/REQUIREMENTS.md`, 4 Dec 2026). Nothing here is decided until the architect approves it; every open point is in [QUESTIONS.md](QUESTIONS.md) (A1 to A24) with a proposed answer.

The business process itself (actors, steps, handovers, failure exits) is described in the step 1 business process views (01-requirements/). This document places that process in the Simpl-Open landscape: components, states, calls and decisions.

Inputs used: the approved requirements; the guideline rules (`guidelines/rules.md`, ids cited as API-, ARCH-, SEC-, ...) and the reuse catalogue; the public architecture mirror (participant management, SA03, BP03A, BP05B, BP07, the Identity Provider, Catalogue, Contract Manager and Notification Service APIs); the decided Onboarding OpenAPI and its decisions D4, D5 and D26 for API style; the local notes on the catalogue, contract and connector components.

Dynamic views (ArchiMate), linking the business process steps of step 1 to these components: [dynamic-views/README.md](dynamic-views/README.md).

## 1. Context

| Who or what | Role in off-boarding | Where it runs |
|---|---|---|
| GA operator | Starts the off-boarding of one participant from the participant list and confirms it (OB-R01). Holds the role that may revoke credentials (OB-R11). | Browser, Tier 1 login on the governance authority agent |
| Participant | Is off-boarded. Takes no part in the flow, except that its agent answers the contract check (OB-R02) and it receives an e-mail afterwards (OB-R12). | Its own agent(s) |
| Governance authority agent | Hosts participant management, the Identity Provider, the Catalogue and the Notification Service. | GA node |
| Participant agent(s) | Host the participant's Contract Manager and EDC connector, which hold its contracts and negotiations. | Participant node(s) |

```mermaid
flowchart LR
    OP["GA operator<br/>(role IATTR_M)"]
    subgraph GA["Governance authority agent"]
        UI["Participant list UI<br/>(Identity Provider frontend)"]
        OB["Offboarding service<br/>NEW"]
        IDP["Identity Provider<br/>CHANGED"]
        CA["EJBCA<br/>(existing)"]
        CAT["Catalogue<br/>CHANGED"]
        NS["Notification Service<br/>(existing)"]
        K{{"Kafka"}}
    end
    subgraph PA["Participant agent (one per participant role)"]
        CM["Contract Manager<br/>CHANGED"]
        EDC["EDC connector<br/>(existing)"]
    end
    MAIL["Participant contact<br/>e-mail address"]

    OP --> UI --> OB
    OB -->|"status, credentials, revoke"| IDP --> CA
    OB -->|"active resource descriptions"| CAT
    OB -->|"Tier 2 mTLS: active contracts"| CM --> EDC
    OB -->|"EmailNotification"| K --> NS --> MAIL
```

## 2. Components and what each one does

| Component | New, changed or reused | What it does in this process | Requirements |
|---|---|---|---|
| Offboarding service (`offboarding-be`) | **New**, on the GA agent. Realises the "Offboarding" business service of the participant management capability, which has no solution today. | Exposes the off-boarding operation to the GA operator; checks the caller's role; runs the checks; sets the participant to Offboarding; asks the Identity Provider to revoke every credential; sets Offboarded; records every attempt; queues the e-mail. Holds no participant data of its own beyond the attempt records. | OB-R01 to OB-R05, OB-R07, OB-R08, OB-R11, OB-R13, OB-R14 |
| Participant list UI (Identity Provider frontend) | **Changed**. The list at `/identity-provider/participants` already offers revoke and suspend per participant. | Adds an "Off-board" action with a confirmation dialog, shows the participant status column and the result of an attempt (which check failed). Screens are step 5. | OB-R01, OB-R04, OB-R15 |
| Identity Provider (`identity-provider`) | **Changed**, existing GA component that owns the participant record and its Tier 2 credentials. | Keeps a new participant status (Active, Offboarding, Offboarded) and the participant's agents with their Tier 2 FQDN, recorded from the CSR when a credential is issued (AD-19). Revokes credentials through its existing operation (EJBCA behind it, as in SA03.01). Refuses to issue, renew or automatically renew credentials, and to accept a CSR, for a participant that is not Active. Shows the status in the participant list. | OB-R05, OB-R06, OB-R07, OB-R15 |
| Catalogue (`simpl-catalogue`, fc-service) | **Changed**, existing GA component. | Answers the active resource description check from its existing self-description metadata (issuer and status filters). Refuses to publish or approve a resource description whose issuer is not Active. | OB-R03, OB-R09, OB-R10 |
| Contract Manager (`contract`) | **Changed**, existing participant-side component (runs in PROVIDER and CONSUMER mode). | Answers the active contract check over Tier 2: counts its agreements not in a final state and asks its own EDC connector, through its existing management interface, for negotiations still in progress. | OB-R02, OB-R08, OB-R09 |
| EDC connector (Simpl fork) | **Reused**, unchanged. | Holds the state of contract negotiations; read by the Contract Manager only (reuse catalogue: call it through the adapter, not directly). | OB-R09 |
| EJBCA | **Reused**, unchanged. | Revokes the X.509 certificates; other agents see the revocation through the OCSP check (SEC-17, SEC-18). | OB-R05, OB-R06 |
| Notification Service | **Reused**, unchanged. | Consumes the `EmailNotification` message on the `notifications` Kafka topic and sends the e-mail. | OB-R12 |
| Tier 1 gateway, Keycloak | **Reused**. | Authenticates the GA operator and carries the role in the token (SEC-07, SEC-12). | OB-R11 |
| Tier 2 gateway and simpl-http-client | **Reused**. | Carry the GA to participant call with mTLS and the ephemeral proof; the participant side checks that the caller is the governance authority (ABAC, SEC-06, SEC-20). | OB-R02 |

Nothing in the Audit capability exists yet (the mirror marks it "not yet implemented"), so the attempt record lives in the Offboarding service (AD-12).

## 3. Participant state model

The status is a new attribute of the participant in the Identity Provider (AD-02). Participants that exist today start as **Active**.

```mermaid
stateDiagram-v2
    [*] --> Active: onboarding approved (BP03A)
    Active --> Active: off-boarding attempt stopped<br/>(a check failed or was not possible)
    Active --> Offboarding: all checks passed
    Offboarding --> Offboarding: revocation interrupted<br/>(repeat the off-boarding)
    Offboarding --> Offboarded: every credential revoked
    Offboarded --> [*]
```

| From | To | Trigger | Guard | Effect |
|---|---|---|---|---|
| Active | Active | Off-boarding attempt | A check failed or could not be performed | Nothing changes; the attempt is recorded as Stopped with the failed checks (OB-R04, OB-R08, OB-R13) |
| Active | Offboarding | Off-boarding attempt | Every applicable check passed (OB-R02, OB-R03, OB-R14) | From now on no credential is issued, renewed or automatically renewed and no CSR is accepted (OB-R07) |
| Offboarding | Offboarding | Revocation or disabling of the Tier 1 accounts interrupted, or a repeated attempt that does not finish | none | Revoked credentials stay revoked and disabled accounts stay disabled; the attempt is recorded as Interrupted; the operator repeats (OB-R07, S1, U12) |
| Offboarding | Offboarded | Last credential revoked | No credential of the participant is Valid or Suspended | Final. The participant stays in the list (OB-R15); the e-mail is queued (OB-R12) |
| Offboarded | any | any | never allowed | Off-boarding again is refused (OB-R15); no reactivation, no new credentials (OB-R06) |

Offboarding is never shown as a final state: the UI offers "repeat off-boarding" for a participant in Offboarding (OB-R07).

When setting Offboarding itself fails, nothing has changed: the answer is `503 dependencyUnavailable`, no attempt is recorded and the participant stays Active (C8). Once the participant is Offboarding, every error ends the attempt as Interrupted and is recorded; the participant stays Offboarding until a repeat finishes the job (C9).

Credential states are those the Identity Provider already has (Valid, Expired, Revoked, Suspended). Off-boarding revokes Valid and Suspended credentials; Expired and Revoked ones need no action (AD-05).

The existing credential actions of the participant list follow the status (AD-06, U8): for a participant in Offboarding, Revoke stays available and Suspend, Re-activate and Renew are disabled in the UI; for an Offboarded participant all four are disabled.

## 4. Sequences

All calls are synchronous; the operator waits for the answer (AD-10). Each sequence ends with the attempt record written (OB-R13); it is shown once in the successful path and implied in the others.

### 4.1 Successful path

```mermaid
sequenceDiagram
    autonumber
    actor OP as GA operator
    participant UI as Participant list UI
    participant OB as Offboarding service
    participant IDP as Identity Provider
    participant CAT as Catalogue
    participant CM as Contract Manager (participant agent)
    participant EDC as EDC connector (participant agent)
    participant K as Kafka / Notification Service
    participant UR as Users and Roles

    OP->>UI: choose participant, "Off-board"
    UI->>OP: confirmation dialog
    OP->>UI: confirm
    UI->>OB: POST /participants/{participantId}/offboardings (operator token)
    OB->>OB: check role IATTR_M, take per-participant lock
    OB->>IDP: GET participant (status Active, roles, agents with Tier 2 FQDN)
    par each agent whose latest credential is Valid or Suspended (C4), all in parallel (C6)
        OB->>CM: GET /activeContractSummary (Tier 2 mTLS)
        CM->>EDC: list negotiations not FINALIZED or TERMINATED
        EDC-->>CM: none
        CM-->>OB: 0 agreements, 0 negotiations
    and participant is a provider
        OB->>CAT: GET /participants/{participantId}/activeResourceDescriptionSummary
        CAT-->>OB: 0 active
    end
    OB->>IDP: PUT /participants/{participantId}/status OFFBOARDING
    IDP-->>OB: Offboarding (no new credentials from now)
    OB->>IDP: list credentials Valid or Suspended
    loop each credential
        OB->>IDP: PATCH /credentials/{credentialId} REVOKED
        IDP->>IDP: revoke in EJBCA
    end
    OB->>UR: searchUsers by organisation, then updateUserById enabled false (operator token, C11)
    OB->>OB: check that the attempt record and outbox entry can be written (C9)
    OB->>IDP: PUT /participants/{participantId}/status OFFBOARDED
    IDP-->>OB: Offboarded
    OB->>OB: write attempt record (Completed) and outbox message in one transaction
    OB-->>UI: 201 attempt, result COMPLETED
    UI-->>OP: participant shown as Offboarded
    OB->>K: EmailNotification to the registered contact address (from the outbox)
```

The agents and the Catalogue are called in parallel (C6). A participant without a registered contact address is still offboarded: no message is written and the attempt shows notification NO_ADDRESS (C12). If the attempt store cannot be written before OFFBOARDED is set, the answer is `503` and the participant stays Offboarding, so a repeat finishes the job (C9).

### 4.2 Failure exit: caller not allowed (OB-R11)

```mermaid
sequenceDiagram
    actor OP as Other user
    participant OB as Offboarding service
    OP->>OB: POST /participants/{participantId}/offboardings
    OB->>OB: token valid, role IATTR_M missing
    OB-->>OP: 403 accessDenied
    Note over OB: refused call written to the log only, no attempt record (A19)
```

Nothing is checked and nothing changes. A missing or invalid token gives 401 before the role check (D5 order).

### 4.3 Failure exit: participant unknown, already Offboarded, or busy (OB-R15)

```mermaid
sequenceDiagram
    actor OP as GA operator
    participant OB as Offboarding service
    participant IDP as Identity Provider
    OP->>OB: POST /participants/{participantId}/offboardings
    OB->>IDP: GET participant
    alt participant does not exist
        IDP-->>OB: 404
        OB-->>OP: 404 resourceNotFound
    else status Offboarded
        IDP-->>OB: status OFFBOARDED
        OB-->>OP: 409 invalidState "The participant is already offboarded"
    else another attempt for this participant is running
        OB-->>OP: 409 resourceInUse
    end
```

### 4.4 Failure exit: active contracts found (OB-R02, OB-R04, OB-R09)

```mermaid
sequenceDiagram
    actor OP as GA operator
    participant OB as Offboarding service
    participant CM as Contract Manager (participant agent)
    participant CAT as Catalogue
    OP->>OB: POST /participants/{participantId}/offboardings
    OB->>CM: GET /activeContractSummary
    CM-->>OB: 2 agreements, 1 negotiation in progress
    opt participant is a provider
        OB->>CAT: GET activeResourceDescriptionSummary
        CAT-->>OB: result recorded as well
    end
    OB->>OB: write attempt record (Stopped, failed check ACTIVE_CONTRACTS)
    OB-->>OP: 201 attempt, result STOPPED, checks listed
    Note over OB: status stays Active, no credential touched
```

All applicable checks run, also after the first failure, so the operator sees every check that failed in one go (AD-03).

### 4.5 Failure exit: contract check not possible (OB-R08)

```mermaid
sequenceDiagram
    actor OP as GA operator
    participant OB as Offboarding service
    participant CM as Contract Manager (participant agent)
    OP->>OB: POST /participants/{participantId}/offboardings
    OB->>CM: GET /activeContractSummary
    alt anything but 200 with a valid body (C5), or circuit open
        CM--xOB: timeout / 4xx / 5xx / TLS failure / body not matching the schema
    end
    OB->>OB: retry timeouts, connection failures, 502, 503, 504 (C7), then outcome NOT_POSSIBLE
    OB->>OB: write attempt record (Stopped, ACTIVE_CONTRACTS not possible)
    OB-->>OP: 201 attempt, result STOPPED
```

Fail closed: a check that cannot be performed counts as failed. The same applies to an agent of the participant that cannot be reached when it has more than one agent (A2). When one agent reports active contracts and another cannot be asked, the outcome is NOT_POSSIBLE without activeCount, because the count would be incomplete (C3). A check still without an answer when the overall time limit is reached is NOT_POSSIBLE (C6).

### 4.6 Failure exit: active resource descriptions found or check not possible (OB-R03, OB-R08, OB-R09)

```mermaid
sequenceDiagram
    actor OP as GA operator
    participant OB as Offboarding service
    participant CAT as Catalogue
    OP->>OB: POST /participants/{participantId}/offboardings
    Note over OB: contract check done as in 4.1
    OB->>CAT: GET /participants/{participantId}/activeResourceDescriptionSummary
    alt published resource descriptions not withdrawn
        CAT-->>OB: 3 active
        OB->>OB: failed check ACTIVE_RESOURCE_DESCRIPTIONS
    else catalogue unavailable, or any answer but 200 with a valid body (C5)
        CAT--xOB: 503 / timeout / other error
        OB->>OB: check NOT_POSSIBLE
    end
    OB->>OB: write attempt record (Stopped)
    OB-->>OP: 201 attempt, result STOPPED
```

For a consumer-only participant this check is Not applicable and is not called (OB-R14).

### 4.7 Failure exit: revocation interrupted, then repeated (OB-R05, OB-R07)

```mermaid
sequenceDiagram
    actor OP as GA operator
    participant OB as Offboarding service
    participant IDP as Identity Provider
    OP->>OB: POST .../offboardings
    Note over OB: checks passed
    OB->>IDP: status OFFBOARDING
    OB->>IDP: revoke credential 1
    OB->>IDP: revoke credential 2
    IDP--xOB: 503 (EJBCA down)
    OB->>OB: write attempt record (Interrupted)
    OB-->>OP: 201 attempt, result INTERRUPTED, participant status OFFBOARDING
    Note over OP: later, the operator repeats
    OP->>OB: POST .../offboardings
    OB->>IDP: GET participant (status OFFBOARDING)
    Note over OB: checks are not run again (AD-04)
    OB->>IDP: list credentials Valid or Suspended (credential 2 only)
    OB->>IDP: revoke credential 2
    OB->>IDP: status OFFBOARDED
    OB-->>OP: 201 attempt, result COMPLETED
```

Every step is idempotent: setting a status that is already set, or revoking a credential that is already revoked, is accepted and changes nothing. After the Offboarding mark every error, an unexpected one included, ends the attempt as Interrupted and is recorded (C9).

### 4.8 After off-boarding: a draft is published, a credential is requested (OB-R06, OB-R10)

```mermaid
sequenceDiagram
    participant PA as Offboarded participant agent
    participant GW as GA Tier 2 gateway
    participant CAT as Catalogue
    participant IDP as Identity Provider
    PA->>GW: publish resource description (mTLS with revoked certificate)
    GW->>GW: OCSP check: revoked
    GW-->>PA: refused
    Note over CAT: a description already submitted and waiting for approval
    CAT->>IDP: issuer status?
    IDP-->>CAT: OFFBOARDED
    CAT-->>CAT: publication or approval refused (409 invalidState; 503 if the status cannot be read, 409 if the issuer maps to no participant, C22)
    PA->>IDP: CSR or renewal (any channel)
    IDP-->>PA: 409 invalidState
```

## 5. Interfaces

| # | Caller | Called | Operation | Kind | Owner | OpenAPI |
|---|---|---|---|---|---|---|
| I1 | Participant list UI (operator token) | Offboarding service | `POST /v1/participants/{participantId}/offboardings` | New, Tier 1 | Offboarding service | [openapi/offboarding-v1.yaml](openapi/offboarding-v1.yaml) |
| I2 | Participant list UI | Offboarding service | `GET /v1/participants/{participantId}/offboardings/{offboardingId}` | New, Tier 1 | Offboarding service | same |
| I3 | Offboarding service | Identity Provider | `GET /tier1/v2/participants/{participantId}` (adds `status`, `agents` with their Tier 2 FQDN (AD-19) and `participantRoles`, provider and/or consumer, from the participant type set at onboarding (S2)); the list `GET /tier1/v2/participants` (listParticipants) returns `status` per item and gains the filter `statuses` (C15) | Changed, existing | Identity Provider | [openapi/identityprovider-tier1-v2-offboarding-changes.yaml](openapi/identityprovider-tier1-v2-offboarding-changes.yaml) |
| I4 | Offboarding service | Identity Provider | `PUT /tier1/v2/participants/{participantId}/status` | New, service to service | Identity Provider | same |
| I5 | Offboarding service | Identity Provider | `GET /tier1/v2/participants/{participantId}/credentials?status=...` | Existing, unchanged | Identity Provider | published `identityprovider-tier1-v2.yaml` |
| I6 | Offboarding service | Identity Provider | `PATCH /tier1/v2/credentials/{credentialId}` with `REVOKED` | Existing, unchanged (SA03.01) | Identity Provider | published `identityprovider-tier1-v2.yaml` |
| I7 | Participant, GA operator | Identity Provider | `POST .../credentials`, `PUT .../csr`, renewals, automatic renewal | Existing, gains `409 invalidState` when not Active; the CSR needs exactly one valid dNSName, else `400` (C16) | Identity Provider | changes file (I3) |
| I8 | Offboarding service | Catalogue | `GET /v1/participants/{participantId}/activeResourceDescriptionSummary` | New, service to service | Catalogue | [openapi/catalogue-active-resource-descriptions-v1.yaml](openapi/catalogue-active-resource-descriptions-v1.yaml) |
| I9 | Catalogue | Identity Provider | read issuer status at publication and approval (I3); the Catalogue finds the Identity Provider id of an issuer through the issuer's credential subject, the reverse of the A3 mapping (S8); the status cannot be read: `503`, the issuer maps to no participant: `409` (C22) | Existing call path, new use | Catalogue | none new |
| I10 | Offboarding service (GA credential) | Contract Manager on each participant agent whose latest credential is Valid or Suspended (C4) | `GET /v1/activeContractSummary`; ABAC on participant type GOVERNANCE_AUTHORITY (C23) | New, Tier 2 mTLS | Contract Manager | [openapi/contractmanager-active-contracts-v1.yaml](openapi/contractmanager-active-contracts-v1.yaml) |
| I11 | Contract Manager | EDC connector (same agent) | management interface: query contract negotiations by state | Existing, unchanged | EDC connector | upstream management API |
| I13 | Offboarding service | Users and Roles | `GET /users?organization=...` (searchUsers), then `PUT /users/{userId}` with `enabled: false` (updateUserById) for each account of the participant, with the operator's token; exact, case-sensitive match on the organisation (C11) | Existing, unchanged | Users and Roles | published `usersroles-tier1-v2.yaml` |
| I12 | Offboarding service | Notification Service | Kafka topic `notifications`, message `EmailNotification` with the recipient (`applicantEmail`), and a subject and plain-text body that the Offboarding service renders from the step 5 e-mail texts; the message carries the attempt id (C13, U6) | Existing, unchanged | Notification Service | published `asyncapi-v1.yaml` of the Notification Service |

Every new or changed HTTP interface follows the style of the decided Onboarding OpenAPI: errors as RFC 9457 `application/problem+json` with exactly `type`, `title`, `status`, `detail`, `instance` (D4); the D5 order of checks (401, 403, 413, 415, 406, 400, 404, 409, 400 preconditionNotMet, 5xx); URN problem types `urn:problem-type:simpl:<api>:<type>`; lowerCamelCase paths and properties; major version in the path, `info.version` with major and minor (API-24, API-27, API-31, API-32).

## 6. Mechanisms

- **Role and tokens.** The operator's Keycloak token is validated by the Tier 1 gateway and again by the Offboarding service (defence in depth, D26 style, ARCH-31). Only role `IATTR_M` may off-board (A7). Service-to-service calls inside the GA agent (I4, I8) use client credentials with scopes (`participant:offboard`, `resourceDescription:read`), as the programme's assumptions and decisions prescribe for internal calls. The revocation calls (I5, I6) reuse the existing operations and carry the operator's token (A12); so do the calls to Users and Roles (I13, C11), so the operator is recorded as the one who revoked and disabled.
- **One attempt at a time.** The Offboarding service holds a lock per participant while an attempt runs; a second attempt gets `409 resourceInUse` (AD-16). The lock is kept in the shared store, so it holds across instances, and expires after 120 seconds (twice the overall time limit), so a crashed instance cannot block the participant for good (C19).
- **Agents asked.** The contract check asks every distinct tier2Fqdn of the participant whose latest credential is Valid or Suspended; an agent with only Revoked or Expired credentials cannot act over Tier 2 and is not asked (C4).
- **Time limits, retries, circuit breaker.** Each check has a time limit and a bounded retry for transient errors (ARCH-33); calls to participant agents go through a circuit breaker (ARCH-34, CODE-46). Any answer other than 200 with a body that matches the schema makes the check Not possible (OB-R08, C5): for example a timeout, an open circuit, a TLS failure, a 4xx or 5xx answer, or a malformed body. Transient, and retried: a timeout, a connection failure and the answers 502, 503 and 504; not retried: 500, 4xx, a TLS failure and an open circuit (C7). All agents and the Catalogue are called in parallel; a check without an answer when the overall limit is reached is Not possible and the attempt ends Stopped (C6). Values are A22. The Tier 1 gateway's time limit for `offboardParticipant` is set above the service's 60 seconds, so the gateway never cuts off an answer the service still gives; the UI waits at most 75 seconds, then reads the participant's status again (U4).
- **Attempt record.** One record per attempt that runs the checks, written once and never changed: who (user id from the token), when (requested, finished), which participant, result (Completed, Stopped or Interrupted), the outcome of each check, how many credentials were revoked (`revokedCredentials`) and how many Tier 1 accounts were disabled (`disabledAccounts`, C10). Refused calls (400, 401, 403, 404, 406, 409) create no attempt: they are written to the log only, with a correlation id (A19, S5, C25). So do error answers before any change: a failure to set the Offboarding mark counts as before any change and gives `503` (C8), an unexpected error before it gives `500`. After the Offboarding mark every error ends the attempt as Interrupted and is recorded. OFFBOARDED is set only after the record and the outbox entry can be written; when the store is down the answer is `503` and the participant stays Offboarding, so the repeat finishes the job (C9). The record and the outbox message are written in one transaction. The delivery state of the e-mail is kept in the outbox entry, not in the record; reading an attempt shows it next to the record (S4). A structured log line with a correlation id goes to central logging (CODE-30, SEC-11, OWASP-10). No personal data beyond the operator's user id (CODE-32).
- **E-mail.** After the status is Offboarded, the Offboarding service writes an `EmailNotification` to its outbox; a relay publishes it on `notifications` (transactional outbox). A failed e-mail does not undo the off-boarding; it is retried and its state is visible on the attempt (A13, A14). A participant without `applicantEmail` is still offboarded: no message is written and the attempt shows notification `NO_ADDRESS` (C12). The relay publishes at least once: after a crash between publishing and marking the entry the participant may get the e-mail twice, which is accepted; the message carries the attempt id so a duplicate can be traced (C13). The Offboarding service renders the subject and the plain-text body itself, in English (U11), from the step 5 e-mail texts (`offb.email.*` in `05-ux-ui/texts.json`), and sends them in the `EmailNotification`; the Notification Service only delivers. The placeholders come from: the participant record (organisation, participant id, I3); the attempt (id, and `finishedAt` as the date, written out in English, for example "4 December 2026", in the time zone of the governance authority agent, U16); the organisation of the participant with `isAuthority` true in the Identity Provider (governance authority name, I3); and two new configuration values of the Offboarding service, the data space name and the governance authority's contact address (U6).
- **No new credentials.** The Identity Provider checks the participant status before it creates a credential, accepts a CSR, renews (manual or automatic) or reactivates a suspended credential. Anything but Active gives `409 invalidState` (OB-R06, OB-R07).
- **Drafts (OB-R10).** Two layers: a revoked certificate fails the OCSP check at the GA Tier 2 gateway, so the offboarded agent cannot submit; and the Catalogue refuses to publish or approve a description whose issuer is not Active, which covers descriptions already submitted and waiting for approval (A16). Fail closed: when the Identity Provider cannot be read the Catalogue refuses with `503 dependencyUnavailable`, and when the issuer maps to no participant with `409 invalidState` (C22).

## 7. Conceptual model (for the CDM, API-01, DATA-01)

```mermaid
classDiagram
    class Participant {
        organisation
        status: Active | Offboarding | Offboarded
        participantRole: Provider | Consumer | Both
        contactEmail
    }
    class Credential {
        status: Valid | Suspended | Revoked | Expired
        issuedOn
        expiresOn
    }
    class OffboardingAttempt {
        requestedBy
        requestedOn
        finishedOn
        result: Completed | Stopped | Interrupted
        revokedCredentials
        disabledAccounts
    }
    class CheckOutcome {
        check: ActiveContracts | ActiveResourceDescriptions
        outcome: Passed | Failed | NotPossible | NotApplicable
    }
    Participant "1" -- "0..*" Credential : holds
    Participant "1" -- "0..*" OffboardingAttempt : is subject of
    OffboardingAttempt "1" -- "0..2" CheckOutcome : records
```

The full CDM is delivered with the OpenAPI (API-01); this diagram is its starting point (A20). A repeated attempt on a participant in Offboarding records no check outcome (AD-04), hence 0..2 (C24); disabledAccounts was added after C10.

## 8. Architecture decisions

Each decision is a proposal for the architect. Level names follow the specification levels of the spec factory.

| Id | Decision | Level | Guideline ids | Requirements | Open question |
|---|---|---|---|---|---|
| AD-01 | A new **Offboarding service** on the GA agent orchestrates the flow and owns the attempt records. It realises the existing "Offboarding" business service of the capability map. Alternative rejected: putting the flow inside the Identity Provider (would mix credential management with contract and catalogue checks). | design | ARCH-02, ARCH-04, ARCH-24, ARCH-25, ARCH-26 | OB-R01 to OB-R05 | |
| AD-02 | The participant **status** (Active, Offboarding, Offboarded) is a new attribute of the participant in the **Identity Provider**, the owner of the participant record and the participant list. Only the Offboarding service may change it (scope `participant:offboard`). | l1 | DATA-07, ARCH-30, SEC-05 | OB-R05 to OB-R07, OB-R15 | A7 |
| AD-03 | **Order**: role, participant exists and is Active, all applicable checks (all run, results collected), then Offboarding, revoke each credential, then Offboarded. A failed or impossible check stops before any change. A failure to set Offboarding counts as before any change: `503`, no attempt (C8). After the Offboarding mark every error ends the attempt as Interrupted and is recorded, and Offboarded is set only after the attempt record and outbox entry can be written (C9). | l1 | ARCH-18 | OB-R02 to OB-R05, OB-R07, OB-R08 | A9, C8, C9 |
| AD-04 | **Repeat**: an attempt on a participant in Offboarding skips the checks (they passed and are recorded) and continues the revocation; every step is idempotent. | l1 | ARCH-33 | OB-R07 | A10 |
| AD-05 | **Reuse the Identity Provider's revocation** (existing credential status change to Revoked, EJBCA behind it, SA03.01). Valid and Suspended credentials are revoked; Revoked and Expired ones are left. The participant's Tier 1 accounts on the GA agent (for example the onboarding applicant account) are disabled through Users and Roles (A8, approved 4 Dec 2026), with its existing search and update operations (I13). The accounts are found by the participant's organisation, with an exact, case-sensitive match, and searched and disabled with the operator's token, as for the revocation (C11); a failure to disable them makes the attempt Interrupted, like a failed revocation, and the off-boarding is repeated (S1). The attempt records how many accounts were disabled (disabledAccounts, C10). Signing credentials stay out. Nothing new is built for revocation. | design | ARCH-04, reuse: certificate-authority | OB-R05, OB-R06 | A8, A12, A15, C10, C11 |
| AD-06 | The Identity Provider **refuses new credentials** (create, CSR, manual and automatic renewal, reactivation) for a participant not Active, with `409 invalidState`. Revoking stays allowed in every status; suspending is not refused by the API (a suspended credential is revoked by the off-boarding all the same). The participant list follows this (U8): for a participant in Offboarding, Revoke stays available (it helps the off-boarding) and Suspend, Re-activate and Renew are disabled with a reason; for an Offboarded participant, every credential is revoked, so Revoke, Suspend, Re-activate and Renew are all disabled with a reason. | contract | API-12, OWASP-02 | OB-R06, OB-R07 | U8 |
| AD-07 | **Contract check**: a new read-only Tier 2 operation on the **Contract Manager** of each participant agent. The GA calls it with its own credential over mTLS; the participant side allows only the governance authority (ABAC). The ABAC rule allows a caller whose Tier 2 credential and ephemeral proof carry the participant type GOVERNANCE_AUTHORITY, the type the governance authority's own credential carries (the Identity Provider's authority participant type), and refuses every other caller (C23). It counts agreements not Terminated and asks its own EDC connector for negotiations not Finalized or Terminated. The connector's negotiation state names stay open (C1), and so does the handling of expired contracts (C2). | design | SEC-06, SEC-10, SEC-15, SEC-20, ARCH-13, ARCH-30, reuse: dataspace-connector | OB-R02, OB-R09, OB-R14 | A2, A3, A5, C1, C2, C23 |
| AD-19 | **Agent addresses** (A2, approved 4 Dec 2026): the **Identity Provider** records every agent of a participant with its Tier 2 FQDN, taken from the subjectAltName (dNSName) of the certificate signing request when a credential is issued; the CSR must carry exactly one dNSName that is a valid host name, else `400 invalidInput` (C16). One agent entry per tier2Fqdn, pointing to the latest credential: a renewal or a new credential for the same FQDN updates the entry instead of adding one (C4). Existing credentials are backfilled from the issued certificates: the migration reads Valid and Suspended credentials only; a certificate without a dNSName gives no agent and is listed in a migration report, so the participant can be asked to install a new credential before it is off-boarded (C17). The Offboarding service reads the agents with the participant (I3) and runs the contract check on every agent whose latest credential is Valid or Suspended (C4); a participant with a credential but no recorded agent makes the check Not possible. A participant that never held a credential has no agents (A18). | design | SEC-06, SEC-15, SEC-20, ARCH-13 | OB-R02, OB-R08, OB-R14 | A2, A18, C4, C16, C17 |
| AD-08 | **Resource description check**: a new read-only operation on the GA **Catalogue**, implemented on its existing self-description query (filters `issuers` and `statuses`). A participant whose id cannot be translated to an issuer id gets active 0; descriptions submitted and waiting for approval are not counted, because they are not published (Q4), and AD-14 stops them from being approved afterwards (C21). | contract | ARCH-04, ARCH-05, reuse: catalogue | OB-R03, OB-R09 | A3, A6, C21 |
| AD-09 | **Fail closed**: timeout, error, open circuit or unreachable agent makes a check Not possible, which stops the off-boarding. Exception (A18, an assumption approved 4 Dec 2026): a participant that never held a credential has no agent to ask; its contract check is Not applicable instead of Not possible. "Never held a credential" means: no recorded agent (AD-19) and no credential in any status (Valid, Suspended, Revoked or Expired) in the Identity Provider (S10). Any answer other than 200 with a valid body makes a check Not possible (C5). Over several agents, one that reports active contracts and one that cannot be asked give NOT_POSSIBLE without activeCount, never a partial count (C3). All agents and the Catalogue are called in parallel; a check without an answer when the overall limit of 60 seconds is reached is Not possible and the attempt ends Stopped (C6). Retried: timeout, connection failure, 502, 503, 504; not retried: 500, 4xx, TLS failure, open circuit (C7). | l1 | ARCH-33, ARCH-34, ARCH-35, CODE-46 | OB-R08 | A22, C3, C5, C6, C7 |
| AD-10 | The off-boarding operation is **synchronous** and creates an attempt resource: `201` with `result` Completed, Stopped or Interrupted and the outcome of each check. A stopped attempt is a recorded business outcome, not an error, and D4 allows no extra members in a problem body, so the failed checks travel in the attempt. Errors before any check (401, 403, 404, 409) use problem details. The Tier 1 gateway's time limit for this operation is above 60 seconds (the service's overall limit, A22); the UI waits at most 75 seconds before it shows that no answer came and reads the status again (U4). | contract | API-11, API-12, API-44, API-45, API-46, API-47, ARCH-28 | OB-R04, OB-R13 | A11, A22, U4 |
| AD-11 | **Who may off-board**: role `IATTR_M`, the role that may revoke credentials in the Identity Provider today. Token checks as in D26; roles from `realm_access.roles`. | design | SEC-05, SEC-07, SEC-12, OWASP-02, OWASP-08, ARCH-32 | OB-R11 | A7 |
| AD-12 | **Attempt record** kept by the Offboarding service, append only, plus a structured log line. The Audit capability does not exist yet; when it does, the record can be forwarded. | design | OWASP-10, CODE-30, CODE-32, SEC-11 | OB-R13 | A19 |
| AD-13 | **E-mail** through the existing Notification Service (Kafka `notifications`, `EmailNotification`), sent after Offboarded through a transactional outbox. The Offboarding service ships an AsyncAPI file for what it publishes. No `applicantEmail`: the off-boarding completes, no message is written and notification is NO_ADDRESS (C12). Delivery is at least once; the message carries the attempt id, so a duplicate after a relay crash can be traced (C13). The Offboarding service renders subject and plain-text body in English from the step 5 texts and sends them in the `EmailNotification`; it has two new configuration values, the data space name and the governance authority's contact address, and reads the governance authority's name from the participant with `isAuthority` true (U6, U11). The date is written out in English in the time zone of the governance authority agent (U16). | design | API-62, API-65, reuse: messaging, ARCH-27 | OB-R12 | A13, A14, A23, C12, C13, U6, U11, U16 |
| AD-14 | **Drafts**: blocked by the revoked certificate at the Tier 2 gateway and, as a second layer, by the Catalogue refusing publication or approval for an issuer not Active. Fail closed: `503 dependencyUnavailable` when the issuer's status cannot be read, `409 invalidState` when the issuer maps to no participant (C22). | design | ARCH-31, SEC-17, SEC-18 | OB-R10 | A16, C22 |
| AD-15 | **API style** of the four OpenAPI files follows the decided Onboarding OpenAPI (D4 error format, D5 order of checks, D26 token rules), with problem types `urn:problem-type:simpl:offboarding:`, `...:identityProvider:`, `...:catalogue:`, `...:contractManager:`. Written in OpenAPI 3.0.3, as guideline API-04 and the Onboarding OpenAPI (approver, A1). | contract | API-04, API-21, API-24, API-31, API-34, API-40 to API-43, API-45 to API-47 | all | A1 |
| AD-16 | **One attempt at a time** per participant; a second concurrent attempt gets `409 resourceInUse`. The lock is kept in the shared store, so it holds across instances, with an expiry of 120 seconds (twice the overall time limit), which releases a lock left by a crashed instance (C19). | l1 | ARCH-18 | OB-R07 | C19 |
| AD-17 | **The governance authority itself** (`isAuthority`) cannot be off-boarded: `409 invalidState`. | l1 | | OB-R01 | A17 |
| AD-18 | **Data minimisation**: the contract check returns counts only, no contract content, parties or ids. | contract | ARCH-17, ARCH-20 | OB-R02, OB-R04 | A21 |

## 9. Known limits

- The window between the checks and the Offboarding mark (Q5 of step 1) stays: a contract or publication can still appear in it. The mark stops new credentials only.
- Other agents may accept a revoked certificate until their cached ephemeral proof expires (SEC-18, SEC-19); "cannot act" is therefore immediate at the GA and delayed elsewhere by at most the proof lifetime (A15).
- Tier 1 accounts are found by organisation name with an exact, case-sensitive match (I13, C11): an account registered under another spelling or another case of the organisation is not found. A link from the participant to its Tier 1 accounts would be exact; it does not exist today.
- Agent addresses (AD-19) are only as complete as the credentials issued through the Identity Provider: an agent run with a credential obtained another way is not known and not asked. Only agents whose latest credential is Valid or Suspended are asked (C4), which narrows OB-R02 slightly: an agent whose credentials are all Revoked or Expired cannot act over Tier 2 and is not asked. A participant whose certificate has no dNSName gets no agent from the migration; it is listed in the migration report and stops on Not possible until it installs a new credential (C17).
- A contract check that is Not possible has several causes the operator cannot tell apart in the answer: an agent that does not answer, or a credential without a recorded agent (AD-19, C17). The minimum scope gives the operator one help text naming both (step 5, U10). An optional `reason` on CheckOutcome (for example AGENT_UNREACHABLE, NO_AGENT_RECORDED) is a later change, not part of this version.
- The e-mail can arrive twice after a crash of the outbox relay between publishing and marking the entry; the attempt id in the message lets a duplicate be traced (C13).
- The contract check asks the participant's own agent. The GA calls it actively and over a trusted channel, which meets OB-R02 ("does not rely on the participant's own statement") as far as the architecture can; a tampered agent could still answer falsely (A2).

- **Assumption (A18, approved 4 Dec 2026):** a participant that never held a credential cannot have made a contract, so its contract check is Not applicable. This bends OB-R08 for that one case; if a contract can exist without a Tier 2 credential, the assumption fails and such participants can never be off-boarded.

## 10. Coverage

| Requirement | Covered by |
|---|---|
| OB-R01 | §2 Offboarding service and participant list UI; §4.1 steps 1 to 4; I1; AD-01, AD-17 |
| OB-R02 | §2 Contract Manager; §4.1, §4.4; I10, I11; AD-07, AD-18; §9 |
| OB-R03 | §2 Catalogue; §4.1, §4.6; I8; AD-08 |
| OB-R04 | §3 Active to Active; §4.4 to §4.6; AD-03, AD-10 |
| OB-R05 | §3 transitions; §4.1; I4 to I6; AD-03, AD-05 |
| OB-R06 | §3 Offboarded is final; §4.8; I7; AD-05, AD-06 |
| OB-R07 | §3 Offboarding; §4.7; I4, I7; AD-02, AD-04, AD-06, AD-16 |
| OB-R08 | §4.5, §4.6; §6 time limits; AD-09 |
| OB-R09 | §2 Contract Manager and Catalogue; I8, I10, I11; AD-07, AD-08 |
| OB-R10 | §4.8; §6 drafts; I9; AD-14 |
| OB-R11 | §4.2; §6 role and tokens; AD-11 |
| OB-R12 | §4.1 last step; §6 e-mail; I12; AD-13 |
| OB-R13 | §6 attempt record; §7; I1, I2; AD-10, AD-12 |
| OB-R14 | §4.1 loop and opt; §4.6 note; AD-07, AD-08 |
| OB-R15 | §3; §4.3; I3; AD-02 |
