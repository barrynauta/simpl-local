# Off-boarding a participant: architecture (step 2)

Status: **approved** by the architect, 4 Dec 2026 (all questions answered in QUESTIONS.md); corrected after the step 3 review (S1 to S12, see the journal) and after the step 4 review (C3 to C26 of `04-acceptance-criteria/QUESTIONS.md`, accepted 4 Dec 2026; C1 and C2 stay open) and after the step 5 review (U2 to U17 of `05-ux-ui/QUESTIONS.md`, accepted 4 Dec 2026; U1 stays open) and after the validation (the 11 decisions of `validation/DECISIONS.md`, 4 Dec 2026; the design choices they leave open are F1 to F6 in QUESTIONS.md; the points that need other owners are O1 to O3; F1 to F6 approved 4 Dec 2026, F3 changed) and after round 2 of the validation (the remaining majors and minors, 4 Dec 2026; the design choices it needed are V1 to V6 in QUESTIONS.md, accepted as proposed on 4 Dec 2026; new points for other owners are O4 to O7) and after the assumed answers of the IAA owners to O1, O2, O6 and O7 (5 Dec 2026, asked by the approver, QUESTIONS.md; to be checked with the owners before go-live) and after the answers to the questions of factory run 1 (A25 to A41, accepted as proposed on 5 Dec 2026; O8 and O9 assumed until the owners answer; A42 open). Written from the approved requirements OB-R01 to OB-R16, plus OB-R17 (proposed 5 Dec 2026, with AD-26 and ADR-001, validation pending), (`01-requirements/REQUIREMENTS.md`, 4 Dec 2026). Every point that is still open is in [QUESTIONS.md](QUESTIONS.md) (V1 to V6, O1 to O7) with a proposed answer or a default; for O1, O2, O6 and O7 the answer is assumed (5 Dec 2026).

The business process itself (actors, steps, handovers, failure exits) is described in the step 1 business process views (01-requirements/). This document places that process in the Simpl-Open landscape: components, states, calls and decisions.

Inputs used: the approved requirements; the guideline rules (`guidelines/rules.md`, ids cited as API-, ARCH-, SEC-, ...) and the reuse catalogue; the public architecture mirror (participant management, SA03, BP03A, BP05B, BP07, the Identity Provider, Catalogue, Contract Manager and Notification Service APIs); the decided Onboarding OpenAPI and its decisions D4, D5 and D26 for API style; the local notes on the catalogue, contract and connector components.

Dynamic views (ArchiMate), linking the business process steps of step 1 to these components: [dynamic-views/README.md](dynamic-views/README.md).

## 1. Context

| Who or what | Role in off-boarding | Where it runs |
|---|---|---|
| GA operator | Starts the off-boarding of one participant from the participant list and confirms it (OB-R01). Holds the role that may revoke credentials (OB-R11). | Browser, Tier 1 login on the governance authority agent |
| Participant | Is off-boarded. Takes no part in the flow, except that its agent answers the contract check (OB-R02) and it receives an e-mail afterwards (OB-R12). | Its own agent(s) |
| Governance authority agent | Hosts participant management (the Identity Provider, Users and Roles, Onboarding and the new Offboarding service), the Catalogue and the Notification Service, which is newly deployed there (A14, m35). | GA node |
| Participant agent(s) | Host the participant's Contract Manager, the EDC Connector Adapter and the EDC connector, which hold its contracts and negotiations. A participant may run one or more agents (AD-19). | Participant node(s) |

```mermaid
flowchart LR
    OP["GA operator<br/>(role IATTR_M)"]
    subgraph GA["Governance authority agent"]
        UI["Participant list UI<br/>(Identity Provider frontend)"]
        OB["Offboarding service<br/>NEW"]
        IDP["Identity Provider<br/>CHANGED"]
        CA["EJBCA<br/>(existing)"]
        CAT["Catalogue<br/>CHANGED"]
        NS["Notification Service<br/>(existing, newly deployed here)"]
        UR["Users and Roles<br/>CHANGED"]
        ONB["Onboarding<br/>CHANGED"]
        K{{"Kafka"}}
    end
    subgraph PA["Participant agent (one or more per participant)"]
        CM["Contract Manager<br/>CHANGED"]
        ADP["EDC Connector Adapter<br/>(existing, O4)"]
        EDC["EDC connector<br/>(existing)"]
    end
    MAIL["Participant contact<br/>e-mail address"]

    OP --> UI --> OB
    OB -->|"status, credentials, revoke"| IDP --> CA
    OB -->|"active resource descriptions"| CAT
    OB -->|"Tier 2 mTLS: active contracts"| CM --> ADP --> EDC
    OB -->|"EmailNotification"| K --> NS --> MAIL
    OB -->|"Tier 1 user ids"| ONB
    OB -->|"disable accounts (user:disable)"| UR
```

## 2. Components and what each one does

| Component | New, changed or reused | What it does in this process | Requirements |
|---|---|---|---|
| Offboarding service (`offboarding-be`) | **New**, on the GA agent. Realises the "Offboarding" business service of the participant management capability, which has no solution today. | Exposes the off-boarding operation to the GA operator; checks the caller's role; runs the checks; sets the participant to Offboarding; suspends every Valid credential right after the mark (AD-23); asks the Identity Provider to revoke every credential; disables the Tier 1 accounts that Onboarding recorded for the participant (AD-21); sets Offboarded; records every attempt, with a start entry written before any change and the operator's mandatory reason (AD-24, m28); queues the e-mail. A recovery job closes attempts left without an end entry (AD-24). Also keeps the forced off-boarding requests and runs a forced off-boarding once a second operator confirms it (AD-20). Holds no participant data of its own beyond the attempt records and the forced requests. | OB-R01 to OB-R05, OB-R07, OB-R08, OB-R11, OB-R13, OB-R14, OB-R16 |
| Participant list UI (Identity Provider frontend) | **Changed**. The list at `/identity-provider/participants` already offers revoke and suspend per participant. | Adds an "Off-board" action with a confirmation dialog, shows the participant status column and the result of an attempt (which check failed). After the validation also the forced off-boarding: the request with a reason, and the review and confirmation by a second operator (AD-20). Screens are step 5. | OB-R01, OB-R04, OB-R15, OB-R16 |
| Identity Provider (`identity-provider`) | **Changed**, existing GA component that owns the participant record and its Tier 2 credentials. | Keeps a new participant status (Active, Offboarding, Offboarded) and the participant's agents with their Tier 2 FQDN, recorded from the CSR when a credential is issued (AD-19). Revokes credentials through its existing operation (EJBCA behind it, as in SA03.01). Refuses to issue, renew or automatically renew credentials, and to accept a CSR, for a participant that is not Active, on Tier 1 and on the Tier 2 operations participants use (M4). Checks every Tier 2 FQDN at CSR time (allowed suffixes, not another participant's, M16). Serialises issuance with the status change (m19). Gives the Catalogue a status-only read (m23). Shows the status in the participant list. Gives the participant's roles (provider, consumer) from its identity attributes in the Security Attributes Provider, through a mapping table (AD-22). Lets a new participant take the organisation name of an Offboarded one in createParticipant, so the organisation can be onboarded again (O7, assumed 5 Dec 2026, §9). | OB-R05, OB-R06, OB-R07, OB-R14, OB-R15 |
| Catalogue (`simpl-catalogue`, fc-service) | **Changed**, existing GA component. | Answers the active resource description check from its existing self-description metadata (issuer and status filters). Fails closed: a participant id that cannot be translated to an issuer id gives `409`, never 0 (AD-08). Refuses to publish a resource description, or a new version, whose issuer is not Active, in its existing operations addSelfDescription and addResource (M10); the same refusal applies to approval only if the proposed approval step (BP05B 5B.5.13) is built. Refuses to make a description of an issuer that is not Active active again (m21). | OB-R03, OB-R08, OB-R09, OB-R10 |
| Contract Manager (`contract`) | **Changed**, existing participant-side component (runs in PROVIDER and CONSUMER mode). | Answers the active contract check over Tier 2: counts its agreements not in a final state and asks the EDC Connector Adapter of its agent for negotiations still in progress. The Contract Manager has no such client today (it only receives callbacks from EDC extensions), so the negotiation read is new work (M14, O4). The new operation must run behind the Tier 2 gateway of every participant agent, with its route and ABAC rule: an enabler for every participant (M15, OFFB-30, O5). | OB-R02, OB-R08, OB-R09 |
| EDC Connector Adapter | **Reused**; may need a query for negotiations by state (O4). | The way to the EDC connector that the reuse catalogue prescribes. | OB-R09 |
| EDC connector (Simpl fork) | **Reused**; its Simpl policy extension **changed** (AD-26 (b), assumed O11). | Holds the state of contract negotiations; read by the Contract Manager only, through the adapter (reuse catalogue: call it through the adapter, not directly). Reads the counterparty's participant status (I9) and refuses a counterparty that is not Active on every connector catalogue request, negotiation and transfer start, with `403` in the DSP error (AD-26). | OB-R09, OB-R17 |
| EJBCA | **Reused**, unchanged. | Revokes the X.509 certificates; other agents see the revocation through the OCSP check (SEC-17, SEC-18). | OB-R05, OB-R06 |
| Notification Service | **Reused**, unchanged, but not part of the GA agent chart today: newly deployed on the GA agent (A14, S3, m35). | Consumes the `EmailNotification` message on the `notifications` Kafka topic and sends the e-mail. | OB-R12 |
| Onboarding (`onboarding`) | **Changed**, existing GA component. | Records the Tier 1 user ids it creates for a participant (the applicant account), linked to the participant id, and lets the Offboarding service read them with a service token (I14). A one-time backfill fills the ids of participants onboarded before this change, by the `email` filter of searchUsers with the participant's `applicantEmail`; never by organisation name (AD-21, F5). | OB-R05, OB-R06 |
| Users and Roles (`users-roles`) | **Changed**, existing GA component. | Accepts a narrow service scope `user:disable` on getUserById, on searchUsers by `email` (backfill) and on updateUserById, where it accepts only a body equal to the user as read except `enabled` set to false (M1); so the Offboarding service disables accounts with its own token; the operator's user id is passed for the record in the request header `X-Simpl-Operator-Id` (AD-21, I13, A27). Operators keep IATTR_M only. | OB-R05, OB-R11 |
| Security Attributes Provider | **Changed** (O2 assumed 5 Dec 2026, to be checked with the IAA owners before go-live). | Holds the identity attributes that give the participant roles (AD-22). Gets a built-in identity attribute for the governance authority that cannot be assigned to anyone else, used by the Contract Manager's ABAC rule (AD-07). | OB-R02, OB-R14 |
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
    Offboarding --> Offboarding: suspension, revocation or account step interrupted<br/>(repeat the off-boarding)
    Offboarding --> Offboarded: every credential revoked<br/>and every recorded account disabled
    Offboarded --> [*]
