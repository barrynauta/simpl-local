# Off-boarding a participant: architecture (step 2)

Status: **approved** by the architect, 4 Dec 2026 (all questions answered in QUESTIONS.md); corrected after the step 3 review (S1 to S12, see the journal) and after the step 4 review (C3 to C26 of `04-acceptance-criteria/QUESTIONS.md`, accepted 4 Dec 2026; C1 and C2 stay open) and after the step 5 review (U2 to U17 of `05-ux-ui/QUESTIONS.md`, accepted 4 Dec 2026; U1 stays open) and after the validation (the 11 decisions of `validation/DECISIONS.md`, 4 Dec 2026; the design choices they leave open are F1 to F6 in QUESTIONS.md, proposed and awaiting the approver; the points that need other owners are O1 to O3). Written from the approved requirements OB-R01 to OB-R15 (`01-requirements/REQUIREMENTS.md`, 4 Dec 2026). Nothing here is decided until the architect approves it; every open point is in [QUESTIONS.md](QUESTIONS.md) (A1 to A24, F1 to F6, O1 to O3) with a proposed answer.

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
        UR["Users and Roles<br/>CHANGED"]
        ONB["Onboarding<br/>CHANGED"]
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
    OB -->|"Tier 1 user ids"| ONB
    OB -->|"disable accounts (user:disable)"| UR
```

## 2. Components and what each one does

| Component | New, changed or reused | What it does in this process | Requirements |
|---|---|---|---|
| Offboarding service (`offboarding-be`) | **New**, on the GA agent. Realises the "Offboarding" business service of the participant management capability, which has no solution today. | Exposes the off-boarding operation to the GA operator; checks the caller's role; runs the checks; sets the participant to Offboarding; suspends every Valid credential right after the mark (AD-23); asks the Identity Provider to revoke every credential; disables the Tier 1 accounts that Onboarding recorded for the participant (AD-21); sets Offboarded; records every attempt; queues the e-mail. Also keeps the forced off-boarding requests and runs a forced off-boarding once a second operator confirms it (AD-20). Holds no participant data of its own beyond the attempt records and the forced requests. | OB-R01 to OB-R05, OB-R07, OB-R08, OB-R11, OB-R13, OB-R14, OB-R16 |
| Participant list UI (Identity Provider frontend) | **Changed**. The list at `/identity-provider/participants` already offers revoke and suspend per participant. | Adds an "Off-board" action with a confirmation dialog, shows the participant status column and the result of an attempt (which check failed). After the validation also the forced off-boarding: the request with a reason, and the review and confirmation by a second operator (AD-20). Screens are step 5. | OB-R01, OB-R04, OB-R15, OB-R16 |
| Identity Provider (`identity-provider`) | **Changed**, existing GA component that owns the participant record and its Tier 2 credentials. | Keeps a new participant status (Active, Offboarding, Offboarded) and the participant's agents with their Tier 2 FQDN, recorded from the CSR when a credential is issued (AD-19). Revokes credentials through its existing operation (EJBCA behind it, as in SA03.01). Refuses to issue, renew or automatically renew credentials, and to accept a CSR, for a participant that is not Active. Shows the status in the participant list. Gives the participant's roles (provider, consumer) from its identity attributes in the Security Attributes Provider, through a mapping table (AD-22). | OB-R05, OB-R06, OB-R07, OB-R14, OB-R15 |
| Catalogue (`simpl-catalogue`, fc-service) | **Changed**, existing GA component. | Answers the active resource description check from its existing self-description metadata (issuer and status filters). Fails closed: a participant id that cannot be translated to an issuer id gives `409`, never 0 (AD-08). Refuses to publish or approve a resource description whose issuer is not Active. | OB-R03, OB-R08, OB-R09, OB-R10 |
| Contract Manager (`contract`) | **Changed**, existing participant-side component (runs in PROVIDER and CONSUMER mode). | Answers the active contract check over Tier 2: counts its agreements not in a final state and asks its own EDC connector, through its existing management interface, for negotiations still in progress. | OB-R02, OB-R08, OB-R09 |
| EDC connector (Simpl fork) | **Reused**, unchanged. | Holds the state of contract negotiations; read by the Contract Manager only (reuse catalogue: call it through the adapter, not directly). | OB-R09 |
| EJBCA | **Reused**, unchanged. | Revokes the X.509 certificates; other agents see the revocation through the OCSP check (SEC-17, SEC-18). | OB-R05, OB-R06 |
| Notification Service | **Reused**, unchanged. | Consumes the `EmailNotification` message on the `notifications` Kafka topic and sends the e-mail. | OB-R12 |
| Onboarding (`onboarding`) | **Changed**, existing GA component. | Records the Tier 1 user ids it creates for a participant (the applicant account), linked to the participant id, and lets the Offboarding service read them with a service token (I14). A one-time backfill fills the ids of participants onboarded before this change, by the `email` filter of searchUsers with the participant's `applicantEmail`; never by organisation name (AD-21, F5). | OB-R05, OB-R06 |
| Users and Roles (`users-roles`) | **Changed**, existing GA component. | Accepts a narrow service scope `user:disable` on updateUserById (only to set `enabled` false) and on the user lookup, so the Offboarding service disables accounts with its own token; the operator's user id is passed for the record (AD-21, I13). Operators keep IATTR_M only. | OB-R05, OB-R11 |
| Security Attributes Provider | **Changed** (to confirm with the IAA owners, O2). | Holds the identity attributes that give the participant roles (AD-22). Gets a built-in identity attribute for the governance authority that cannot be assigned to anyone else, used by the Contract Manager's ABAC rule (AD-07). | OB-R02, OB-R14 |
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
    Active --> Offboarding: forced off-boarding confirmed<br/>by a second operator (AD-20)
    Offboarding --> Offboarding: revocation interrupted<br/>(repeat the off-boarding)
    Offboarding --> Offboarded: every credential revoked
    Offboarded --> [*]
```

