# Off-boarding a participant: acceptance criteria (step 4)

## Main story (epic OFFB-0)

**As a** Governance Authority,  
**I want** to off-board a participant,  
**so that** it can no longer take part in the data space.

**What that means:**

- the participant is marked **Offboarded** and shows as such in the participant list;
- its **credentials are revoked** and it cannot get new ones;
- its **accounts are disabled**, so its users cannot log in;
- **connectors refuse it**, so no new contracts and no data exchange;
- the **Catalogue refuses** its resource descriptions;
- it is **told by e-mail**, and every attempt is **on record**.

**Full epic:** [03-user-stories/EPIC.md](../03-user-stories/EPIC.md), with the stories behind each outcome and all stories grouped by theme.

## About this step

**Format (7 Dec 2026):** stories as in step 3 (short story, `### How`, `### Notes`), criteria in the house format (`**ACn (main)**`, one `**Given**`/`**When**`/`**Then**` line each, no `# GIVEN`). The factory parser reads the same 358 criteria, word for word, as before the change.

Status: **accepted by the operator** (Barry asked to proceed; to be checked in the validation) (4 Dec 2026). Written from the approved requirements and business process (`01-requirements/`), the approved architecture (`02-architecture/`, with its OpenAPI files and answered questions) and the approved user stories (`03-user-stories/`, OFFB-1 to OFFB-24, S1 to S12 answered), in the criteria format of the Onboarding component (SIMPL-31515, SIMPL-8228). Open points are in [QUESTIONS.md](QUESTIONS.md) (C1 to C26) with a proposed answer. C3 to C26 were accepted as proposed on 4 Dec 2026 and carried into steps 2, 3 and 4; the criteria below follow them, and each criterion that depends on an answer names it in its Traces line. C1 and C2 stay open with the contract owners. Designing the screens (step 5) raised U1 to U17 (`05-ux-ui/QUESTIONS.md`); U2 to U17 were accepted as proposed on 4 Dec 2026. They reworded OFFB-19 AC10 (U14), retraced OFFB-20 AC1 and AC3 to listParticipants (U13), and added six criteria: OFFB-19 AC12 (NO_ADDRESS and the counts, U7), AC13 to AC15 (401, then 400, 406 and an unknown answer, then no answer, U17 and U4), and OFFB-20 AC8 and AC9 (the existing actions of a participant that is not Active, U8). U1 stays open. The validation of steps 1 to 5 ended in 11 decisions (`validation/DECISIONS.md`, 4 Dec 2026). They rewrote criteria in OFFB-1, OFFB-5, OFFB-6, OFFB-9, OFFB-10, OFFB-11, OFFB-12, OFFB-13, OFFB-21 and OFFB-24 (exact counts, named identity attributes, recorded user ids, status only for existing Identity Provider answers), added nine criteria to existing stories (OFFB-5 AC10, AC11; OFFB-6 AC7; OFFB-7 AC11; OFFB-9 AC8, AC9; OFFB-10 AC10; OFFB-12 AC9; OFFB-21 AC11) and 36 criteria for the five new stories OFFB-25 to OFFB-29. Criteria that follow a design choice the decisions leave open name it (F1 to F6, approved 4 Dec 2026); OFFB-5 AC10 depends on the IAA owners (O1; since 5 Dec 2026 on the assumed answer). Round 2 of the validation (the remaining majors and minors, 4 Dec 2026) changed criteria in OFFB-1 to OFFB-5, OFFB-7 to OFFB-17, OFFB-22 to OFFB-24, OFFB-26 and OFFB-29, relabelled twelve criteria as main or corner (AC11 of the review: OFFB-3 AC6, AC7; OFFB-7 AC10; OFFB-8 AC7; OFFB-9 AC4, AC5; OFFB-10 AC5; OFFB-12 AC6; OFFB-22 AC5 to main; OFFB-11 AC5, AC6 to corner), split OFFB-3 AC6 (AC12 of the review), added criteria to existing stories and four for the new enabler story OFFB-30 (M15). Criteria that rest on a design choice of round 2 name it (V1 to V6 in step 2 QUESTIONS.md, C27 and C28 in [QUESTIONS.md](QUESTIONS.md), all accepted as proposed on 4 Dec 2026). The UI stories OFFB-18 to OFFB-20 and OFFB-27 are carried with step 5. The assumed answers of the IAA owners to O1, O2, O6 and O7 (5 Dec 2026, step 2 QUESTIONS.md, asked by the approver) rewrote OFFB-5 AC4 and AC10 and added OFFB-5 AC12 and OFFB-14 AC20 to AC25; they are not answers of the owners and are to be checked with them before go-live. The answers to factory run 1 (5 Dec 2026: A25 to A41 and C29 to C32 accepted as proposed, O8 and O9 assumed until the owners answer) added 24 corner criteria and reworded 16 in place (see "Coverage result"); C33 is open.

Each story file keeps the step 3 text unchanged (including the notes marked "step 4" and the rewording of OFFB-14 that the answers C3 to C26 brought into step 3, and the notes marked "step 5" and the rewording of OFFB-20 that U6 to U17 brought into step 3); only the line "Acceptance criteria: to be written in step 4." is replaced by the criteria. In this run the approver asked AI to draft both kinds:

- **main**: what a product owner writes: the outcome of the story, its business rule, each failure exit of the business process. The approver reviews these as if he had written them.
- **corner**: what AI adds: boundaries, concurrency, retries, malformed input, partial failure, rights, idempotency.

