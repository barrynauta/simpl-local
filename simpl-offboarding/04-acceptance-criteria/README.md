# Off-boarding a participant: acceptance criteria (step 4)

Status: **accepted by the operator** (Barry asked to proceed; to be checked in the validation) (4 Dec 2026). Written from the approved requirements and business process (`01-requirements/`), the approved architecture (`02-architecture/`, with its OpenAPI files and answered questions) and the approved user stories (`03-user-stories/`, OFFB-1 to OFFB-24, S1 to S12 answered), in the criteria format of the Onboarding component (SIMPL-31515, SIMPL-8228). Open points are in [QUESTIONS.md](QUESTIONS.md) (C1 to C26) with a proposed answer. C3 to C26 were accepted as proposed on 4 Dec 2026 and carried into steps 2, 3 and 4; the criteria below follow them, and each criterion that depends on an answer names it in its Traces line. C1 and C2 stay open with the contract owners. Designing the screens (step 5) raised U1 to U17 (`05-ux-ui/QUESTIONS.md`); U2 to U17 were accepted as proposed on 4 Dec 2026. They reworded OFFB-19 AC10 (U14), retraced OFFB-20 AC1 and AC3 to listParticipants (U13), and added six criteria: OFFB-19 AC12 (NO_ADDRESS and the counts, U7), AC13 to AC15 (401, then 400, 406 and an unknown answer, then no answer, U17 and U4), and OFFB-20 AC8 and AC9 (the existing actions of a participant that is not Active, U8). U1 stays open.

Each story file keeps the step 3 text unchanged (including the notes marked "step 4" and the rewording of OFFB-14 that the answers C3 to C26 brought into step 3, and the notes marked "step 5" and the rewording of OFFB-20 that U6 to U17 brought into step 3); only the line "Acceptance criteria: to be written in step 4." is replaced by the criteria. In this run the approver asked AI to draft both kinds:

- **main**: what a product owner writes: the outcome of the story, its business rule, each failure exit of the business process. The approver reviews these as if he had written them.
- **corner**: what AI adds: boundaries, concurrency, retries, malformed input, partial failure, rights, idempotency.

Conventions used in the criteria:
- P, Q and G are participants; G is the governance authority itself. agent-a.example and agent-b.example are Tier 2 FQDNs of agents.
- An API refusal is named by its status code and problem type URN. Every problem answer has the D4 form: application/problem+json with exactly type, title, status, detail and instance (tested once, in OFFB-3 AC8).
- UI results are named as "the completed text", "the stopped text" and the like; the wording is step 5.
- S9 stays open (C1, with the contract owners): the negotiation criteria of OFFB-23 use only what A5 decided ("not FINALIZED or TERMINATED"); no state name is invented. Expired agreements are not checked until C2 is answered.

## Criteria per story

