# Off-boarding: a new business process through all eight steps, journal

Started 4 Dec 2026. Operator and approver: Barry Nauta. Engine: ~/src/spec-factory. Repository folder: simpl-local/simpl-offboarding, one sub-folder per step (Barry, 4 Dec).

Purpose: the first run that writes steps 1 to 5 (requirements, architecture, user stories, acceptance criteria, UX and UI) as well as steps 6 to 8 (code, tests, documentation). It tests the claim on the AI mini-lab deck (slide 19) that people write the early steps with AI checking, and AI writes the later steps with people checking.

Scope: the agreed minimum. It is a new business process for Simpl-Open, written from scratch. Earlier proposals and contract positions are not inputs. The step 1 input is written fresh from the requirements alone, with no names and no history.

| Step | Who writes | Approver | Status |
|---|---|---|---|
| 1 Requirements | People (the agreed minimum), with an AI check | Barry | approved 4 Dec: Q1 to Q10 yes, Q4 drafts can no longer be activated (OB-R10), Q7 changed to an e-mail to the participant (OB-R12); OB-R16 added by the validation decisions |
| 2 Architecture | AI, following Simpl patterns and API guidelines | Barry | approved 4 Dec; 25 decisions (AD-01 to AD-25) after round 2 of the validation; V1 to V6 proposed, O1 to O7 open with other owners; answers to O1, O2, O6 and O7 assumed 5 Dec |
| 3 User stories | AI | Barry | approved 4 Dec; 30 stories after round 2 |
| 4 Acceptance criteria | People write the main criteria, AI adds the corner cases | Barry | accepted 4 Dec by the operator; 315 criteria after round 2; 322 after the IAA assumptions (5 Dec) |
| 5 UX and UI | AI | Barry | draft 4 Dec; 156 texts, 24 wireframes after round 2 |
| 6 to 8 Code, tests, docs | Factory steps 10 to 70 | Gates | not started |

Status table updated in round 2 of the validation (m6); the sections below keep their own state of the day. In the step 2 entry, "the other 15 accepted as proposed" should read 16 (A1 and A18 were answered separately, m6).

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

## Step 5 UX and UI, and what went back to steps 2 to 4 (4 Dec 2026)

Step 5 (`05-ux-ui/`) holds the screens and dialogs in SCREENS.md: the changed participant list (S1) and participant detail (S2) of the Identity Provider frontend, one new off-boarding dialog (D1) with its states D1.1 to D1.7 (confirmation, repeat confirmation, running, completed, stopped, interrupted, error), and the e-mail to the participant (E1). It also holds 111 texts (90 new, 21 existing and assumed) in texts.json, with TEXTS.md as the catalogue; 18 wireframes (SVG and PNG, drawn by `wireframes/wireframes.py` from texts.json); the shared patterns P1 to P8 (PATTERNS.md); and the navigation per role (NAVIGATION.md). The 26 UI criteria of step 4 (OFFB-18 to OFFB-20) were mapped to screen elements; with the six criteria added below the mapping now covers 32. Designing them raised 17 questions (U1 to U17 in `05-ux-ui/QUESTIONS.md`). U2 to U17 were accepted as proposed and carried into every step they affect; step 1 and the ArchiMate files needed no change. U1 (the real layout and texts of the existing Identity Provider frontend) stays open: it needs the frontend itself, outside this run.