Conventions used in the criteria:
- P, Q and G are participants; G is the governance authority itself. agent-a.example and agent-b.example are Tier 2 FQDNs of agents.
- An API refusal is named by its status code and problem type URN. Every problem answer has the D4 form: application/problem+json with exactly type, title, status, detail and instance (tested once, in OFFB-3 AC8). Exception (decision 7): answers that the Identity Provider already gives today keep its published form, so their criteria check the status only (OFFB-13 AC8 to AC12); the answers off-boarding adds to the Identity Provider (updateParticipantStatus, the new 409s, the 400s of C15 and C16) use D4.
- U1 to U7 are Tier 1 user ids; O1 and O2 are two different operators with role IATTR_M; R is a forced off-boarding request.
- Every call of offboardParticipant carries a valid reason (20 to 2000 characters, V1 proposed) unless the criterion says otherwise; OFFB-3 AC12 to AC14 test the body.
- Credential ids are of the published form (a base58btc public key hash of at most 64 characters, M2), never UUIDs; the criteria name credentials C, C1, C2.
- An agent named in a Given (agent-a.example) is recorded for the participant with its latest credential VALID unless the criterion says otherwise (m30).
- UI results are named as "the completed text", "the stopped text" and the like; the wording is step 5.
- S9 stays open (C1, with the contract owners): the negotiation criteria of OFFB-23 use only what A5 decided ("not FINALIZED or TERMINATED"); no state name is invented. Expired agreements are not checked until C2 is answered.

## Criteria per story

| Story | Title | Main | Corner | Total |
|---|---|---|---|---|
| [OFFB-1](OFFB-1.md) | Governance Authority off-boards a participant whose checks all pass | 4 | 4 | 8 |
| [OFFB-2](OFFB-2.md) | Only the Governance Authority role IATTR_M may off-board a participant | 3 | 5 | 8 |
| [OFFB-3](OFFB-3.md) | Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority | 6 | 10 | 16 |
| [OFFB-4](OFFB-4.md) | Only one off-boarding attempt per participant runs at a time | 1 | 9 | 10 |
| [OFFB-5](OFFB-5.md) | Offboarding service checks every agent of the participant for active contracts | 9 | 4 | 13 |
| [OFFB-6](OFFB-6.md) | Offboarding service checks a provider for active resource descriptions | 4 | 3 | 7 |
| [OFFB-7](OFFB-7.md) | A check that cannot be performed stops the off-boarding | 7 | 7 | 14 |
| [OFFB-8](OFFB-8.md) | Off-boarding stops and reports every failed check without changing anything | 7 | 2 | 9 |
| [OFFB-9](OFFB-9.md) | An interrupted off-boarding can be repeated until the participant is Offboarded | 7 | 6 | 13 |
| [OFFB-10](OFFB-10.md) | Offboarding service disables the participant's Tier 1 accounts | 5 | 6 | 11 |
| [OFFB-11](OFFB-11.md) | Every off-boarding attempt is recorded and can be read back | 4 | 14 | 18 |
| [OFFB-12](OFFB-12.md) | Offboarded participant is told by e-mail | 7 | 5 | 12 |
| [OFFB-13](OFFB-13.md) | Participant record carries a life-cycle status | 8 | 10 | 18 |
| [OFFB-14](OFFB-14.md) | Offboarding service changes the participant status | 9 | 16 | 25 |
| [OFFB-15](OFFB-15.md) | Identity Provider refuses new credentials for a participant that is not Active | 9 | 4 | 13 |
| [OFFB-16](OFFB-16.md) | Identity Provider records each agent of a participant with its Tier 2 FQDN (deferred, ADR-002) | 7 | 3 | 10 |
| [OFFB-17](OFFB-17.md) | Identity Provider fills in the agents of participants that already hold credentials (deferred, ADR-002) | 3 | 4 | 7 |
| [OFFB-18](OFFB-18.md) | Governance Authority starts the off-boarding from the participant list | 6 | 5 | 11 |
| [OFFB-19](OFFB-19.md) | Governance Authority sees the result of an off-boarding attempt | 6 | 12 | 18 |
| [OFFB-20](OFFB-20.md) | Participant list shows the status of each participant | 7 | 4 | 11 |
| [OFFB-21](OFFB-21.md) | Catalogue counts the active resource descriptions of a participant (deferred, ADR-002) | 4 | 8 | 12 |
| [OFFB-22](OFFB-22.md) | Catalogue refuses to publish or approve a resource description of a participant that is not Active | 5 | 1 | 6 |
| [OFFB-23](OFFB-23.md) | Contract Manager counts the active contracts of its agent (deferred, ADR-002) | 5 | 7 | 12 |
| [OFFB-24](OFFB-24.md) | Only the governance authority may ask a Contract Manager for its active contracts (deferred, ADR-002) | 3 | 2 | 5 |
| [OFFB-25](OFFB-25.md) | Governance Authority requests a forced off-boarding when a check could not be performed | 6 | 17 | 23 |
| [OFFB-26](OFFB-26.md) | A second operator confirms a forced off-boarding, which then runs with result FORCED | 5 | 9 | 14 |
| [OFFB-27](OFFB-27.md) | Governance Authority requests and confirms a forced off-boarding in the participant list | 6 | 1 | 7 |
| [OFFB-28](OFFB-28.md) | Onboarding records the Tier 1 user ids it creates for a participant | 3 | 3 | 6 |
| [OFFB-29](OFFB-29.md) | Users and Roles lets the Offboarding service disable accounts with a narrow scope | 3 | 2 | 5 |
| [OFFB-30](OFFB-30.md) | Every participant agent serves the active contract check behind its Tier 2 gateway (deferred, ADR-002) | 3 | 1 | 4 |
| [OFFB-31](OFFB-31.md) | Every connector refuses a participant that is not Active | 9 | 3 | 12 |
| **Total** | | **171** | **187** | **358** |

Live criteria after ADR-002 (proposed 7 Dec 2026): 308 of 358. The 50 criteria of the six deferred stories (OFFB-16 10, OFFB-17 7, OFFB-21 12, OFFB-23 12, OFFB-24 5, OFFB-30 4; 25 main, 25 corner) are kept and retired by ADR-002 until its option C. The factory's build count does not change: these stories were already stubbed (D102, D117).