| From | To | Trigger | Guard | Effect |
|---|---|---|---|---|
| Active | Active | Off-boarding attempt | A check failed or could not be performed | Nothing changes; the attempt is recorded as Stopped with the failed checks (OB-R04, OB-R08, OB-R13) |
| Active | Offboarding | Off-boarding attempt | Every applicable check passed (OB-R02, OB-R03, OB-R14) | From now on no credential is issued, renewed or automatically renewed and no CSR is accepted (OB-R07); right after the mark every Valid credential is suspended (AD-23) |
| Active | Offboarding | Confirmation of a forced off-boarding request by a second operator (AD-20, OB-R16) | The request is pending, the confirming operator is not the requester, and the checks run again find nothing active (no FAILED check); NOT_POSSIBLE does not stop it | As for the row above; the attempt ends FORCED instead of COMPLETED |
| Offboarding | Offboarding | Suspension, revocation or disabling of the Tier 1 accounts interrupted, or a repeated attempt that does not finish | none | Suspended credentials stay suspended, revoked credentials stay revoked and disabled accounts stay disabled; the attempt is recorded as Interrupted with exact counts; the operator repeats (OB-R07, S1, U12, AD-23, decision 8) |
| Offboarding | Offboarded | Last credential revoked | No credential of the participant is Valid or Suspended | Final. The participant stays in the list (OB-R15); the e-mail is queued (OB-R12) |
| Offboarded | any | any | never allowed | Off-boarding again is refused (OB-R15); no reactivation, no new credentials (OB-R06) |

Offboarding is never shown as a final state: the UI offers "repeat off-boarding" for a participant in Offboarding (OB-R07).

When setting Offboarding itself fails, nothing has changed: the answer is `503 dependencyUnavailable`, no attempt is recorded and the participant stays Active (C8). Once the participant is Offboarding, every error ends the attempt as Interrupted and is recorded; the participant stays Offboarding until a repeat finishes the job (C9).

Credential states are those the Identity Provider already has (Valid, Expired, Revoked, Suspended). Off-boarding first suspends the Valid credentials, then revokes every Valid and Suspended credential; Expired and Revoked ones need no action (AD-05, AD-23). Because the suspension comes right after the mark, a participant left in Offboarding by an interrupted attempt cannot use a credential while it waits for the repeat.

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
    participant ONB as Onboarding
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
    loop each Valid credential, right after the mark (AD-23)
        OB->>IDP: PATCH /credentials/{credentialId} SUSPENDED
    end
    loop every Valid or Suspended credential, each one tried (decision 8)
        OB->>IDP: PATCH /credentials/{credentialId} REVOKED
        IDP->>IDP: revoke in EJBCA
    end
    alt any revocation failed
        OB->>OB: skip the accounts and OFFBOARDED; record INTERRUPTED with revokedCredentials and failedRevocations
    else every revocation succeeded
        OB->>ONB: GET /participants/{participantId}/tier1Users (service token, I14)
        ONB-->>OB: recorded Tier 1 user ids
        loop each recorded user id, each one tried
            OB->>UR: updateUserById enabled false (service token, scope user:disable, operator id for the record, I13)
        end
    end
    OB->>OB: check that the attempt record and outbox entry can be written (C9)
    OB->>IDP: PUT /participants/{participantId}/status OFFBOARDED
    IDP-->>OB: Offboarded
    OB->>OB: write attempt record (Completed) and outbox message in one transaction
    OB-->>UI: 201 attempt, result COMPLETED
    UI-->>OP: participant shown as Offboarded
    OB->>K: EmailNotification to the registered contact address (from the outbox)
```

The agents and the Catalogue are called in parallel (C6). After the mark every Valid credential is suspended in one step, before the first revocation, so an interrupted attempt leaves no usable credential behind (AD-23). Every credential is tried even after a failure; when any revocation failed, the account step and OFFBOARDED are skipped and the attempt ends INTERRUPTED with exact counts (revokedCredentials, failedRevocations). The account step tries every recorded user id in the same way; when any account could not be disabled, OFFBOARDED is skipped and the attempt ends INTERRUPTED (disabledAccounts, disabledUserIds, failedAccounts) (decision 8, AD-21). A participant without a registered contact address is still offboarded: no message is written and the attempt shows notification NO_ADDRESS (C12). If the attempt store cannot be written before OFFBOARDED is set, the answer is `503` and the participant stays Offboarding, so a repeat finishes the job (C9).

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

Fail closed: a check that cannot be performed counts as failed. The same applies to an agent of the participant that cannot be reached when it has more than one agent (A2), and to a recorded agent that is not asked because its latest credential is Revoked or Expired: when any recorded agent is not asked, or no agent is left to ask while the participant holds a credential in any status, the contract check is NOT_POSSIBLE (AD-09, decision 3). A dormant participant, one whose credentials predate the migration of AD-19, and the partial case (one agent Valid, another Expired) therefore all stop here; the way out is the recorded forced off-boarding with four eyes (§4.9, AD-20). When one agent reports active contracts and another cannot be asked, the outcome is NOT_POSSIBLE without activeCount, because the count would be incomplete (C3). A check still without an answer when the overall time limit is reached is NOT_POSSIBLE (C6).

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
    else catalogue unavailable, no issuer id for the participant, or any answer but 200 with a valid body (C5)
        CAT--xOB: 503 / 409 no issuer id / timeout / other error
        OB->>OB: check NOT_POSSIBLE
    end
    OB->>OB: write attempt record (Stopped)
    OB-->>OP: 201 attempt, result STOPPED
```

For a consumer-only participant this check is Not applicable and is not called (OB-R14). For a participant that the Identity Provider confirms never held a credential (A18: no agent, no credential in any status), it is Not applicable as well and the Catalogue is not called (F6, proposed). Every other participant whose id cannot be translated to an issuer id gets `409` from the Catalogue, which makes the check NOT_POSSIBLE (AD-08, decision 9).

### 4.7 Failure exit: revocation interrupted, then repeated (OB-R05, OB-R07)

```mermaid
sequenceDiagram
    actor OP as GA operator
    participant OB as Offboarding service
    participant IDP as Identity Provider
    OP->>OB: POST .../offboardings
    Note over OB: checks passed
    OB->>IDP: status OFFBOARDING
    OB->>IDP: suspend credentials 1, 2 and 3 (AD-23)
    OB->>IDP: revoke credential 1
    OB->>IDP: revoke credential 2
    IDP--xOB: 503 (EJBCA down)
    OB->>IDP: revoke credential 3 (every credential is tried)
    Note over OB: any revocation failed: no account step, no OFFBOARDED
    OB->>OB: write attempt record (Interrupted, revokedCredentials 2, failedRevocations 1)
    OB-->>OP: 201 attempt, result INTERRUPTED, participant status OFFBOARDING
    Note over OP: later, the operator repeats
    OP->>OB: POST .../offboardings
    OB->>IDP: GET participant (status OFFBOARDING)
    Note over OB: checks are not run again (AD-04)
    OB->>IDP: list credentials Valid or Suspended (credential 2 only, Suspended)
    OB->>IDP: revoke credential 2
    OB->>OB: disable the recorded Tier 1 accounts (AD-21)
    OB->>IDP: status OFFBOARDED
    OB-->>OP: 201 attempt, result COMPLETED
```