| Question | In a few words | Changed in | Change |
|---|---|---|---|
| U2 | Off-board hidden or disabled with a reason | step 5: PATTERNS P2, SCREENS mapping of OFFB-18 AC6 | kept hidden, as C20 decided; no change in steps 3 and 4 |
| U3 | closing the dialog or leaving the page while it runs | step 5: SCREENS D1.3 and D1 actions, PATTERNS P4 | the dialog cannot be closed while running, leaving asks first; the call goes on and the status column shows the outcome |
| U4 | no answer from the gateway or browser | step 2: AD-10, section 6, offboarding-v1.yaml offboardParticipant, A22 refined; step 4: OFFB-19 AC15, C6 refined; step 5: SCREENS D1.3, D1.7, PATTERNS P4, P8 | the Tier 1 gateway's limit is above 60 seconds; the UI waits at most 75 seconds, then shows that no answer came and reads the status again |
| U5 | two 409 invalidState cases with one problem type | step 5 only (SCREENS D1.7) | the text is chosen from the participant read again, no API change |
| U6 | source of data space name and contact address, content of EmailNotification | step 2: AD-13, I12, section 6, A13 refined; step 3: OFFB-12 note (also in the step 4 copy); step 5: SCREENS E1, TEXTS.md | the Offboarding service renders subject and body from the step 5 texts; two new configuration values (data space name, governance authority contact address); the authority's name from the participant with isAuthority true |
| U7 | NO_ADDRESS and the counts not checked in the UI | step 3: OFFB-19 note; step 4: OFFB-19 AC12 (new), C12 refined, README; step 5: SCREENS mapping, wireframes | new corner criterion: NO_ADDRESS tells the operator to inform the participant another way, with the counts of revoked credentials and disabled accounts |
| U8 | existing actions on an Offboarding or Offboarded participant | step 2: AD-06, section 3; step 3: OFFB-20 widened ("I want", "So that", traces OB-R06, AD-06), README; step 4: OFFB-20 AC8, AC9 (new), README; step 5: SCREENS S1, S2, PATTERNS P2, wireframes | Offboarding: Revoke stays, Suspend, Re-activate and Renew disabled with a reason; Offboarded: all four disabled with a reason; the API is unchanged (suspend not refused, reactivation and renewal already 409) |
| U9 | status filter kept after the dialog and the way back | step 5 only (SCREENS S1, NAVIGATION) | filter kept in the page address; page 1 when the filter changes |
| U10 | NOT_POSSIBLE has causes the operator cannot tell apart | step 2: section 9 known limits; step 4: README "Not checked" row; step 5: text `offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS`, SCREENS D1.5, wireframe | minimum scope: one help text naming both causes; the optional `reason` on CheckOutcome is recorded as a later change and not added; the "no agent left" outcome stays open in step 4 |
| U11 | languages | step 2: AD-13 (English); step 5: already English only | English only; keys ready for translation |
| U12 | INTERRUPTED also covers a failed disabling of Tier 1 accounts | step 2: offboarding-v1.yaml OffboardingResult, offboardParticipant, ParticipantStatus, section 3; step 3: S1 refined; step 5: text already names both | OpenAPI text names the Tier 1 accounts next to the credentials |
| U13 | read-only users and the trace of OFFB-20 | step 3: OFFB-20 "As a", README roles; step 4: OFFB-20 AC1 (Given and trace), AC3 (trace), README listParticipants row; step 5: SCREENS S1, wireframes | every user who can read the list sees the status; AC1 and AC3 trace to listParticipants |
| U14 | OFFB-19 AC10 cannot be met for 404 | step 3: OFFB-19 note; step 4: OFFB-19 AC10 reworded, README; step 5: SCREENS mapping | after 404 the participant is removed from the list and the detail page goes back to the list |
| U15 | typing the name to confirm | step 5 only (PATTERNS P1) | no: one confirmation with Cancel focused and the participant id shown |
| U16 | date format and time zone | step 2: AD-13, section 6, A13 refined; step 3: OFFB-12 note; step 5: SCREENS S2, E1 | screen: existing format, user's time zone; e-mail: date only, written out in English, governance authority's time zone |
| U17 | 401, 400, 406, unknown answer, no answer | step 3: OFFB-19 note; step 4: OFFB-19 AC13 to AC15 (new), README; step 5: SCREENS mapping, wireframes README | one criterion each for 401 (existing login), for 400, 406 and an unknown answer, and for no answer (with U4) |

Step 4 now holds 210 criteria (110 main, 100 corner): six new (OFFB-19 AC12 to AC15, OFFB-20 AC8 and AC9), one reworded (OFFB-19 AC10) and two retraced (OFFB-20 AC1, AC3). Earlier answers were not rewritten: A13 and A22 (step 2), S1 (step 3), C6 and C12 (step 4) carry "refined by Un". The texts changed in one place (the NOT_POSSIBLE help of the contract check, U10); the count stays 111 and the 18 wireframes were drawn again. Not reconciled: the outcome of a contract check with no agent left to ask, which U10 asks to settle in step 4 first, is still open (step 4 README, "Not checked"); and Re-activate and Renew are assumed to sit in the existing credentials section of S2, which only U1 can confirm.

## Validation decisions carried into steps 1 to 5 (4 Dec 2026)

The validation of steps 1 to 5 (`validation/VERIFIED.md`) ended in 11 decisions by Barry (`validation/DECISIONS.md`). Each was carried into every step it touches, in order 1 to 5. Earlier answers were not rewritten: A1 to A4, A8, A9, A12, A13 and A18 (step 2), S1, S2 and S8 (step 3), C4, C10, C11, C21 and C23 (step 4) and U10 (step 5) carry "refined by decision N" (C11 "replaced"). Design choices the decisions leave open are F1 to F6 in `02-architecture/QUESTIONS.md`, each with the most conservative proposal, awaiting the approver; U18 in `05-ux-ui/QUESTIONS.md` likewise. Points that need other owners are O1 to O3 in the same file.