## Coverage: requirements

Criteria are written as OFFB-n ACm.

| Requirement | Checked by |
|---|---|
| OB-R01 | OFFB-1 AC1; OFFB-3 AC1, AC3; OFFB-18 AC1 to AC5; OFFB-19 AC6 |
| OB-R02 | OFFB-5 AC1, AC2, AC4, AC8, AC10, AC11, AC12, AC13 (more than 20 agents, A28); OFFB-26 AC3; OFFB-16 AC1; OFFB-17 AC1, AC3; OFFB-23 AC1 to AC3; OFFB-24 AC1; round 2: OFFB-7 AC12, AC13; OFFB-30 AC1, AC2 |
| OB-R03 | OFFB-6 AC1, AC2; OFFB-7 AC11; OFFB-21 AC1 to AC3, AC11 |
| OB-R04 | OFFB-3 AC6; OFFB-8 AC1 to AC5, AC8; OFFB-11 AC2; OFFB-19 AC2 to AC4 |
| OB-R05 | OFFB-1 AC1 to AC3, AC5, AC6; OFFB-9 AC8; OFFB-26 AC1, AC5; OFFB-28 AC1; OFFB-29 AC1; OFFB-9 AC3; OFFB-10 AC1, AC2; OFFB-14 AC2, AC3; OFFB-15 AC7; OFFB-19 AC1, AC12 |
| OB-R06 | OFFB-1 AC4; OFFB-3 AC2; OFFB-10 AC1; OFFB-14 AC2, AC4; OFFB-15 AC1 to AC6; OFFB-18 AC6; OFFB-20 AC9; OFFB-22 AC1 to AC3 (via OB-R10); round 2: OFFB-15 AC10, AC12; OFFB-22 AC1 to AC3 (traced since round 2); IAA assumptions (O7, 5 Dec 2026): OFFB-14 AC20 to AC25; 5 Dec 2026: OFFB-31 AC1 to AC12 (via OB-R17) |
| OB-R07 | OFFB-1 AC3; OFFB-3 AC7; OFFB-4 AC1, AC3; OFFB-9 AC1 to AC5; OFFB-10 AC3 to AC5; OFFB-14 AC1, AC5, AC6; OFFB-15 AC1, AC2, AC6; OFFB-18 AC7; OFFB-19 AC5, AC6; OFFB-20 AC5, AC8; OFFB-22 AC3; round 2: OFFB-3 AC7, AC11; OFFB-4 AC7; OFFB-9 AC11, AC12; OFFB-15 AC13; 5 Dec 2026: OFFB-31 AC8 |
| OB-R08 | OFFB-5 AC4, AC6, AC7, AC10, AC11; OFFB-7 AC11; OFFB-21 AC11; OFFB-25 AC1 (the way out); OFFB-7 AC1 to AC7; OFFB-8 AC5; OFFB-17 AC1; OFFB-19 AC3; OFFB-21 AC8; OFFB-23 AC4 to AC6; round 2: OFFB-7 AC14; OFFB-30 AC3 |
| OB-R09 | OFFB-5 AC2, AC3; OFFB-6 AC2; OFFB-21 AC1; OFFB-23 AC1, AC2 (expired contracts: not checked, C2) |
| OB-R10 | OFFB-22 AC1 to AC3; round 2: OFFB-13 AC13; OFFB-22 AC5, AC6 |
| OB-R11 | OFFB-2 AC1 to AC3; OFFB-25 AC8; OFFB-26 AC9; OFFB-29 AC4; OFFB-11 AC5; OFFB-14 AC7; OFFB-18 AC6; OFFB-19 AC10, AC13; round 2: OFFB-2 AC8 |
| OB-R12 | OFFB-12 AC1 to AC5, AC9; OFFB-19 AC12; OFFB-26 AC5; round 2: OFFB-4 AC9; OFFB-9 AC11; OFFB-12 AC10 |
| OB-R13 | factory run 1: OFFB-3 AC15 (A38); OFFB-11 AC18 (A38); OFFB-1 AC8; OFFB-5 AC9; OFFB-8 AC6; OFFB-9 AC7; OFFB-11 AC1 to AC4; OFFB-26 AC1; OFFB-27 AC6; round 2: OFFB-3 AC12 to AC14; OFFB-9 AC11; OFFB-11 AC15, AC16 |
| OB-R14 | OFFB-5 AC4, AC5; OFFB-6 AC3, AC4, AC5; OFFB-8 AC8; OFFB-13 AC7; OFFB-16 AC3; OFFB-19 AC7 |
| OB-R16 | OFFB-25 AC1 to AC4, AC6, AC7, AC10 to AC23 (C31, A29, A36); OFFB-26 AC10 to AC14 (C31, A30); OFFB-26 AC1 to AC5; OFFB-27 AC1 to AC6; 5 Dec 2026: OFFB-31 AC6 |
| OB-R17 | OFFB-31 AC1 to AC12 |
| OB-R15 | OFFB-1 AC2; OFFB-3 AC2; OFFB-10 AC9; OFFB-12 AC7; OFFB-13 AC1 to AC4; OFFB-14 AC4; OFFB-18 AC6; OFFB-19 AC8, AC11; OFFB-20 AC1 to AC4, AC9 |

Every requirement, OB-R16 included, is checked by at least one main criterion.

## Coverage: business process steps and failure exits