Every step is idempotent: setting a status that is already set, suspending or revoking a credential that is already suspended or revoked, or disabling an account that is already disabled, is accepted and changes nothing. After the Offboarding mark every error, an unexpected one included, ends the attempt as Interrupted and is recorded (C9). The counts are exact (decision 8): revokedCredentials is the number of revocations this attempt made, failedRevocations the number it tried and could not make; disabledAccounts and disabledUserIds name the accounts this attempt disabled, failedAccounts the number it could not disable. A repeat first suspends any credential still Valid, then goes on as in §4.1.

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

### 4.9 Forced off-boarding with four eyes (OB-R16, AD-20)

```mermaid
sequenceDiagram
    actor O1 as GA operator 1 (requester)
    actor O2 as GA operator 2 (confirms)
    participant OB as Offboarding service
    participant IDP as Identity Provider
    Note over O1,OB: the latest attempt ended STOPPED, only with NOT_POSSIBLE checks (F2)
    O1->>OB: POST /participants/{participantId}/forcedOffboardingRequests {reason}
    OB->>OB: role IATTR_M, reason given, participant Active and not the authority, latest attempt STOPPED without FAILED, no other request pending
    OB-->>O1: 201 request PENDING, expires after 3 working days (F3)
    Note over O2: another user with role IATTR_M (F1)
    O2->>OB: GET /participants/{participantId}/forcedOffboardingRequests?states=PENDING
    O2->>OB: POST .../forcedOffboardingRequests/{requestId}/confirmation
    alt O2 is the requester
        OB-->>O2: 409 sameOperator, nothing runs
    else request not pending (confirmed, cancelled, expired)
        OB-->>O2: 409 invalidState
    else
        OB->>OB: take the per-participant lock, run the checks again (F2)
        alt a check FAILED (something active found)
            OB-->>O2: 201 attempt, result STOPPED, request CONFIRMED, nothing changed
        else no check FAILED (PASSED, NOT_POSSIBLE or NOT_APPLICABLE)
            OB->>IDP: OFFBOARDING, suspend, revoke, accounts, OFFBOARDED, as in §4.1 (F4)
            OB-->>O2: 201 attempt, result FORCED, with the request (requester, confirmer, reason)
        end
    end
```

The requester or any other operator with IATTR_M may cancel a pending request (`POST .../cancellation`); a pending request expires after 3 working days (F3). An error after the Offboarding mark ends the forced attempt INTERRUPTED, as in §4.7; the repeat is an ordinary repeat (AD-04) and ends COMPLETED. The forced attempt keeps the request, the reason and both operators, so the record shows that the contract or catalogue check was overridden and by whom. No new role is added: both operators hold IATTR_M (decision 3).

## 5. Interfaces