| Decision | What changed | Where |
|---|---|---|
| 1 Tier 1 accounts by recorded user ids | Onboarding records the Tier 1 user ids it creates and serves them (new I14); one-time backfill by `email` = `applicantEmail`, never by organisation (F5); the attempt records `disabledUserIds` | step 2: §2 Onboarding row, §4.1, §5 I13 and I14, §6 Tier 1 accounts, §9, AD-05, AD-21, offboarding-v1.yaml; step 3: OFFB-10 reworded, OFFB-28 new; step 4: OFFB-1 AC1, OFFB-10 AC1 to AC10, OFFB-11 AC1, OFFB-28 (6 criteria) |
| 2 Narrow scope on Users and Roles | Scope `user:disable` on updateUserById and the lookup; the Offboarding service calls with its own token and passes the operator id; operators keep IATTR_M only | step 2: §2 Users and Roles row, §5 I13 (changed), §6 role and tokens, A12 refined; step 3: OFFB-2 note, OFFB-29 new; step 4: OFFB-1 AC7, OFFB-10 AC1, OFFB-29 (5 criteria) |
| 3 NOT_POSSIBLE plus forced off-boarding with four eyes | A recorded agent not asked, or no agent left, is NOT_POSSIBLE; new requirement OB-R16; forced request with mandatory reason, confirmed by a second IATTR_M user, result FORCED; four new operations (I15); known limit m17 | step 1: OB-R16, Q2 refined, known limit, BP-OB.08 and BP-OB.09, figure 2; step 2: §3, §4.5, §4.9 new, §6, §7, AD-09, AD-20, I15, §9, offboarding-v1.yaml (FORCED, forced request paths and schemas, sameOperator), dynamic view 5 new; step 3: OFFB-5 note, OFFB-25 to OFFB-27 new; step 4: OFFB-5 AC4 rewritten, AC11 new, OFFB-25 to OFFB-27 (25 criteria), "Not checked" row removed; step 5: D1.5 action, D1.8, D2, S2 pending state, P9, NAVIGATION, 34 texts, 6 wireframes |
| 4 Suspend right after the mark | Every Valid credential suspended in one step before the first revocation; Q5 window bounded | step 1: Q5 known limit and Q5 refined, BP-OB.05 text; step 2: §3, §4.1, §4.7, §6, AD-03, AD-04, AD-23, §9, dynamic view 3; step 4: OFFB-1 AC3, OFFB-9 AC8, AC9; step 5: `offb.confirm.effects`, `offb.result.interrupted.body` |
| 5 Suspended agents and mTLS | Default kept (C4: suspended agents are asked); the alternative order is recorded in AD-23; question O1 to the IAA owners | step 2: §6 agents asked, AD-23, §9, O1; step 3: OFFB-5 note; step 4: OFFB-5 AC10 (conditional on O1), "Not checked" |
| 6 E-mail contract | Plain published EmailNotification (channel email, to, subject, message, no cc), attempt id in the body; deviation from API-65 recorded | step 2: new `asyncapi/offboarding-v1.yaml`, AD-13, I12, §6 e-mail, A13 refined; step 3: OFFB-12 note; step 4: OFFB-12 AC8 rewritten, AC9 new |
| 7 Error form on changed Identity Provider operations | D4 only for the new answers, schema renamed `D4Problem`; existing answers keep the published `Problem` | step 2: identityprovider changes file (description, responses split), §5, AD-15, A1 refined; step 3: OFFB-13 note; step 4: OFFB-13 AC8 to AC12 status only, README convention |
| 8 After a failed revocation | Every credential tried; any failure skips the accounts and Offboarded; INTERRUPTED with exact counts (`failedRevocations`, `failedAccounts`) | step 2: §4.1 failure branch, §4.7, §6, §7, AD-03, offboarding-v1.yaml; step 3: OFFB-9 reworded; step 4: OFFB-9 AC1, AC2, OFFB-10 AC3, OFFB-11 AC3; step 5: D1.6 counts, two texts |
| 9 Catalogue count fails closed | No issuer id gives 409, never 0; A18 participants NOT_APPLICABLE without a call (F6); issuer or participant id claim open (O3) | step 2: catalogue OpenAPI (lines 44 to 45 rewritten, 409 added), §2, §4.6, I8, AD-08, A3, A18 refined; step 3: OFFB-6, OFFB-7, OFFB-21 notes; step 4: OFFB-6 AC7, OFFB-7 AC11, OFFB-21 AC2 rewritten, AC11 new, C21 refined; step 5: two help texts |
| 10 participantRoles from identity attributes | Mapping table (DATA_PROVIDER, SERVICE_PROVIDER, APPLICATION_PROVIDER, INFRASTRUCTURE_PROVIDER to PROVIDER; DATA_CONSUMER to CONSUMER; anything else both) | step 2: §5 mapping table, I3, AD-22, identityprovider changes file, A4 refined; step 3: OFFB-6, OFFB-13 notes; step 4: OFFB-13 AC7 and OFFB-6 AC5 with named attributes |
| 11 Governance authority attribute | Built-in, non-assignable identity attribute GOVERNANCE_AUTHORITY; question O2 to the IAA owners | step 2: contract manager OpenAPI `x-simpl-abac`, AD-07, I10, §2 Security Attributes Provider row, §9; step 3: OFFB-24 note, README "not covered" row; step 4: OFFB-24 AC1, AC2, C23 refined |