| Story | Title | Main | Corner | Total |
|---|---|---|---|---|
| [OFFB-1](OFFB-1.md) | Governance Authority off-boards a participant whose checks all pass | 4 | 4 | 8 |
| [OFFB-2](OFFB-2.md) | Only the Governance Authority role IATTR_M may off-board a participant | 3 | 4 | 7 |
| [OFFB-3](OFFB-3.md) | Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority | 3 | 5 | 8 |
| [OFFB-4](OFFB-4.md) | Only one off-boarding attempt per participant runs at a time | 1 | 4 | 5 |
| [OFFB-5](OFFB-5.md) | Offboarding service checks every agent of the participant for active contracts | 7 | 2 | 9 |
| [OFFB-6](OFFB-6.md) | Offboarding service checks a provider for active resource descriptions | 4 | 2 | 6 |
| [OFFB-7](OFFB-7.md) | A check that cannot be performed stops the off-boarding | 3 | 7 | 10 |
| [OFFB-8](OFFB-8.md) | Off-boarding stops and reports every failed check without changing anything | 6 | 3 | 9 |
| [OFFB-9](OFFB-9.md) | An interrupted off-boarding can be repeated until the participant is Offboarded | 3 | 4 | 7 |
| [OFFB-10](OFFB-10.md) | Offboarding service disables the participant's Tier 1 accounts | 4 | 5 | 9 |
| [OFFB-11](OFFB-11.md) | Every off-boarding attempt is recorded and can be read back | 6 | 8 | 14 |
| [OFFB-12](OFFB-12.md) | Offboarded participant is told by e-mail | 4 | 4 | 8 |
| [OFFB-13](OFFB-13.md) | Participant record carries a life-cycle status | 7 | 5 | 12 |
| [OFFB-14](OFFB-14.md) | Offboarding service changes the participant status | 7 | 8 | 15 |
| [OFFB-15](OFFB-15.md) | Identity Provider refuses new credentials for a participant that is not Active | 7 | 2 | 9 |
| [OFFB-16](OFFB-16.md) | Identity Provider records each agent of a participant with its Tier 2 FQDN | 4 | 1 | 5 |
| [OFFB-17](OFFB-17.md) | Identity Provider fills in the agents of participants that already hold credentials | 3 | 3 | 6 |
| [OFFB-18](OFFB-18.md) | Governance Authority starts the off-boarding from the participant list | 6 | 2 | 8 |
| [OFFB-19](OFFB-19.md) | Governance Authority sees the result of an off-boarding attempt | 6 | 9 | 15 |
| [OFFB-20](OFFB-20.md) | Participant list shows the status of each participant | 7 | 2 | 9 |
| [OFFB-21](OFFB-21.md) | Catalogue counts the active resource descriptions of a participant | 3 | 7 | 10 |
| [OFFB-22](OFFB-22.md) | Catalogue refuses to publish or approve a resource description of a participant that is not Active | 4 | 1 | 5 |
| [OFFB-23](OFFB-23.md) | Contract Manager counts the active contracts of its agent | 5 | 6 | 11 |
| [OFFB-24](OFFB-24.md) | Only the governance authority may ask a Contract Manager for its active contracts | 3 | 2 | 5 |
| **Total** | | **110** | **100** | **210** |

## Coverage: requirements

Criteria are written as OFFB-n ACm.

| Requirement | Checked by |
|---|---|
| OB-R01 | OFFB-1 AC1; OFFB-3 AC1, AC3; OFFB-18 AC1 to AC5; OFFB-19 AC6 |
| OB-R02 | OFFB-5 AC1, AC2, AC4, AC8; OFFB-16 AC1; OFFB-17 AC1, AC3; OFFB-23 AC1 to AC3; OFFB-24 AC1 |
| OB-R03 | OFFB-6 AC1, AC2; OFFB-21 AC1 to AC3 |
| OB-R04 | OFFB-3 AC6; OFFB-8 AC1 to AC5, AC8; OFFB-11 AC2; OFFB-19 AC2 to AC4 |
| OB-R05 | OFFB-1 AC1 to AC3, AC5, AC6; OFFB-9 AC3; OFFB-10 AC1, AC2; OFFB-14 AC2, AC3; OFFB-15 AC7; OFFB-19 AC1, AC12 |
| OB-R06 | OFFB-1 AC4; OFFB-3 AC2; OFFB-10 AC1; OFFB-14 AC2, AC4; OFFB-15 AC1 to AC6; OFFB-18 AC6; OFFB-20 AC9; OFFB-22 AC1 to AC3 (via OB-R10) |
| OB-R07 | OFFB-1 AC3; OFFB-3 AC7; OFFB-4 AC1, AC3; OFFB-9 AC1 to AC5; OFFB-10 AC3 to AC5; OFFB-14 AC1, AC5, AC6; OFFB-15 AC1, AC2, AC6; OFFB-18 AC7; OFFB-19 AC5, AC6; OFFB-20 AC5, AC8; OFFB-22 AC3 |
| OB-R08 | OFFB-5 AC6, AC7; OFFB-7 AC1 to AC7; OFFB-8 AC5; OFFB-17 AC1; OFFB-19 AC3; OFFB-21 AC8; OFFB-23 AC4 to AC6 |
| OB-R09 | OFFB-5 AC2, AC3; OFFB-6 AC2; OFFB-21 AC1; OFFB-23 AC1, AC2 (expired contracts: not checked, C2) |
| OB-R10 | OFFB-22 AC1 to AC3 |
| OB-R11 | OFFB-2 AC1 to AC3; OFFB-11 AC5; OFFB-14 AC7; OFFB-18 AC6; OFFB-19 AC10, AC13 |
| OB-R12 | OFFB-12 AC1 to AC5; OFFB-19 AC12 |
| OB-R13 | OFFB-1 AC8; OFFB-5 AC9; OFFB-8 AC6; OFFB-9 AC7; OFFB-11 AC1 to AC4 |
| OB-R14 | OFFB-5 AC4, AC5; OFFB-6 AC3, AC4; OFFB-8 AC8; OFFB-13 AC7; OFFB-16 AC3; OFFB-19 AC7 |
| OB-R15 | OFFB-1 AC2; OFFB-3 AC2; OFFB-10 AC9; OFFB-12 AC7; OFFB-13 AC1 to AC4; OFFB-14 AC4; OFFB-18 AC6; OFFB-19 AC8, AC11; OFFB-20 AC1 to AC4, AC9 |