| Step | Path or failure exit | Checked by |
|---|---|---|
| BP-OB.01 | happy path: participant selected, confirmed, attempt started | OFFB-1 AC1; OFFB-18 AC1 to AC4 |
| BP-OB.01 | confirmation cancelled | OFFB-18 AC5 |
| BP-OB.01 | caller not allowed (OB-R11) | OFFB-2 AC2, AC3 |
| BP-OB.01 | participant unknown | OFFB-3 AC1 |
| BP-OB.01 | participant already Offboarded (OB-R15) | OFFB-3 AC2; OFFB-18 AC6 |
| BP-OB.01 | participant is the governance authority (AD-17) | OFFB-3 AC3 |
| BP-OB.01 | another attempt running (AD-16) | OFFB-4 AC1, AC2 |
| BP-OB.01 | the UI gets no answer, the session has ended, or an answer it does not know (U4, U17) | OFFB-19 AC13 to AC15 |
| BP-OB.02 | no active contracts (passes) | OFFB-5 AC1; OFFB-23 AC3 |
| BP-OB.02 | active contracts found | OFFB-5 AC2 to AC4; OFFB-23 AC1, AC2 |
| BP-OB.02 | recorded agent not asked, or no agent left to ask (decision 3) | OFFB-5 AC4, AC11 |
| BP-OB.02 | agent whose latest credential is SUSPENDED is not asked, check NOT_POSSIBLE (decision 5, O1 assumed 5 Dec 2026) | OFFB-5 AC4, AC10 |
| BP-OB.02 | the checks run before the off-boarding suspends anything (AD-03, AD-23, O1) | OFFB-5 AC12 |
| BP-OB.02 | check cannot be performed | OFFB-5 AC7; OFFB-7 AC1, AC3 to AC7, AC10; OFFB-23 AC4, AC5 |
| BP-OB.02 | one agent reports active contracts, another cannot be asked (C3) | OFFB-7 AC3 |
| BP-OB.02 | agent with only revoked or expired credentials is not asked (C4) | OFFB-5 AC4 |
| BP-OB.02 | overall time limit reached (C6) | OFFB-7 AC10 |
| BP-OB.02 | never held a credential (A18, not applicable) | OFFB-5 AC6 |
| BP-OB.03 | no active resource descriptions (passes) | OFFB-6 AC1; OFFB-21 AC2 |
| BP-OB.03 | active resource descriptions found | OFFB-6 AC2; OFFB-21 AC1 |
| BP-OB.03 | check cannot be performed | OFFB-7 AC2, AC10, AC11; OFFB-21 AC8, AC11 |
| BP-OB.03 | never held a credential (A18, not applicable, F6) | OFFB-6 AC7 |
| BP-OB.03 | consumer only (passes, not applicable) | OFFB-6 AC3 |
| BP-OB.04 | report failed checks, nothing changes | OFFB-8 AC1 to AC6, AC8; OFFB-19 AC2 to AC4 |
| BP-OB.04 | try again after the participant prepared its exit | OFFB-8 AC7 |
| BP-OB.05 | happy path: Offboarding, revoke, accounts disabled, Offboarded | OFFB-1 AC1 to AC3; OFFB-10 AC1, AC2; OFFB-14 AC1, AC2; OFFB-19 AC1 |
| BP-OB.05 | valid credentials suspended right after the mark (decision 4) | OFFB-1 AC3; OFFB-9 AC8, AC9 |
| BP-OB.05 | revocation interrupted: every credential tried, accounts and Offboarded skipped, exact counts (decision 8) | OFFB-9 AC1, AC8 |
| BP-OB.05 | Tier 1 accounts are the recorded user ids, disabled with scope user:disable (decisions 1, 2) | OFFB-10 AC1, AC6, AC7, AC10; OFFB-28 AC1 to AC3; OFFB-29 AC1 to AC3 |
| BP-OB.05 | disabling Tier 1 accounts fails | OFFB-10 AC3, AC5 |
| BP-OB.05 | Offboarded refused or unavailable at the end | OFFB-9 AC4, AC5; OFFB-14 AC3 |
| BP-OB.05 | repeat until Offboarded | OFFB-9 AC2, AC3; OFFB-10 AC4; OFFB-19 AC5, AC6 |
| BP-OB.05 | no new credentials from the Offboarding mark | OFFB-15 AC1 to AC6 |
| BP-OB.05 | drafts cannot be published or approved | OFFB-22 AC1 to AC3 |
| BP-OB.05 | marking Offboarding fails after the checks (C8) | OFFB-3 AC6 |
| BP-OB.05 | error after the Offboarding mark, store unavailable before Offboarded (C9) | OFFB-3 AC7; OFFB-9 AC4 |
| BP-OB.06 | e-mail queued and sent | OFFB-12 AC1, AC2 |
| BP-OB.06 | sending fails, retried, off-boarding not undone | OFFB-12 AC4, AC6 |
| BP-OB.06 | no registered contact address (C12) | OFFB-12 AC3; shown to the operator: OFFB-19 AC12 (U7) |
| BP-OB.06 | relay crash, e-mail sent twice (C13) | OFFB-12 AC6 |
| BP-OB.07 | participant receives the notice | OFFB-12 AC1 (handed to the Notification Service; delivery to the mailbox is outside the system) |
| BP-OB.08 | forced off-boarding requested with a reason (OB-R16) | OFFB-25 AC1, AC2; OFFB-27 AC1, AC2 |
| BP-OB.08 | not forceable: a check FAILED, no attempt, participant not Active or the authority | OFFB-25 AC3, AC4 |
| BP-OB.08 | request pending, expired, cancelled | OFFB-25 AC5 to AC7; OFFB-27 AC3 |
| BP-OB.08 | expiry across a weekend and the end of summer time (A36) | OFFB-25 AC22, AC23 |
| BP-OB.09 | second operator confirms, result FORCED | OFFB-26 AC1, AC5; OFFB-27 AC4, AC6 |
| BP-OB.09 | the requester tries to confirm (four eyes) | OFFB-26 AC2; OFFB-27 AC5 |
| BP-OB.09 | a check now finds something active | OFFB-26 AC3 |
| BP-OB.09 | request no longer pending, participant changed, attempt running | OFFB-26 AC4, AC7, AC8; OFFB-27 AC7 |
| BP-OB.09 | the requester confirms a request that is no longer pending: invalidState first (A30) | OFFB-26 AC14 |
| BP-OB.09 | interrupted after the mark, repeated | OFFB-26 AC6 |
| BP-OB.01 | reason missing or invalid, body not JSON or too large (V1) | OFFB-3 AC12 to AC14 |
| BP-OB.02 | agent address or server certificate not trusted (M16) | OFFB-7 AC12 to AC14 |
| BP-OB.02 | agent without the active contract check (enabler not rolled out, M15) | OFFB-30 AC3 |
| BP-OB.05 | start entry cannot be written, or the mark is not set (M5) | OFFB-3 AC7, AC9 |
| BP-OB.05 | lost answer on the status change (M5) | OFFB-3 AC11 |
| BP-OB.05 | crash before the end entry, closed by the recovery job (M5) | OFFB-9 AC11 |
| BP-OB.05 | read-back after a failed mark fails too, or the store is lost after changes: 503 (A38) | OFFB-3 AC15; OFFB-11 AC18 |
| BP-OB.02 | more than 20 agents with a Valid credential (A28) | OFFB-5 AC13 |
| BP-OB.05 | deadline of the whole call reached after the mark (M6) | OFFB-4 AC7 |
| BP-OB.05 | Offboarding status without recorded passed checks (m22) | OFFB-9 AC12 |
| BP-OB.05 | Tier 2 CSR, renewal request and credential in use refused (M4) | OFFB-15 AC4, AC10, AC11 |
| All steps | every attempt recorded (OB-R13) | OFFB-11 AC1 to AC4 |