Counts after this round: 16 requirements (OB-R16 new) and 9 process steps (BP-OB.08, BP-OB.09); 29 stories (OFFB-25 to OFFB-29 new); 255 acceptance criteria, 139 main and 116 corner (nine added to existing stories, 36 for the new ones; ten stories had criteria rewritten); 147 texts (36 new, five changed), 24 wireframes (six new, two changed). Figures drawn again: step 1 figures 1 and 2 (`views.py`), step 2 dynamic views 1 to 5 (`dynamic_views.py`, view 5 new), all wireframes (`wireframes.py --png`). The two ArchiMate XML files give the same XSD errors as before this round (the junction keyref errors of AM1); none were added.

Not carried, and why: the Security Attributes Provider's built-in attribute (decision 11) has no story until the IAA owners answer O2; how a participant whose agents were suspended before the off-boarding is checked under the alternative order of decision 5 is part of O1; the Onboarding OpenAPI for I14 is described (path, scope, answer shape) but not written, because it belongs to the Onboarding component.

Approver, 4 Dec 2026: F1, F2, F4, F5, F6 and U18 accepted as proposed. F3 changed: a forced request stays pending for 3 working days (Monday to Friday), not 24 hours, because 24 hours is too short across a weekend. Carried into AD-20, the forced flow, offboarding-v1.yaml, OFFB-25 (story and criteria), PATTERNS, SCREENS, the texts and the wireframes, which were drawn again. Open with other owners: O1 to O3 (IAA owners for decisions 5 and 11, catalogue owners for decision 9).

## Majors and minors fixed (4 Dec 2026)

Round 2 of the validation fixed the clusters of `validation/VERIFIED.md` that the decisions round had not handled: 12 majors and 35 minors (m17 was already handled). Each was first checked against the current text; the status per cluster, with where it landed, is the new table "Fixed in round 2" at the end of `VERIFIED.md`. Earlier answers were not rewritten: A22 (step 2), S2, S6, S7, S8 (step 3), C6 to C9, C16, C19, C22, C25 (step 4) and U7, U10, U15 (step 5) carry "refined by Mn/mn". Design choices the findings do not settle are V1 to V6 in `02-architecture/QUESTIONS.md`, C27 and C28 in step 4 and U19, U20 in step 5, each with the most conservative proposal, awaiting the approver. Points that need other owners are O4 to O7.