```

| From | To | Trigger | Guard | Effect |
|---|---|---|---|---|
| Active | Active | Off-boarding attempt | A check failed or could not be performed | Nothing changes; the attempt is recorded as Stopped with the failed checks (OB-R04, OB-R08, OB-R13) |
| Active | Offboarding | Off-boarding attempt | Every applicable check passed (OB-R02, OB-R03, OB-R14) | From now on no credential is issued, renewed or automatically renewed and no CSR is accepted (OB-R07); right after the mark every Valid credential is suspended (AD-23) |
| Active | Offboarding | Confirmation of a forced off-boarding request by a second operator (AD-20, OB-R16) | The request is pending, the confirming operator is not the requester, and the checks run again find nothing active (no FAILED check); NOT_POSSIBLE does not stop it | As for the row above; the attempt ends FORCED instead of COMPLETED |
| Offboarding | Offboarding | Suspension, revocation or disabling of the Tier 1 accounts interrupted, or a repeated attempt that does not finish | none | Suspended credentials stay suspended, revoked credentials stay revoked and disabled accounts stay disabled; the attempt is recorded as Interrupted with exact counts; the operator repeats (OB-R07, S1, U12, AD-23, decision 8) |
| Offboarding | Offboarded | Last credential revoked and last recorded Tier 1 account disabled | No credential of the participant is Valid or Suspended, and no Tier 1 account that Onboarding recorded for it failed to be disabled in this attempt (m1, AD-21) | Final. The participant stays in the list (OB-R15); the e-mail is queued (OB-R12) |
| Offboarded | any | any | never allowed | Off-boarding again is refused (OB-R15); no reactivation, no new credentials (OB-R06) |

Offboarding is never shown as a final state: the UI offers "repeat off-boarding" for a participant in Offboarding (OB-R07).

Before any change the Offboarding service writes a start entry for the attempt (operator, time, reason, check outcomes) and holds the e-mail outbox entry; if it cannot, the answer is `503` and nothing changes (AD-24, M5). When setting Offboarding itself fails, the status is read back: still Active means nothing has changed, the answer is `503 dependencyUnavailable`, no attempt is recorded, the start entry is closed as void and the participant stays Active (C8, refined by M5); a lost answer on a status change that the Identity Provider did make is never reported as "nothing changed". Once the participant is Offboarding, every error ends the attempt as Interrupted and is recorded; if the service stops before the end entry is written, the recovery job closes the attempt after the lock has expired, from the status read back (AD-24). The participant stays Offboarding until a repeat finishes the job (C9).

A repeat skips the checks only when this participant has a recorded attempt whose checks all passed, or a confirmed forced request (AD-04, refined by M5 and m22). Status Offboarding alone is not taken as proof that the checks ran: if it was set some other way, the checks run, and a failed check gives STOPPED while the participant stays Offboarding.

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
    participant ADP as EDC Connector Adapter (participant agent)
    participant EDC as EDC connector (participant agent)
    participant K as Kafka / Notification Service
    participant ONB as Onboarding
    participant UR as Users and Roles

    OP->>UI: choose participant, "Off-board"
    UI->>OP: confirmation dialog with a mandatory reason (m28)
    OP->>UI: reason, confirm
    UI->>OB: POST /participants/{participantId}/offboardings {reason} (operator token)
    OB->>OB: check token, role IATTR_M and body (D5)
    OB->>IDP: GET participant (status Active, roles, agents with Tier 2 FQDN and credential status)
    OB->>OB: take per-participant lock (owner token), start the 60 second deadline (M6)
    par each agent whose latest credential is Valid (C4, O1 assumed), all in parallel (C6), checks end within 30 seconds (M6)
        OB->>CM: GET /activeContractSummary (Tier 2 mTLS; address and server certificate checked, AD-25)
        CM->>ADP: negotiations not FINALIZED or TERMINATED (EDC Connector Adapter, O4)
        ADP->>EDC: query negotiations
        EDC-->>ADP: none
        ADP-->>CM: none
        CM-->>OB: 0 agreements, 0 negotiations
    and participant is a provider
        OB->>CAT: GET /participants/{participantId}/activeResourceDescriptionSummary
        CAT-->>OB: 0 active
    end
    OB->>OB: write start entry (operator, reason, check outcomes) and hold the outbox entry (AD-24); 503 if not possible
    OB->>IDP: PUT /participants/{participantId}/status OFFBOARDING (lost answer: read the status back, M5)
    IDP-->>OB: Offboarding (no new credentials from now)
    OB->>IDP: list credentials with status VALID, then with status SUSPENDED, pageSize 100, every page (M3)
    loop each Valid credential, right after the mark (AD-23)
        OB->>IDP: PATCH /credentials/{credentialId} SUSPENDED, reason "Off-boarding attempt {id}: suspended after the Offboarding mark" (M3)
    end
    loop every Valid or Suspended credential, each one tried (decision 8)
        OB->>IDP: read the credential status just before; found REVOKED: skip, not counted (A25)
        OB->>IDP: PATCH /credentials/{credentialId} REVOKED, reason "Off-boarding attempt {id}: revoked" (M3)
        IDP->>IDP: revoke in EJBCA
    end
    alt any revocation failed
        OB->>OB: skip the accounts and OFFBOARDED; record INTERRUPTED with revokedCredentials and failedRevocations
    else every revocation succeeded
        OB->>ONB: GET /participants/{participantId}/tier1Users (service token, I14)
        ONB-->>OB: recorded Tier 1 user ids
        loop each recorded user id, each one tried
            OB->>UR: getUserById (service token, scope user:disable, I13)
            OB->>UR: PUT /users/{userId}: the user as read, with enabled false (M1; operator id in X-Simpl-Operator-Id, A27)
        end
    end
    OB->>IDP: PUT /participants/{participantId}/status OFFBOARDED (lost answer: read the status back)
    IDP-->>OB: Offboarded
    OB->>OB: write end entry (Completed) and release the outbox entry, in one transaction
    OB-->>UI: 201 attempt, result COMPLETED
    UI-->>OP: participant shown as Offboarded
    OB->>K: EmailNotification to the registered contact address (from the outbox)
```

The agents and the Catalogue are called in parallel (C6). After the mark every Valid credential is suspended in one step, before the first revocation, so an interrupted attempt leaves no usable credential behind (AD-23). Every credential is tried even after a failure; when any revocation failed, the account step and OFFBOARDED are skipped and the attempt ends INTERRUPTED with exact counts (revokedCredentials, failedRevocations). The account step tries every recorded user id in the same way; when any account could not be disabled, OFFBOARDED is skipped and the attempt ends INTERRUPTED (disabledAccounts, disabledUserIds, failedAccounts) (decision 8, AD-21). A participant without a registered contact address is still offboarded: no message is written and the attempt shows notification NO_ADDRESS (C12). The start entry is written before the Offboarding mark, so every change is covered by a durable record; if the end entry cannot be written, the recovery job closes the attempt and releases or drops the outbox entry from the status read back (AD-24, refines C9). The credential list is read in full before the first change: the published filter takes one status and is paged (default 10), so the service asks for VALID and for SUSPENDED separately, with pageSize 100, until a page comes back short (M3). The account step reads each user and writes it back whole, because updateUserById replaces the user (M1). The checks end within 30 seconds; the whole call ends within 60 seconds: a change step still running then is abandoned and the attempt ends INTERRUPTED (M6, AD-16).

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
    else participant found and not Offboarded
        OB->>OB: take the per-participant lock
        alt another attempt for this participant is running
            OB-->>OP: 409 resourceInUse
        end
    end
```

The order is the D5 order (m18): the participant is read first (404, then 409 invalidState), the lock is taken after it (409 resourceInUse), and the status is read again under the lock before the checks start.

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

Fail closed: a check that cannot be performed counts as failed. The same applies to an agent of the participant that cannot be reached when it has more than one agent (A2), and to a recorded agent that is not asked because its latest credential is Suspended, Revoked or Expired (a Suspended certificate does not pass mTLS, O1 assumed 5 Dec 2026): when any recorded agent is not asked, or no agent is left to ask while the participant holds a credential in any status, the contract check is NOT_POSSIBLE (AD-09, decision 3). A dormant participant, one whose credentials predate the migration of AD-19, one whose agent was suspended before the off-boarding, and the partial case (one agent Valid, another Expired) therefore all stop here; the way out is the recorded forced off-boarding with four eyes (§4.9, AD-20). When one agent reports active contracts and another cannot be asked, the outcome is NOT_POSSIBLE without activeCount, because the count would be incomplete (C3). A check still without an answer 30 seconds after the call started is NOT_POSSIBLE (C6, refined by M6). An agent whose host name fails the address check, or whose server certificate is not one of the participant's credentials, is not trusted: the check is NOT_POSSIBLE (AD-25, M16).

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

For a consumer-only participant this check is Not applicable and is not called (OB-R14). For a participant that the Identity Provider confirms never held a credential (A18: no agent, no credential in any status), it is Not applicable as well and the Catalogue is not called (F6). Every other participant whose id cannot be translated to an issuer id gets `409` from the Catalogue, which makes the check NOT_POSSIBLE (AD-08, decision 9).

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
    Note over OB: the first attempt recorded passed checks (AD-04, M5)
    OB->>IDP: list credentials VALID, then SUSPENDED (credential 2 only, Suspended)
    OB->>IDP: revoke credential 2
    OB->>OB: disable the recorded Tier 1 accounts (AD-21)
    OB->>IDP: status OFFBOARDED
    OB-->>OP: 201 attempt, result COMPLETED
```

Every step is idempotent: setting a status that is already set, suspending or revoking a credential that is already suspended or revoked, or disabling an account that is already disabled, is accepted and changes nothing. After the Offboarding mark every error, an unexpected one included, ends the attempt as Interrupted and is recorded (C9). The counts are exact (decision 8): revokedCredentials is the number of revocations this attempt made, failedRevocations the number it tried and could not make; disabledAccounts and disabledUserIds name the accounts this attempt disabled, failedAccounts the number it could not disable. A repeat first suspends any credential still Valid, then goes on as in §4.1. A repeat skips the checks only after a recorded attempt of this participant that passed them, or a confirmed forced request (AD-04, M5, m22).