## Coverage: OpenAPI response codes per operation

| operationId | Code | Checked by |
|---|---|---|
| offboardParticipant | 201 COMPLETED | OFFB-1 AC1, AC6; OFFB-9 AC2, AC3; UI side: OFFB-19 AC1, AC12 |
| offboardParticipant | 201 STOPPED | OFFB-8 AC1, AC4, AC5 |
| offboardParticipant | 201 INTERRUPTED | OFFB-9 AC1, AC4 (also after an unexpected error, C9), AC5, AC8; OFFB-10 AC3, AC5 |
| offboardParticipant | Location header | OFFB-1 AC8 |
| offboardParticipant | 400 invalidInput | OFFB-3 AC4, AC12 (reason, V1); UI side: OFFB-19 AC14 |
| offboardParticipant | 413 payloadTooLarge | OFFB-3 AC14 |
| offboardParticipant | 415 unsupportedMediaType | OFFB-3 AC13 |
| offboardParticipant | 401 authenticationRequired | OFFB-2 AC3, AC4, AC6; UI side: OFFB-19 AC13 |
| offboardParticipant | 403 accessDenied | OFFB-2 AC2, AC5, AC7; UI side: OFFB-19 AC10 |
| offboardParticipant | 404 resourceNotFound | OFFB-3 AC1; UI side: OFFB-19 AC10 (U14) |
| offboardParticipant | 406 notAcceptable | OFFB-3 AC5; UI side: OFFB-19 AC14 |
| offboardParticipant | 409 invalidState | OFFB-3 AC2, AC3 |
| offboardParticipant | 409 resourceInUse | OFFB-4 AC1, AC2 |
| offboardParticipant | 500 internalError | OFFB-3 AC10 (only before the Offboarding mark, C9); UI side: OFFB-19 AC10 |
| offboardParticipant | 503 dependencyUnavailable | OFFB-3 AC6, AC7 (start entry, M5), AC9 (mark not set, C8, M5), AC15 (read-back fails too, A38); OFFB-11 AC18 (store lost after changes, A38); UI side: OFFB-19 AC10 |
| offboardParticipant, getOffboarding, createForcedOffboardingRequest, listForcedOffboardingRequests, confirmForcedOffboardingRequest, cancelForcedOffboardingRequest | 405 methodNotAllowed (A31) | OFFB-3 AC16 |
| offboardParticipant | no answer within the UI's 75 seconds (U4) | UI side: OFFB-19 AC15 |
| getOffboarding | 200 | OFFB-11 AC1 to AC3, AC12; OFFB-12 AC2 |
| getOffboarding | 400 invalidInput | OFFB-11 AC8 |
| getOffboarding | 401 authenticationRequired | OFFB-11 AC7 |
| getOffboarding | 403 accessDenied | OFFB-11 AC5 |
| getOffboarding | 404 resourceNotFound | OFFB-11 AC6 (also an attempt of another participant, C18) |
| getOffboarding | 406 notAcceptable | OFFB-11 AC9 |
| getOffboarding | 500 internalError | OFFB-11 AC11 |
| getOffboarding | 503 dependencyUnavailable | OFFB-11 AC10 |
| getParticipant | 200 | OFFB-13 AC1, AC2, AC6, AC7; OFFB-16 AC1, AC3, AC4; OFFB-17 AC1 |
| getParticipant | 400 (existing answer, status only, decision 7) | OFFB-13 AC10 |
| getParticipant | 403 for an APPLICANT reading another participant, or a status-only token (m23) | OFFB-13 AC14, AC15 |
| getParticipantStatus | 200 (id and status only) | OFFB-13 AC13; caller side: OFFB-22 AC5 |
| getParticipantStatus | 406 notAcceptable (C31) | OFFB-13 AC18 |
| getParticipant | 401 (existing answer, status only) | OFFB-13 AC9 |
| getParticipant | 403 (existing answer, status only) | OFFB-13 AC8 |
| getParticipant | 404 (existing answer, status only) | OFFB-13 AC11 |
| getParticipant | 500 (existing answer, status only) | OFFB-13 AC12 |
| listParticipants | 200 (status per item, filter statuses) | OFFB-13 AC3, AC4; OFFB-20 AC1, AC3, AC4, AC7 (through the UI, U13) |
| listParticipants | 400 invalidInput (unknown statuses value, C15) | OFFB-13 AC4 |
| updateParticipantStatus | 200 | OFFB-14 AC1, AC2, AC6, AC13 |
| updateParticipantStatus | 400 invalidInput | OFFB-14 AC10 (also a body with status ACTIVE, C14) |
| updateParticipantStatus | 401 authenticationRequired | OFFB-14 AC9 |
| updateParticipantStatus | 403 accessDenied | OFFB-14 AC7, AC8 |
| updateParticipantStatus | 404 resourceNotFound | OFFB-14 AC12 |
| updateParticipantStatus | 409 invalidState | OFFB-14 AC3 to AC5 |
| updateParticipantStatus | 415 unsupportedMediaType | OFFB-14 AC11 |
| updateParticipantStatus | 406 notAcceptable | OFFB-14 AC17 |
| updateParticipantStatus | 413 payloadTooLarge | OFFB-14 AC18 |
| updateParticipantStatus | 409 invalidState for the governance authority (m16) | OFFB-14 AC16 |
| updateParticipantStatus | 500 internalError | OFFB-14 AC15 |
| updateParticipantStatus | 503 dependencyUnavailable | OFFB-14 AC14 |
| createCredential | 409 invalidState (new) | OFFB-15 AC1, AC8 |
| updateParticipantCSR | 400 invalidInput (new: no dNSName, more than one, or not a valid host name, C16) | OFFB-16 AC2; OFFB-15 AC9 |
| updateParticipantCSR | 409 invalidState (new) | OFFB-15 AC2, AC8 |
| updateParticipantCSR | 400 invalidInput (allowed suffixes, IP literal, localhost, M16; several dNSNames, m9) | OFFB-16 AC2, AC6, AC7 |
| updateParticipantCSR | 409 resourceInUse (FQDN of another participant, M16) | OFFB-16 AC8 |
| storeCSRFromParticipant (Tier 2) | 409 invalidState, 400 invalidInput | OFFB-15 AC10; OFFB-16 AC9 |
| requestCredentialsRenewalForParticipant (Tier 2) | 409 invalidState | OFFB-15 AC4 |
| updateCredentialFromParticipant (Tier 2) | 409 invalidState | OFFB-15 AC11 |
| createCredential (manual renewal behind Renew) | 409 invalidState | OFFB-15 AC12 |
| updateCredential | 409 invalidState (new) | OFFB-15 AC3, AC8; revocation stays allowed: OFFB-15 AC7 |
| createParticipantAutomaticRenewal | 409 invalidState (new) | OFFB-15 AC5 |
| updateParticipantAutomaticRenewal | 409 invalidState (new) | OFFB-15 AC5 |
| createParticipant | 201 with the organisation name of an OFFBOARDED participant (changed, O7 assumed) | OFFB-14 AC20, AC22, AC23 |
| createParticipant | 409 as published, name held by a participant not OFFBOARDED (O7 assumed) | OFFB-14 AC21, AC24, AC25 |
| getActiveResourceDescriptionSummary | 200 | OFFB-21 AC1 to AC3, AC10; OFFB-6 AC1, AC2 |
| getActiveResourceDescriptionSummary | 400 invalidInput | OFFB-21 AC6 |
| getActiveResourceDescriptionSummary | 401 authenticationRequired | OFFB-21 AC5 |
| getActiveResourceDescriptionSummary | 403 accessDenied | OFFB-21 AC4 |
| getActiveResourceDescriptionSummary | 406 notAcceptable | OFFB-21 AC7 |
| getActiveResourceDescriptionSummary | 409 invalidState (no issuer id, decision 9) | OFFB-21 AC11; caller side: OFFB-7 AC11 |
| getActiveResourceDescriptionSummary | 500 internalError | OFFB-21 AC9 |
| getActiveResourceDescriptionSummary | 503 dependencyUnavailable | OFFB-21 AC8; caller side: OFFB-7 AC2 |
| getActiveContractSummary | 200 | OFFB-23 AC1 to AC3; OFFB-24 AC1; OFFB-5 AC1 to AC4; on every agent: OFFB-30 AC1 |
| addSelfDescription, addResource | 409 invalidState (issuer not ACTIVE, M10) | OFFB-22 AC1, AC3, AC5, AC6 |
| addSelfDescription, addResource | 503 dependencyUnavailable | OFFB-22 AC5 |
| getActiveContractSummary | 401 authenticationRequired | OFFB-24 AC3 to AC5; caller side: OFFB-7 AC7 |
| getActiveContractSummary | 403 accessDenied | OFFB-24 AC2; caller side: OFFB-7 AC7 |
| getActiveContractSummary | 406 notAcceptable | OFFB-23 AC10 |
| getActiveContractSummary | 500 internalError | OFFB-23 AC11; caller side: OFFB-7 AC6 |
| getActiveContractSummary | 503 dependencyUnavailable | OFFB-23 AC4, AC6 |
| getActiveContractSummary | 504 dependencyTimeout | OFFB-23 AC5; caller side: OFFB-7 AC6 |
| createForcedOffboardingRequest | 201 PENDING | OFFB-25 AC1; UI side: OFFB-27 AC2 |
| createForcedOffboardingRequest | 400 invalidInput (reason) | OFFB-25 AC2 |
| createForcedOffboardingRequest | 401, 403 | OFFB-25 AC8 |
| createForcedOffboardingRequest | 409 invalidState | OFFB-25 AC3, AC4 |
| createForcedOffboardingRequest | 409 resourceInUse | OFFB-25 AC5 |
| createForcedOffboardingRequest | 415 unsupportedMediaType | OFFB-25 AC9 |
| createForcedOffboardingRequest | 404, 406, 500, 503 (C31) | OFFB-25 AC10, AC11, AC12 (500), AC13 (503) |
| createForcedOffboardingRequest | 201, expiresAt over a weekend and the end of summer time (A36) | OFFB-25 AC22, AC23 |
| listForcedOffboardingRequests | 200 (PENDING, EXPIRED) | OFFB-25 AC6; UI side: OFFB-27 AC3 |
| listForcedOffboardingRequests | 401, 403 | OFFB-25 AC8 |
| listForcedOffboardingRequests | 404 for an unknown participant (A29), 406, 500, 503 (C31) | OFFB-25 AC14, AC15, AC16 (500), AC17 (503) |
| confirmForcedOffboardingRequest | 201 FORCED | OFFB-26 AC1, AC5; UI side: OFFB-27 AC6 |
| confirmForcedOffboardingRequest | 201 STOPPED | OFFB-26 AC3 |
| confirmForcedOffboardingRequest | 201 INTERRUPTED | OFFB-26 AC6 |
| confirmForcedOffboardingRequest | 409 sameOperator | OFFB-26 AC2; UI side: OFFB-27 AC5, AC7 |
| confirmForcedOffboardingRequest | 409 invalidState | OFFB-26 AC4, AC7; OFFB-25 AC6 (expired) |
| confirmForcedOffboardingRequest | 409 resourceInUse | OFFB-26 AC8 |
| confirmForcedOffboardingRequest | 401, 403 | OFFB-26 AC9 |
| confirmForcedOffboardingRequest | 400, 404, 406, 500 (C31) | OFFB-26 AC10, AC11, AC12, AC13 |
| confirmForcedOffboardingRequest | 409 invalidState before sameOperator (A30) | OFFB-26 AC14 |
| cancelForcedOffboardingRequest | 200 CANCELLED | OFFB-25 AC7 |
| cancelForcedOffboardingRequest | 409 invalidState | OFFB-25 AC7 |
| cancelForcedOffboardingRequest | 401, 403 | OFFB-25 AC8 |
| cancelForcedOffboardingRequest | 404, 406, 500, 503 (C31) | OFFB-25 AC18, AC19, AC20 (500), AC21 (503) |