| Cluster | What changed | Where |
|---|---|---|
| M1 | Users and Roles: read the user, write it back whole with enabled false (updateUserById replaces the user) | step 2: §2, §4.1, I13, §6, AD-05; step 3/4: OFFB-10, OFFB-29 |
| M2 | credentialId as published (base58btc, max 64), not a UUID | step 2: Tier 1 changes file; step 4 README convention |
| M3 | Credential list per status, pageSize 100, every page; reason on every status change | step 2: §4.1, I5, I6, AD-05; step 4: OFFB-1, OFFB-9, OFFB-15 |
| M4 | The real renewal paths; Tier 2 CSR, renewal request and credential change refuse a participant not Active | step 2: new `identityprovider-tier2-v2-offboarding-changes.yaml`, I7, AD-06, §4.8; step 3/4: OFFB-15, OFFB-16 |
| M5 | Start entry and held outbox entry before the first change, end entry in one transaction, recovery job, status read back after a lost answer, repeat only after recorded passed checks (V2) | step 2: AD-24 new, AD-03, AD-04, AD-12, §3, §4.1, §6, offboarding-v1.yaml, dynamic view 3; step 4: OFFB-3, OFFB-9, OFFB-11 |
| M6 | One deadline: checks 30 s, whole call 60 s, waits 1 and 2 s, gateway 70 s, lock with owner token, one COMPLETED and one e-mail per participant (V3) | step 2: AD-16, AD-09, §6; step 4: OFFB-4, OFFB-7 AC10 |
| M10 | The refusal named in addSelfDescription and addResource; approval only if BP05B 5B.5.13 is built | step 2: catalogue OpenAPI, AD-14, §4.8, I9, dynamic views; step 4: OFFB-22 |
| M14 | Negotiations through the EDC Connector Adapter, new work (O4) | step 2: §1, §2, I11, AD-07, contract manager OpenAPI, dynamic view 2; step 3/4: OFFB-23 |
| M15 | Enabler story for the Contract Manager on every participant agent and a known limit (O5) | step 2: §2, §9, AD-07; step 3/4: OFFB-30 new |
| M16 | Allowed suffixes, address checks, no FQDN of another participant, server certificate bound to the participant (V4) | step 2: AD-25 new, AD-19, §6, both changes files; step 4: OFFB-7, OFFB-16, OFFB-17 |
| M19, m2, m3 | Junctions as AndJunction and OrJunction, parallel checks, model fixes; xmllint check built into the generators | step 1: views.py, README, figures 1 and 2; step 2: dynamic_views.py, dynamic views 1 to 5 |
| M20, m7, m11, m13, m32, m33 | Focus per dialog state, screens renamed SC1 and SC2, read-only criteria, wireframe data, accessibility details, texts | step 5: PATTERNS, SCREENS, NAVIGATION, texts.json, TEXTS.md, wireframes; step 4: OFFB-18, OFFB-19, OFFB-20 |
| m28 | Mandatory reason on every off-boarding (V1) | step 1 note; step 2: offboarding-v1.yaml, AD-11, I1; step 4: OFFB-1, OFFB-3, OFFB-11, OFFB-18; step 5: D1.1, D1.2, three texts |
| m23 | APPLICANT reads only its own participant; status-only read for the Catalogue (V6) | step 2: getParticipantStatus new, I3, I9; step 4: OFFB-13, OFFB-22 |
| m9 | dNSName rule relaxed (CN among several), version 2.1.0 with declared behaviour changes (V5) | step 2: both changes files, AD-19; step 4: OFFB-16 |
| other minors | m1, m4 (O6), m5, m6, m8, m10, m12, m14 to m16, m18 to m22, m24 to m27, m29 to m31, m34, m35, m36 (O7) | see the table in `VERIFIED.md` |

Counts after this round: 16 requirements and 9 process steps (unchanged); 25 decisions (AD-24, AD-25 new); 5 OpenAPI files (the Tier 2 changes file new) and one AsyncAPI file; 30 stories (OFFB-30 new); 315 acceptance criteria, 160 main and 155 corner (60 more than the 255 before); 156 texts; 24 wireframes, all drawn again. Figures drawn again: step 1 figures 1 and 2, dynamic views 1 to 5, all wireframes. Both ArchiMate XML files now validate against the Open Group 3.1 XSD (xmllint, no errors); the combined model has 99 elements and 176 relationships. All YAML and JSON parse, every local $ref resolves, and every OpenAPI example matches its schema (jsonschema).

Not carried, and why: duplicate and compound criteria named by m30 were kept to avoid renumbering and are listed under "Not checked" in the step 4 README; re-onboarding of an offboarded organisation has no criterion until the IAA owners answer O7; the JOURNAL sections before this one still name the screens S1 and S2 as they were then.

Approver, 4 Dec 2026: V1 to V6 (step 2), C27 and C28 (step 4), U19 and U20 (step 5) accepted as proposed. The design already follows them; only their status changed. Open with other owners: O1 to O7.

## IAA assumptions carried in (5 Dec 2026)

The IAA owners have not answered O1, O2, O6 and O7. To go on to step 6, the approver asked on 5 Dec 2026 to take the answers one would expect and record them as assumptions: the new section "Assumed answers of the IAA owners (O1, O2, O6, O7), 5 Dec 2026" in `02-architecture/QUESTIONS.md`. They are not answers of the owners. Each one was carried into every step that traces to it, in order 1 to 5. Wherever a text said "to be confirmed with the IAA owners" for these four, it now says "assumed (5 Dec 2026)" and keeps a line that the point is to be checked with the owners before go-live. The open questions O1 to O7 themselves were not rewritten; A2 (step 2) and C4 (step 4) carry "refined by the O1 assumption".