### 4.8 After off-boarding: a draft is published, a credential is requested (OB-R06, OB-R10)

```mermaid
sequenceDiagram
    participant PA as Offboarded participant agent
    participant GW as GA Tier 2 gateway
    participant CAT as Catalogue
    participant IDP as Identity Provider
    PA->>GW: publish resource description (mTLS with revoked certificate)
    GW->>GW: OCSP check: revoked (once no validated proof is cached, SEC-18)
    GW-->>PA: refused
    Note over CAT: within the proof lifetime, or a description already submitted
    PA->>CAT: addSelfDescription or addResource (M10)
    CAT->>IDP: getParticipantStatus of the issuer (m23)
    IDP-->>CAT: OFFBOARDED
    CAT-->>PA: 409 invalidState (503 if the status cannot be read, 409 if the issuer maps to no participant, C22)
    PA->>IDP: CSR or renewal over Tier 2 (storeCSRFromParticipant, requestCredentialsRenewalForParticipant) or Tier 1 (updateParticipantCSR, createCredential) (M4)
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
    alt request not pending (confirmed, cancelled, expired), also when O2 is the requester (A30)
        OB-->>O2: 409 invalidState
    else O2 is the requester
        OB-->>O2: 409 sameOperator, nothing runs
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

The requester or any other operator with IATTR_M may cancel a pending request (`POST .../cancellation`); a pending request expires after 3 working days (F3), computed as in §6 (A36). A request that is not pending answers `409 invalidState` before the check of who confirms, so its own requester gets `invalidState` too (A30). An error after the Offboarding mark ends the forced attempt INTERRUPTED, as in §4.7; the repeat is an ordinary repeat (AD-04) and ends COMPLETED. The forced attempt keeps the request, the reason and both operators, so the record shows that the contract or catalogue check was overridden and by whom. No new role is added: both operators hold IATTR_M (decision 3).

## 5. Interfaces

| # | Caller | Called | Operation | Kind | Owner | OpenAPI |
|---|---|---|---|---|---|---|
| I1 | Participant list UI (operator token) | Offboarding service | `POST /v1/participants/{participantId}/offboardings` with the mandatory `reason` (m28, V1) | New, Tier 1 | Offboarding service | [openapi/offboarding-v1.yaml](openapi/offboarding-v1.yaml) |
| I2 | Participant list UI | Offboarding service | `GET /v1/participants/{participantId}/offboardings/{offboardingId}` | New, Tier 1 | Offboarding service | same |
| I15 | Participant list UI (operator token) | Offboarding service | Forced off-boarding with four eyes (AD-20): `POST /v1/participants/{participantId}/forcedOffboardingRequests` (createForcedOffboardingRequest), `GET` the same path with `states` (listForcedOffboardingRequests), `POST .../forcedOffboardingRequests/{requestId}/confirmation` (confirmForcedOffboardingRequest), `POST .../forcedOffboardingRequests/{requestId}/cancellation` (cancelForcedOffboardingRequest) | New, Tier 1 | Offboarding service | same |
| I3 | Offboarding service (service token, scope `participant:read`) | Identity Provider | `GET /tier1/v2/participants/{participantId}` (adds `status`, `agents` with their Tier 2 FQDN and the status of their latest credential (AD-19, m15) and `participantRoles`, provider and/or consumer, derived from the participant's identity attributes in the Security Attributes Provider through the mapping table below (S2, refined by AD-22, decision 10)); the list `GET /tier1/v2/participants` (listParticipants) returns `status` per item and gains the filter `statuses` (C15) | Changed, existing | Identity Provider | [openapi/identityprovider-tier1-v2-offboarding-changes.yaml](openapi/identityprovider-tier1-v2-offboarding-changes.yaml) |
| I4 | Offboarding service | Identity Provider | `PUT /tier1/v2/participants/{participantId}/status` | New, service to service | Identity Provider | same |
| I5 | Offboarding service | Identity Provider | `GET /tier1/v2/participants/{participantId}/credentials?status=VALID`, then `?status=SUSPENDED`: the filter takes one status and the list is paged (default 10, maximum 100), so each is read with pageSize 100 until a page comes back short (M3). To tell NOT_APPLICABLE from NOT_POSSIBLE (A18, F6) the same list is also read for the other statuses (REVOKED, EXPIRED), with the same call and the same exchanged operator token, never a second scope; the participant never held a credential only when every list is empty (A40) | Existing, unchanged | Identity Provider | published `identityprovider-tier1-v2.yaml` |
| I6 | Offboarding service | Identity Provider | `PATCH /tier1/v2/credentials/{credentialId}` with `SUSPENDED` (AD-23) or `REVOKED`, and the `reason` the published body requires: "Off-boarding attempt {offboardingId}: suspended after the Offboarding mark" or "Off-boarding attempt {offboardingId}: revoked" (M3). Immediately before each revocation the service reads the credential's status: a credential found REVOKED is skipped and not counted; a credential counts in `revokedCredentials` only when it was read as not revoked and the PATCH answered 200 (A25) | Existing, unchanged (SA03.01) | Identity Provider | published `identityprovider-tier1-v2.yaml` |
| I7 | Participant, GA operator | Identity Provider | Tier 1: `POST .../credentials` (also the manual renewal behind the Renew action), `PUT .../csr`, automatic renewal, `PATCH /credentials/{credentialId}` from SUSPENDED to VALID; Tier 2, the channel participants use: `PUT /csr` (storeCSRFromParticipant), `POST /credentials/renew` (requestCredentialsRenewalForParticipant), `PATCH /credentials` (updateCredentialFromParticipant) (M4) | Existing, gains `409 invalidState` when not Active; the CSR needs a dNSName that can be recorded, under an allowed suffix, else `400`, and not another participant's, else `409` (C16, refined by m9 and M16) | Identity Provider | changes files: [Tier 1](openapi/identityprovider-tier1-v2-offboarding-changes.yaml), [Tier 2](openapi/identityprovider-tier2-v2-offboarding-changes.yaml) |
| I8 | Offboarding service | Catalogue | `GET /v1/participants/{participantId}/activeResourceDescriptionSummary`; a participant id that cannot be translated to an issuer id answers `409 invalidState`, never 0 (AD-08, decision 9) | New, service to service | Catalogue | [openapi/catalogue-active-resource-descriptions-v1.yaml](openapi/catalogue-active-resource-descriptions-v1.yaml) |
| I9 | Catalogue; since 5 Dec 2026 also the Simpl policy extension of every EDC connector (AD-26 (b), O11) (service token, scope `participantStatus:read`) | Identity Provider | read the issuer's status in addSelfDescription and addResource (M10) with the new status-only read `GET /tier1/v2/participants/{participantId}/status` (getParticipantStatus, m23); the Catalogue finds the Identity Provider id of an issuer through the issuer's credential subject, the reverse of the A3 mapping (S8); the status cannot be read: `503`, the issuer maps to no participant: `409` (C22) | Changed: new status-only operation; the two fc-service operations gain 409 and 503 | Identity Provider, Catalogue | changes file (I3); [catalogue file](openapi/catalogue-active-resource-descriptions-v1.yaml) (addSelfDescription, addResource) |
| I10 | Offboarding service (GA credential; no Tier 1 token is sent, m4) | Contract Manager on each participant agent whose latest credential is Valid (C4, refined by O1, assumed 5 Dec 2026) | `GET /v1/activeContractSummary`; ABAC on the built-in, non-assignable identity attribute GOVERNANCE_AUTHORITY (C23, refined by decision 11; O2 assumed 5 Dec 2026); host name and address checked before the call and the server certificate must be one of the participant's credentials (AD-25, M16); runs on every participant agent only after the enabler OFFB-30 (M15, O5) | New, Tier 2 mTLS | Contract Manager | [openapi/contractmanager-active-contracts-v1.yaml](openapi/contractmanager-active-contracts-v1.yaml) |
| I11 | Contract Manager | EDC Connector Adapter, then EDC connector (same agent) | query contract negotiations by state, through the adapter as the reuse catalogue asks (M14) | **New work**: the Contract Manager has no client for it today; whether the adapter offers the query is open (O4) | EDC Connector Adapter | to be confirmed with the contract-billing owners (O4) |
| I13 | Offboarding service | Users and Roles | for each Tier 1 user id that Onboarding recorded for the participant (I14): `GET /users/{userId}` (getUserById), then `PUT /users/{userId}` (updateUserById) with the user as read and `enabled: false`, because updateUserById replaces the whole user (username, firstName, lastName, email and enabled are required, roles unchanged) (M1); called with the Offboarding service's own token with the new scope `user:disable`, and the operator's user id passed for the record in the request header `X-Simpl-Operator-Id` on getUserById and updateUserById; the header is for the audit trail only and grants nothing (A27). With that scope Users and Roles accepts only the reads and a PUT whose body equals the user as stored except `enabled` false; anything else gets 403. No search by organisation (AD-21, decisions 1 and 2; replaces C11) | **Changed**: new scope `user:disable` on updateUserById, getUserById and searchUsers by `email` (backfill of I14) | Users and Roles | published `usersroles-tier1-v2.yaml`, plus this change |
| I14 | Offboarding service | Onboarding | `GET /v1/participants/{participantId}/tier1Users`: the Tier 1 user ids that Onboarding created for the participant, recorded at onboarding or by the one-time backfill (by `email` = `applicantEmail`, F5); service token, scope `tier1Users:read` | **New**, service to service; Onboarding records the user ids it creates (decision 1) | Onboarding | to be added to the Onboarding OpenAPI (not written here; shape in §6) |
| I12 | Offboarding service | Notification Service | Kafka topic `notifications`, message `EmailNotification` as published: `channel` email, `to` the `applicantEmail`, `subject` and `message` rendered by the Offboarding service from the step 5 e-mail texts, no `cc`; the attempt id is in the body (C13, U6, decision 6) | Existing, unchanged; the Notification Service is newly deployed on the GA agent (A14, m35) | Notification Service | [asyncapi/offboarding-v1.yaml](asyncapi/offboarding-v1.yaml) (what the Offboarding service publishes), on the published `asyncapi.yaml` of the Notification Service |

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

Every new or changed HTTP interface follows the style of the decided Onboarding OpenAPI: errors as RFC 9457 `application/problem+json` with exactly `type`, `title`, `status`, `detail`, `instance` (D4); the D5 order of checks (401, 403, 413, 415, 406, 400, 404, 409, 400 preconditionNotMet, 5xx); URN problem types `urn:problem-type:simpl:<api>:<type>`; a wrong HTTP method answers `405` with the problem type `methodNotAllowed` in the same form (A31); lowerCamelCase paths and properties; major version in the path, `info.version` with major and minor (API-24, API-27, API-31, API-32). Exception for the Identity Provider (decision 7): only the answers that off-boarding adds use the D4 form (schema `D4Problem`, so it does not clash with the published `Problem`): every answer of the new updateParticipantStatus, the new 409 answers and the new 400 answers of C15 and C16. Every answer that exists today keeps the published form. The Simpl-wide gap in problem types stays a guideline issue; it is not cleaned up in the Identity Provider here.

## 6. Mechanisms

- **Role and tokens** (refined by m4 and m29). The operator's Keycloak token is validated by the Tier 1 gateway and again by the Offboarding service (defence in depth, D26 style, ARCH-31); the gateway route for the Offboarding API also requires role IATTR_M (SEC-12), and an alert rule fires on repeated 403 answers of offboardParticipant and the forced operations (OWASP-10). Only role `IATTR_M` may off-board (A7). Token per call: I1, I2 and I15 carry the operator's token (authorization code flow, audience of the Offboarding service). I3 uses a service token with scope `participant:read`, I4 one with `participant:offboard` (both given to the offboarding-be client only, m22), I8 one with `resourceDescription:read`, I13 one with `user:disable` (the operator's user id passed for the record in the header `X-Simpl-Operator-Id`, A27; operators keep IATTR_M only and do not need T1UAR_M, decision 2, refines C11), I14 one with `tier1Users:read`; the Catalogue's I9 uses `participantStatus:read`. The suspension and revocation calls (I5, I6) keep the operator as the subject (A12): the Offboarding service exchanges the operator's token for one with the Identity Provider's audience (OAuth 2.0 token exchange, RFC 8693), so the operator's own token is never forwarded to another component; that the realm allows token exchange (Keycloak 26.2 and later) is assumed (O6, 5 Dec 2026) and is to be checked with the IAA owners before go-live; if it does not, the operator's token is issued with the Identity Provider in its audience, as configuration. I10 carries no Tier 1 token at all: the HTTP client sends no Authorization header to participant hosts, only mTLS with the GA's credential and the ephemeral proof (m4). D4, D5 and D26 are decisions of the Onboarding API that are still provisional; D26 covers the end-user operations only, and the service tokens above are a recorded deviation from it (AD-15). Token lifespan (O9, assumed until the IAA owners answer): the production realm keeps a short access-token lifespan (5 minutes, the Keycloak default); the test realm gets a second client with a lifespan of 5 seconds and a way to issue a token with another audience and another issuer, so the checks of expiry, audience and issuer can be proven from outside (SEC-12, OFFB-2 AC4). This is test setup, not a product change.
- **One attempt at a time** (refined by M6). The Offboarding service holds a lock per participant while an attempt runs; a second attempt gets `409 resourceInUse` (AD-16). The lock is kept in the shared store, so it holds across instances, and expires after 120 seconds, twice the deadline of the whole call, so a crashed instance cannot block the participant for good (C19). The lock carries an owner token: only the attempt that took it can release it, so an attempt that outlived its lock cannot release another attempt's lock. The store allows at most one end entry with result COMPLETED or FORCED, and one e-mail outbox entry, per participant (unique constraint), so two runs can never both complete or both send the e-mail (M6). When an attempt outlived its lock and a second attempt also reaches the end, the second ends INTERRUPTED, the status stays OFFBOARDED and no second e-mail is sent; its end entry and log line carry the reason "another attempt completed first" (A39; whether the answer shows it as a member is A42).
- **Agents asked** (refined by O1, assumed 5 Dec 2026). The contract check asks every distinct tier2Fqdn of the participant whose latest credential is Valid. An agent whose latest credential is Suspended cannot be reached, because a Suspended certificate does not pass mTLS (O1, refines decision 5); an agent with only Revoked or Expired credentials cannot act over Tier 2 (C4). Neither is asked. Such an agent may still hold contracts, so a recorded agent that is not asked makes the check NOT_POSSIBLE, and so does a participant with a credential in any status and no agent left to ask (decision 3, AD-09); only the forced off-boarding remains for that participant (AD-20). The checks run before the Offboarding service suspends anything (AD-03), so its own suspension never takes an agent out of the check; only an agent suspended before the off-boarding is affected. O1 is to be checked with the IAA owners before go-live. At most 20 agents are asked per attempt (configuration, 20 by default): the first 20 whose latest credential is Valid, in the order of the agent list, are asked and their outcomes recorded; when there are more, the contract check is NOT_POSSIBLE for the rest, so such a participant can only leave through the forced off-boarding. No agent is ever skipped silently (A28, OB-R08).
- **Outbound calls to participant hosts** (AD-25, M16, OWASP-11). The tier2Fqdn values come from participants' CSRs, so they are checked twice. At CSR time the Identity Provider accepts only a host name under one of the allowed suffixes of the data space (configuration, a list that must not be empty), not an IP literal, not localhost, and not recorded for another participant (`409 resourceInUse`). Before each call the Offboarding service checks the host name against the same list, resolves it, refuses loopback, link-local, private and the GA's own address ranges, and connects to the address it checked (no second resolution, against DNS rebinding). The agent's server certificate must be one of the participant's own credentials (its public key hash equals the credentialId of one of the participant's agents); otherwise the agent is not trusted and the check is NOT_POSSIBLE. A failed address check is NOT_POSSIBLE as well, and is not retried. Each agent host has its own certificate and credentialId; agents and the per-agent circuit breaker are keyed by tier2Fqdn, the address that is called, and the credentialId serves only this binding check (A34). Which function the Identity Provider uses for the credentialId is assumed until its owners answer (O8): the published CredentialId limit of 64 characters stays (M2); if no function is named by go-live, a form that fits 64 is used (for example 'z' plus base58btc of the SHA-256 multihash, 47 characters), and M2, AD-25 and the factory decision D104 change together. The contract check call carries no participant id and no correlation header (AD-18); a test tells participants apart by giving each its own agent host (A41).
- **Time limits, retries, circuit breaker** (refined by M6). Each check has a time limit and a bounded retry for transient errors (ARCH-33); calls to participant agents go through a circuit breaker (ARCH-34, CODE-46). Any answer other than 200 with a body that matches the schema makes the check Not possible (OB-R08, C5): for example a timeout, an open circuit, a TLS failure, a 4xx or 5xx answer, or a malformed body. Transient, and retried: a timeout, a connection failure and the answers 502, 503 and 504; not retried: 500, 4xx, a TLS failure, an open circuit and a failed address or certificate check (C7, AD-25). Values (A22, refined by M6, V3 proposed): 10 seconds per call, two retries after waits of 1 and then 2 seconds (at most 33 seconds per agent). The circuit breaker per agent (keyed by tier2Fqdn, A34) opens after 5 failed calls in a row and stays open for 60 seconds (C28 of step 4, accepted 4 Dec 2026). All agents and the Catalogue are called in parallel; the checks end 30 seconds after the call started, and a check without an answer then is Not possible and the attempt ends Stopped (C6). The whole call, the change steps included, ends 60 seconds after it started (A22): a change step still running then is abandoned and the attempt ends INTERRUPTED, which the repeat finishes. The Tier 1 gateway's time limit for `offboardParticipant` and `confirmForcedOffboardingRequest` is 70 seconds, so the gateway never cuts off an answer the service still gives; the UI waits at most 75 seconds, then reads the participant's status again (U4).
- **Attempt record** (refined by M5, m24, m27). One record per attempt that runs the checks, kept as append-only entries that are never changed (AD-12, AD-24): who (user id from the token), when (requested, finished), which participant, the operator's reason (m28), result (Completed, Stopped, Interrupted or Forced), the outcome of each check, how many credentials were revoked (`revokedCredentials`) and how many revocations failed (`failedRevocations`), which Tier 1 accounts were disabled (`disabledUserIds`, with their number `disabledAccounts`, C10, decision 1) and how many could not be disabled (`failedAccounts`), for a forced attempt the request with requester, confirmer and reason (`forcedRequest`), and for an attempt that ended Interrupted because another attempt completed first the reason `interruptionReason` (A39, A42). A Stopped attempt is written in one go. An attempt that passes its checks gets a start entry before the Offboarding mark (operator, time, reason, check outcomes) together with a held outbox entry; if that write fails, the answer is `503` and nothing changes. The end entry and the release of the outbox entry are written in one transaction. A recovery job closes attempts whose end entry is missing once their lock has expired: it reads the participant's status back and writes the end entry (Offboarded gives Completed or Forced and releases the e-mail; anything else Interrupted and drops it), marked `recovered` with counts 0, because they are not known (V2). Refused calls (400, 401, 403, 404, 405, 406, 409, 413, 415) create no attempt: they are written to the log only, with a correlation id (A19, S5, C25). So do error answers before any change: `503` when the start entry cannot be written or the Offboarding mark cannot be set (C8, refined by M5), `500` for an unexpected error before the mark; a start entry already written is then closed as void. After the Offboarding mark every error ends the attempt as Interrupted and is recorded (C9). Two cases answer `503 dependencyUnavailable` all the same (A38): (a) setting OFFBOARDING fails and reading the status back fails too; the start entry stays open, and the recovery job reads the status again and closes it (as void when the participant is still Active, otherwise as recovered); (b) the store is lost after changes were made, so the end entry cannot be written; the answer is `503`, not `201`, because the record does not exist yet: the recovery job writes it as recovered and releases the e-mail then, and the operator reads the status or repeats. A repeat after recorded passed checks is safe (V2). Integrity (m27): the full record (every member above) also goes into the structured log line sent to central logging (CODE-30, SEC-11, OWASP-10), as a nested JSON object under the member `offboarding` with every member of the record as its own field, never as a serialised string (A26), so a changed record can be found by comparison and alerts and searches can use the members; the database role of the service may insert entries but not update or delete them. Personal data: only the operator's user id and the reason text (CODE-32). Retention (m24): attempt records are kept for the retention period the governance authority configures for audit data; once an e-mail is SENT, its recipient and body are deleted from the outbox entry, keeping the attempt id and the state. Recovery is tested by pausing or restarting the service from the outside; the service has no fault hook and no test-only switch, and the criteria that need a forced internal fault are covered by the service's own tests (A35).
- **Suspension right after the mark** (AD-23, decision 4). Once the participant is Offboarding, the Offboarding service suspends every Valid credential in one step, before the first revocation, with the existing credential status change (I6, SUSPENDED). Every credential is tried; a failed suspension does not stop the flow, because the revocation that follows covers the same credential, and if that fails too the attempt ends INTERRUPTED. Reactivation of a suspended credential is already refused in Offboarding (AD-06).
- **After a failed revocation** (decision 8). Every Valid or Suspended credential is tried, also after a failure. If any revocation failed, the account step and OFFBOARDED are skipped and the result is INTERRUPTED, with exact counts. The account step works the same way: every recorded user id is tried, and if any failed OFFBOARDED is skipped.
- **Tier 1 accounts** (AD-21, decisions 1 and 2, refined by M1). The accounts disabled are exactly the Tier 1 user ids that Onboarding recorded for the participant (I14). For each, the Offboarding service reads the user (getUserById) and writes it back whole with `enabled` false and every other member unchanged, because updateUserById replaces the user and requires username, firstName, lastName, email and enabled; roles are sent as read, so none is dropped. A user already disabled counts as done and is not counted as disabled; an id that Users and Roles no longer knows (404) counts as done and is not counted either. A participant without recorded ids has no account to disable; disabledAccounts is 0. Shape of the Onboarding answer: `participantId`, `userIds` (array of user ids), `recordedBy` (ONBOARDING or BACKFILL). Disabling a user does not end its sessions or the access tokens already issued; that delay is a known limit (§9, m26).
- **Forced off-boarding** (AD-20, decision 3). A forced request needs a reason (20 to 2000 characters, not only spaces) and the latest attempt of the participant must have ended STOPPED with at least one NOT_POSSIBLE check and no FAILED check (F2). A request is PENDING until a second operator with IATTR_M confirms it (F1), anyone with IATTR_M cancels it, or it expires after 3 working days (F3). The expiry is computed in the zoned date and time of the governance authority agent: the request's local time of day on the third working day (Monday to Friday) after the request; a request made on a Saturday or Sunday counts from the next Monday at 00:00; a change of summer time keeps the local time of day, so a day of the span can be 23 or 25 hours long; public holidays are not counted until the governance authority gives a list (A36). Only one request per participant can be pending. A confirmation of a request that is not pending answers `409 invalidState` before `409 sameOperator` (A30). The confirmation takes the per-participant lock and runs the checks again: a FAILED check stops it (STOPPED); otherwise the flow of §4.1 runs and the result is FORCED (F4). The request, the reason and both user ids are kept with the attempt. Every refused call is written to the log only, as for the off-boarding itself (A19).
- **E-mail.** After the status is Offboarded, the Offboarding service writes an `EmailNotification` to its outbox; a relay publishes it on `notifications` (transactional outbox). A failed e-mail does not undo the off-boarding; it is retried and its state is visible on the attempt (A13, A14). A participant without `applicantEmail` is still offboarded: no message is written and the attempt shows notification `NO_ADDRESS` (C12). The relay publishes at least once: after a crash between publishing and marking the entry the participant may get the e-mail twice, which is accepted; the message carries the attempt id so a duplicate can be traced (C13). The Offboarding service renders the subject and the plain-text body itself, in English (U11), from the step 5 e-mail texts (`offb.email.*` in `05-ux-ui/texts.json`), and sends them in the `EmailNotification`; the Notification Service only delivers. The message is the plain published `EmailNotification` (decision 6): `channel` email, `to` the `applicantEmail`, `subject` and `message` rendered, no `cc`; the attempt id is in the body (the reference line). It is described in [asyncapi/offboarding-v1.yaml](asyncapi/offboarding-v1.yaml). A FORCED attempt sends the same e-mail as a COMPLETED one. The placeholders come from: the participant record (organisation, participant id, I3); the attempt (id, and `finishedAt` as the date, written out in English, for example "4 December 2026", in the time zone of the governance authority agent, U16); and three configuration values of the Offboarding service: the data space name, the governance authority's name and its contact address (U6, refined by m10: the name is configuration, so no call has to find the participant with `isAuthority` true). Every placeholder is cleaned before rendering: control characters (CR, LF and the rest) are removed and the value is cut to 255 characters, so nothing in a participant's data can add a header or a line to the message (m25, OWASP-04). SENT means the message was handed to Kafka; delivery to the mailbox is not visible to the Offboarding service (m35).
- **No new credentials** (refined by M4 and m19). The Identity Provider checks the participant status before it creates a credential (also the manual renewal behind the Renew action), accepts a CSR, renews automatically or reactivates a suspended credential, on Tier 1 and on the Tier 2 operations participants use (storeCSRFromParticipant, requestCredentialsRenewalForParticipant, updateCredentialFromParticipant). Anything but Active gives `409 invalidState` (OB-R06, OB-R07). The status change and every one of these operations take the same lock on the participant record, and the status is read inside it, so no credential is issued after Offboarding is set (m19).
- **Drafts (OB-R10)** (refined by M10, m21). Two layers: a revoked certificate fails the OCSP check at the GA Tier 2 gateway once no validated proof is cached, so the offboarded agent cannot submit; and the Catalogue refuses, in its existing operations addSelfDescription and addResource, to publish a description or a new version whose issuer is not Active, which covers the proof lifetime and descriptions already submitted. fc-service has no approval step today; the refusal applies to approval only if the proposed approval step of BP05B (5B.5.13) is built. Fail closed: when the Identity Provider cannot be read the Catalogue refuses with `503 dependencyUnavailable`, and when the issuer maps to no participant with `409 invalidState` (C22). The Catalogue also refuses any change that would make a description of an issuer that is not Active active again (m21).
- **Connector enforcement** (AD-26, OB-R17). Two locks. The suspended or revoked credential fails the OCSP check on connector protocol traffic (assumed, O10). Independently, every connector's Simpl policy extension reads the counterparty's participant status from the Identity Provider (I9) and refuses a counterparty that is not Active with `403` before it answers or sends anything. Status answers are cached at most 5 minutes, which gives the bound of OB-R17; the status itself changes in the same call that sets it (AD-02), so there is no other delay. The status read has a time limit of 2 seconds (configuration); when it fails, the connector refuses at once. This is a new dependency of every connector on the Identity Provider: an outage refuses new exchanges with counterparties not in the cache (ADR-001 §6).

## 7. Conceptual model (for the CDM, API-01, DATA-01)

```mermaid
classDiagram
    class Participant {
        id
        organization
        applicantEmail
        isAuthority
        status: ACTIVE | OFFBOARDING | OFFBOARDED
        statusChangeTimestamp
        participantRoles: PROVIDER | CONSUMER (1..2)
    }
    class ParticipantAgent {
        tier2Fqdn
        credentialId
        credentialStatus
        registrationTimestamp
    }
    class Credential {
        credentialId
        status: VALID | SUSPENDED | REVOKED | EXPIRED
        issuanceDate
        expiryDate
    }
    class Offboarding {
        id
        requestedBy
        requestedAt
        finishedAt
        reason
        result: COMPLETED | STOPPED | INTERRUPTED | FORCED
        revokedCredentials
        failedRevocations
        disabledAccounts
        disabledUserIds
        failedAccounts
        notification: NOT_APPLICABLE | QUEUED | SENT | NO_ADDRESS
        recovered
        interruptionReason: ANOTHER_ATTEMPT_COMPLETED
    }
    class ForcedOffboardingRequest {
        id
        state: PENDING | CONFIRMED | CANCELLED | EXPIRED
        reason
        basedOnOffboardingId
        requestedBy
        requestedAt
        expiresAt
        confirmedBy
        cancelledBy
    }
    class CheckOutcome {
        check: ACTIVE_CONTRACTS | ACTIVE_RESOURCE_DESCRIPTIONS
        outcome: PASSED | FAILED | NOT_POSSIBLE | NOT_APPLICABLE
        activeCount
    }
    Participant "1" -- "0..*" Credential : holds
    Participant "1" -- "0..*" ParticipantAgent : runs
    ParticipantAgent "0..*" -- "1" Credential : latest credential
    Participant "1" -- "0..*" Offboarding : is subject of
    Offboarding "1" -- "0..2" CheckOutcome : records
    Participant "1" -- "0..*" ForcedOffboardingRequest : is subject of
    ForcedOffboardingRequest "0..1" -- "0..1" Offboarding : confirmed as
