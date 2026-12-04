# Off-boarding: a new business process through all eight steps, journal

Started 4 Dec 2026. Operator and approver: Barry Nauta. Engine: ~/src/spec-factory. Repository folder: simpl-local/simpl-offboarding, one sub-folder per step (Barry, 4 Dec).

Purpose: the first run that writes steps 1 to 5 (requirements, architecture, user stories, acceptance criteria, UX and UI) as well as steps 6 to 8 (code, tests, documentation). It tests the claim on the AI mini-lab deck (slide 19) that people write the early steps with AI checking, and AI writes the later steps with people checking.

Scope: the agreed minimum. It is a new business process for Simpl-Open, written from scratch. Earlier proposals and contract positions are not inputs. The step 1 input is written fresh from the requirements alone, with no names and no history.

| Step | Who writes | Approver | Status |
|---|---|---|---|
| 1 Requirements | People (the agreed minimum), with an AI check | Barry | approved 4 Dec: Q1 to Q10 yes, Q4 drafts can no longer be activated (OB-R10), Q7 changed to an e-mail to the participant (OB-R12) |
| 2 Architecture | AI, following Simpl patterns and API guidelines | Barry | draft 4 Dec: 18 decisions (AD-01 to AD-18), 24 questions (A1 to A24), 4 OpenAPI files; waiting for the approver |
| 3 User stories | AI | Barry | not started |
| 4 Acceptance criteria | People write the main criteria, AI adds the corner cases | Barry | not started |
| 5 UX and UI | AI | Barry | not started |
| 6 to 8 Code, tests, docs | Factory steps 10 to 70 | Gates | not started |

## Step 1 business process views (4 Dec 2026)

Barry: step 1 mirrors the existing Onboarding (BP03A): a high-level and a detailed business process, drawn in ArchiMate. Added `01-requirements/business-process/`: README in the BP03A structure, the ArchiMate model in the Open Group exchange format (`bp-ob-offboarding.xml`), and figure 1 (overview, happy path) and figure 2 (detailed, failure exits) drawn from the same model by `views.py`. The process id BP-OB is provisional. The architecture agent was told not to write business process views in step 2.

## Step 2 review, first answers (4 Dec 2026)

- A1: OpenAPI 3.0.3, as guideline API-04 and the Onboarding OpenAPI (version line changed in the four files).
- A18: yes, recorded as an assumption in AD-09 and the known limits.
- A2: to be validated. A separate agent checked the public architecture and code: holds partly. The GA can call another agent over Tier 2, but does not know the addresses of a participant's agents (no URL or FQDN in the Identity Provider's participant record; only providers' connector endpoints in their catalogue offerings; one agent per role). Still open, with a proposal to record each agent's Tier 2 FQDN when its credential is issued.
- Barry: write dynamic views in ArchiMate linking the business process steps to the application components, as for Onboarding. Added `02-architecture/dynamic-views/`: README with the trace, four views (BP-OB.01; .02 to .04; .05; .06 and .07) and one combined ArchiMate model with the step 1 views, drawn by `dynamic_views.py`.
- A2 approved: the Identity Provider records each agent's Tier 2 FQDN from the CSR when it issues a credential, with a one-time backfill from issued certificates (new decision AD-19). Carried into the Identity Provider OpenAPI changes (ParticipantAgent, agents on the participant), the sequence, the component table, the known limits and dynamic views 1 and 2.
- Remaining questions: A5 (all but TERMINATED, plus open negotiations), A7 (IATTR_M only), A8 (Tier 2 credentials and Tier 1 accounts; Users and Roles added to dynamic view 3), A11 (201 with result STOPPED) and A16 (the Catalogue refuses an inactive issuer) decided one by one as recommended; the other 15 accepted as proposed. All 24 questions answered.

## Step 2 approved, step 3 started (4 Dec 2026)

Step 2 approved and committed (1cf0f4d9). Barry: changing course is part of the test; a later decision is made in its own step, carried to every step that traces to it, and the code is rebuilt. Every step therefore names the ids it traces to. Step 3 brief written (engine authoring/03-user-stories.md); stories use the key OFFB and carry a Traces to line; no acceptance criteria yet (step 4).

## Step 3 user stories, and what went back to steps 1 and 2 (4 Dec 2026)

24 stories (OFFB-1 to OFFB-24): Offboarding service 12, Identity Provider 5, participant list UI 3, Catalogue 2, Contract Manager 2. Every requirement, process step, interface and OpenAPI operation is covered. Writing them showed 12 points (S1 to S12); Barry accepted every proposed answer. Seven went back into step 2, two only into step 1 and 2 wording. This is the first evidence for the test: a later step found gaps in two approved earlier steps.