| Question | Assumed answer | What changed | Where |
|---|---|---|---|
| O1 | A Suspended certificate does not pass mTLS | The order stays checks, start entry, mark, suspend, revoke; the alternative order of AD-23 is not needed (last sentence of AD-23 rewritten). C4 changes: only agents whose latest credential is Valid are asked; a recorded agent whose latest credential is Suspended cannot be reached, so the contract check is NOT_POSSIBLE and only the forced off-boarding remains | step 2: §4.1 par, §4.5 text, I10, §6 agents asked, AD-09, AD-19, AD-23, §9 (limits on agents and on NOT_POSSIBLE causes; the O1 limit moved to the assumptions), `offboarding-v1.yaml` CheckOutcome.outcome, Tier 1 changes file (agents), dynamic view model (`dynamic_views.py`, `bp-ob-architecture.xml`, README); step 3: OFFB-5 notes; step 4: OFFB-5 notes, AC4 and AC10 rewritten in place, AC12 new (corner: the check comes before any suspension), README rows, C4 refined; step 5: the NOT_POSSIBLE help text of the contract check names a suspended agent, TEXTS.md, wireframes D1-result-stopped-not-possible and D1-result-forced |
| O2 | The ephemeral proof carries the caller's identity attributes; the built-in, non-assignable GOVERNANCE_AUTHORITY can be held | status wording only | step 2: header, §2 Security Attributes Provider row, I10, AD-07, §9, contract manager OpenAPI (info, `x-simpl-abac`); step 3: OFFB-24 note, README "not covered" row; step 4: OFFB-24 note, README "Not checked" row |
| O6 | The realm allows standard token exchange (RFC 8693) for offboarding-be, and the Identity Provider accepts the token | status wording only | step 2: §6 role and tokens, §9; step 3 and 4: OFFB-1 note; step 4: README "Not checked" row |
| O7 | The 409 of createParticipant comes from a unique organisation name; an Offboarded participant no longer counts | The known limit in §9 is replaced by the assumption; the Identity Provider gains this change; six criteria on OFFB-14: re-onboarding with the name of an OFFBOARDED participant gives 201 and leaves the old one unchanged (AC20), the name of an ACTIVE participant still gives 409 (AC21), names compared by the existing rule (AC22), two OFFBOARDED participants with the same name (AC23), the old participant still OFFBOARDING gives 409 until it is OFFBOARDED (AC24), an OFFBOARDED and an ACTIVE participant with the same name give 409 (AC25) | step 1: the m36 known limit became a note; step 2: header, §2 Identity Provider row, §9, §10 OB-R06, Tier 1 changes file (point 13 of the info); step 3: OFFB-14 note and trace; step 4: OFFB-14 note, AC20 to AC25, README (per story, requirements, createParticipant 201 and 409 rows, "Not checked") |

Counts after this round: 16 requirements and 9 process steps (unchanged); 25 decisions (unchanged, AD-23 rewritten); 30 stories (unchanged, notes added); 322 acceptance criteria, 162 main and 160 corner (seven more than the 315 before: OFFB-5 AC12, OFFB-14 AC20 to AC25; OFFB-5 AC4 and AC10 rewritten); 156 texts (one changed); 24 wireframes (two changed). Figures drawn again: the dynamic view model (`dynamic_views.py`, only the documentation of "Check Active Contracts" changed, so the view SVGs are the same and their PNGs were not rendered again) and the wireframes (`wireframes.py --png`; only the two wireframes whose SVG changed were kept, the other PNGs differ only by rendering). The XSD check of the model was skipped (ARCHIMATE_XSD_DIR not set); the change is one documentation string. All YAML and JSON parse.

Not carried, and why: createParticipant is not written out as an operation in the Tier 1 changes file, which only names it in point 13 of its info, because the published request and answers stay as they are; the published createParticipant does not document how it compares organisation names (case, spaces), so OFFB-14 AC22 names "the existing rule" instead of inventing one; the help text of the contract check does not tell a suspended agent apart from the other causes, as U10 decided for the minimum scope.

## Factory run 1 (5 Dec 2026)

First run of the spec factory (steps 20 to 70) on these specs. Report: `../simpl-spec-factory/components/offboarding/runs/run1/report/REPORT.md` (the API-only pass before the harness fix is `REPORT-api-before-harness-fix.md` in the same folder). The decisions the factory took for the build are in `../simpl-spec-factory/components/offboarding/decisions/decisions.md` (D101 to D115, E101 to E110, Q101 to Q108; all provisional or "follows the specs"). This round only adds questions, notes and journal entries. No requirement, decision, story or criterion was changed.

**What was built.** The Offboarding service `offboarding-be` (Java 21, Spring Boot 4.1.3, PostgreSQL 16, Kafka, Keycloak 26.8.2) for stories OFFB-1 to OFFB-12, OFFB-25 and OFFB-26, and its UI (Vue 3, PrimeVue unstyled, Tailwind, nginx) for OFFB-18, OFFB-19, OFFB-20 and OFFB-27 (D102, E109, D111). The neighbours (Identity Provider, Catalogue, Onboarding, Users and Roles, the Contract Managers of the agents) are WireMock stubs. 123 of the 322 criteria were retired from the count by D102, so 199 criteria are live.