| # | Caller | Called | Operation | Kind | Owner | OpenAPI |
|---|---|---|---|---|---|---|
| I1 | Participant list UI (operator token) | Offboarding service | `POST /v1/participants/{participantId}/offboardings` | New, Tier 1 | Offboarding service | [openapi/offboarding-v1.yaml](openapi/offboarding-v1.yaml) |
| I2 | Participant list UI | Offboarding service | `GET /v1/participants/{participantId}/offboardings/{offboardingId}` | New, Tier 1 | Offboarding service | same |
| I15 | Participant list UI (operator token) | Offboarding service | Forced off-boarding with four eyes (AD-20): `POST /v1/participants/{participantId}/forcedOffboardingRequests` (createForcedOffboardingRequest), `GET` the same path with `states` (listForcedOffboardingRequests), `POST .../forcedOffboardingRequests/{requestId}/confirmation` (confirmForcedOffboardingRequest), `POST .../forcedOffboardingRequests/{requestId}/cancellation` (cancelForcedOffboardingRequest) | New, Tier 1 | Offboarding service | same |
| I3 | Offboarding service | Identity Provider | `GET /tier1/v2/participants/{participantId}` (adds `status`, `agents` with their Tier 2 FQDN (AD-19) and `participantRoles`, provider and/or consumer, derived from the participant's identity attributes in the Security Attributes Provider through the mapping table below (S2, refined by AD-22, decision 10)); the list `GET /tier1/v2/participants` (listParticipants) returns `status` per item and gains the filter `statuses` (C15) | Changed, existing | Identity Provider | [openapi/identityprovider-tier1-v2-offboarding-changes.yaml](openapi/identityprovider-tier1-v2-offboarding-changes.yaml) |
| I4 | Offboarding service | Identity Provider | `PUT /tier1/v2/participants/{participantId}/status` | New, service to service | Identity Provider | same |
| I5 | Offboarding service | Identity Provider | `GET /tier1/v2/participants/{participantId}/credentials?status=...` | Existing, unchanged | Identity Provider | published `identityprovider-tier1-v2.yaml` |
| I6 | Offboarding service | Identity Provider | `PATCH /tier1/v2/credentials/{credentialId}` with `REVOKED` | Existing, unchanged (SA03.01) | Identity Provider | published `identityprovider-tier1-v2.yaml` |
| I7 | Participant, GA operator | Identity Provider | `POST .../credentials`, `PUT .../csr`, renewals, automatic renewal | Existing, gains `409 invalidState` when not Active; the CSR needs exactly one valid dNSName, else `400` (C16) | Identity Provider | changes file (I3) |
| I8 | Offboarding service | Catalogue | `GET /v1/participants/{participantId}/activeResourceDescriptionSummary`; a participant id that cannot be translated to an issuer id answers `409 invalidState`, never 0 (AD-08, decision 9) | New, service to service | Catalogue | [openapi/catalogue-active-resource-descriptions-v1.yaml](openapi/catalogue-active-resource-descriptions-v1.yaml) |
| I9 | Catalogue | Identity Provider | read issuer status at publication and approval (I3); the Catalogue finds the Identity Provider id of an issuer through the issuer's credential subject, the reverse of the A3 mapping (S8); the status cannot be read: `503`, the issuer maps to no participant: `409` (C22) | Existing call path, new use | Catalogue | none new |
| I10 | Offboarding service (GA credential) | Contract Manager on each participant agent whose latest credential is Valid or Suspended (C4) | `GET /v1/activeContractSummary`; ABAC on the built-in, non-assignable identity attribute GOVERNANCE_AUTHORITY (C23, refined by decision 11; to confirm with the IAA owners, O2) | New, Tier 2 mTLS | Contract Manager | [openapi/contractmanager-active-contracts-v1.yaml](openapi/contractmanager-active-contracts-v1.yaml) |
| I11 | Contract Manager | EDC connector (same agent) | management interface: query contract negotiations by state | Existing, unchanged | EDC connector | upstream management API |
| I13 | Offboarding service | Users and Roles | `PUT /users/{userId}` with `enabled: false` (updateUserById) for each Tier 1 user id that Onboarding recorded for the participant (I14), after reading the user (lookup); called with the Offboarding service's own token with the new scope `user:disable`, and the operator's user id passed for the record. With that scope Users and Roles accepts only the lookup and a change of `enabled` to false. No search by organisation (AD-21, decisions 1 and 2; replaces C11) | **Changed**: new scope `user:disable` on updateUserById and the lookup (searchUsers by `email` for the backfill of I14, and the read of one user) | Users and Roles | published `usersroles-tier1-v2.yaml`, plus this change |
| I14 | Offboarding service | Onboarding | `GET /v1/participants/{participantId}/tier1Users`: the Tier 1 user ids that Onboarding created for the participant, recorded at onboarding or by the one-time backfill (by `email` = `applicantEmail`, F5); service token, scope `tier1Users:read` | **New**, service to service; Onboarding records the user ids it creates (decision 1) | Onboarding | to be added to the Onboarding OpenAPI (not written here; shape in §6) |
| I12 | Offboarding service | Notification Service | Kafka topic `notifications`, message `EmailNotification` as published: `channel` email, `to` the `applicantEmail`, `subject` and `message` rendered by the Offboarding service from the step 5 e-mail texts, no `cc`; the attempt id is in the body (C13, U6, decision 6) | Existing, unchanged | Notification Service | [asyncapi/offboarding-v1.yaml](asyncapi/offboarding-v1.yaml) (what the Offboarding service publishes), on the published `asyncapi.yaml` of the Notification Service |

**Participant roles from identity attributes** (I3, AD-22, decision 10). The Identity Provider derives `participantRoles` from the identity attributes the participant holds in the Security Attributes Provider. The attribute codes are those of the public IAA documentation; the table is configuration of the Identity Provider, so a data space can add codes.

| Identity attribute | participantRoles |
|---|---|
| DATA_PROVIDER | PROVIDER |
| SERVICE_PROVIDER | PROVIDER |
| APPLICATION_PROVIDER | PROVIDER |
| INFRASTRUCTURE_PROVIDER | PROVIDER |
| DATA_CONSUMER | CONSUMER |
| any attribute not in this table, or no attribute at all | PROVIDER and CONSUMER (both checks run) |

A participant with attributes on both sides gets both roles. An attribute not in the table always adds both roles, so an unknown attribute can never skip the resource description check (A4).

Every new or changed HTTP interface follows the style of the decided Onboarding OpenAPI: errors as RFC 9457 `application/problem+json` with exactly `type`, `title`, `status`, `detail`, `instance` (D4); the D5 order of checks (401, 403, 413, 415, 406, 400, 404, 409, 400 preconditionNotMet, 5xx); URN problem types `urn:problem-type:simpl:<api>:<type>`; lowerCamelCase paths and properties; major version in the path, `info.version` with major and minor (API-24, API-27, API-31, API-32). Exception for the Identity Provider (decision 7): only the answers that off-boarding adds use the D4 form (schema `D4Problem`, so it does not clash with the published `Problem`): every answer of the new updateParticipantStatus, the new 409 answers and the new 400 answers of C15 and C16. Every answer that exists today keeps the published form. The Simpl-wide gap in problem types stays a guideline issue; it is not cleaned up in the Identity Provider here.

## 6. Mechanisms

- **Role and tokens.** The operator's Keycloak token is validated by the Tier 1 gateway and again by the Offboarding service (defence in depth, D26 style, ARCH-31). Only role `IATTR_M` may off-board (A7). Service-to-service calls inside the GA agent (I4, I8) use client credentials with scopes (`participant:offboard`, `resourceDescription:read`), as the programme's assumptions and decisions prescribe for internal calls. The suspension and revocation calls (I5, I6) reuse the existing operations and carry the operator's token (A12), so the operator is recorded as the one who revoked. The calls to Users and Roles (I13) carry the Offboarding service's own token with the narrow scope `user:disable`, and pass the operator's user id for the record; operators keep IATTR_M only and do not need T1UAR_M (decision 2, refines C11). The call to Onboarding (I14) uses a service token with scope `tier1Users:read`.
- **One attempt at a time.** The Offboarding service holds a lock per participant while an attempt runs; a second attempt gets `409 resourceInUse` (AD-16). The lock is kept in the shared store, so it holds across instances, and expires after 120 seconds (twice the overall time limit), so a crashed instance cannot block the participant for good (C19).
- **Agents asked.** The contract check asks every distinct tier2Fqdn of the participant whose latest credential is Valid or Suspended; an agent with only Revoked or Expired credentials cannot act over Tier 2 and is not asked (C4). Such an agent may still hold contracts, so a recorded agent that is not asked makes the check NOT_POSSIBLE, and so does a participant with a credential in any status and no agent left to ask (decision 3, AD-09). That a Suspended agent passes mTLS on this call is to be confirmed with the IAA owners (O1, decision 5).
- **Time limits, retries, circuit breaker.** Each check has a time limit and a bounded retry for transient errors (ARCH-33); calls to participant agents go through a circuit breaker (ARCH-34, CODE-46). Any answer other than 200 with a body that matches the schema makes the check Not possible (OB-R08, C5): for example a timeout, an open circuit, a TLS failure, a 4xx or 5xx answer, or a malformed body. Transient, and retried: a timeout, a connection failure and the answers 502, 503 and 504; not retried: 500, 4xx, a TLS failure and an open circuit (C7). All agents and the Catalogue are called in parallel; a check without an answer when the overall limit is reached is Not possible and the attempt ends Stopped (C6). Values are A22. The Tier 1 gateway's time limit for `offboardParticipant` is set above the service's 60 seconds, so the gateway never cuts off an answer the service still gives; the UI waits at most 75 seconds, then reads the participant's status again (U4).
- **Attempt record.** One record per attempt that runs the checks, written once and never changed: who (user id from the token), when (requested, finished), which participant, result (Completed, Stopped, Interrupted or Forced), the outcome of each check, how many credentials were revoked (`revokedCredentials`) and how many revocations failed (`failedRevocations`), which Tier 1 accounts were disabled (`disabledUserIds`, with their number `disabledAccounts`, C10, decision 1) and how many could not be disabled (`failedAccounts`), and for a forced attempt the request with requester, confirmer and reason (`forcedRequest`). Refused calls (400, 401, 403, 404, 406, 409) create no attempt: they are written to the log only, with a correlation id (A19, S5, C25). So do error answers before any change: a failure to set the Offboarding mark counts as before any change and gives `503` (C8), an unexpected error before it gives `500`. After the Offboarding mark every error ends the attempt as Interrupted and is recorded. OFFBOARDED is set only after the record and the outbox entry can be written; when the store is down the answer is `503` and the participant stays Offboarding, so the repeat finishes the job (C9). The record and the outbox message are written in one transaction. The delivery state of the e-mail is kept in the outbox entry, not in the record; reading an attempt shows it next to the record (S4). A structured log line with a correlation id goes to central logging (CODE-30, SEC-11, OWASP-10). No personal data beyond the operator's user id (CODE-32).
- **Suspension right after the mark** (AD-23, decision 4). Once the participant is Offboarding, the Offboarding service suspends every Valid credential in one step, before the first revocation, with the existing credential status change (I6, SUSPENDED). Every credential is tried; a failed suspension does not stop the flow, because the revocation that follows covers the same credential, and if that fails too the attempt ends INTERRUPTED. Reactivation of a suspended credential is already refused in Offboarding (AD-06).
- **After a failed revocation** (decision 8). Every Valid or Suspended credential is tried, also after a failure. If any revocation failed, the account step and OFFBOARDED are skipped and the result is INTERRUPTED, with exact counts. The account step works the same way: every recorded user id is tried, and if any failed OFFBOARDED is skipped.
- **Tier 1 accounts** (AD-21, decisions 1 and 2). The accounts disabled are exactly the Tier 1 user ids that Onboarding recorded for the participant (I14). An id that Users and Roles no longer knows (404) counts as done and is not counted as disabled. A participant without recorded ids has no account to disable; disabledAccounts is 0. Shape of the Onboarding answer: `participantId`, `userIds` (array of user ids), `recordedBy` (ONBOARDING or BACKFILL).
- **Forced off-boarding** (AD-20, decision 3). A forced request needs a reason (20 to 2000 characters, not only spaces) and the latest attempt of the participant must have ended STOPPED with at least one NOT_POSSIBLE check and no FAILED check (F2). A request is PENDING until a second operator with IATTR_M confirms it (F1), anyone with IATTR_M cancels it, or it expires after 3 working days (F3). Only one request per participant can be pending. The confirmation takes the per-participant lock and runs the checks again: a FAILED check stops it (STOPPED); otherwise the flow of §4.1 runs and the result is FORCED (F4). The request, the reason and both user ids are kept with the attempt. Every refused call is written to the log only, as for the off-boarding itself (A19).
- **E-mail.** After the status is Offboarded, the Offboarding service writes an `EmailNotification` to its outbox; a relay publishes it on `notifications` (transactional outbox). A failed e-mail does not undo the off-boarding; it is retried and its state is visible on the attempt (A13, A14). A participant without `applicantEmail` is still offboarded: no message is written and the attempt shows notification `NO_ADDRESS` (C12). The relay publishes at least once: after a crash between publishing and marking the entry the participant may get the e-mail twice, which is accepted; the message carries the attempt id so a duplicate can be traced (C13). The Offboarding service renders the subject and the plain-text body itself, in English (U11), from the step 5 e-mail texts (`offb.email.*` in `05-ux-ui/texts.json`), and sends them in the `EmailNotification`; the Notification Service only delivers. The message is the plain published `EmailNotification` (decision 6): `channel` email, `to` the `applicantEmail`, `subject` and `message` rendered, no `cc`; the attempt id is in the body (the reference line). It is described in [asyncapi/offboarding-v1.yaml](asyncapi/offboarding-v1.yaml). A FORCED attempt sends the same e-mail as a COMPLETED one. The placeholders come from: the participant record (organisation, participant id, I3); the attempt (id, and `finishedAt` as the date, written out in English, for example "4 December 2026", in the time zone of the governance authority agent, U16); the organisation of the participant with `isAuthority` true in the Identity Provider (governance authority name, I3); and two new configuration values of the Offboarding service, the data space name and the governance authority's contact address (U6).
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
        result: Completed | Stopped | Interrupted | Forced
        revokedCredentials
        failedRevocations
        disabledAccounts
        disabledUserIds
        failedAccounts
    }
    class ForcedOffboardingRequest {
        state: Pending | Confirmed | Cancelled | Expired
        requestedBy
        requestedOn
        reason
        confirmedBy
        expiresOn
    }
    class CheckOutcome {
        check: ActiveContracts | ActiveResourceDescriptions
        outcome: Passed | Failed | NotPossible | NotApplicable
    }
    Participant "1" -- "0..*" Credential : holds
    Participant "1" -- "0..*" OffboardingAttempt : is subject of
    OffboardingAttempt "1" -- "0..2" CheckOutcome : records
    Participant "1" -- "0..*" ForcedOffboardingRequest : is subject of
    ForcedOffboardingRequest "0..1" -- "0..1" OffboardingAttempt : confirmed as