Every requirement is checked by at least one main criterion.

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
| BP-OB.02 | check cannot be performed | OFFB-5 AC7; OFFB-7 AC1, AC3 to AC7, AC10; OFFB-23 AC4, AC5 |
| BP-OB.02 | one agent reports active contracts, another cannot be asked (C3) | OFFB-7 AC3 |
| BP-OB.02 | agent with only revoked or expired credentials is not asked (C4) | OFFB-5 AC4 |
| BP-OB.02 | overall time limit reached (C6) | OFFB-7 AC10 |
| BP-OB.02 | never held a credential (A18, not applicable) | OFFB-5 AC6 |
| BP-OB.03 | no active resource descriptions (passes) | OFFB-6 AC1; OFFB-21 AC2 |
| BP-OB.03 | active resource descriptions found | OFFB-6 AC2; OFFB-21 AC1 |
| BP-OB.03 | check cannot be performed | OFFB-7 AC2, AC10; OFFB-21 AC8 |
| BP-OB.03 | consumer only (passes, not applicable) | OFFB-6 AC3 |
| BP-OB.04 | report failed checks, nothing changes | OFFB-8 AC1 to AC6, AC8; OFFB-19 AC2 to AC4 |
| BP-OB.04 | try again after the participant prepared its exit | OFFB-8 AC7 |
| BP-OB.05 | happy path: Offboarding, revoke, accounts disabled, Offboarded | OFFB-1 AC1 to AC3; OFFB-10 AC1, AC2; OFFB-14 AC1, AC2; OFFB-19 AC1 |
| BP-OB.05 | revocation interrupted | OFFB-9 AC1 |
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
| All steps | every attempt recorded (OB-R13) | OFFB-11 AC1 to AC4 |

## Coverage: OpenAPI response codes per operation