```

The full CDM is delivered with the OpenAPI (API-01); this diagram is its starting point (A20). The names are those of the OpenAPI files (m5): the attempt is the `Offboarding` schema, the participant members are those of the Identity Provider changes file, the credential members those of the published Identity Provider API. A repeated attempt on a participant in Offboarding records no check outcome (AD-04), hence 0..2 (C24); disabledAccounts was added after C10. failedRevocations, disabledUserIds, failedAccounts, the result FORCED and ForcedOffboardingRequest were added after the validation (decisions 1, 3 and 8); reason, recovered, ParticipantAgent with credentialStatus, notification and activeCount after round 2 (m5, m15, m28, M5).

## 8. Architecture decisions

AD-01 to AD-23 are approved (with the refinements named in each row); AD-26 (5 Dec 2026, from the demo finding) is proposed and awaits validation; AD-24 and AD-25 and the refinements marked with M or m ids come from round 2 of the validation and await the approver together with V1 to V6. Level names follow the specification levels of the spec factory.

| Id | Decision | Level | Guideline ids | Requirements | Open question |
|---|---|---|---|---|---|
| AD-01 | A new **Offboarding service** on the GA agent orchestrates the flow and owns the attempt records. It realises the existing "Offboarding" business service of the capability map. Alternative rejected: putting the flow inside the Identity Provider (would mix credential management with contract and catalogue checks). | design | ARCH-02, ARCH-04, ARCH-24, ARCH-25, ARCH-26 | OB-R01 to OB-R05 | |
| AD-02 | The participant **status** (Active, Offboarding, Offboarded) is a new attribute of the participant in the **Identity Provider**, the owner of the participant record and the participant list. Only the Offboarding service may change it (scope `participant:offboard`). | l1 | DATA-07, ARCH-30, SEC-05 | OB-R05 to OB-R07, OB-R15 | A7 |
| AD-03 | **Order**: role, body, participant exists and is Active, lock (D5 order, m18), all applicable checks (all run, results collected), start entry (AD-24), then Offboarding, suspend every Valid credential (AD-23), revoke every credential (each one tried), disable the recorded Tier 1 accounts (AD-21), then Offboarded. A failed revocation skips the accounts and Offboarded; a failed account skips Offboarded; the result is then Interrupted with exact counts (decision 8). A failed or impossible check stops before any change. A failure to set Offboarding, confirmed by reading the status back, counts as before any change: `503`, no attempt (C8, refined by M5). After the Offboarding mark every error ends the attempt as Interrupted and is recorded; the start entry written before the mark makes sure of that even after a crash (C9, refined by M5, AD-24). | l1 | ARCH-18 | OB-R02 to OB-R05, OB-R07, OB-R08 | A9, C8, C9, M5, m18 |
| AD-04 | **Repeat**: an attempt on a participant in Offboarding skips the checks (they passed and are recorded, or a forced attempt overrode them) and continues: it suspends any credential still Valid, revokes, disables the accounts; every step is idempotent. Refined by M5 and m22: the checks are skipped only when the store holds an attempt of this participant whose checks all passed (PASSED or NOT_APPLICABLE) or a confirmed forced request; status Offboarding alone is no proof. Without such a record the checks run; a failed check gives STOPPED and the participant stays Offboarding. Each credential's status is read just before its revocation: one found REVOKED is skipped and not counted (A25). | l1 | ARCH-33 | OB-R07 | A10, M5, m22 |
| AD-05 | **Reuse the Identity Provider's revocation** (existing credential status change to Revoked, EJBCA behind it, SA03.01). Valid and Suspended credentials are revoked; Revoked and Expired ones are left. Every credential is tried, also after a failure (decision 8). The participant's Tier 1 accounts on the GA agent (for example the onboarding applicant account) are disabled through Users and Roles (A8, approved 4 Dec 2026). Refined by the validation (decisions 1 and 2): the accounts are exactly the user ids that Onboarding recorded for the participant (AD-21, I14), never found by organisation name; they are disabled with the Offboarding service's own token with scope `user:disable` (I13), by reading each user and writing it back whole with `enabled` false (M1). The credential list is read per status and in full before the first change, and every status change sends the reason the published body requires (M3). A failure to disable one makes the attempt Interrupted, like a failed revocation, and the off-boarding is repeated (S1). The attempt records the disabled user ids, not only their number (disabledUserIds, disabledAccounts, C10). Signing credentials stay out. Nothing new is built for revocation. | design | ARCH-04, reuse: certificate-authority | OB-R05, OB-R06 | A8, A12, A15, C10, C11 (replaced by AD-21) |
| AD-06 | The Identity Provider **refuses new credentials** (create, CSR, manual and automatic renewal, reactivation) for a participant not Active, with `409 invalidState`, on Tier 1 and on the Tier 2 operations the participant's agent uses (storeCSRFromParticipant, requestCredentialsRenewalForParticipant, updateCredentialFromParticipant; M4). The manual renewal is createCredential for a participant with a renewal request; updateCredential renews nothing (M4). Revoking stays allowed in every status; suspending is not refused by the API (a suspended credential is revoked by the off-boarding all the same). The participant list follows this (U8): for a participant in Offboarding, Revoke stays available (it helps the off-boarding) and Suspend, Re-activate and Renew are disabled with a reason; for an Offboarded participant, every credential is revoked, so Revoke, Suspend, Re-activate and Renew are all disabled with a reason. | contract | API-12, OWASP-02 | OB-R06, OB-R07 | U8 |
| AD-07 | **Contract check**: a new read-only Tier 2 operation on the **Contract Manager** of each participant agent. The GA calls it with its own credential over mTLS; the participant side allows only the governance authority (ABAC). The ABAC rule allows a caller whose Tier 2 credential and ephemeral proof carry the identity attribute GOVERNANCE_AUTHORITY, and refuses every other caller (C23, refined by decision 11). GOVERNANCE_AUTHORITY is a built-in identity attribute of the Security Attributes Provider that only the governance authority holds and that cannot be assigned to anyone else; non-assignable is essential, otherwise anyone who hands out attributes could read every participant's contract counts. That the ephemeral proof carries it is assumed (O2, 5 Dec 2026) and is to be checked with the IAA owners before go-live. The rule is set as configuration of the participant's Tier 2 gateway, not as a published OpenAPI extension. It counts agreements not Terminated and asks the EDC Connector Adapter of its agent for negotiations not Finalized or Terminated; the Contract Manager has no client for this today, so it is new work, and whether the adapter offers the query is open (M14, O4). The operation has to run on every participant agent, behind its Tier 2 gateway with the ABAC rule: an enabler for every participant (M15, OFFB-30, O5). The connector's negotiation state names stay open (C1), and so does the handling of expired contracts (C2). | design | SEC-06, SEC-10, SEC-15, SEC-20, ARCH-13, ARCH-30, reuse: dataspace-connector | OB-R02, OB-R09, OB-R14 | A2, A3, A5, C1, C2, C23, O4, O5 |
| AD-19 | **Agent addresses** (A2, approved 4 Dec 2026): the **Identity Provider** records every agent of a participant with its Tier 2 FQDN, taken from the subjectAltName (dNSName) of the certificate signing request when a credential is issued; the CSR must carry exactly one dNSName that is a valid host name, else `400 invalidInput` (C16). Refined by m9 (V5 proposed): with several dNSNames the one equal to the subject's CN is recorded, and only "no dNSName that can be recorded" is refused; and by M16 (AD-25): the host name must be under an allowed suffix of the data space and not recorded for another participant (`409 resourceInUse`), OWASP-11. The agent entry carries the status of its latest credential (m15). Tier 2 FQDNs are compared and stored in lower case (C27 of step 4, accepted 4 Dec 2026). One agent entry per tier2Fqdn, pointing to the latest credential: a renewal or a new credential for the same FQDN updates the entry instead of adding one (C4). Existing credentials are backfilled from the issued certificates: the migration reads Valid and Suspended credentials only; a certificate without a dNSName gives no agent and is listed in a migration report, so the participant can be asked to install a new credential before it is off-boarded (C17). The Offboarding service reads the agents with the participant (I3) and runs the contract check on every agent whose latest credential is Valid (C4, refined by O1, assumed 5 Dec 2026); a participant with a credential but no recorded agent makes the check Not possible, and so does a recorded agent that is not asked (decision 3, AD-09). A participant that never held a credential has no agents (A18). | design | SEC-06, SEC-15, SEC-20, ARCH-13, OWASP-11 | OB-R02, OB-R08, OB-R14 | A2, A18, C4, C16, C17, V5, M16 |
| AD-08 | **Resource description check**: a new read-only operation on the GA **Catalogue**, implemented on its existing self-description query (filters `issuers` and `statuses`). Fail closed (decision 9, reverses the first half of C21): a participant whose id cannot be translated to an issuer id gets `409 invalidState`, never 0, so the check is NOT_POSSIBLE; the only exception is a participant that the Identity Provider confirms never held a credential (A18), for which the Offboarding service records NOT_APPLICABLE without calling the Catalogue (F6). Whether to count by issuer or by the participant id claim that the SD tooling writes into the description is open with the catalogue owners (O3); the claim is used if they confirm it. Descriptions submitted and waiting for approval are not counted, because they are not published (Q4), and AD-14 stops them from being approved afterwards (C21). | contract | ARCH-04, ARCH-05, reuse: catalogue | OB-R03, OB-R08, OB-R09 | A3, A6, C21, F6, O3 |
| AD-09 | **Fail closed**: timeout, error, open circuit or unreachable agent makes a check Not possible, which stops the off-boarding. Exception (A18, an assumption approved 4 Dec 2026): a participant that never held a credential has no agent to ask; its contract check is Not applicable instead of Not possible. "Never held a credential" means: no recorded agent (AD-19) and no credential in any status (Valid, Suspended, Revoked or Expired) in the Identity Provider (S10). Any answer other than 200 with a valid body makes a check Not possible (C5). A recorded agent that is not asked (latest credential Suspended, Revoked or Expired; Suspended since the O1 assumption of 5 Dec 2026), or a participant with a credential in any status and no agent left to ask, makes the contract check Not possible (decision 3); the recorded way out is the forced off-boarding of AD-20. Over several agents, one that reports active contracts and one that cannot be asked give NOT_POSSIBLE without activeCount, never a partial count (C3). All agents and the Catalogue are called in parallel; a check without an answer when the overall limit of 60 seconds is reached is Not possible and the attempt ends Stopped (C6); refined by M6: the checks end after 30 seconds, the whole call after 60 seconds (AD-16). Retried: timeout, connection failure, 502, 503, 504; not retried: 500, 4xx, TLS failure, open circuit (C7). At most 20 agents are asked (configuration); with more, the check is NOT_POSSIBLE for the rest (A28). "No credential in any status" is read through I5 for every status with the same token (A40). | l1 | ARCH-33, ARCH-34, ARCH-35, CODE-46 | OB-R08 | A22, C3, C5, C6, C7, M6, V3 |
| AD-10 | The off-boarding operation is **synchronous** and creates an attempt resource: `201` with `result` Completed, Stopped or Interrupted and the outcome of each check. A stopped attempt is a recorded business outcome, not an error, and D4 allows no extra members in a problem body, so the failed checks travel in the attempt. Errors that create no attempt (400, 401, 403, 404, 405, 406, 409, 413, 415, 500, 503; two 503 cases after the mark are written later by the recovery job, A38) use problem details (C8, C9, C25, m6). The Tier 1 gateway's time limit for this operation is 70 seconds, above the service's overall limit of 60 seconds (A22, M6); the UI waits at most 75 seconds before it shows that no answer came and reads the status again (U4). | contract | API-11, API-12, API-44, API-45, API-46, API-47, ARCH-28 | OB-R04, OB-R13 | A11, A22, U4, C8, C9, C25 |
| AD-11 | **Who may off-board**: role `IATTR_M`, the role that may revoke credentials in the Identity Provider today. Token checks as in D26; roles from `realm_access.roles`. The Tier 1 gateway route for the Offboarding API requires IATTR_M as well, and repeated 403 answers raise an alert (m29). Every off-boarding carries a mandatory reason (m28, V1 proposed); step-up authentication is not part of the minimum scope. | design | SEC-05, SEC-07, SEC-12, OWASP-02, OWASP-08, OWASP-10, ARCH-32 | OB-R11, OB-R13 | A7, V1 |
| AD-12 | **Attempt record** kept by the Offboarding service, append only, plus a structured log line. The Audit capability does not exist yet; when it does, the record can be forwarded. Refined by round 2: the record is a start entry and an end entry (AD-24, M5); the log line carries the full record, as a nested JSON object under `offboarding` with each member its own field (A26), and the database role cannot update or delete entries (m27); attempt records follow the configured audit retention and the outbox drops recipient and body once SENT (m24). | design | OWASP-10, CODE-30, CODE-32, SEC-11, ARCH-20, ARCH-21 | OB-R13 | A19, m24, m27 |
| AD-13 | **E-mail** through the existing Notification Service (Kafka `notifications`, `EmailNotification`), sent after Offboarded through a transactional outbox. The Offboarding service ships an AsyncAPI file for what it publishes: [asyncapi/offboarding-v1.yaml](asyncapi/offboarding-v1.yaml) (decision 6). It publishes the plain published `EmailNotification` (`channel` email, `to` = `applicantEmail`, `subject` and `message` rendered, no `cc`), with the attempt id in the body. **Deviation from API-65** (MUST CloudEvents 1.0.2): the Notification Service reads the plain JSON message and has no CloudEvents envelope; wrapping it would break delivery. The deviation is accepted for this message and recorded here; aligning the Notification Service with API-65 is outside off-boarding. No `applicantEmail`: the off-boarding completes, no message is written and notification is NO_ADDRESS (C12). Delivery is at least once; the message carries the attempt id, so a duplicate after a relay crash can be traced (C13). The Offboarding service renders subject and plain-text body in English from the step 5 texts and sends them in the `EmailNotification`; it has three configuration values, the data space name, the governance authority's name and its contact address (U6, U11, refined by m10: no call has to find the participant with `isAuthority` true). Placeholders are cleaned of control characters and cut to 255 characters before rendering (m25). The outbox state SENT means handed to Kafka (m35). The date is written out in English in the time zone of the governance authority agent (U16). | design | API-62, API-65 (deviation), reuse: messaging, ARCH-27, OWASP-04 | OB-R12 | A13, A14, A23, C12, C13, U6, U11, U16, m10, m25 |
| AD-14 | **Drafts**: blocked by the revoked certificate at the Tier 2 gateway and, as a second layer, by the Catalogue refusing publication or approval for an issuer not Active. Fail closed: `503 dependencyUnavailable` when the issuer's status cannot be read, `409 invalidState` when the issuer maps to no participant (C22). Refined by M10: the refusal is in the existing fc-service operations addSelfDescription and addResource (listed in the catalogue OpenAPI file); approval is covered only if the proposed BP05B approval step is built. Refined by m21: the Catalogue also refuses to make a description of an issuer that is not Active active again. The status is read with getParticipantStatus (m23). | design | ARCH-31, SEC-17, SEC-18 | OB-R10 | A16, C22, M10, m21 |
| AD-15 | **API style** of the OpenAPI files follows the Onboarding OpenAPI (D4 error format, D5 order of checks, D26 token rules); D4, D5 and D26 are still provisional there (m4), and D26 applies to the end-user operations only: the service tokens and the mTLS operations are a recorded deviation from it (m4). Deviations from API-24 (no apiName in the server path) and API-53, API-20 (statuses, participantRoles) are recorded in the files (m14). with problem types `urn:problem-type:simpl:offboarding:`, `...:identityProvider:`, `...:catalogue:`, `...:contractManager:`. Written in OpenAPI 3.0.3, as guideline API-04 and the Onboarding OpenAPI (approver, A1). In the Identity Provider only the answers off-boarding adds use D4, under the schema name `D4Problem`; existing answers keep the published `Problem` (decision 7, §5). Every path of `offboarding-v1.yaml` declares `405` with the problem type `methodNotAllowed`, because a framework answers 405 for a wrong method whatever the contract says; so D4 (exactly one declared form) stays true (A31). | contract | API-04, API-21, API-24, API-31, API-34, API-40 to API-43, API-45 to API-47 | all | A1 |
| AD-16 | **One attempt at a time** per participant; a second concurrent attempt gets `409 resourceInUse`. The lock is kept in the shared store, so it holds across instances, with an expiry of 120 seconds (twice the overall time limit), which releases a lock left by a crashed instance (C19). Refined by M6: one deadline of 60 seconds for the whole call, change steps included, well below the lock expiry; at the deadline after the mark the attempt ends INTERRUPTED; the lock carries an owner token and only its owner releases it; at most one COMPLETED or FORCED end entry and one e-mail outbox entry per participant (unique constraint). A second attempt that also reaches the end ends INTERRUPTED with the reason "another attempt completed first" in its record (A39). | l1 | ARCH-18 | OB-R07 | C19, M6, V3 |
| AD-17 | **The governance authority itself** (`isAuthority`) cannot be off-boarded: `409 invalidState`. Also enforced by the Identity Provider's updateParticipantStatus (m16, defence in depth, ARCH-31). The UI shows Off-board only when `isAuthority` is present and false (m10). | l1 | ARCH-31 | OB-R01 | A17, m10, m16 |
| AD-18 | **Data minimisation**: the contract check returns counts only, no contract content, parties or ids. The call carries no participant id and no correlation header either (A41). | contract | ARCH-17, ARCH-20 | OB-R02, OB-R04 | A21 |
| AD-20 | **Forced off-boarding with four eyes** (decision 3): when the latest attempt stopped only because a check could not be performed, an operator with IATTR_M may request a forced off-boarding with a mandatory reason; a second operator with IATTR_M, not the requester, confirms it. The confirmation runs the checks again; nothing found active, the flow of §4.1 runs and the result is FORCED. A pending request can be cancelled and expires after 3 working days (F3), in the governance authority's time zone, counted from the next Monday for a request on a Saturday or Sunday, public holidays not counted (A36). A request that is not pending answers invalidState before sameOperator (A30). No new role. Covers dormant participants, credentials from before the migration of AD-19 and the partial case of C4. New operations in `offboarding-v1.yaml` (I15). | design | SEC-05, OWASP-02, OWASP-10, ARCH-18 | OB-R08, OB-R13, OB-R16 | F1, F2, F3, F4 |
| AD-21 | **Tier 1 accounts by recorded user ids** (decisions 1 and 2): Onboarding records the Tier 1 user ids it creates, linked to the participant, and serves them to the Offboarding service (I14). A one-time backfill fills them for participants onboarded before this change, by the `email` filter of searchUsers with the `applicantEmail`, never by organisation name (F5). The Offboarding service disables exactly those ids through Users and Roles with its own token and the new scope `user:disable` (I13), and records the ids. Changes in two other components: Onboarding (record and serve the ids, backfill) and Users and Roles (the scope). | design | ARCH-04, SEC-05, CODE-32 | OB-R05, OB-R06 | A8, C10, C11, F5 |
| AD-22 | **Participant roles from identity attributes** (decision 10): `participantRoles` on the participant read is derived from the participant's identity attributes in the Security Attributes Provider, through the mapping table of §5; an attribute not in the table, or no attribute, gives both roles, so both checks run. | l1 | DATA-07, SEC-06 | OB-R14 | A4, S2 |
| AD-23 | **Suspend right after the mark** (decision 4): once the participant is Offboarding, every Valid credential is suspended in one step, before the first revocation. An interrupted attempt therefore leaves no usable credential, which keeps the Q5 window bounded; reactivation is already refused in Offboarding (AD-06). A Suspended certificate is assumed not to pass mTLS (O1, assumed 5 Dec 2026, to be checked with the IAA owners before go-live). The order needs no change for that: the checks already run before the start entry, the mark and the suspension, so the Offboarding service never has to ask an agent it has just suspended. The alternative order of decision 5 (mark, contract check, suspend, revoke) is not needed. | l1 | ARCH-18, SEC-17 | OB-R05, OB-R07 | O1 |
| AD-24 | **Start entry and recovery** (M5): before any change the Offboarding service writes a start entry of the attempt (operator, time, reason, check outcomes) and holds the e-mail outbox entry; if it cannot, the answer is `503` and nothing changes. The end entry and the release of the outbox entry are written in one transaction. A lost answer on a status change is read back from the Identity Provider, never taken as "nothing changed". A recovery job closes, once the lock has expired, every attempt that has a start entry and no end entry, from the status read back (Offboarded: COMPLETED or FORCED and the e-mail released; otherwise INTERRUPTED and the e-mail dropped), marked `recovered`, counts 0. A repeat skips the checks only after such a recorded attempt that passed them (AD-04). The approver should note the impact on OB-R13: every attempt that changed something is now recorded, a recovered one without its counts. When the read-back after a failed Offboarding mark also fails, or when the store is lost after changes were made, the answer is `503` and the recovery job writes the record (A38). | design | ARCH-18, ARCH-33, OWASP-10 | OB-R07, OB-R12, OB-R13 | C8, C9, V2 |
| AD-25 | **Outbound calls to participant hosts** (M16, OWASP-11): the Tier 2 FQDN is checked at CSR time (allowed suffixes of the data space, no IP literal or localhost, not another participant's) and again before each call (resolved address not loopback, link-local, private or the GA's own; the connection goes to the checked address); the answering agent's server certificate must be one of the participant's own credentials. Any failure makes the contract check NOT_POSSIBLE, not retried. One certificate and credentialId per agent host; agents and the breaker are keyed by tier2Fqdn, the credentialId is only the binding check (A34). The credentialId function is assumed until the Identity Provider owners answer: the published limit of 64 stays (O8). | design | OWASP-11, SEC-06, SEC-20, ARCH-31 | OB-R02, OB-R08 | M16, A34, O8 |
| AD-26 | **Connector enforcement** ([ADR-001](adr/ADR-001-connector-enforcement.md); option B chosen by the approver 5 Dec 2026, fed by a status read (B2) after re-check CN1 to CN4; validation pending; parts (a) and (b) are assumed until their owners answer, like O1 and O2). (a) Revocation stays the main lock: connector protocol traffic (DSP) passes the Tier 2 mTLS check with OCSP like every other Tier 2 call (assumed, O10). (b) Second line: the Simpl policy extension of every EDC connector reads the counterparty's participant status from the Identity Provider (I9, getParticipantStatus, now also called by connectors) and refuses a counterparty that is not Active with `403` in the DSP error, on each connector catalogue request, negotiation and transfer start, in both directions. Status answers are cached at most 5 minutes. When the status cannot be read within the time limit, the connector refuses at once, never waits (assumed, O11). Identity attributes are not changed, so AD-22 and OB-R14 are untouched, and an Active participant without identity attributes is still served. An empty attribute set never causes an error of the connector's own. AD-09 (fail closed of the off-boarding checks) does not apply to (b). The Contract Manager is not changed (§9). | design | SEC-06, SEC-17, SEC-18 | OB-R06, OB-R17 | O10, O11, O12 |
| AD-27 | **Off-boarding as participant life cycle** ([ADR-002](adr/ADR-002-offboarding-as-participant-life-cycle.md); proposed 7 Dec 2026, decider Barry Nauta, after owner review). Off-boarding becomes an operation of the participant life cycle in the Identity Provider or its participant registry; it publishes `ParticipantStatusChanged` on the Kafka bus; the Governance Authority does the pre-checks by hand for the first release (scope of May 2026); enforcement rests on credential revocation, with credential verification in every component raised as a separate security issue. Defers OFFB-16, OFFB-17, OFFB-21, OFFB-23, OFFB-24 and OFFB-30; supersedes part (b) of AD-26 (the status read by every connector), keeps part (a). Until accepted, the design above stays as written. | design | SEC-06, SEC-17, SEC-18 | OB-R02, OB-R03, OB-R06, OB-R09, OB-R17 | O13, O14, O15 |

## 9. Known limits

- The window between the checks and the Offboarding mark (Q5 of step 1) stays: a contract or publication can still appear in it. It is short and bounded: the mark stops new credentials, and every Valid credential is suspended right after it, so an interrupted off-boarding does not leave the participant able to act while it waits for the repeat (AD-23, decision 4). A credential whose suspension and revocation both fail stays Valid until the repeat; the attempt shows it as failedRevocations.
- Other agents may accept a revoked certificate until their cached ephemeral proof expires (SEC-18, SEC-19), and so may the GA's own Tier 2 gateway, which skips the OCSP check while a validated proof for the credential is cached (SEC-18). "Cannot act" is therefore delayed everywhere by at most the proof lifetime (A15, corrected by m34). New credentials and publications are refused at once all the same, by the status checks of AD-06 and AD-14. For connector traffic OB-R17 sets a tighter bound of 5 minutes through the second lock of AD-26 (status read, cached at most 5 minutes).
- Disabling a Tier 1 account does not end its sessions: access tokens already issued stay valid until they expire, so "cannot act" on the GA's Tier 1 screens is delayed by at most the access token lifetime (m26). Ending the sessions would need a Users and Roles operation that does not exist today.
- Off-boarding can be partly undone outside the flow: an administrator with T1UAR_M can enable a disabled account again in Users and Roles. Nothing in this process stops that; the attempt record shows which accounts it disabled (m21). Revoked credentials cannot be undone, and the Catalogue refuses to reactivate descriptions of an issuer that is not Active (AD-14).
- After the UI has waited 75 seconds the operator cannot see the result of the attempt: there is no operation that lists the attempts of a participant (S7), and getOffboarding answers 404 while an attempt is still running. The UI reads the participant's status again: Offboarded or Offboarding shows that the attempt passed its checks; Active means it stopped, or never ran, and the operator can try again (m20).
- A credential revoked by someone else between the status read and the revocation of the Offboarding service is counted in `revokedCredentials` although the service did not revoke it, so the count can be one too high (A25).
- A participant with more than 20 agents whose latest credential is Valid stops on NOT_POSSIBLE and can only leave through the forced off-boarding (A28).
- Public holidays do not count against the expiry of a forced request until the governance authority gives a list, so a request around a holiday expires earlier, never later (A36).
- An attempt closed by the recovery job (AD-24) has the right result but its counts are 0, because the service stopped before it could record them; the credential list of the Identity Provider shows the real state (M5, V2).
- Until every participant runs the Contract Manager with the active contract check behind its Tier 2 gateway (enabler OFFB-30), the contract check of that participant is NOT_POSSIBLE, so it can only leave through the forced off-boarding (M15, O5).
- The applicantEmail of an Offboarded participant stays in the Identity Provider, which keeps the participant for good (OB-R15); erasing it is a decision of the governance authority outside this process (m24).
- Tier 1 accounts are the user ids that Onboarding recorded (AD-21). An account created for the participant outside Onboarding, for example by hand in Users and Roles, is not known and not disabled. For participants onboarded before the change the backfill finds only accounts whose e-mail equals the `applicantEmail`; the others are listed in the backfill report (F5). The search by organisation name of C11 is no longer used.
- Agent addresses (AD-19) are only as complete as the credentials issued through the Identity Provider: an agent run with a credential obtained another way is not known and not asked. Only agents whose latest credential is Valid are asked (C4, O1 assumed); since the validation an agent that is recorded but not asked no longer lets the check pass: it makes it NOT_POSSIBLE (decision 3), so OB-R02 is no longer narrowed. A participant whose certificate has no dNSName gets no agent from the migration; it is listed in the migration report and stops on Not possible until it installs a new credential (C17).
- A contract check that is Not possible has several causes the operator cannot tell apart in the answer: an agent that does not answer, a credential without a recorded agent (AD-19, C17), or a recorded agent that is not asked because its latest credential is Suspended, Revoked or Expired (decision 3, O1 assumed). The minimum scope gives the operator one help text naming them and the forced off-boarding as the way out (step 5, U10). An optional `reason` on CheckOutcome (for example AGENT_UNREACHABLE, NO_AGENT_RECORDED, AGENT_NOT_ASKED) is a later change, not part of this version; the second operator judges a forced request on the reason the requester gives.
- A participant that does not answer, or that keeps an agent it no longer uses, can block its own off-boarding by fail closed (OB-R08). The forced off-boarding with four eyes (AD-20) is the recorded way out; it never overrides a check that found something active. A participant left in Offboarding because the Identity Provider or Users and Roles keep failing has no exit other than the repeat; the list filter on OFFBOARDING finds such participants (m17).
- The e-mail can arrive twice after a crash of the outbox relay between publishing and marking the entry; the attempt id in the message lets a duplicate be traced (C13).
- The contract check asks the participant's own agent. The GA calls it actively and over a trusted channel, which meets OB-R02 ("does not rely on the participant's own statement") as far as the architecture can; a tampered agent could still answer falsely (A2).
- An agreement ended by off-boarding stays FINALIZED in the EDC connector (EDC 1.1.3 has no terminate operation; DELETE answers 405). It is ended in effect: AD-26 refuses every transfer start on it. The Contract Manager is not changed: an agreement it still counted as active (only possible after a forced off-boarding, AD-20) stays shown as active there, though unusable. Showing it as ended is open with its owners (O12).
- Transfers already running when the participant becomes Offboarding are not stopped; they end by their own protocol. OB-R17 covers only what starts after the change.
- A connector not yet on the release with the AD-26 extension does not refuse; until every participant runs it, only the revocation lock protects it (O10). This is roll-out work for every participant, like OFFB-30 (OFFB-31).

- **Assumption (A18, approved 4 Dec 2026):** a participant that never held a credential cannot have made a contract, so its contract check is Not applicable. This bends OB-R08 for that one case; if a contract can exist without a Tier 2 credential, the assumption fails and such participants can never be off-boarded.
- **Assumed answers of the IAA owners (O1, O2, O6, O7; 5 Dec 2026, asked by the approver, QUESTIONS.md):** they are not answers of the owners. Each is to be checked with them before the off-boarding goes live; an owner's other answer is carried in the same way as a decision.
  - O1: a Suspended certificate does not pass mTLS. Only agents whose latest credential is Valid are asked (C4); a participant whose agent was suspended before the off-boarding stops on NOT_POSSIBLE and can only leave through the forced off-boarding (AD-20). The order of AD-23 stays.
  - O2: the ephemeral proof carries the built-in identity attribute GOVERNANCE_AUTHORITY (AD-07). If it does not, every contract check is refused with 403 and ends NOT_POSSIBLE.
  - O6: the realm allows token exchange for the suspension and revocation calls (§6). If it does not, the operator's token is issued with the Identity Provider in its audience.
  - O7: the 409 of the published createParticipant comes from a unique organisation name. The Identity Provider changes that check so that an Offboarded participant does not count: a new participant with the name of an Offboarded one is created, and the old participant and its records stay as they are; a name held by a participant in any other status still gives 409 (OB-R06, OFFB-14). Names are compared by the existing rule. This replaces the known limit on re-onboarding (m36).
- **Assumed answers from factory run 1 (O8, O9; 5 Dec 2026, accepted as proposed by the approver, QUESTIONS.md):** assumed until the owners answer, as O1 and O2.
  - O8 (Identity Provider owners): the credentialId keeps the published limit of 64 characters; the hash function is theirs to name. If none is named by go-live, a form that fits 64 is used (for example 'z' plus base58btc of the SHA-256 multihash, 47 characters), and M2, AD-25 and D104 change together.
  - O9 (IAA owners, realm): the production realm keeps an access-token lifespan of 5 minutes; the test realm has a second client with a lifespan of 5 seconds and can issue a token with another audience and another issuer (§6, OFFB-2 AC4).

## 10. Coverage

| Requirement | Covered by |
|---|---|
| OB-R01 | §2 Offboarding service and participant list UI; §4.1 steps 1 to 4; I1; AD-01, AD-17 |
| OB-R02 | §2 Contract Manager; §4.1, §4.4; §6 outbound calls; I10, I11; AD-07, AD-18, AD-25; §9 |
| OB-R03 | §2 Catalogue; §4.1, §4.6; I8; AD-08 |
| OB-R04 | §3 Active to Active; §4.4 to §4.6; AD-03, AD-10 |
| OB-R05 | §3 transitions; §4.1; I4 to I6, I13, I14; AD-03, AD-05, AD-21, AD-23 |
| OB-R06 | §3 Offboarded is final; §4.8; I7 (Tier 1 and Tier 2); AD-05, AD-06, AD-26 (via OB-R17); §2 Identity Provider and §9 (re-onboarding, O7 assumed) |
| OB-R07 | §3 Offboarding; §4.7; I4, I7; AD-02, AD-04, AD-06, AD-16 |
| OB-R08 | §4.5, §4.6; §6 time limits; AD-08, AD-09; way out: AD-20 |
| OB-R09 | §2 Contract Manager and Catalogue; I8, I10, I11; AD-07, AD-08 |
| OB-R10 | §4.8; §6 drafts; I9 (addSelfDescription, addResource, getParticipantStatus); AD-14 |
| OB-R11 | §4.2; §6 role and tokens; AD-11 |
| OB-R12 | §4.1 last step; §6 e-mail; I12; AD-13 |
| OB-R13 | §6 attempt record; §7; I1, I2; AD-10, AD-12, AD-24 |
| OB-R14 | §4.1 par; §4.6 note; §5 mapping table; AD-07, AD-08, AD-22 |
| OB-R15 | §3; §4.3; I3; AD-02 |
| OB-R16 | §3 Active to Offboarding (forced); §4.9; §6 forced off-boarding; I15; AD-20 |
| OB-R17 | §2 EDC connector; §5 I9; §6 connector enforcement; §9; AD-26; ADR-001; O10 to O12 |