Operations outside the four step 2 files, used by the stories: updateUserById and the user lookup (Users and Roles, I13, new scope user:disable) in OFFB-10 AC1, AC3, AC8, AC10 and OFFB-29 AC1 to AC5; searchUsers by email (backfill) in OFFB-28 AC2 and OFFB-29 AC3; getParticipantTier1Users (Onboarding, I14) in OFFB-10 AC1, AC5, AC6 and OFFB-28 AC1, AC4, AC5; the EmailNotification of `asyncapi/offboarding-v1.yaml` in OFFB-12 AC8, AC9; the Catalogue's existing publication and approval, with its new 409 invalidState (AD-14, no new operation), in OFFB-22 AC1 to AC5; the EmailNotification message on topic notifications (I12) in OFFB-12.

## Not checked, and why

| Item | Reason |
|---|---|
| Expired contracts (OB-R09) | Mechanism not decided between the two options of A5; open with the contract owners (C2). |
| Exact EDC negotiation state names | S9 stays open with the contract owners (C1); OFFB-23 AC2 tests the decided rule of A5 only. |
| A second e-mail after a crash of the outbox relay | Accepted (C13); OFFB-12 AC6 checks that every copy carries the attempt id. |
| Screens for the migration report of C17 | Not a screen of this process; OFFB-17 AC6 checks the report's content only. |
| Delay before other agents see a revocation (A15) | Accepted known limit (step 2 §9); OFFB-1 AC4 checks the governance authority's gateway only. |
| Window between the checks and the Offboarding mark (Q5) | Accepted known limit (step 1), bounded by the suspension right after the mark (decision 4); the suspension itself is checked in OFFB-1 AC3 and OFFB-9 AC8. |
| Whether a suspended certificate passes mTLS (decision 5) | Assumed not (O1, 5 Dec 2026): OFFB-5 AC4 and AC10 check that an agent whose latest credential is SUSPENDED is not asked and the check is NOT_POSSIBLE. To be checked with the IAA owners before go-live; AC10 is rewritten if they answer otherwise. |
| Whether the ephemeral proof carries GOVERNANCE_AUTHORITY, and that the Security Attributes Provider refuses to assign it (decision 11) | Assumed (O2, 5 Dec 2026). OFFB-24 AC1 and AC2 rest on it; the non-assignable attribute is configuration of the Security Attributes Provider, without a story of its own. To be checked with the IAA owners before go-live. |
| Counting by issuer or by the participant id claim (decision 9) | Open with the catalogue owners (O3). OFFB-21 AC3 tests the issuer mapping; the 409 rule of OFFB-21 AC11 holds either way. |
| Design choices F1 to F6 | Approved in step 2 QUESTIONS.md (4 Dec 2026). The criteria that follow them name them (OFFB-6 AC7, OFFB-25, OFFB-26, OFFB-28). |
| A tampered agent answering falsely, Tier 1 accounts created outside Onboarding | Accepted known limits (step 2 §9). |
| Screen texts, e-mail text, navigation | Step 5 (`05-ux-ui/`). The UI criteria are mapped to its screens in `05-ux-ui/SCREENS.md`. |
| Deploying the Notification Service on the governance authority agent | Enabler task, not a story (S3). |
| Full CDM (A20) | Architecture deliverable, not team behaviour. |
| Whether the EDC Connector Adapter offers a query for negotiations (O4) | Open with the contract-billing owners; OFFB-23 and OFFB-30 AC4 assume it does. |
| Who rolls out the Contract Manager on every participant agent (O5) | Open; OFFB-30 checks the deployed agent, not who deploys it. |
| Token exchange in the Keycloak realm (O6) | Assumed (O6, 5 Dec 2026); OFFB-1 AC7 checks token exchange and is rewritten if the IAA owners answer otherwise. To be checked with them before go-live. |
| Re-onboarding an offboarded organisation (O7, m36) | Assumed (O7, 5 Dec 2026): the 409 of createParticipant comes from a unique organisation name and an OFFBOARDED participant does not count; OFFB-14 AC20 to AC25 check it. How names are compared (case, spaces) is the existing rule of createParticipant and is not checked here. To be checked with the IAA owners before go-live. |
| OFFB-7 AC4, AC12, AC14 (A34, factory run 1) | Not verifiable black box: a test stack offers no host outside .example and no endpoint behind a private address; covered by the service's own tests. |
| OFFB-3 AC10, OFFB-4 AC8, AC9, OFFB-11 AC11, OFFB-12 AC11, and the 500 criteria OFFB-25 AC12, AC16, AC20 and OFFB-26 AC13 (A35, factory run 1) | Need a forced internal fault. Tests may pause or restart the service from outside, but it has no fault hook and no test-only switch; covered by the service's own tests. |
| Which credentialId function the Identity Provider uses (O8) | Assumed until its owners answer: the published limit of 64 characters stays (step 2 §9). OFFB-7 AC4 and OFFB-13 AC16 check the published form only. |
| Token lifespan of the realm, and tokens with another audience or issuer (O9) | Assumed until the IAA owners answer: a test client with a lifespan of 5 seconds that can issue such tokens. OFFB-2 AC4 stays as written and needs that client. |
| Stub state in the test stack (C32) | A test environment change (the stub changes the status after the PUT, E102 of the factory decisions); the criteria stay as written. |
| Design choices V1 to V6 (step 2), C27 and C28 | Accepted as proposed on 4 Dec 2026; the criteria that follow them name them. |
| Duplicate pairs named in AC21 of the validation (OFFB-2 AC1 and OFFB-1 AC1, OFFB-8 AC6 and OFFB-11 AC2, OFFB-14 AC2 and AC13, OFFB-12 AC7 and OFFB-3 AC2) | Kept, so that no criterion is renumbered; OFFB-2 AC1 now checks the gateway route rule instead (m29). To be merged when the criteria are next renumbered. |
| Compound criteria named in AC12 of the validation, other than OFFB-3 AC6 | Kept as scenario outlines; OFFB-3 AC6 was split into AC6, AC9 and AC10. |