| Point | Found by story | Changed in | Change |
|---|---|---|---|
| S1 | OFFB-10 | step 2: AD-05, interface I13, known limits | Tier 1 accounts disabled through Users and Roles (searchUsers by organisation, updateUserById enabled false); failure makes the attempt Interrupted |
| S2 | OFFB-6 | step 2: I3, Identity Provider OpenAPI | participantRoles (provider, consumer) on the participant read |
| S4 | OFFB-11 | step 2: section 6, offboarding OpenAPI | e-mail state kept in the outbox entry, the attempt record never changes |
| S5 | OFFB-11 | step 2: section 4.2, section 6, model, offboarding OpenAPI | refused calls go to the log only, no attempt (A19) |
| S6 | OFFB-15, OFFB-16 | step 2: Identity Provider OpenAPI | CSR, reactivation and automatic renewal operations with 409, CSR without dNSName gives 400 |
| S8 | OFFB-22 | step 2: I9, catalogue OpenAPI | reverse issuer mapping through the credential subject |
| S10 | OFFB-5 | step 2: AD-09 | "never held a credential" = no recorded agent and no credential in any status |
| S11 | | step 2: catalogue and contract manager OpenAPI | stale "open in A3, A5, A6" removed |
| S12 | | steps 1 and 2: status lines | approved, not draft |
| S3, S7, S9 | OFFB-12, OFFB-19, OFFB-23 | stories only | enabler task for the deployment team; no attempt history; connector state names still to confirm before step 4 |

## Step 4 acceptance criteria, and what went back to steps 2 and 3 (4 Dec 2026)