```

The full CDM is delivered with the OpenAPI (API-01); this diagram is its starting point (A20). A repeated attempt on a participant in Offboarding records no check outcome (AD-04), hence 0..2 (C24); disabledAccounts was added after C10. failedRevocations, disabledUserIds, failedAccounts, the result Forced and ForcedOffboardingRequest were added after the validation (decisions 1, 3 and 8).

## 8. Architecture decisions

Each decision is a proposal for the architect. Level names follow the specification levels of the spec factory.

| Id | Decision | Level | Guideline ids | Requirements | Open question |
|---|---|---|---|---|---|
| AD-01 | A new **Offboarding service** on the GA agent orchestrates the flow and owns the attempt records. It realises the existing "Offboarding" business service of the capability map. Alternative rejected: putting the flow inside the Identity Provider (would mix credential management with contract and catalogue checks). | design | ARCH-02, ARCH-04, ARCH-24, ARCH-25, ARCH-26 | OB-R01 to OB-R05 | |
| AD-02 | The participant **status** (Active, Offboarding, Offboarded) is a new attribute of the participant in the **Identity Provider**, the owner of the participant record and the participant list. Only the Offboarding service may change it (scope `participant:offboard`). | l1 | DATA-07, ARCH-30, SEC-05 | OB-R05 to OB-R07, OB-R15 | A7 |
| AD-03 | **Order**: role, participant exists and is Active, all applicable checks (all run, results collected), then Offboarding, suspend every Valid credential (AD-23), revoke every credential (each one tried), disable the recorded Tier 1 accounts (AD-21), then Offboarded. A failed revocation skips the accounts and Offboarded; a failed account skips Offboarded; the result is then Interrupted with exact counts (decision 8). A failed or impossible check stops before any change. A failure to set Offboarding counts as before any change: `503`, no attempt (C8). After the Offboarding mark every error ends the attempt as Interrupted and is recorded, and Offboarded is set only after the attempt record and outbox entry can be written (C9). | l1 | ARCH-18 | OB-R02 to OB-R05, OB-R07, OB-R08 | A9, C8, C9 |
| AD-04 | **Repeat**: an attempt on a participant in Offboarding skips the checks (they passed and are recorded, or a forced attempt overrode them) and continues: it suspends any credential still Valid, revokes, disables the accounts; every step is idempotent. | l1 | ARCH-33 | OB-R07 | A10 |
| AD-05 | **Reuse the Identity Provider's revocation** (existing credential status change to Revoked, EJBCA behind it, SA03.01). Valid and Suspended credentials are revoked; Revoked and Expired ones are left. Every credential is tried, also after a failure (decision 8). The participant's Tier 1 accounts on the GA agent (for example the onboarding applicant account) are disabled through Users and Roles (A8, approved 4 Dec 2026). Refined by the validation (decisions 1 and 2): the accounts are exactly the user ids that Onboarding recorded for the participant (AD-21, I14), never found by organisation name; they are disabled with the Offboarding service's own token with scope `user:disable` (I13). A failure to disable one makes the attempt Interrupted, like a failed revocation, and the off-boarding is repeated (S1). The attempt records the disabled user ids, not only their number (disabledUserIds, disabledAccounts, C10). Signing credentials stay out. Nothing new is built for revocation. | design | ARCH-04, reuse: certificate-authority | OB-R05, OB-R06 | A8, A12, A15, C10, C11 (replaced by AD-21) |
| AD-06 | The Identity Provider **refuses new credentials** (create, CSR, manual and automatic renewal, reactivation) for a participant not Active, with `409 invalidState`. Revoking stays allowed in every status; suspending is not refused by the API (a suspended credential is revoked by the off-boarding all the same). The participant list follows this (U8): for a participant in Offboarding, Revoke stays available (it helps the off-boarding) and Suspend, Re-activate and Renew are disabled with a reason; for an Offboarded participant, every credential is revoked, so Revoke, Suspend, Re-activate and Renew are all disabled with a reason. | contract | API-12, OWASP-02 | OB-R06, OB-R07 | U8 |
| AD-07 | **Contract check**: a new read-only Tier 2 operation on the **Contract Manager** of each participant agent. The GA calls it with its own credential over mTLS; the participant side allows only the governance authority (ABAC). The ABAC rule allows a caller whose Tier 2 credential and ephemeral proof carry the identity attribute GOVERNANCE_AUTHORITY, and refuses every other caller (C23, refined by decision 11). GOVERNANCE_AUTHORITY is a built-in identity attribute of the Security Attributes Provider that only the governance authority holds and that cannot be assigned to anyone else; non-assignable is essential, otherwise anyone who hands out attributes could read every participant's contract counts. Whether the ephemeral proof carries it is to be confirmed with the IAA owners before step 6 (O2). The rule is set as configuration of the participant's Tier 2 gateway, not as a published OpenAPI extension. It counts agreements not Terminated and asks its own EDC connector for negotiations not Finalized or Terminated. The connector's negotiation state names stay open (C1), and so does the handling of expired contracts (C2). | design | SEC-06, SEC-10, SEC-15, SEC-20, ARCH-13, ARCH-30, reuse: dataspace-connector | OB-R02, OB-R09, OB-R14 | A2, A3, A5, C1, C2, C23 |
| AD-19 | **Agent addresses** (A2, approved 4 Dec 2026): the **Identity Provider** records every agent of a participant with its Tier 2 FQDN, taken from the subjectAltName (dNSName) of the certificate signing request when a credential is issued; the CSR must carry exactly one dNSName that is a valid host name, else `400 invalidInput` (C16). One agent entry per tier2Fqdn, pointing to the latest credential: a renewal or a new credential for the same FQDN updates the entry instead of adding one (C4). Existing credentials are backfilled from the issued certificates: the migration reads Valid and Suspended credentials only; a certificate without a dNSName gives no agent and is listed in a migration report, so the participant can be asked to install a new credential before it is off-boarded (C17). The Offboarding service reads the agents with the participant (I3) and runs the contract check on every agent whose latest credential is Valid or Suspended (C4); a participant with a credential but no recorded agent makes the check Not possible, and so does a recorded agent that is not asked (decision 3, AD-09). A participant that never held a credential has no agents (A18). | design | SEC-06, SEC-15, SEC-20, ARCH-13 | OB-R02, OB-R08, OB-R14 | A2, A18, C4, C16, C17 |
| AD-08 | **Resource description check**: a new read-only operation on the GA **Catalogue**, implemented on its existing self-description query (filters `issuers` and `statuses`). Fail closed (decision 9, reverses the first half of C21): a participant whose id cannot be translated to an issuer id gets `409 invalidState`, never 0, so the check is NOT_POSSIBLE; the only exception is a participant that the Identity Provider confirms never held a credential (A18), for which the Offboarding service records NOT_APPLICABLE without calling the Catalogue (F6). Whether to count by issuer or by the participant id claim that the SD tooling writes into the description is open with the catalogue owners (O3); the claim is used if they confirm it. Descriptions submitted and waiting for approval are not counted, because they are not published (Q4), and AD-14 stops them from being approved afterwards (C21). | contract | ARCH-04, ARCH-05, reuse: catalogue | OB-R03, OB-R08, OB-R09 | A3, A6, C21, F6, O3 |
| AD-09 | **Fail closed**: timeout, error, open circuit or unreachable agent makes a check Not possible, which stops the off-boarding. Exception (A18, an assumption approved 4 Dec 2026): a participant that never held a credential has no agent to ask; its contract check is Not applicable instead of Not possible. "Never held a credential" means: no recorded agent (AD-19) and no credential in any status (Valid, Suspended, Revoked or Expired) in the Identity Provider (S10). Any answer other than 200 with a valid body makes a check Not possible (C5). A recorded agent that is not asked (latest credential Revoked or Expired), or a participant with a credential in any status and no agent left to ask, makes the contract check Not possible (decision 3); the recorded way out is the forced off-boarding of AD-20. Over several agents, one that reports active contracts and one that cannot be asked give NOT_POSSIBLE without activeCount, never a partial count (C3). All agents and the Catalogue are called in parallel; a check without an answer when the overall limit of 60 seconds is reached is Not possible and the attempt ends Stopped (C6). Retried: timeout, connection failure, 502, 503, 504; not retried: 500, 4xx, TLS failure, open circuit (C7). | l1 | ARCH-33, ARCH-34, ARCH-35, CODE-46 | OB-R08 | A22, C3, C5, C6, C7 |
| AD-10 | The off-boarding operation is **synchronous** and creates an attempt resource: `201` with `result` Completed, Stopped or Interrupted and the outcome of each check. A stopped attempt is a recorded business outcome, not an error, and D4 allows no extra members in a problem body, so the failed checks travel in the attempt. Errors before any check (401, 403, 404, 409) use problem details. The Tier 1 gateway's time limit for this operation is above 60 seconds (the service's overall limit, A22); the UI waits at most 75 seconds before it shows that no answer came and reads the status again (U4). | contract | API-11, API-12, API-44, API-45, API-46, API-47, ARCH-28 | OB-R04, OB-R13 | A11, A22, U4 |
| AD-11 | **Who may off-board**: role `IATTR_M`, the role that may revoke credentials in the Identity Provider today. Token checks as in D26; roles from `realm_access.roles`. | design | SEC-05, SEC-07, SEC-12, OWASP-02, OWASP-08, ARCH-32 | OB-R11 | A7 |
| AD-12 | **Attempt record** kept by the Offboarding service, append only, plus a structured log line. The Audit capability does not exist yet; when it does, the record can be forwarded. | design | OWASP-10, CODE-30, CODE-32, SEC-11 | OB-R13 | A19 |
| AD-13 | **E-mail** through the existing Notification Service (Kafka `notifications`, `EmailNotification`), sent after Offboarded through a transactional outbox. The Offboarding service ships an AsyncAPI file for what it publishes: [asyncapi/offboarding-v1.yaml](asyncapi/offboarding-v1.yaml) (decision 6). It publishes the plain published `EmailNotification` (`channel` email, `to` = `applicantEmail`, `subject` and `message` rendered, no `cc`), with the attempt id in the body. **Deviation from API-65** (MUST CloudEvents 1.0.2): the Notification Service reads the plain JSON message and has no CloudEvents envelope; wrapping it would break delivery. The deviation is accepted for this message and recorded here; aligning the Notification Service with API-65 is outside off-boarding. No `applicantEmail`: the off-boarding completes, no message is written and notification is NO_ADDRESS (C12). Delivery is at least once; the message carries the attempt id, so a duplicate after a relay crash can be traced (C13). The Offboarding service renders subject and plain-text body in English from the step 5 texts and sends them in the `EmailNotification`; it has two new configuration values, the data space name and the governance authority's contact address, and reads the governance authority's name from the participant with `isAuthority` true (U6, U11). The date is written out in English in the time zone of the governance authority agent (U16). | design | API-62, API-65 (deviation), reuse: messaging, ARCH-27 | OB-R12 | A13, A14, A23, C12, C13, U6, U11, U16 |
| AD-14 | **Drafts**: blocked by the revoked certificate at the Tier 2 gateway and, as a second layer, by the Catalogue refusing publication or approval for an issuer not Active. Fail closed: `503 dependencyUnavailable` when the issuer's status cannot be read, `409 invalidState` when the issuer maps to no participant (C22). | design | ARCH-31, SEC-17, SEC-18 | OB-R10 | A16, C22 |
| AD-15 | **API style** of the four OpenAPI files follows the decided Onboarding OpenAPI (D4 error format, D5 order of checks, D26 token rules), with problem types `urn:problem-type:simpl:offboarding:`, `...:identityProvider:`, `...:catalogue:`, `...:contractManager:`. Written in OpenAPI 3.0.3, as guideline API-04 and the Onboarding OpenAPI (approver, A1). In the Identity Provider only the answers off-boarding adds use D4, under the schema name `D4Problem`; existing answers keep the published `Problem` (decision 7, §5). | contract | API-04, API-21, API-24, API-31, API-34, API-40 to API-43, API-45 to API-47 | all | A1 |
| AD-16 | **One attempt at a time** per participant; a second concurrent attempt gets `409 resourceInUse`. The lock is kept in the shared store, so it holds across instances, with an expiry of 120 seconds (twice the overall time limit), which releases a lock left by a crashed instance (C19). | l1 | ARCH-18 | OB-R07 | C19 |
| AD-17 | **The governance authority itself** (`isAuthority`) cannot be off-boarded: `409 invalidState`. | l1 | | OB-R01 | A17 |
| AD-18 | **Data minimisation**: the contract check returns counts only, no contract content, parties or ids. | contract | ARCH-17, ARCH-20 | OB-R02, OB-R04 | A21 |
| AD-20 | **Forced off-boarding with four eyes** (decision 3): when the latest attempt stopped only because a check could not be performed, an operator with IATTR_M may request a forced off-boarding with a mandatory reason; a second operator with IATTR_M, not the requester, confirms it. The confirmation runs the checks again; nothing found active, the flow of §4.1 runs and the result is FORCED. A pending request can be cancelled and expires after 3 working days (F3). No new role. Covers dormant participants, credentials from before the migration of AD-19 and the partial case of C4. New operations in `offboarding-v1.yaml` (I15). | design | SEC-05, OWASP-02, OWASP-10, ARCH-18 | OB-R08, OB-R13, OB-R16 | F1, F2, F3, F4 |
| AD-21 | **Tier 1 accounts by recorded user ids** (decisions 1 and 2): Onboarding records the Tier 1 user ids it creates, linked to the participant, and serves them to the Offboarding service (I14). A one-time backfill fills them for participants onboarded before this change, by the `email` filter of searchUsers with the `applicantEmail`, never by organisation name (F5). The Offboarding service disables exactly those ids through Users and Roles with its own token and the new scope `user:disable` (I13), and records the ids. Changes in two other components: Onboarding (record and serve the ids, backfill) and Users and Roles (the scope). | design | ARCH-04, SEC-05, CODE-32 | OB-R05, OB-R06 | A8, C10, C11, F5 |
| AD-22 | **Participant roles from identity attributes** (decision 10): `participantRoles` on the participant read is derived from the participant's identity attributes in the Security Attributes Provider, through the mapping table of §5; an attribute not in the table, or no attribute, gives both roles, so both checks run. | l1 | DATA-07, SEC-06 | OB-R14 | A4, S2 |
| AD-23 | **Suspend right after the mark** (decision 4): once the participant is Offboarding, every Valid credential is suspended in one step, before the first revocation. An interrupted attempt therefore leaves no usable credential, which keeps the Q5 window bounded; reactivation is already refused in Offboarding (AD-06). If the IAA owners find that a Suspended certificate fails mTLS (O1, decision 5), the order becomes mark, contract check, suspend, revoke, and the short window between the check and the suspension is accepted. | l1 | ARCH-18, SEC-17 | OB-R05, OB-R07 | O1 |

## 9. Known limits

- The window between the checks and the Offboarding mark (Q5 of step 1) stays: a contract or publication can still appear in it. It is short and bounded: the mark stops new credentials, and every Valid credential is suspended right after it, so an interrupted off-boarding does not leave the participant able to act while it waits for the repeat (AD-23, decision 4). A credential whose suspension and revocation both fail stays Valid until the repeat; the attempt shows it as failedRevocations.
- Other agents may accept a revoked certificate until their cached ephemeral proof expires (SEC-18, SEC-19); "cannot act" is therefore immediate at the GA and delayed elsewhere by at most the proof lifetime (A15).
- Tier 1 accounts are the user ids that Onboarding recorded (AD-21). An account created for the participant outside Onboarding, for example by hand in Users and Roles, is not known and not disabled. For participants onboarded before the change the backfill finds only accounts whose e-mail equals the `applicantEmail`; the others are listed in the backfill report (F5). The search by organisation name of C11 is no longer used.
- Agent addresses (AD-19) are only as complete as the credentials issued through the Identity Provider: an agent run with a credential obtained another way is not known and not asked. Only agents whose latest credential is Valid or Suspended are asked (C4); since the validation an agent that is recorded but not asked no longer lets the check pass: it makes it NOT_POSSIBLE (decision 3), so OB-R02 is no longer narrowed. A participant whose certificate has no dNSName gets no agent from the migration; it is listed in the migration report and stops on Not possible until it installs a new credential (C17).
- A contract check that is Not possible has several causes the operator cannot tell apart in the answer: an agent that does not answer, a credential without a recorded agent (AD-19, C17), or a recorded agent that is not asked because its credentials are Revoked or Expired (decision 3). The minimum scope gives the operator one help text naming them and the forced off-boarding as the way out (step 5, U10). An optional `reason` on CheckOutcome (for example AGENT_UNREACHABLE, NO_AGENT_RECORDED, AGENT_NOT_ASKED) is a later change, not part of this version; the second operator judges a forced request on the reason the requester gives.
- A participant that does not answer, or that keeps an agent it no longer uses, can block its own off-boarding by fail closed (OB-R08). The forced off-boarding with four eyes (AD-20) is the recorded way out; it never overrides a check that found something active. A participant left in Offboarding because the Identity Provider or Users and Roles keep failing has no exit other than the repeat; the list filter on OFFBOARDING finds such participants (m17).
- That a Suspended certificate passes mTLS on the contract check (C4) is assumed until the IAA owners confirm it (O1, decision 5). If it does not, the order of AD-23 changes as stated there.
- The contract check's ABAC rule rests on the built-in identity attribute GOVERNANCE_AUTHORITY in the ephemeral proof (AD-07). Until the IAA owners confirm that the proof carries it (O2), every contract check may be refused with 403 and end NOT_POSSIBLE.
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
| OB-R05 | §3 transitions; §4.1; I4 to I6, I13, I14; AD-03, AD-05, AD-21, AD-23 |
| OB-R06 | §3 Offboarded is final; §4.8; I7; AD-05, AD-06 |
| OB-R07 | §3 Offboarding; §4.7; I4, I7; AD-02, AD-04, AD-06, AD-16 |
| OB-R08 | §4.5, §4.6; §6 time limits; AD-08, AD-09; way out: AD-20 |
| OB-R09 | §2 Contract Manager and Catalogue; I8, I10, I11; AD-07, AD-08 |
| OB-R10 | §4.8; §6 drafts; I9; AD-14 |
| OB-R11 | §4.2; §6 role and tokens; AD-11 |
| OB-R12 | §4.1 last step; §6 e-mail; I12; AD-13 |
| OB-R13 | §6 attempt record; §7; I1, I2; AD-10, AD-12 |
| OB-R14 | §4.1 loop and opt; §4.6 note; §5 mapping table; AD-07, AD-08, AD-22 |
| OB-R15 | §3; §4.3; I3; AD-02 |
| OB-R16 | §3 Active to Offboarding (forced); §4.9; §6 forced off-boarding; I15; AD-20 |