## Coverage result

After the answers to factory run 1 (5 Dec 2026; A25 to A41, C29 to C32 accepted as proposed; O8 and O9 assumed): 358 criteria (171 main, 187 corner), 24 more than the 334 before. C31 added 17 corner criteria for the response codes that had none (OFFB-25 AC10 to AC21, OFFB-26 AC10 to AC13, OFFB-13 AC18); A36 added OFFB-25 AC22 and AC23, A30 OFFB-26 AC14, A38 OFFB-3 AC15 and OFFB-11 AC18, A31 OFFB-3 AC16 (the new 405 on every path) and A28 OFFB-5 AC13. Reworded in place: OFFB-9 AC6 and AC9 (A25), OFFB-11 AC4 and AC15 (A26, A38), OFFB-10 AC1, OFFB-29 AC1 and OFFB-1 AC7 (A27), OFFB-4 AC9 (A39), OFFB-5 AC6 (A40), OFFB-1 AC1, OFFB-26 AC1, OFFB-12 AC2 and AC9 (C30), OFFB-19 AC14 (C29), OFFB-20 AC1 (U23) and AC10 (U22). Every response code of the step 2 OpenAPI files now has a criterion (check_ids.py: no COV-CODE error).

After the assumed answers of the IAA owners (O1, O2, O6, O7; 5 Dec 2026): 322 criteria (162 main, 160 corner). OFFB-5 AC4 and AC10 were rewritten in place (only VALID agents are asked, a SUSPENDED agent makes the check NOT_POSSIBLE), OFFB-5 AC12 (corner) and OFFB-14 AC20, AC21 (main) and AC22 to AC25 (corner) were added; createParticipant is checked for its changed 201 and its 409. The paragraphs below are the earlier states.