| operationId | Code | Checked by |
|---|---|---|
| offboardParticipant | 201 COMPLETED | OFFB-1 AC1, AC6; OFFB-9 AC2, AC3; UI side: OFFB-19 AC1, AC12 |
| offboardParticipant | 201 STOPPED | OFFB-8 AC1, AC4, AC5 |
| offboardParticipant | 201 INTERRUPTED | OFFB-9 AC1, AC4 (also after an unexpected error, C9), AC5; OFFB-10 AC3 |
| offboardParticipant | Location header | OFFB-1 AC8 |
| offboardParticipant | 400 invalidInput | OFFB-3 AC4; UI side: OFFB-19 AC14 |
| offboardParticipant | 401 authenticationRequired | OFFB-2 AC3, AC4, AC6; UI side: OFFB-19 AC13 |
| offboardParticipant | 403 accessDenied | OFFB-2 AC2, AC5, AC7; UI side: OFFB-19 AC10 |
| offboardParticipant | 404 resourceNotFound | OFFB-3 AC1; UI side: OFFB-19 AC10 (U14) |
| offboardParticipant | 406 notAcceptable | OFFB-3 AC5; UI side: OFFB-19 AC14 |
| offboardParticipant | 409 invalidState | OFFB-3 AC2, AC3 |
| offboardParticipant | 409 resourceInUse | OFFB-4 AC1, AC2 |
| offboardParticipant | 500 internalError | OFFB-3 AC6 (only before the Offboarding mark, C9); UI side: OFFB-19 AC10 |
| offboardParticipant | 503 dependencyUnavailable | OFFB-3 AC6 (also when marking Offboarding fails, C8), AC7 (C9); UI side: OFFB-19 AC10 |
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
| getParticipant | 400 invalidInput | OFFB-13 AC10 |
| getParticipant | 401 authenticationRequired | OFFB-13 AC9 |
| getParticipant | 403 accessDenied | OFFB-13 AC8 |
| getParticipant | 404 resourceNotFound | OFFB-13 AC11 |
| getParticipant | 500 internalError | OFFB-13 AC12 |
| listParticipants | 200 (status per item, filter statuses) | OFFB-13 AC3, AC4; OFFB-20 AC1, AC3, AC4, AC7 (through the UI, U13) |
| listParticipants | 400 invalidInput (unknown statuses value, C15) | OFFB-13 AC4 |
| updateParticipantStatus | 200 | OFFB-14 AC1, AC2, AC6, AC13 |
| updateParticipantStatus | 400 invalidInput | OFFB-14 AC10 (also a body with status ACTIVE, C14) |
| updateParticipantStatus | 401 authenticationRequired | OFFB-14 AC9 |
| updateParticipantStatus | 403 accessDenied | OFFB-14 AC7, AC8 |
| updateParticipantStatus | 404 resourceNotFound | OFFB-14 AC12 |
| updateParticipantStatus | 409 invalidState | OFFB-14 AC3 to AC5 |
| updateParticipantStatus | 415 unsupportedMediaType | OFFB-14 AC11 |
| updateParticipantStatus | 500 internalError | OFFB-14 AC15 |
| updateParticipantStatus | 503 dependencyUnavailable | OFFB-14 AC14 |
| createCredential | 409 invalidState (new) | OFFB-15 AC1, AC8 |
| updateParticipantCSR | 400 invalidInput (new: no dNSName, more than one, or not a valid host name, C16) | OFFB-16 AC2; OFFB-15 AC9 |
| updateParticipantCSR | 409 invalidState (new) | OFFB-15 AC2, AC8 |
| updateCredential | 409 invalidState (new) | OFFB-15 AC3, AC4, AC8; revocation stays allowed: OFFB-15 AC7 |
| createParticipantAutomaticRenewal | 409 invalidState (new) | OFFB-15 AC5 |
| updateParticipantAutomaticRenewal | 409 invalidState (new) | OFFB-15 AC5 |
| getActiveResourceDescriptionSummary | 200 | OFFB-21 AC1 to AC3, AC10; OFFB-6 AC1, AC2 |
| getActiveResourceDescriptionSummary | 400 invalidInput | OFFB-21 AC6 |
| getActiveResourceDescriptionSummary | 401 authenticationRequired | OFFB-21 AC5 |
| getActiveResourceDescriptionSummary | 403 accessDenied | OFFB-21 AC4 |
| getActiveResourceDescriptionSummary | 406 notAcceptable | OFFB-21 AC7 |
| getActiveResourceDescriptionSummary | 500 internalError | OFFB-21 AC9 |
| getActiveResourceDescriptionSummary | 503 dependencyUnavailable | OFFB-21 AC8; caller side: OFFB-7 AC2 |
| getActiveContractSummary | 200 | OFFB-23 AC1 to AC3; OFFB-24 AC1; OFFB-5 AC1 to AC4 |
| getActiveContractSummary | 401 authenticationRequired | OFFB-24 AC3 to AC5; caller side: OFFB-7 AC7 |
| getActiveContractSummary | 403 accessDenied | OFFB-24 AC2; caller side: OFFB-7 AC7 |
| getActiveContractSummary | 406 notAcceptable | OFFB-23 AC10 |
| getActiveContractSummary | 500 internalError | OFFB-23 AC11; caller side: OFFB-7 AC6 |
| getActiveContractSummary | 503 dependencyUnavailable | OFFB-23 AC4, AC6 |
| getActiveContractSummary | 504 dependencyTimeout | OFFB-23 AC5; caller side: OFFB-7 AC6 |