204 acceptance criteria for the 24 stories: 108 main and 96 corner. The deck splits step 4 as "people write the main criteria, AI adds the corner cases"; in this run the approver asked AI to draft the main criteria as well, for his review, so the main criteria were drafted by AI instead of written by people. Writing them raised 26 questions (C1 to C26 in `04-acceptance-criteria/QUESTIONS.md`). C3 to C26 were accepted as proposed and carried into every step they affect; step 1 needed no change. C1 (the EDC connector's negotiation state names, S9) and C2 (how an expired contract leaves FINALIZED) stay open: both need the contract owners, outside this run. The criteria use only what A5 decided, and the count stays 204, because the answers changed existing criteria and added none.

| Question | In a few words | Changed in | Change |
|---|---|---|---|
| C3 | two agents: one FAILED, one unreachable | step 2: AD-09, section 4.5, offboarding OpenAPI CheckOutcome; step 3: OFFB-5 note; step 4: OFFB-7 AC3 | NOT_POSSIBLE without activeCount, never a partial count |
| C4 | which recorded agents are asked | step 2: AD-19, section 6, I10, section 9, Identity Provider OpenAPI (agents, ParticipantAgent, CSR), dynamic views; step 3: OFFB-5, OFFB-16 notes; step 4: OFFB-5 AC4, OFFB-16 AC5 | ask every tier2Fqdn whose latest credential is VALID or SUSPENDED; one entry per FQDN, pointing to the latest credential |
| C5 | 401, 403 or a malformed body from the Contract Manager | step 2: section 6, AD-09, section 4.5, dynamic views; step 3: OFFB-7 note; step 4: OFFB-7 AC7 | any answer other than 200 with a valid body is NOT_POSSIBLE |
| C6 | what happens at the 60 second limit | step 2: section 6, AD-09, section 4.1 (par), A22 refined, dynamic views; step 3: OFFB-7 note; step 4: OFFB-7 AC10 | agents and Catalogue called in parallel; no answer at the limit is NOT_POSSIBLE, result STOPPED |
| C7 | which errors are retried | step 2: section 6, AD-09, section 4.5, A22 refined; step 3: OFFB-7 note; step 4: OFFB-7 AC6, AC9 | retry timeout, connection failure, 502, 503, 504; not 500, 4xx, TLS failure, open circuit |
| C8 | setting OFFBOARDING fails after the checks | step 2: section 3, section 6, AD-03, offboarding OpenAPI ServiceUnavailable, A19 refined; step 4: OFFB-3 AC6, README | 503 dependencyUnavailable, no attempt, log line; counts as before any change |
| C9 | errors after the first change | step 2: section 3, 4.1, 4.7, section 6, AD-03, offboarding OpenAPI (post, InternalServerError, ServiceUnavailable); step 3: OFFB-9 note; step 4: OFFB-3 AC6, AC7, OFFB-9 AC4, README | after the mark every error ends INTERRUPTED and is recorded; OFFBOARDED only once record and outbox can be written, else 503 and the participant stays OFFBOARDING |
| C10 | Tier 1 accounts in the attempt record | step 2: section 6, section 7, AD-05, offboarding OpenAPI Offboarding (disabledAccounts, required, examples); step 3: OFFB-10, OFFB-11 notes; step 4: OFFB-1 AC1, OFFB-8 AC1, OFFB-10 AC1, OFFB-11 AC1 | new property disabledAccounts |
| C11 | token and match for searchUsers and updateUserById | step 2: I13, AD-05, section 4.1, section 6, section 9, A12 refined; step 3: OFFB-10 note; step 4: OFFB-1 AC7, OFFB-10 AC1, AC7 | the operator's token; exact, case-sensitive organisation match, spelling and case kept as a known limit |
| C12 | no applicantEmail | step 2: section 4.1, section 6, AD-13, offboarding OpenAPI NotificationState (NO_ADDRESS) and example, A13 refined, dynamic views; step 3: OFFB-12 note; step 4: OFFB-1 AC1, OFFB-12 AC3, README | off-boarding completes, no EmailNotification, notification NO_ADDRESS |
| C13 | duplicate e-mail after a relay crash | step 2: section 6, AD-13, section 9, offboarding OpenAPI NotificationState; step 3: OFFB-12 note; step 4: OFFB-12 AC1, AC6 | accepted; the message carries the attempt id |
| C14 | body with status ACTIVE on the status change | step 2: Identity Provider OpenAPI updateParticipantStatus, BadRequest; step 3: OFFB-14 reworded, with note; step 4: OFFB-14 AC10, README | 400 invalidInput for ACTIVE; 409 only for OFFBOARDED to OFFBOARDING and ACTIVE to OFFBOARDED |
| C15 | list operation and statusChangeTimestamp of existing participants | step 2: Identity Provider OpenAPI (listParticipants with statuses, ParticipantPagedResponse, ParticipantStatus, statusChangeTimestamp), I3; step 3: OFFB-13, OFFB-20 notes and traces, README; step 4: OFFB-13 AC3 to AC5, README | listParticipants with statuses (array, unknown value 400); existing participants get the migration time |
| C16 | CSR with several or invalid dNSNames | step 2: AD-19, I7, Identity Provider OpenAPI updateParticipantCSR, BadRequest; step 3: OFFB-16 note; step 4: OFFB-16 AC2 | exactly one valid dNSName, else 400 invalidInput |
| C17 | which credentials the migration reads | step 2: AD-19, section 9, Identity Provider OpenAPI description; step 3: OFFB-17 note; step 4: OFFB-17 AC6 | VALID and SUSPENDED only; certificate without dNSName gives no agent and goes into a migration report |
| C18 | attempt id of another participant | step 2: offboarding OpenAPI getOffboarding, NotFound, A19 refined; step 3: OFFB-11 note; step 4: OFFB-11 AC6 | 404 resourceNotFound |
| C19 | lock across instances and after a crash | step 2: AD-16, section 6, A22 refined; step 3: OFFB-4 note; step 4: OFFB-4 AC2, AC4 | lock in the shared store, expiry 120 seconds |
| C20 | who sees the Off-board action, confirmation on repeat | step 3: OFFB-18, OFFB-19 notes; step 4: OFFB-18 AC6, OFFB-19 AC6 (step 5 to follow) | hidden without IATTR_M and for isAuthority; repeat asks for confirmation again |
| C21 | no issuer id, descriptions waiting for approval | step 2: AD-08, catalogue OpenAPI, A3 refined; step 3: OFFB-21 note; step 4: OFFB-21 AC1, AC2 | no issuer id gives 0; waiting descriptions are not counted |
| C22 | Catalogue refusal when the status cannot be read | step 2: AD-14, I9, section 4.8, section 6, catalogue OpenAPI, A16 refined; step 3: OFFB-22 note; step 4: OFFB-22 AC5 | 503 dependencyUnavailable when unreadable, 409 invalidState when the issuer maps to no participant |
| C23 | attribute that identifies the governance authority | step 2: AD-07, I10, contract manager OpenAPI x-simpl-abac and Forbidden; step 3: OFFB-24 note; step 4: OFFB-24 AC1, AC2 | participant type GOVERNANCE_AUTHORITY, carried by the governance authority's own credential |
| C24 | 1..2 check outcomes in the model | step 2: section 7 | 0..2 |
| C25 | Forbidden "recorded", 400 and 406 missing | step 2: offboarding OpenAPI Forbidden and ServiceUnavailable, section 6, A19 refined; step 3: OFFB-11 note; step 4: OFFB-11 AC4 | "written to the log only"; 400 and 406 (and 500, after C9) listed as creating no attempt |
| C26 | step 3 README out of date | step 3: README (index of OFFB-10, OFFB-13, OFFB-15, OFFB-16, OFFB-20; OB-R07; operation and interface tables; coverage result) | I13, searchUsers, updateUserById, the four credential operations and listParticipants added; 13 interfaces |

Earlier answers in step 2 QUESTIONS.md were not rewritten; A2, A3, A12, A13, A16, A19 and A22 carry "refined by Cn" in their approver cell. One point is not reconciled: C4 says agents with only REVOKED or EXPIRED credentials are not asked, but not what the contract check gives when no agent is left to ask; it is listed under "Not checked" in the step 4 README for the validation. The attribute named for C23 (participant type GOVERNANCE_AUTHORITY) comes from the public Identity Provider documentation; that the ephemeral proof carries it should be confirmed with the IAA owners.