After round 2 of the validation, and OB-R17 on 5 Dec 2026: 17 requirements and 9 process steps, each checked by at least one main criterion; every response code of the step 2 OpenAPI files is checked, the round 2 operations included (getParticipantStatus, the three Tier 2 operations, addSelfDescription and addResource); 31 stories; 334 criteria (171 main, 163 corner; OFFB-31 added 5 Dec 2026); two new questions (C27, C28). The paragraph below is the state before the validation.

Every requirement (15) is checked by at least one main criterion. Every business process step (7) and every failure exit named in step 1 and step 2 is checked, the two whose behaviour was decided by C8 and C12 included. Every response code of every operation in the four step 2 OpenAPI files is checked, 500 of offboardParticipant included (C9) and the new list operation listParticipants (C15). 26 questions (C1 to C26): 22 name a step 2 id that must change or be completed, three a step 3 id (C1, C14, C26), none a step 1 id. C3 to C26 are answered and carried into steps 2, 3 and 4 (see the journal, 4 Dec 2026); the criteria count stayed 204 (108 main, 96 corner) after them, because those answers changed existing criteria and added none. C1 and C2 stay open with the contract owners. Step 5 (U2 to U17, accepted 4 Dec 2026) added six criteria and reworded or retraced three, so the count was 210 (110 main, 100 corner); U1 stays open. The validation decisions (4 Dec 2026) rewrote criteria in ten stories, added nine criteria to existing stories and 36 for the five new stories OFFB-25 to OFFB-29, so the count is now 255 (139 main, 116 corner). The outcome of a contract check with no agent left to ask, the one point left unreconciled before, is settled by decision 3 (NOT_POSSIBLE, OFFB-5 AC4 and AC11) and removed from "Not checked". Every new response code of the forced request operations and the Catalogue's new 409 is checked.