**Score.** 275 of 306 scenarios passed (90%): 21 failed, 10 not run (7 `@wip`, 3 `@store-down`). API: 3 of 225 scenarios failed (212 passed, 10 not run), so 222 of 225 had no failure. UI: 63 of 81 passed, 18 failed. 179 of 199 live criteria have every scenario passing (90%); 14 of 33 decisions have every scenario passing. Before the harness fix the same build scored 136 of 301 (45%); the backend code did not change between the two passes. Not measured: load (Q101, Q102), fuzz, the design review of step 70c, mutation score, the restore drill (Q104). Own line coverage is 75.6% against the 80% of Q106. Third-party images hold open HIGH and CRITICAL findings (Kafka 4.1.1 is the largest); the component's own images and dependencies are clean.

**Cost.** 43.01 USD recorded in the run, of which the UI pass was 15.35 USD. The UI test writer's spend is not recorded, so the real figure is higher.

**Harness fixes** (not spec questions): T1 the journal window of the stub requests kept calls from before the start mark (0.5 s slack plus a throwaway request in the Background step); T2 checks that could not tell one participant from another (shared credential id, calls without a participant id); T3 steps that read the `notifications` topic failed on the Kafka reader option; T4 the realm's access-token lifespan made the expiry scenario unrunnable (also asked as O9); T5 a setup mapping of the stub (503 for PATCH REVOKED) stayed active on the repeat of OFFB-9 AC9. The fixes changed no feature file and no expected value.

**Build bugs** (not spec questions; for the build owner):
1. The UI reads the problem type from the last part after `/` or `#`, but the contract uses URNs with colons (`urn:problem-type:simpl:offboarding:invalidState`), so every 409 shows the unknown-answer text. One fix should clear 9 scenarios (OFFB-19 AC8, AC9, AC16, OFFB-27 AC7).
2. The review dialog of OFFB-27 does not read the attempt behind `basedOnOffboardingId`, so it cannot list the checks that could not be performed (OFFB-27 AC4).
3. The attempt record is logged as one escaped JSON string, not as fields (OFFB-11 AC15, Q108). The shape is settled by A26.
4. The list has no paging control (OFFB-20 AC10, three scenarios). This rests on a spec gap (A32, U22).
5. Keyboard focus does not reach the Off-board button in the list dialog flow (OFFB-18 AC11, NFR-10). Probable build bug, cause not confirmed.
6. Small items from the build's own list: coverage below target, no mutation or static analysis, the three local images tagged by version and not by digest, test secrets in `work/.env`, the 405 answer uses a type the contract does not list (A31).

**Questions added** (section "From factory run 1 (5 Dec 2026)" in each file, Approver column empty):
- Step 2 (`02-architecture/QUESTIONS.md`): A25 to A41 and O8, O9. They cover R-001 (A25), R-003 (A26), R-007 (A27), R-008 (A28), R-009 (A29), R-010 (A30), R-011 (A31), R-006 paging parameters (A32), R-012 (A33), R-013 (A34), R-014 (A35), R-016 (A36), R-017 (A37), R-018 (A38), and from the earlier report the second attempt after a lock expiry (A39), the A18 read (A40) and the participant id in contract calls (A41); D104 (O8); R-002 (O9).
- Step 3: none. No gap of the run is a story-level gap.
- Step 4 (`04-acceptance-criteria/QUESTIONS.md`): C29 (R-005, OFFB-19 AC14), C30 (R-015), C31 (the 17 response codes of the forced off-boarding operations and getParticipantStatus without a criterion), C32 (R-020, stub state).
- Step 5 (`05-ux-ui/QUESTIONS.md`): U21 (R-004, the two aria texts fail WCAG 2.5.3; the other aria texts were checked and pass), U22 (R-006, the pager), U23 (R-019, who sees the read-only list).

**Not placed as a question:** the expired-token scenario's missing evidence (test setup, O9), the retired criteria of stubbed stories (D102, they stay in the specs and are built by their own owners), the Q101 and Q102 measurements (a run 2 task, not a spec gap).