Operations outside the four step 2 files, used by the stories: searchUsers and updateUserById (published Users and Roles API, I13) in OFFB-10 AC1, AC5 to AC9; the Catalogue's existing publication and approval, with its new 409 invalidState (AD-14, no new operation), in OFFB-22 AC1 to AC5; the EmailNotification message on topic notifications (I12) in OFFB-12.

## Not checked, and why

| Item | Reason |
|---|---|
| Expired contracts (OB-R09) | Mechanism not decided between the two options of A5; open with the contract owners (C2). |
| Exact EDC negotiation state names | S9 stays open with the contract owners (C1); OFFB-23 AC2 tests the decided rule of A5 only. |
| A participant whose recorded agents all have only REVOKED or EXPIRED credentials | C4 says such agents are not asked, but not what the contract check gives when no agent is left to ask (PASSED, or NOT_POSSIBLE as for a credential without an agent in AD-19). To be settled in the validation; step 5 U10 asks to settle it here before an optional reason is added to CheckOutcome, and it is still open. |
| A second e-mail after a crash of the outbox relay | Accepted (C13); OFFB-12 AC6 checks that every copy carries the attempt id. |
| Screens for the migration report of C17 | Not a screen of this process; OFFB-17 AC6 checks the report's content only. |
| Delay before other agents see a revocation (A15) | Accepted known limit (step 2 §9); OFFB-1 AC4 checks the governance authority's gateway only. |
| Window between the checks and the Offboarding mark (Q5) | Accepted known limit (step 1). |
| A tampered agent answering falsely, Tier 1 accounts under another spelling | Accepted known limits (step 2 §9). |
| Screen texts, e-mail text, navigation | Step 5 (`05-ux-ui/`). The UI criteria are mapped to its screens in `05-ux-ui/SCREENS.md`. |
| Deploying the Notification Service on the governance authority agent | Enabler task, not a story (S3). |
| Full CDM (A20) | Architecture deliverable, not team behaviour. |

## Coverage result

Every requirement (15) is checked by at least one main criterion. Every business process step (7) and every failure exit named in step 1 and step 2 is checked, the two whose behaviour was decided by C8 and C12 included. Every response code of every operation in the four step 2 OpenAPI files is checked, 500 of offboardParticipant included (C9) and the new list operation listParticipants (C15). 26 questions (C1 to C26): 22 name a step 2 id that must change or be completed, three a step 3 id (C1, C14, C26), none a step 1 id. C3 to C26 are answered and carried into steps 2, 3 and 4 (see the journal, 4 Dec 2026); the criteria count stayed 204 (108 main, 96 corner) after them, because those answers changed existing criteria and added none. C1 and C2 stay open with the contract owners. Step 5 (U2 to U17, accepted 4 Dec 2026) added six criteria and reworded or retraced three, so the count is now 210 (110 main, 100 corner); U1 stays open.