**What the approver must decide before a run 2:**
1. A25 to A41, O8, O9 (step 2), C29 to C32 (step 4), U21 to U23 (step 5), each yes, changed or no. Those whose answer changes a text of an earlier step are A25, A29, A30, A31, A32, A36, A38, C29, C31, U21, U22. Each is then carried into steps 2 to 5 in order, as in the earlier rounds.
2. Which of A34, A35 and the criteria they name are recorded as not verifiable black box (OFFB-7 AC4, AC12, AC14; OFFB-4 AC8, AC9; OFFB-3 AC10; OFFB-11 AC11; OFFB-12 AC11), so that run 2 does not count them as failed.
3. O8 and O9 and the six provisional owner points of the decisions file (D106 to D111) need their owners; the run can continue on the provisional answers.
4. Whether run 2 includes the neighbours' stories (OFFB-13 to OFFB-17, OFFB-21 to OFFB-24, OFFB-28 to OFFB-30), which D102 left out, and a load, fuzz and design review pass.

## Documentation (step 8, 5 Dec 2026)

Written by the factory's step 80 brief (Sonnet, 1.91 USD) from the specs, decisions and the run 1 build, and checked against the running stack: README, user guide, operator guide, API guide and DOC-CHECK.md. 40 claims checked, all passed. Not checked: the UI screens in a browser, the forced-request success paths, readiness with the store down, crash recovery, restore. 22 differences between the build and the specs (X1 to X22 in DOC-CHECK.md); the guides document the build and name each difference. Most of them are already questions from run 1 (A25 to A41, C29 to C32, U21 to U23). New: the setting `audit-retention` is read but has no effect, and the forced-request call answers 413 on a large body, which the contract does not declare. Awaiting the document owner's review.

## Connector enforcement from the demo finding (5 Dec 2026)

The demo (simpl-demo/real-stack, act 4, IAA bypassed) showed that nothing refuses an Offboarded participant's connector: a catalogue request still got 200, and its own requests hung only because the other connector crashed on the empty identity. The approver chose to fix the spec, with the recommended option. Drafted, not yet validated or built:

- Step 1: OB-R17 (no connector starts anything new with an Offboarded participant, clear refusal, bounded by the proof lifetime), with a note.
- Step 2: ADR-001 (`02-architecture/adr/`), option B: revocation stays the main lock, plus a membership check in the Simpl policy extension of every connector; AD-26 in §8, a known limit in §9 (agreements stay FINALIZED in EDC 1.1.3), question O10 for the IAA, connector and contract-billing owners.
- Step 3: OFFB-31, an enabler like OFFB-30, with 9 criteria (5 main, 4 corner).

Next: validation of the three drafts by a second agent, then a partial run 2 for OFFB-31 and a re-recording of act 4.

Revised the same day after the independent review (validation/CONNECTOR-ENFORCEMENT-REVIEW.md, 0 blockers, 8 majors, 8 minors, all handled; see its last table). Main changes: OB-R17 covers Offboarding and Offboarded and has a 5-minute bound; ADR-001 compares five options and prefers B1 (the attribute source returns no attributes for a participant not Active, so no new call on the data path); O10 split into O10 to O12; OFFB-31 now has 13 criteria.

Second revision after the re-check (round 2 of the same review file): the attribute idea (B1) clashed with AD-22, so the connector now reads the participant status through the existing I9 (B2). The Contract Manager change was dropped (O12 is a suggestion to its owners). OFFB-31 has 12 criteria.

## OFFB-31 built into the connector and shown in the demo (5 Dec 2026)

The membership check was written into Simpl's own connector code (connector-be v1.1.3, `SimplIdentityService` plus a new `MembershipGuard`) and patched into the published image (`simpl-demo/real-stack/offb31/`). Re-recorded demo (5:10): act 2 works with the check on; act 4 shows refusals in both directions and no more NullPointerException. Two build findings for O11: the caller sees HTTP 502, not the 403 the spec assumed; and a refused transfer stays REQUESTING while EDC retries, where OB-R17 wants a defined end. AC6, AC7, AC8 and AC11 of OFFB-31 were not run.

Same evening: the REQUESTING transfer fixed. A send refused by the check was retried by EDC 7 times (about two minutes) before the transfer ended TERMINATED. The connector now also checks at start: a transfer or negotiation toward a counterparty that is not Active is refused at once with HTTP 400 and a message naming the reason, and nothing is created. Act 4 re-recorded: "refused at once: HTTP 400, no transfer created". Open for O11: the 400 at start and the 502 seen by callers, against the 403 the spec assumed.

All 12 criteria of OFFB-31 run against the stack (simpl-demo/real-stack/offb31/test_offb31.py, TEST-RESULT.md): 12 of 12 pass. AC6 needed a direct DSP message, because the demo's provider connector cannot start a transfer as a consumer (stays INITIAL also while Active, not caused by the patch). AC6 tests the connector part only: the forced off-boarding flow itself is not involved, the connector sees the same status. Codes seen for O11: 400 at start, 502 at the caller, 404 from the receiver on a refused transfer request.
